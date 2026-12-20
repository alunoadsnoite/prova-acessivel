package io.github.alunoadsnoite.provaacessivel.data.vault

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.security.InvalidKeyException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Erros do cofre, tipados para a UI mapear para texto literal em pt-BR.
 * A UI nunca exibe `exception.message`: só o tipo importa.
 */
sealed class VaultException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {

    /** Arquivo não é PDF/JPEG/PNG (magic bytes) ou está vazio/curto demais. */
    class UnsupportedType : VaultException("unsupported type")

    /** Plaintext acima do limite de 25 MiB, na importação ou na abertura. */
    class FileTooLarge : VaultException("file too large")

    /** Cabeçalho inválido/truncado, magic ou versão desconhecidos. */
    class InvalidFormat(cause: Throwable? = null) : VaultException("invalid format", cause)

    /** Tag GCM não conferiu: arquivo adulterado ou cabeçalho (AAD) trocado. */
    class AuthenticationFailed(cause: Throwable? = null) :
        VaultException("authentication failed", cause)

    /** Chave do Keystore ausente/inválida. Nunca criar chave nova na leitura. */
    class KeystoreUnavailable(cause: Throwable? = null) :
        VaultException("keystore unavailable", cause)

    /** Falha de leitura/escrita (disco, seletor, espaço). */
    class IoFailure(cause: Throwable) : VaultException("io failure", cause)
}

/**
 * Fonte da chave AES do cofre. Separada da cifra para os testes JVM usarem
 * uma chave gerada em memória, sem Android Keystore.
 */
interface VaultKeyProvider {
    /** Chave para cifrar; pode criar na primeira importação. */
    fun keyForEncryption(): SecretKey

    /**
     * Chave para decifrar. Se não existir, lança
     * [VaultException.KeystoreUnavailable] — criar chave nova aqui tornaria
     * todos os documentos antigos ilegíveis em silêncio.
     */
    fun keyForDecryption(): SecretKey
}

data class VaultEncryptResult(
    val mimeType: String,
    val sizeBytes: Long,
    val sha256Hex: String
)

/**
 * Cifra do cofre (Marco 3, decisão D2 com as correções da revisão):
 * AES-256-GCM, IV aleatório de 12 bytes por arquivo, tag de 128 bits,
 * streaming em blocos de 64 KiB com `update`/`doFinal` manuais.
 *
 * Formato do arquivo `.enc`:
 * `[magic "PAENC001" 8B][versão 1B][ivLen 1B][IV][mimeLen 1B][mimeType UTF-8][ciphertext+tag]`
 *
 * Todo o cabeçalho (incluindo o mimeType) entra como AAD: adulterar o
 * mimeType, o IV ou qualquer byte do corpo faz a abertura falhar sem expor
 * conteúdo. Só PDF/JPEG/PNG, validados pelos magic bytes do próprio arquivo
 * (nunca pelo tipo declarado pelo provedor), até 25 MiB nos dois sentidos.
 *
 * Não usa `CipherInputStream`: ele pode engolir a falha de tag do GCM e
 * entregar plaintext parcial como se estivesse tudo bem.
 */
class VaultCrypto(private val keyProvider: VaultKeyProvider) {

