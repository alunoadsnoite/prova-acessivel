package io.github.alunoadsnoite.provaacessivel.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import io.github.alunoadsnoite.provaacessivel.data.local.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DocumentEntity
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultCrypto
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultException
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultFiles
import io.github.alunoadsnoite.provaacessivel.domain.model.DocumentCategory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/** Dados editáveis de um documento do cofre; metadados vivem no Room (D4). */
data class DocumentDraft(
    val displayName: String,
    val category: DocumentCategory,
    val examId: Long? = null,
    val issuedDate: LocalDate? = null,
    val expiresDate: LocalDate? = null,
    val notes: String? = null
)

/** PDF decifrado em temporário controlado; [close] apaga o diretório. */
class PdfSession internal constructor(
    val file: File,
    private val dir: File
) : AutoCloseable {
    override fun close() {
        dir.deleteRecursively()
    }
}

/** Cópia temporária pronta para compartilhar via FileProvider (TTL 24h). */
data class SharePayload(val uri: Uri, val mimeType: String)

interface DocumentRepository {
    fun observeAll(): Flow<List<DocumentEntity>>
    fun observeByExam(examId: Long): Flow<List<DocumentEntity>>
    suspend fun byId(id: String): DocumentEntity?

    /** Nome sugerido pelo seletor do Android, já sanitizado. */
    suspend fun suggestedName(uri: Uri): String

    /**
     * Importa pelo seletor (SAF) cifrando em streaming. Falha não deixa
     * linha nem arquivo. Erros são [VaultException] tipados.
     */
    suspend fun importDocument(uri: Uri, draft: DocumentDraft): String

    suspend fun updateDocument(id: String, draft: DocumentDraft)

    /** Apaga a linha e depois o `.enc` (ordem D2). */
    suspend fun deleteDocument(id: String)

    /** Apaga só os arquivos `.enc` (exclusão de prova com documentos). */
    suspend fun deleteFiles(ids: List<String>)

    /** Imagem decifrada em memória, sem arquivo temporário. */
    suspend fun decryptToBytes(id: String): ByteArray

    /** PDF decifrado em cacheDir/vault-view; fechar a sessão apaga. */
    suspend fun openPdf(id: String): PdfSession

    /** Cópia em cacheDir/vault-share via FileProvider, TTL de 24h. */
    suspend fun prepareShare(id: String): SharePayload

    /** TTL de temporários + órfãos; chamado na abertura do app. */
    suspend fun cleanupExpired()

    /** Apaga cofre, temporários e a chave. Só com confirmação explícita. */
    suspend fun eraseVault()
}

