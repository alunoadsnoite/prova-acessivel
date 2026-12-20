package io.github.alunoadsnoite.provaacessivel

import io.github.alunoadsnoite.provaacessivel.data.vault.VaultCrypto
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultException
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultKeyProvider
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.MessageDigest
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultCryptoTest {

    private class FakeKeyProvider(
        private val key: SecretKey? = KeyGenerator.getInstance("AES")
            .apply { init(256) }.generateKey()
    ) : VaultKeyProvider {
        var encryptionKeyRequests = 0
        override fun keyForEncryption(): SecretKey {
            encryptionKeyRequests++
            return key ?: throw VaultException.KeystoreUnavailable()
        }
        override fun keyForDecryption(): SecretKey =
            key ?: throw VaultException.KeystoreUnavailable()
    }

    private val pdfBytes = "%PDF-1.7\nconteudo de teste do laudo\n%%EOF\n".toByteArray()
    private val jpegBytes = byteArrayOf(
        0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4
    )
    private val pngBytes = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 9, 8, 7
    )

    private fun encrypt(crypto: VaultCrypto, plain: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        crypto.encrypt(ByteArrayInputStream(plain), out)
        return out.toByteArray()
    }

    private fun decrypt(crypto: VaultCrypto, enc: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        crypto.decrypt(ByteArrayInputStream(enc), out)
        return out.toByteArray()
    }

    @Test
    fun `roundtrip pdf jpeg png devolve os mesmos bytes`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        assertArrayEquals(pdfBytes, decrypt(crypto, encrypt(crypto, pdfBytes)))
        assertArrayEquals(jpegBytes, decrypt(crypto, encrypt(crypto, jpegBytes)))
        assertArrayEquals(pngBytes, decrypt(crypto, encrypt(crypto, pngBytes)))
    }

    @Test
    fun `roundtrip arquivo maior que o buffer de streaming`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        val plain = ByteArray(200_000) { (it % 251).toByte() }
        "%PDF-".toByteArray().copyInto(plain)
        assertArrayEquals(plain, decrypt(crypto, encrypt(crypto, plain)))
    }

    @Test
    fun `encrypt detecta mime tamanho e sha256 do plaintext`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        val out = ByteArrayOutputStream()
        val result = crypto.encrypt(ByteArrayInputStream(pdfBytes), out)
        assertEquals(VaultCrypto.MIME_PDF, result.mimeType)
        assertEquals(pdfBytes.size.toLong(), result.sizeBytes)
        val expectedSha = MessageDigest.getInstance("SHA-256").digest(pdfBytes)
            .joinToString("") { "%02x".format(it) }
        assertEquals(expectedSha, result.sha256Hex)
        // O plaintext não aparece no arquivo cifrado.
        assertFalse(String(out.toByteArray(), Charsets.ISO_8859_1).contains("laudo"))
    }

    @Test
    fun `dois encrypts do mesmo arquivo geram ciphertext diferente`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        assertFalse(encrypt(crypto, pdfBytes).contentEquals(encrypt(crypto, pdfBytes)))
    }

    @Test
    fun `peekMimeType le o cabecalho sem decifrar`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        assertEquals(
            VaultCrypto.MIME_JPEG,
            crypto.peekMimeType(ByteArrayInputStream(encrypt(crypto, jpegBytes)))
        )
        assertEquals(
            VaultCrypto.MIME_PNG,
            crypto.peekMimeType(ByteArrayInputStream(encrypt(crypto, pngBytes)))
        )
    }

    @Test
    fun `adulterar um byte do corpo falha na tag GCM`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        val enc = encrypt(crypto, pdfBytes)
        val tampered = enc.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 1).toByte()
        assertThrows(VaultException.AuthenticationFailed::class.java) {
            decrypt(crypto, tampered)
        }
    }

    @Test
    fun `adulterar o mimeType do cabecalho falha pelo AAD`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        val enc = encrypt(crypto, pdfBytes)
        // "application/pdf" -> "application/pdg": continua mime plausível no
        // cabeçalho, mas o AAD não confere mais.
        val headerMimeOffset = 8 + 1 + 1 + 12 + 1
        assertEquals(
            "application/pdf",
            String(enc, headerMimeOffset, "application/pdf".length, Charsets.UTF_8)
        )
        val tampered = enc.copyOf()
        tampered[headerMimeOffset + "application/pd".length] = 'g'.code.toByte()
        // "application/pdg" não está na lista de tipos: InvalidFormat já no
        // cabeçalho. Nunca entrega plaintext.
        assertThrows(VaultException.InvalidFormat::class.java) {
            decrypt(crypto, tampered)
        }
    }

    @Test
    fun `trocar mimeType por outro valido falha pelo AAD`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        val enc = encrypt(crypto, jpegBytes) // image/jpeg (10) -> image/png tem 9
        val headerMimeOffset = 8 + 1 + 1 + 12 + 1
        assertEquals(
            "image/jpeg",
            String(enc, headerMimeOffset, "image/jpeg".length, Charsets.UTF_8)
        )
        // Reescreve mimeLen+mime para "image/png" mantendo o corpo: AAD muda.
        val head = enc.copyOfRange(0, headerMimeOffset - 1)
        val body = enc.copyOfRange(headerMimeOffset + "image/jpeg".length, enc.size)
        val tampered = head + byteArrayOf(9) + "image/png".toByteArray() + body
        assertEquals(
            VaultCrypto.MIME_PNG,
            crypto.peekMimeType(ByteArrayInputStream(tampered))
        )
        assertThrows(VaultException.AuthenticationFailed::class.java) {
            decrypt(crypto, tampered)
        }
    }

    @Test
    fun `arquivo truncado no cabecalho vira InvalidFormat`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        val enc = encrypt(crypto, pdfBytes)
        assertThrows(VaultException.InvalidFormat::class.java) {
            decrypt(crypto, enc.copyOf(5))
        }
        assertThrows(VaultException.InvalidFormat::class.java) {
            crypto.peekMimeType(ByteArrayInputStream(enc.copyOf(15)))
        }
        assertThrows(VaultException.InvalidFormat::class.java) {
            decrypt(crypto, ByteArray(0))
        }
    }

    @Test
    fun `arquivo truncado no corpo falha sem entregar plaintext`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        val enc = encrypt(crypto, pdfBytes)
        assertThrows(VaultException.AuthenticationFailed::class.java) {
            decrypt(crypto, enc.copyOf(enc.size - 4))
        }
    }

    @Test
    fun `magic invalido e versao desconhecida viram InvalidFormat`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        val enc = encrypt(crypto, pdfBytes)
        val badMagic = enc.copyOf().also { it[0] = 'X'.code.toByte() }
        assertThrows(VaultException.InvalidFormat::class.java) {
            decrypt(crypto, badMagic)
        }
        val badVersion = enc.copyOf().also { it[8] = 99 }
        assertThrows(VaultException.InvalidFormat::class.java) {
            decrypt(crypto, badVersion)
        }
        val badIvLen = enc.copyOf().also { it[9] = 16 }
        assertThrows(VaultException.InvalidFormat::class.java) {
            decrypt(crypto, badIvLen)
        }
    }

    @Test
    fun `tipo nao aceito e arquivo vazio viram UnsupportedType`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        assertThrows(VaultException.UnsupportedType::class.java) {
            encrypt(crypto, "texto puro, nao e documento".toByteArray())
        }
        assertThrows(VaultException.UnsupportedType::class.java) {
            encrypt(crypto, ByteArray(0))
        }
        // GIF não entra na v1, mesmo sendo imagem.
        assertThrows(VaultException.UnsupportedType::class.java) {
            encrypt(crypto, "GIF89a123456".toByteArray())
        }
    }

    @Test
    fun `arquivo acima de 25 MiB vira FileTooLarge na cifragem`() {
        val crypto = VaultCrypto(FakeKeyProvider())
        val big = object : InputStream() {
            private var remaining = VaultCrypto.MAX_PLAINTEXT_BYTES + 1
            private var first = true
            override fun read(): Int = throw UnsupportedOperationException()
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (remaining <= 0) return -1
                val n = minOf(len.toLong(), remaining).toInt()
                b.fill(0x41, off, off + n)
                if (first) {
                    "%PDF-".toByteArray().copyInto(b, off)
                    first = false
                }
                remaining -= n
                return n
            }
        }
        assertThrows(VaultException.FileTooLarge::class.java) {
            crypto.encrypt(big, ByteArrayOutputStream())
        }
    }

    @Test
    fun `chave ausente na leitura e KeystoreUnavailable e nao cria chave`() {
        val provider = FakeKeyProvider(key = null)
        val crypto = VaultCrypto(provider)
        val enc = encrypt(VaultCrypto(FakeKeyProvider()), pdfBytes)
        assertThrows(VaultException.KeystoreUnavailable::class.java) {
            decrypt(crypto, enc)
        }
        assertEquals(0, provider.encryptionKeyRequests)
    }

    @Test
    fun `chave diferente nao abre o arquivo`() {
        val enc = encrypt(VaultCrypto(FakeKeyProvider()), pdfBytes)
        assertThrows(VaultException.AuthenticationFailed::class.java) {
            decrypt(VaultCrypto(FakeKeyProvider()), enc)
        }
    }
}
