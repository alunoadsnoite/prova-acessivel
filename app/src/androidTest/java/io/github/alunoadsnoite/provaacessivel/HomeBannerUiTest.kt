package io.github.alunoadsnoite.provaacessivel

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.alunoadsnoite.provaacessivel.domain.home.HomeAlert
import io.github.alunoadsnoite.provaacessivel.ui.home.HomeAlertCard
import io.github.alunoadsnoite.provaacessivel.ui.theme.ProvaAcessivelTheme
import org.junit.Rule
import org.junit.Test

class HomeBannerUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun banner_mostraContagensEEntendi() {
        composeRule.setContent {
            ProvaAcessivelTheme {
                HomeAlertCard(HomeAlert(overdueCount = 2, dueTodayCount = 1)) {}
            }
        }
        composeRule.onNodeWithText("Prazos que precisam de atenção")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Entendi").assertIsDisplayed()
    }
}
