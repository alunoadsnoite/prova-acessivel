package io.github.alunoadsnoite.provaacessivel

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.work.WorkManager
import io.github.alunoadsnoite.provaacessivel.data.local.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.local.DATABASE_NAME
import io.github.alunoadsnoite.provaacessivel.data.local.DatabaseCompatibility
import io.github.alunoadsnoite.provaacessivel.data.local.checkDatabaseCompatibility
import io.github.alunoadsnoite.provaacessivel.data.preferences.DataStorePreferencesRepository
import io.github.alunoadsnoite.provaacessivel.data.preferences.PreferencesRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.AccommodationRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.AccommodationRepositoryImpl
import io.github.alunoadsnoite.provaacessivel.data.repository.DeadlineRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.DeadlineRepositoryImpl
import io.github.alunoadsnoite.provaacessivel.data.repository.DayPlanRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.DayPlanRepositoryImpl
import io.github.alunoadsnoite.provaacessivel.data.repository.DocumentRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.DocumentRepositoryImpl
import io.github.alunoadsnoite.provaacessivel.data.vault.AndroidKeystoreVaultKeyProvider
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultCrypto
import io.github.alunoadsnoite.provaacessivel.data.repository.ExamRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.ExamRepositoryImpl
import io.github.alunoadsnoite.provaacessivel.data.repository.ProfileRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.ProfileRepositoryImpl
import io.github.alunoadsnoite.provaacessivel.notifications.ReminderReconciler
import io.github.alunoadsnoite.provaacessivel.notifications.ReminderScheduler
import java.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** Estado da abertura do app. A UI só entra no app em [Ready]. */
sealed interface StartupState {
    data object Checking : StartupState
    data object Ready : StartupState

    /** Banco antigo/corrompido neste aparelho. Nada foi apagado ainda. */
    data object IncompatibleDatabase : StartupState

    /** Falha inesperada ao abrir. Nada foi apagado ainda. */
    data object Failed : StartupState
}

/** DI manual (D9): instância única criada na Application. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val clock: Clock = Clock.systemDefaultZone()

    val database: AppDatabase = Room.databaseBuilder(
        appContext,
        AppDatabase::class.java,
        DATABASE_NAME
    ).build()

    val preferences: PreferencesRepository = DataStorePreferencesRepository(appContext)

    val reminderScheduler: ReminderScheduler =
        ReminderReconciler(appContext, database, preferences, clock)

    private val vaultKeyProvider = AndroidKeystoreVaultKeyProvider()

    val documentRepository: DocumentRepository = DocumentRepositoryImpl(
        context = appContext,
        db = database,
        crypto = VaultCrypto(vaultKeyProvider),
        deleteKey = { vaultKeyProvider.deleteKey() },
        clock = clock
    )

    val examRepository: ExamRepository = ExamRepositoryImpl(
        database,
        reminderScheduler,
        clock,
        deleteDocumentFiles = { ids -> documentRepository.deleteFiles(ids) }
    )

    val deadlineRepository: DeadlineRepository =
        DeadlineRepositoryImpl(database, reminderScheduler, clock)

    val profileRepository: ProfileRepository =
        ProfileRepositoryImpl(database, clock)

    val accommodationRepository: AccommodationRepository =
        AccommodationRepositoryImpl(database, clock)

    val dayPlanRepository: DayPlanRepository =
        DayPlanRepositoryImpl(database, clock)

    private val _startupState = MutableStateFlow<StartupState>(StartupState.Checking)
    val startupState: StateFlow<StartupState> = _startupState.asStateFlow()

    /**
     * Abertura segura: confere o arquivo do banco antes de qualquer leitura
     * do Room. Banco pré-tag incompatível ou corrompido vira tela orientada
     * ([StartupState.IncompatibleDatabase]), nunca crash nem apagamento
     * automático. Nenhuma exceção daqui pode derrubar o processo.
     */
    suspend fun initialize() {
        _startupState.value = StartupState.Checking
        try {
            val compatibility = withContext(Dispatchers.IO) {
                checkDatabaseCompatibility(appContext)
            }
            if (compatibility != DatabaseCompatibility.COMPATIBLE) {
                _startupState.value = StartupState.IncompatibleDatabase
                return
            }
            profileRepository.ensureProfileAndSeed()
            // Temporários do cofre com mais de 24h e órfãos (D2). Falha aqui
            // não pode impedir a abertura: a próxima abertura tenta de novo.
            try {
                documentRepository.cleanupExpired()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // segue para Ready
            }
            reminderScheduler.reconcileAll()
            _startupState.value = StartupState.Ready
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            // Room recusou o arquivo (schema/identity hash): mesmo caminho
            // orientado, sem apagar nada por conta própria.
            _startupState.value = StartupState.IncompatibleDatabase
        } catch (e: SQLiteException) {
            _startupState.value = StartupState.IncompatibleDatabase
        } catch (e: Exception) {
            _startupState.value = StartupState.Failed
        }
    }

    /**
     * Apaga os dados locais e começa de novo. Só pode ser chamado depois da
     * confirmação explícita da pessoa na tela de incompatibilidade.
     */
    suspend fun eraseAllDataAndRestart(): Boolean {
        return try {
            withContext(Dispatchers.IO) {
                WorkManager.getInstance(appContext).cancelAllWork()
                database.close()
                appContext.deleteDatabase(DATABASE_NAME)
            }
            // Cofre, temporários e a chave do Keystore vão junto (D2/D8).
            documentRepository.eraseVault()
            preferences.clearAll()
            initialize()
            _startupState.value == StartupState.Ready
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _startupState.value = StartupState.Failed
            false
        }
    }
}
