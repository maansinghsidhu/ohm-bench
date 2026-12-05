package io.appfactory.ohmbench

import android.content.Context
import io.appfactory.ohmbench.data.local.UserPrefsRepository
import io.appfactory.ohmbench.data.local.db.OhmBenchDatabase
import io.appfactory.ohmbench.data.repository.BenchRepository
import io.appfactory.ohmbench.platform.AccountAuthRepository
import io.appfactory.ohmbench.platform.AiAdvisorRepository
import io.appfactory.ohmbench.platform.CloudSyncRepository
import io.appfactory.ohmbench.platform.EntitlementRepository
import io.appfactory.ohmbench.platform.InAppReviewHelper
import io.appfactory.ohmbench.platform.LocalPreviewEntitlementRepository
import io.appfactory.ohmbench.platform.PlatformAccountAuthRepository
import io.appfactory.ohmbench.platform.PlatformAiAdvisorRepository
import io.appfactory.ohmbench.platform.PlatformCloudSyncRepository
import io.appfactory.ohmbench.platform.PlatformInAppReviewHelper

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: OhmBenchDatabase by lazy { OhmBenchDatabase.build(appContext) }
    val benchRepository: BenchRepository by lazy {
        BenchRepository(
            savedCalculationDao = database.savedCalculationDao(),
            bomItemDao = database.bomItemDao(),
            database = database,
        )
    }
    val userPrefsRepository: UserPrefsRepository by lazy { UserPrefsRepository(appContext) }
    val entitlementRepository: EntitlementRepository by lazy { LocalPreviewEntitlementRepository(appContext) }
    val accountAuthRepository: AccountAuthRepository by lazy { PlatformAccountAuthRepository(appContext) }
    val cloudSyncRepository: CloudSyncRepository by lazy {
        PlatformCloudSyncRepository(
            context = appContext,
            benchRepository = benchRepository,
            userPrefsRepository = userPrefsRepository,
        )
    }
    val aiAdvisorRepository: AiAdvisorRepository by lazy { PlatformAiAdvisorRepository(appContext) }
    val inAppReviewHelper: InAppReviewHelper by lazy { PlatformInAppReviewHelper() }
}
