package io.appfactory.ohmbench

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
}
