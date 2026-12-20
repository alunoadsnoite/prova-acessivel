package io.github.alunoadsnoite.provaacessivel

import io.github.alunoadsnoite.provaacessivel.data.vault.VaultCrypto
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultFiles
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class VaultFilesTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun files(): VaultFiles {
        val root = tmp.newFolder()
        return VaultFiles(
            vaultDir = File(root, "vault"),
            shareDir = File(root, "vault-share"),
            viewDir = File(root, "vault-view")
        ).also { it.ensureDirs() }
    }

    private fun aged(file: File, now: Long, ageMillis: Long): File {
        file.parentFile?.mkdirs()
        if (file.isDirectory || !file.exists()) {
            if (!file.exists()) file.writeText("x")
        }
        assertTrue(file.setLastModified(now - ageMillis))
        return file
    }

    @Test
    fun `temporario com mais de 24h e apagado e o recente fica`() {
        val files = files()
        val now = System.currentTimeMillis()
        val oldShare = aged(File(files.shareDir, "velho/doc.pdf"), now, 25L * 3600_000)
        aged(File(files.shareDir, "velho"), now, 25L * 3600_000)
        val newShare = aged(File(files.shareDir, "novo/doc.pdf"), now, 3600_000)
        aged(File(files.shareDir, "novo"), now, 3600_000)
        val oldView = aged(File(files.viewDir, "velho/documento.pdf"), now, 48L * 3600_000)
        aged(File(files.viewDir, "velho"), now, 48L * 3600_000)

        val deleted = files.cleanupExpired(now, knownDocumentIds = emptySet())

        assertEquals(2, deleted)
        assertFalse(oldShare.exists())
        assertFalse(oldView.exists())
        assertTrue(newShare.exists())
    }

    @Test
    fun `enc orfao e tmp velhos somem mas documento conhecido nunca`() {
        val files = files()
        val now = System.currentTimeMillis()
        val known = aged(files.encryptedFile("doc-conhecido"), now, 72L * 3600_000)
        val orphan = aged(files.encryptedFile("doc-orfao"), now, 72L * 3600_000)
        val recentOrphan = aged(files.encryptedFile("doc-recente"), now, 3600_000)
        val tmpOld = aged(files.tempEncryptedFile("interrompido"), now, 72L * 3600_000)

        files.cleanupExpired(now, knownDocumentIds = setOf("doc-conhecido"))

        assertTrue(known.exists())
        assertFalse(orphan.exists())
        assertTrue(recentOrphan.exists())
        assertFalse(tmpOld.exists())
    }

    @Test
    fun `sanitize remove caminho e limita tamanho`() {
        assertEquals("etc passwd", VaultFiles.sanitizeDisplayName("../../etc/passwd"))
        assertEquals("laudo final.pdf", VaultFiles.sanitizeDisplayName("  laudo   final.pdf "))
        assertEquals("documento", VaultFiles.sanitizeDisplayName(null))
        assertEquals("documento", VaultFiles.sanitizeDisplayName("..."))
        assertEquals(120, VaultFiles.sanitizeDisplayName("a".repeat(300)).length)
        assertFalse(VaultFiles.sanitizeDisplayName("a/b\\c").contains('/'))
    }

    @Test
    fun `nome de compartilhamento usa extensao do mime detectado`() {
        assertEquals(
            "laudo.pdf",
            VaultFiles.shareFileName("laudo", VaultCrypto.MIME_PDF)
        )
        assertEquals(
            "foto.jpg",
            VaultFiles.shareFileName("foto.png", VaultCrypto.MIME_JPEG)
        )
        assertEquals(
            "scan.png",
            VaultFiles.shareFileName("../scan", VaultCrypto.MIME_PNG)
        )
    }

    @Test
    fun `eraseAll apaga cofre e temporarios`() {
        val files = files()
        files.encryptedFile("doc").writeText("cifrado")
        File(files.shareDir, "x").mkdirs()
        File(files.shareDir, "x/doc.pdf").writeText("claro")
        files.eraseAll()
        assertFalse(files.vaultDir.exists())
        assertFalse(files.shareDir.exists())
        assertFalse(files.viewDir.exists())
        assertTrue(Files.notExists(files.vaultDir.toPath()))
    }
}
