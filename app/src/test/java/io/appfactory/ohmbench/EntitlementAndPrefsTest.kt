package io.appfactory.ohmbench

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.appfactory.ohmbench.data.local.ThemeMode
import io.appfactory.ohmbench.data.local.UserPrefsRepository
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.platform.BillingPlanOption
import io.appfactory.ohmbench.platform.EntitlementSource
import io.appfactory.ohmbench.platform.LocalPreviewEntitlementRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
class EntitlementAndPrefsTest {
    @Test
    fun entitlementRepository_togglesFreeAndProAndPersistsAcrossRefresh() = runTest {
        val tempDir = Files.createTempDirectory("ds_test").toFile()
        val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
        try {
            val dataStore =
                PreferenceDataStoreFactory.create(scope = testScope) {
                    File(tempDir, "prefs.preferences_pb")
                }
            val repo = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = testScope)
            repo.refreshEntitlements()

            assertEquals(AppTier.FREE, repo.tier.value)
            assertEquals(EntitlementSource.DEFAULT_FREE, repo.source.value)
            assertEquals(BuildConfig.BILLING_ENABLED, repo.isBillingLive)

            repo.setPreviewTier(AppTier.PRO)
            assertEquals(AppTier.PRO, repo.tier.value)
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo.source.value)

            val reloaded = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = testScope)
            reloaded.refreshEntitlements()
            assertEquals(AppTier.PRO, reloaded.tier.value)
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, reloaded.source.value)

            reloaded.setPreviewTier(AppTier.FREE)
            reloaded.refreshEntitlements()
            assertEquals(AppTier.FREE, reloaded.tier.value)
            assertEquals(EntitlementSource.DEFAULT_FREE, reloaded.source.value)

            val upgraded = reloaded.purchaseOrPreviewUpgrade(BillingPlanOption.LIFETIME)
            assertTrue(upgraded.isSuccess)
            assertEquals(BillingPlanOption.LIFETIME, reloaded.selectedPlan.value)
            assertEquals(AppTier.PRO, reloaded.tier.value)
        } finally {
            testScope.cancel()
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun userPrefsRepository_readsDefaultsAndPersistsUpdates() = runTest {
        val tempDir = Files.createTempDirectory("ds_test").toFile()
        val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
        try {
            val dataStore =
                PreferenceDataStoreFactory.create(scope = testScope) {
                    File(tempDir, "prefs.preferences_pb")
                }
            val repo = UserPrefsRepository(dataStore = dataStore)

            val initial = repo.prefs.first()
            assertEquals(ThemeMode.SYSTEM, initial.themeMode)
            assertFalse(initial.dynamicColor)
            assertFalse(initial.onboardingDismissed)
            assertEquals("10 kΩ ±5%", initial.lastDecodedResistor)

            repo.setThemeMode(ThemeMode.DARK)
            repo.setDynamicColor(true)
            repo.dismissOnboarding()
            repo.saveLastDecodedResistor("4.7 kΩ ±1%", "Yellow • Violet • Black • Brown • Brown")

            val updated = repo.prefs.first()
            assertEquals(ThemeMode.DARK, updated.themeMode)
            assertTrue(updated.dynamicColor)
            assertTrue(updated.onboardingDismissed)
            assertEquals("4.7 kΩ ±1%", updated.lastDecodedResistor)
            assertEquals("Yellow • Violet • Black • Brown • Brown", updated.lastDecodedBands)
        } finally {
            testScope.cancel()
            tempDir.deleteRecursively()
        }
    }
}
