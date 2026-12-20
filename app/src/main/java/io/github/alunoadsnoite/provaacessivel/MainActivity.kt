package io.github.alunoadsnoite.provaacessivel

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import io.github.alunoadsnoite.provaacessivel.ui.DeepLink
import io.github.alunoadsnoite.provaacessivel.ui.ProvaAcessivelApp
import io.github.alunoadsnoite.provaacessivel.ui.startup.StartupBlockedScreen
import io.github.alunoadsnoite.provaacessivel.ui.startup.StartupCheckingScreen
import io.github.alunoadsnoite.provaacessivel.ui.theme.ProvaAcessivelTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {

    private val deepLinkState = mutableStateOf<DeepLink?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.inAppLanguage())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkState.value = deepLinkFrom(intent)
        val container = (application as ProvaAcessivelApplication).container
        // DataStore é a fonte da verdade; se o espelho síncrono divergir
        // (ex.: dados restaurados), alinha e recria já no idioma certo.
        lifecycleScope.launch {
            val chosen = container.preferences.preferences.first().language
            if (chosen != LanguageMirror.read(this@MainActivity)) {
                LanguageMirror.write(this@MainActivity, chosen)
                recreate()
            }
        }
        setContent {
            ProvaAcessivelTheme {
                val startupState by container.startupState.collectAsState()
                when (startupState) {
                    StartupState.Checking -> StartupCheckingScreen()
                    StartupState.Ready -> ProvaAcessivelApp(
                        container = container,
                        deepLink = deepLinkState.value
                    )
                    StartupState.IncompatibleDatabase -> StartupBlockedScreen(
                        incompatibleDatabase = true,
                        onRetry = { container.initialize() },
                        onEraseAllData = { container.eraseAllDataAndRestart() },
                        onClose = { finish() }
                    )
                    StartupState.Failed -> StartupBlockedScreen(
                        incompatibleDatabase = false,
                        onRetry = { container.initialize() },
                        onEraseAllData = { container.eraseAllDataAndRestart() },
                        onClose = { finish() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkState.value = deepLinkFrom(intent)
    }

    private fun deepLinkFrom(intent: Intent?): DeepLink? {
        val examId = intent?.getLongExtra(EXTRA_EXAM_ID, -1L) ?: -1L
        if (examId < 0) return null
        val deadlineId = intent?.getLongExtra(EXTRA_DEADLINE_ID, -1L) ?: -1L
        return DeepLink(
            examId = examId,
            deadlineId = if (deadlineId >= 0) deadlineId else null
        )
    }

    companion object {
        const val EXTRA_EXAM_ID = "exam_id"
        const val EXTRA_DEADLINE_ID = "deadline_id"
    }
}
