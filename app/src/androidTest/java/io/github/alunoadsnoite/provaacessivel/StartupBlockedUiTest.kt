package io.github.alunoadsnoite.provaacessivel

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.alunoadsnoite.provaacessivel.ui.startup.StartupBlockedScreen
import io.github.alunoadsnoite.provaacessivel.ui.theme.ProvaAcessivelTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class StartupBlockedUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bancoIncompativel_mostraOrientacaoESoApagaComConfirmacao() {
        var erased = false
        composeRule.setContent {
            ProvaAcessivelTheme {
                StartupBlockedScreen(
                    incompatibleDatabase = true,
                    onRetry = {},
                    onEraseAllData = { erased = true; true },
                    onClose = {}
                )
            }
        }
        composeRule.onNodeWithText("Dados de uma versão de teste antiga")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Apagar dados e começar de novo")
            .assertIsDisplayed()
            .performClick()
        // Antes da confirmação, nada foi apagado.
        assertFalse(erased)
        composeRule.onNodeWithText("Apagar os dados deste app?")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Apagar tudo").performClick()
        composeRule.runOnIdle { assertTrue(erased) }
    }
}
