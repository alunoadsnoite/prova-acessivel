package io.github.alunoadsnoite.provaacessivel.data.vault

import java.io.File

/**
 * Arquivos do cofre e temporários, sem Android: testável em JVM.
 *
 * - `vaultDir` (filesDir/vault): `<documentId>.enc`, nome sempre o UUID,
 *   nunca o nome da pessoa. Metadados ficam na tabela `documents` do Room;
 *   nenhum arquivo `.meta` em texto puro.
 * - `shareDir` (cacheDir/vault-share) e `viewDir` (cacheDir/vault-view):
 *   cópias em texto claro só para compartilhar/visualizar PDF, com TTL de
 *   24h. Nunca apagar ao voltar do seletor: o app receptor lê de forma
 *   assíncrona (decisão D2).
 */
class VaultFiles(
    val vaultDir: File,
    val shareDir: File,
    val viewDir: File
) {
    fun encryptedFile(documentId: String): File = File(vaultDir, "$documentId.enc")

    fun tempEncryptedFile(documentId: String): File = File(vaultDir, "tmp-$documentId.enc")

    fun ensureDirs() {
        vaultDir.mkdirs()
        shareDir.mkdirs()
        viewDir.mkdirs()
    }

    /**
     * Limpeza de abertura e antes de criar temporário novo:
     * - temporários de compartilhar/visualizar com mais de 24h;
     * - `tmp-*.enc` de importação interrompida com mais de 24h;
     * - `.enc` órfão (sem linha em `documents`) com mais de 24h.
     *
     * Documento com linha no banco nunca é apagado aqui, mesmo velho.
     * Devolve quantos itens foram apagados.
     */
    fun cleanupExpired(nowMillis: Long, knownDocumentIds: Set<String>): Int {
        var deleted = 0
        val cutoff = nowMillis - TTL_MILLIS
        for (dir in listOf(shareDir, viewDir)) {
            dir.listFiles()?.forEach { entry ->
                if (entry.lastModified() < cutoff && entry.deleteRecursively()) deleted++
            }
        }
        vaultDir.listFiles()?.forEach { file ->
            if (!file.isFile || file.lastModified() >= cutoff) return@forEach
            val name = file.name
            val orphan = when {
                name.startsWith("tmp-") && name.endsWith(".enc") -> true
                name.endsWith(".enc") ->
                    name.removeSuffix(".enc") !in knownDocumentIds
                else -> false
            }
            if (orphan && file.delete()) deleted++
        }
        return deleted
    }

    /** Apaga cofre e temporários inteiros. Só no "apagar todos os dados". */
    fun eraseAll() {
        vaultDir.deleteRecursively()
        shareDir.deleteRecursively()
        viewDir.deleteRecursively()
    }

    companion object {
        const val TTL_MILLIS: Long = 24L * 60 * 60 * 1000

        /**
         * Nome seguro para exibição e para o arquivo temporário de
         * compartilhamento: sem `/`, sem `..`, sem controle, máx. 120
         * caracteres. Nunca vira caminho dentro do cofre.
         */
        fun sanitizeDisplayName(raw: String?): String {
            val cleaned = (raw ?: "")
                .replace(Regex("[\\u0000-\\u001F\\u007F/\\\\]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim(' ', '.')
                .take(120)
                .trim(' ', '.')
            return cleaned.ifBlank { "documento" }
        }

        /** Extensão coerente com o mimeType detectado, para compartilhar. */
        fun extensionFor(mimeType: String): String = when (mimeType) {
            VaultCrypto.MIME_PDF -> ".pdf"
            VaultCrypto.MIME_JPEG -> ".jpg"
            VaultCrypto.MIME_PNG -> ".png"
            else -> ""
        }

        /** Nome do temporário de compartilhamento, com extensão certa. */
        fun shareFileName(displayName: String, mimeType: String): String {
            val base = sanitizeDisplayName(displayName)
                .removeSuffix(".pdf").removeSuffix(".jpg")
                .removeSuffix(".jpeg").removeSuffix(".png")
                .ifBlank { "documento" }
            return base + extensionFor(mimeType)
        }
    }
}
