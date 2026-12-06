package io.appfactory.ohmbench

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.ohmbench.domain.model.AdvisorRequest
import io.appfactory.ohmbench.domain.model.AdvisorSource
import io.appfactory.ohmbench.domain.model.AdvisorTopic
import io.appfactory.ohmbench.platform.AppLocaleManager
import io.appfactory.ohmbench.platform.LocalizedCircuitAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

        assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
        val enSettings = enContext.getString(R.string.settings_title)
        val arSettings = arContext.getString(R.string.settings_title)
        assertTrue(arSettings.isNotBlank())
        assertNotEquals(enSettings, arSettings)
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val enSettings = AppLocaleManager.createLocalizedContext(appContext, "en").getString(R.string.settings_title)
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val appName = localized.getString(R.string.app_name)
            val settingsTitle = localized.getString(R.string.settings_title)
            val langTitle = localized.getString(R.string.settings_language_title)
            assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
            assertFalse("Blank settings_title for ${locale.languageTag}", settingsTitle.isBlank())
            assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
            assertNotEquals("Untranslated settings_title for ${locale.languageTag}", enSettings, settingsTitle)
        }
    }

    @Test
    fun localizedCircuitAdvisor_resolvesAllTopicsInEveryLocaleWithoutEnglishFallback() {
        val enRes =
            LocalizedCircuitAdvisor.analyze(
                AppLocaleManager.createLocalizedContext(appContext, "en"),
                AdvisorRequest(AdvisorTopic.RESISTOR_SUBSTITUTION, "Divider", "4.7k"),
                AdvisorSource.OFFLINE_HEURISTIC,
            )
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            for (topic in AdvisorTopic.entries) {
                val resp =
                    LocalizedCircuitAdvisor.analyze(
                        localized,
                        AdvisorRequest(topic, "Bench rail", "4.7k", supplyVoltageV = 5.0, currentMa = 500.0),
                        AdvisorSource.OFFLINE_HEURISTIC,
                    )
                assertTrue(resp.title.isNotBlank())
                assertTrue(resp.summary.isNotBlank())
                assertTrue(resp.recommendations.isNotEmpty())
                assertTrue(resp.cautions.isNotEmpty())
            }
            val resResp =
                LocalizedCircuitAdvisor.analyze(
                    localized,
                    AdvisorRequest(AdvisorTopic.RESISTOR_SUBSTITUTION, "Divider", "4.7k"),
                    AdvisorSource.OFFLINE_HEURISTIC,
                )
            assertNotEquals("Untranslated advisor summary for ${locale.languageTag}", enRes.summary, resResp.summary)
        }
    }
}
