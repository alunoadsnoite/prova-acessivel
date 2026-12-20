package io.github.alunoadsnoite.provaacessivel.data.vault

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Chave AES-256 do cofre no Android Keystore (decisão D2/D8): sem vínculo
 * biométrico e sem autenticação de usuário na v1 — trocar a digital ou o
 * bloqueio de tela não pode destruir o cofre. A proteção é o aparelho
 * bloqueado + a cifra + backup automático desligado.
 *
 * A chave só é criada na primeira cifragem. Na leitura, chave ausente é
 * [VaultException.KeystoreUnavailable], nunca uma chave nova silenciosa.
 */
class AndroidKeystoreVaultKeyProvider(
    private val alias: String = DEFAULT_ALIAS
) : VaultKeyProvider {

    override fun keyForEncryption(): SecretKey {
        existingKey()?.let { return it }
        return try {
            val generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )
            generator.init(
                KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build()
            )
            generator.generateKey()
        } catch (e: Exception) {
            throw VaultException.KeystoreUnavailable(e)
        }
    }

    override fun keyForDecryption(): SecretKey =
        existingKey() ?: throw VaultException.KeystoreUnavailable()

    /** Apaga a chave. Só no "apagar todos os dados", junto com os arquivos. */
    fun deleteKey() {
        try {
            keyStore().deleteEntry(alias)
        } catch (e: Exception) {
            // Apagar dados não pode travar por causa da chave; os arquivos
            // cifrados são apagados de qualquer forma.
        }
    }

    private fun existingKey(): SecretKey? {
        return try {
            val entry = keyStore().getEntry(alias, null) as? KeyStore.SecretKeyEntry
            entry?.secretKey
        } catch (e: Exception) {
            throw VaultException.KeystoreUnavailable(e)
        }
    }

    private fun keyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    companion object {
        const val DEFAULT_ALIAS = "provaacessivel_vault_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    }
}
