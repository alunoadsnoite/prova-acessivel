package io.github.alunoadsnoite.provaacessivel

import io.github.alunoadsnoite.provaacessivel.data.vault.AndroidKeystoreVaultKeyProvider
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultCrypto
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Keystore de verdade, com alias só de teste. A chave de teste é apagada no
 * [tearDown] para não sobrar nada no aparelho.
 */
class VaultKeystoreInstrumentedTest {

    private val provider = AndroidKeystoreVaultKeyProvider(TEST_ALIAS)
    private val crypto = VaultCrypto(provider)

    @After
    fun tearDown() {
        provider.deleteKey()
    }

    @Test
    fun roundtripComChaveDoKeystore() {
        val plain = "%PDF-1.7\nteste instrumentado\n%%EOF\n".toByteArray()
        val enc = ByteArrayOutputStream()
        crypto.encrypt(ByteArrayInputStream(plain), enc)
        val dec = ByteArrayOutputStream()
        crypto.decrypt(ByteArrayInputStream(enc.toByteArray()), dec)
        assertArrayEquals(plain, dec.toByteArray())
    }

    @Test
    fun chaveAusenteNaLeituraNaoCriaChaveNova() {
        val plain = "%PDF-1.7\nteste\n%%EOF\n".toByteArray()
        val enc = ByteArrayOutputStream()
        crypto.encrypt(ByteArrayInputStream(plain), enc)
        provider.deleteKey()
        assertThrows(VaultException.KeystoreUnavailable::class.java) {
            crypto.decrypt(
                ByteArrayInputStream(enc.toByteArray()),
                ByteArrayOutputStream()
            )
        }
        // Continua ausente: a leitura não recriou a chave.
        assertThrows(VaultException.KeystoreUnavailable::class.java) {
            provider.keyForDecryption()
        }
    }

    private companion object {
        const val TEST_ALIAS = "provaacessivel_vault_test"
    }
}
