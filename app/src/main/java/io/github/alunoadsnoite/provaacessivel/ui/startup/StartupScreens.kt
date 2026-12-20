package io.github.alunoadsnoite.provaacessivel.ui.startup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.ui.components.BigButton
import io.github.alunoadsnoite.provaacessivel.ui.components.BigOutlinedButton
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn
import kotlinx.coroutines.launch

@Composable
fun StartupCheckingScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
        Text(
            stringResource(R.string.startup_checking),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}

/**
 * Tela orientada quando o banco local não pode ser lido (formato de teste
 * antigo ou arquivo corrompido). Nada é apagado sem confirmação explícita.
 */
@Composable
fun StartupBlockedScreen(
    incompatibleDatabase: Boolean,
    onRetry: suspend () -> Unit,
    onEraseAllData: suspend () -> Boolean,
    onClose: () -> Unit
) {
    var showEraseConfirmation by remember { mutableStateOf(false) }
    var erasing by remember { mutableStateOf(false) }
    var eraseFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ScreenColumn {
        Text(
            stringResource(
                if (incompatibleDatabase) R.string.startup_incompatible_title
                else R.string.startup_failed_title
            ),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            stringResource(
                if (incompatibleDatabase) R.string.startup_incompatible_text
                else R.string.startup_failed_text
            ),
            style = MaterialTheme.typography.bodyLarge
        )
        if (eraseFailed) {
            Text(
                stringResource(R.string.startup_erase_failed),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error
            )
        }
        if (!incompatibleDatabase) {
            BigButton(stringResource(R.string.startup_retry)) {
                scope.launch { onRetry() }
            }
        }
        BigButton(
            if (erasing) stringResource(R.string.startup_erasing)
            else stringResource(R.string.startup_erase)
        ) {
            if (!erasing) showEraseConfirmation = true
        }
        BigOutlinedButton(stringResource(R.string.close)) {
            onClose()
        }
    }

    if (showEraseConfirmation) {
        AlertDialog(
            onDismissRequest = { showEraseConfirmation = false },
            title = { Text(stringResource(R.string.startup_erase_title)) },
            text = { Text(stringResource(R.string.startup_erase_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showEraseConfirmation = false
                    erasing = true
                    eraseFailed = false
                    scope.launch {
                        val erased = onEraseAllData()
                        erasing = false
                        if (!erased) eraseFailed = true
                    }
                }) {
                    Text(stringResource(R.string.startup_erase_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEraseConfirmation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
