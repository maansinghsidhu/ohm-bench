package io.appfactory.ohmbench

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.appfactory.ohmbench.ui.AppRoot
import io.appfactory.ohmbench.ui.theme.OhmBenchTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appRoot_rendersTitleAndDefaultResistorReadout() {
        composeRule.setContent {
            OhmBenchTheme {
                AppRoot()
            }
        }

        composeRule.onNodeWithText("OhmBench").assertIsDisplayed()
        composeRule.onNodeWithText("10 kΩ ±5%").assertIsDisplayed()
    }

    @Test
    fun appRoot_navigatesAcrossAllTabsWithoutCrashing() {
        composeRule.setContent {
            OhmBenchTheme {
                AppRoot()
            }
        }

        composeRule.onNodeWithTag("nav_smd").performClick()
        composeRule.onNodeWithTag("smd_sample_472").assertExists()

        composeRule.onNodeWithTag("nav_calc").performClick()
        composeRule.onNodeWithTag("ohms_voltage_input").assertExists()

        composeRule.onNodeWithTag("nav_lab").performClick()
        composeRule.onNodeWithTag("lab_tab_pinouts").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_bench").performClick()
        composeRule.onNodeWithTag("bench_settings_card").assertIsDisplayed()
    }

    @Test
    fun appRoot_opensSettingsAndDisplaysAllCards() {
        composeRule.setContent {
            OhmBenchTheme {
                AppRoot()
            }
        }

        composeRule.onNodeWithTag("top_bar_settings_button").performClick()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_account_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_subscription_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_preferences_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_data_privacy_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_about_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settings_opensSubscriptionAndUnlocksLifetimePro() {
        composeRule.setContent {
            OhmBenchTheme {
                AppRoot()
            }
        }

        composeRule.onNodeWithTag("top_bar_settings_button").performClick()
        composeRule.onNodeWithTag("settings_open_subscription_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("subscription_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("plan_card_lifetime").performScrollTo().performClick()
        composeRule.onNodeWithTag("subscription_upgrade_button").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("OhmBench Pro Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("OhmBench Pro Active").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settings_opensAndClosesPrivacyPolicyDialog() {
        composeRule.setContent {
            OhmBenchTheme {
                AppRoot()
            }
        }

        composeRule.onNodeWithTag("top_bar_settings_button").performClick()
        composeRule.onNodeWithTag("settings_privacy_button").performScrollTo().performClick()

        composeRule.onNodeWithTag("legal_dialog_close_button").assertIsDisplayed()
        composeRule.onNodeWithTag("legal_dialog_title").assertIsDisplayed().assertTextEquals("Privacy Policy")
        composeRule.onNodeWithTag("legal_dialog_close_button").performClick()
        composeRule.onNodeWithTag("legal_dialog_close_button").assertDoesNotExist()
    }

    @Test
    fun settings_expandsDeveloperToggleToRevealProPreviewSwitch() {
        composeRule.setContent {
            OhmBenchTheme {
                AppRoot()
            }
        }

        composeRule.onNodeWithTag("top_bar_settings_button").performClick()
        composeRule.onNodeWithTag("pro_preview_switch").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_developer_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("pro_preview_switch").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun calc_ohmsLawClearButtonClearsInputsAndSolvesNewPair() {
        composeRule.setContent {
            OhmBenchTheme {
                AppRoot()
            }
        }

        composeRule.onNodeWithTag("nav_calc").performClick()
        composeRule.onNodeWithTag("ohms_solved_resistance").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ohms_clear_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("ohms_hint_enter_two").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("ohms_voltage_input").performScrollTo().performTextInput("12")
        composeRule.onNodeWithTag("ohms_resistance_input").performScrollTo().performTextInput("1k")
        composeRule.onNodeWithTag("ohms_solved_resistance").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1 kΩ").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settings_clearBenchDataDialogOpensAndClearsData() {
        composeRule.setContent {
            OhmBenchTheme {
                AppRoot()
            }
        }

        composeRule.onNodeWithTag("resistor_save_button").performClick()
        composeRule.onNodeWithTag("top_bar_settings_button").performClick()
        composeRule.onNodeWithTag("settings_clear_cache_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirm_clear_cache_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("confirm_clear_cache_button").assertDoesNotExist()
    }
}
