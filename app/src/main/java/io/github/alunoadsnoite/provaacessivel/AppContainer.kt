package io.github.alunoadsnoite.provaacessivel

import android.content.Context
import androidx.room.Room
import io.github.alunoadsnoite.provaacessivel.data.local.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.preferences.DataStorePreferencesRepository
import io.github.alunoadsnoite.provaacessivel.data.preferences.PreferencesRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.AccommodationRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.AccommodationRepositoryImpl
import io.github.alunoadsnoite.provaacessivel.data.repository.DeadlineRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.DeadlineRepositoryImpl
import io.github.alunoadsnoite.provaacessivel.data.repository.ExamRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.ExamRepositoryImpl
import io.github.alunoadsnoite.provaacessivel.data.repository.ProfileRepository
import io.github.alunoadsnoite.provaacessivel.data.repository.ProfileRepositoryImpl
import io.github.alunoadsnoite.provaacessivel.notifications.ReminderReconciler
import io.github.alunoadsnoite.provaacessivel.notifications.ReminderScheduler
import java.time.Clock

/** DI manual (D9): instância única criada na Application. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val clock: Clock = Clock.systemDefaultZone()

    val database: AppDatabase = Room.databaseBuilder(
        appContext,
        AppDatabase::class.java,
        "prova-acessivel.db"
    ).build()

    val preferences: PreferencesRepository = DataStorePreferencesRepository(appContext)

    val reminderScheduler: ReminderScheduler =
        ReminderReconciler(appContext, database, preferences, clock)

    val examRepository: ExamRepository =
        ExamRepositoryImpl(database, reminderScheduler, clock)

    val deadlineRepository: DeadlineRepository =
        DeadlineRepositoryImpl(database, reminderScheduler, clock)

    val profileRepository: ProfileRepository =
        ProfileRepositoryImpl(database, clock)

    val accommodationRepository: AccommodationRepository =
        AccommodationRepositoryImpl(database, clock)
}