    /**
     * Cifra [input] para [output] detectando o tipo pelos magic bytes.
     * Em falha, [output] pode conter dados parciais: quem chama apaga o
     * temporário e não cria registro.
     */
    fun encrypt(input: InputStream, output: OutputStream): VaultEncryptResult {
        val buffer = ByteArray(BUFFER_SIZE)
        val firstRead = try {
            readChunk(input, buffer)
        } catch (e: IOException) {
            throw VaultException.IoFailure(e)
        }
        if (firstRead <= 0) throw VaultException.UnsupportedType()
        val mimeType = detectMimeType(buffer, firstRead)
            ?: throw VaultException.UnsupportedType()

        val iv = ByteArray(IV_LENGTH).also { SecureRandom().nextBytes(it) }
        val header = buildHeader(iv, mimeType)
        val cipher = newCipher(Cipher.ENCRYPT_MODE, keyProvider.keyForEncryption(), iv, header)

        val digest = MessageDigest.getInstance("SHA-256")
        var total = 0L
        try {
            output.write(header)
            var read = firstRead
            while (read > 0) {
                total += read
                if (total > MAX_PLAINTEXT_BYTES) throw VaultException.FileTooLarge()
                digest.update(buffer, 0, read)
                cipher.update(buffer, 0, read)?.let { output.write(it) }
                read = readChunk(input, buffer)
            }
            output.write(cipher.doFinal())
            output.flush()
        } catch (e: VaultException) {
            throw e
        } catch (e: IOException) {
            throw VaultException.IoFailure(e)
        } catch (e: GeneralSecurityException) {
            throw VaultException.KeystoreUnavailable(e)
        }
        return VaultEncryptResult(
            mimeType = mimeType,
            sizeBytes = total,
            sha256Hex = digest.digest().joinToString("") { "%02x".format(it) }
        )
    }

    /**
     * Decifra [input] para [output] e devolve o tamanho do plaintext.
     * Em falha de autenticação, [output] pode conter plaintext parcial:
     * quem chama descarta o temporário. O arquivo `.enc` nunca é apagado
     * por falha de leitura.
     */
    fun decrypt(input: InputStream, output: OutputStream): Long {
        val header = readHeader(input)
        val cipher = newCipher(
            Cipher.DECRYPT_MODE,
            keyProvider.keyForDecryption(),
            header.iv,
            header.bytes
        )
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        try {
            var read = readChunk(input, buffer)
            while (read > 0) {
                cipher.update(buffer, 0, read)?.let { plain ->
                    total += plain.size
                    if (total > MAX_PLAINTEXT_BYTES) throw VaultException.FileTooLarge()
                    output.write(plain)
                }
                read = readChunk(input, buffer)
            }
            // A tag GCM só é conferida aqui; é esta chamada que prova a
            // integridade. AEADBadTagException vira AuthenticationFailed.
            val tail = cipher.doFinal()
            total += tail.size
            if (total > MAX_PLAINTEXT_BYTES) throw VaultException.FileTooLarge()
            output.write(tail)
            output.flush()
        } catch (e: VaultException) {
            throw e
        } catch (e: IOException) {
            throw VaultException.IoFailure(e)
        } catch (e: GeneralSecurityException) {
            throw VaultException.AuthenticationFailed(e)
        }
        return total
    }

    /**
     * Lê só o cabeçalho e devolve o mimeType gravado, sem decifrar.
     * Cabeçalho truncado ou inválido vira [VaultException.InvalidFormat],
     * nunca exceção crua.
     */
    fun peekMimeType(input: InputStream): String = readHeader(input).mimeType

    private class Header(val bytes: ByteArray, val iv: ByteArray, val mimeType: String)

    private fun buildHeader(iv: ByteArray, mimeType: String): ByteArray {
        val mime = mimeType.toByteArray(Charsets.UTF_8)
        val header = ByteArray(MAGIC_BYTES.size + 1 + 1 + iv.size + 1 + mime.size)
        var pos = 0
        MAGIC_BYTES.copyInto(header, pos); pos += MAGIC_BYTES.size
        header[pos++] = FORMAT_VERSION
        header[pos++] = iv.size.toByte()
        iv.copyInto(header, pos); pos += iv.size
        header[pos++] = mime.size.toByte()
        mime.copyInto(header, pos)
        return header
    }