class DocumentRepositoryImpl(
    context: Context,
    private val db: AppDatabase,
    private val crypto: VaultCrypto,
    private val deleteKey: () -> Unit,
    private val clock: Clock
) : DocumentRepository {

    private val appContext = context.applicationContext
    private val files = VaultFiles(
        vaultDir = File(appContext.filesDir, "vault"),
        shareDir = File(appContext.cacheDir, "vault-share"),
        viewDir = File(appContext.cacheDir, "vault-view")
    )

    override fun observeAll(): Flow<List<DocumentEntity>> = db.documentDao().observeAll()

    override fun observeByExam(examId: Long): Flow<List<DocumentEntity>> =
        db.documentDao().observeByExam(examId)

    override suspend fun byId(id: String): DocumentEntity? = db.documentDao().byId(id)

    override suspend fun suggestedName(uri: Uri): String = withContext(Dispatchers.IO) {
        var name: String? = null
        try {
            appContext.contentResolver.query(
                uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) name = cursor.getString(index)
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            // Nome sugerido é conveniência; sem ele, a pessoa digita.
        }
        VaultFiles.sanitizeDisplayName(name)
    }

    override suspend fun importDocument(uri: Uri, draft: DocumentDraft): String =
        withContext(Dispatchers.IO) {
            files.ensureDirs()
            val id = UUID.randomUUID().toString()
            val tmp = files.tempEncryptedFile(id)
            val target = files.encryptedFile(id)
            try {
                val input = appContext.contentResolver.openInputStream(uri)
                    ?: throw VaultException.IoFailure(IOException("sem leitura do seletor"))
                val result = input.use { stream ->
                    FileOutputStream(tmp).use { out -> crypto.encrypt(stream, out) }
                }
                if (!tmp.renameTo(target)) {
                    throw VaultException.IoFailure(IOException("rename do cofre"))
                }
                try {
                    db.documentDao().insert(
                        DocumentEntity(
                            id = id,
                            examId = draft.examId,
                            category = draft.category.name,
                            displayName = VaultFiles.sanitizeDisplayName(draft.displayName),
                            mimeType = result.mimeType,
                            sizeBytes = result.sizeBytes,
                            sha256 = result.sha256Hex,
                            issuedDate = draft.issuedDate,
                            expiresDate = draft.expiresDate,
                            notes = draft.notes?.trim()?.ifBlank { null },
                            importedAt = clock.instant()
                        )
                    )
                } catch (e: Exception) {
                    // Sem linha, sem arquivo: nada de órfão sensível.
                    target.delete()
                    throw e
                }
                id
            } catch (e: VaultException) {
                tmp.delete()
                throw e
            } catch (e: CancellationException) {
                tmp.delete()
                throw e
            } catch (e: IOException) {
                tmp.delete()
                throw VaultException.IoFailure(e)
            } catch (e: SecurityException) {
                tmp.delete()
                throw VaultException.IoFailure(e)
            }
        }

    override suspend fun updateDocument(id: String, draft: DocumentDraft) {
        val current = db.documentDao().byId(id) ?: return
        db.documentDao().update(
            current.copy(
                examId = draft.examId,
                category = draft.category.name,
                displayName = VaultFiles.sanitizeDisplayName(draft.displayName),
                issuedDate = draft.issuedDate,
                expiresDate = draft.expiresDate,
                notes = draft.notes?.trim()?.ifBlank { null }
            )
        )
    }

    override suspend fun deleteDocument(id: String) {
        db.documentDao().delete(id)
        withContext(Dispatchers.IO) {
            // Se apagar o arquivo falhar, a limpeza de abertura remove o
            // órfão depois de 24h (D2).
            files.encryptedFile(id).delete()
        }
    }

    override suspend fun deleteFiles(ids: List<String>) {
        withContext(Dispatchers.IO) {
            ids.forEach { files.encryptedFile(it).delete() }
        }
    }

    override suspend fun decryptToBytes(id: String): ByteArray =
        withContext(Dispatchers.IO) {
            val enc = files.encryptedFile(id)
            if (!enc.isFile) throw VaultException.InvalidFormat()
            val out = ByteArrayOutputStream()
            FileInputStream(enc).use { crypto.decrypt(it, out) }
            out.toByteArray()
        }

    override suspend fun openPdf(id: String): PdfSession = withContext(Dispatchers.IO) {
        cleanupExpiredLocked()
        val enc = files.encryptedFile(id)
        if (!enc.isFile) throw VaultException.InvalidFormat()
        val dir = File(files.viewDir, UUID.randomUUID().toString())
        dir.mkdirs()
        val pdf = File(dir, "documento.pdf")
        try {
            FileInputStream(enc).use { input ->
                FileOutputStream(pdf).use { out -> crypto.decrypt(input, out) }
            }
        } catch (e: Exception) {
            // Temporário parcial some; o .enc fica intacto.
            dir.deleteRecursively()
            throw e
        }
        PdfSession(pdf, dir)
    }

    override suspend fun prepareShare(id: String): SharePayload =
        withContext(Dispatchers.IO) {
            cleanupExpiredLocked()
            val doc = db.documentDao().byId(id) ?: throw VaultException.InvalidFormat()
            val enc = files.encryptedFile(id)
            if (!enc.isFile) throw VaultException.InvalidFormat()
            val dir = File(files.shareDir, UUID.randomUUID().toString())
            dir.mkdirs()
            val target = File(dir, VaultFiles.shareFileName(doc.displayName, doc.mimeType))
            try {
                FileInputStream(enc).use { input ->
                    FileOutputStream(target).use { out -> crypto.decrypt(input, out) }
                }
            } catch (e: Exception) {
                dir.deleteRecursively()
                throw e
            }
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                target
            )
            SharePayload(uri, doc.mimeType)
        }

    override suspend fun cleanupExpired() {
        withContext(Dispatchers.IO) { cleanupExpiredLocked() }
    }

    private suspend fun cleanupExpiredLocked() {
        files.ensureDirs()
        val known = db.documentDao().allIds().toSet()
        files.cleanupExpired(clock.millis(), known)
    }

    override suspend fun eraseVault() {
        withContext(Dispatchers.IO) {
            files.eraseAll()
            deleteKey()
        }
    }
}
