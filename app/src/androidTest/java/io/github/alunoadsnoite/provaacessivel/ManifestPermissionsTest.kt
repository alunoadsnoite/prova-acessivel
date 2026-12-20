package io.github.alunoadsnoite.provaacessivel

import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Decisão D7: o manifesto mesclado (release) declara somente 4 permissões.
 * ACCESS_NETWORK_STATE e FOREGROUND_SERVICE (do WorkManager) são removidas.
 */
@RunWith(AndroidJUnit4::class)
class ManifestPermissionsTest {
    @Test
    fun manifestoSomenteQuatroPermissoes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = info.requestedPermissions?.toSet().orEmpty()
        // DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION é de assinatura, gerada
        // pelo AndroidX; não concede acesso a nada fora do app.
        assertEquals(
            setOf(
                "android.permission.POST_NOTIFICATIONS",
                "android.permission.VIBRATE",
                "android.permission.WAKE_LOCK",
                "android.permission.RECEIVE_BOOT_COMPLETED",
                "io.github.alunoadsnoite.provaacessivel." +
                    "DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
            ),
            permissions
        )
        assertFalse("android.permission.INTERNET" in permissions)
        assertFalse("android.permission.ACCESS_NETWORK_STATE" in permissions)
        assertFalse("android.permission.FOREGROUND_SERVICE" in permissions)
    }

    @Test
    fun backupDesligado() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val flags = context.applicationInfo.flags
        assertEquals(
            0,
            flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP
        )
        assertTrue(true)
    }
}