    private fun readHeader(input: InputStream): Header {
        try {
            val fixed = readExactly(input, MAGIC_BYTES.size + 2)
            if (!fixed.copyOfRange(0, MAGIC_BYTES.size).contentEquals(MAGIC_BYTES)) {
                throw VaultException.InvalidFormat()
            }
            val version = fixed[MAGIC_BYTES.size]
            if (version != FORMAT_VERSION) throw VaultException.InvalidFormat()
            val ivLen = fixed[MAGIC_BYTES.size + 1].toInt() and 0xFF
            if (ivLen != IV_LENGTH) throw VaultException.InvalidFormat()
            val iv = readExactly(input, ivLen)
            val mimeLen = readExactly(input, 1)[0].toInt() and 0xFF
            if (mimeLen !in 1..MAX_MIME_LENGTH) throw VaultException.InvalidFormat()
            val mimeBytes = readExactly(input, mimeLen)
            val mimeType = String(mimeBytes, Charsets.UTF_8)
            if (mimeType !in ALLOWED_MIME_TYPES) throw VaultException.InvalidFormat()
            val bytes = fixed + iv + byteArrayOf(mimeLen.toByte()) + mimeBytes
            return Header(bytes, iv, mimeType)
        } catch (e: VaultException) {
            throw e
        } catch (e: IOException) {
            throw VaultException.InvalidFormat(e)
        }
    }

    /** Lê exatamente [count] bytes; EOF antes disso é formato inválido. */
    private fun readExactly(input: InputStream, count: Int): ByteArray {
        val out = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val read = input.read(out, offset, count - offset)
            if (read < 0) throw VaultException.InvalidFormat()
            offset += read
        }
        return out
    }

    /** Lê um bloco cheio (ou o resto no EOF); devolve 0 no fim. */
    private fun readChunk(input: InputStream, buffer: ByteArray): Int {
        var offset = 0
        while (offset < buffer.size) {
            val read = input.read(buffer, offset, buffer.size - offset)
            if (read < 0) break
            offset += read
        }
        return offset
    }

    private fun newCipher(mode: Int, key: SecretKey, iv: ByteArray, aad: ByteArray): Cipher {
        return try {
            Cipher.getInstance(TRANSFORMATION).apply {
                init(mode, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
                updateAAD(aad)
            }
        } catch (e: InvalidKeyException) {
            throw VaultException.KeystoreUnavailable(e)
        } catch (e: GeneralSecurityException) {
            throw VaultException.KeystoreUnavailable(e)
        }
    }

    companion object {
        const val MIME_PDF = "application/pdf"
        const val MIME_JPEG = "image/jpeg"
        const val MIME_PNG = "image/png"

        val ALLOWED_MIME_TYPES: Set<String> = setOf(MIME_PDF, MIME_JPEG, MIME_PNG)

        /** 25 MiB de plaintext, na importação e na abertura. */
        const val MAX_PLAINTEXT_BYTES: Long = 25L * 1024 * 1024

        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val FORMAT_VERSION: Byte = 1
        private const val IV_LENGTH = 12
        private const val TAG_LENGTH_BITS = 128
        private const val BUFFER_SIZE = 64 * 1024
        private const val MAX_MIME_LENGTH = 64

        // Nunca expor como val público mutável: quem lê de fora poderia
        // alterar os bytes e quebrar o formato para o processo inteiro.
        internal val MAGIC_BYTES: ByteArray = "PAENC001".toByteArray(Charsets.US_ASCII)

        /** Tipo detectado pelos magic bytes, ou null se não for PDF/JPEG/PNG. */
        fun detectMimeType(head: ByteArray, length: Int = head.size): String? {
            fun startsWith(vararg bytes: Int): Boolean {
                if (length < bytes.size) return false
                return bytes.indices.all { (head[it].toInt() and 0xFF) == bytes[it] }
            }
            return when {
                // "%PDF-"
                startsWith(0x25, 0x50, 0x44, 0x46, 0x2D) -> MIME_PDF
                startsWith(0xFF, 0xD8, 0xFF) -> MIME_JPEG
                startsWith(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) -> MIME_PNG
                else -> null
            }
        }
    }
}
