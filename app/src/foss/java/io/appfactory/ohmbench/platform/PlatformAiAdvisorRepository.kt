package io.appfactory.ohmbench.platform

import android.content.Context
import io.appfactory.ohmbench.domain.engine.CircuitAdvisorEngine
import io.appfactory.ohmbench.domain.model.AdvisorRequest
import io.appfactory.ohmbench.domain.model.AdvisorResponse
import io.appfactory.ohmbench.domain.model.AdvisorSource

/**
 * 100% offline FOSS Circuit & Component Advisor.
 * Uses pure-Kotlin electronics heuristics with zero Firebase, GMS, or network calls.
 */
class PlatformAiAdvisorRepository(
    @Suppress("UNUSED_PARAMETER") context: Context,
) : AiAdvisorRepository {
    override val isCloudAiConfigured: Boolean = false

    override suspend fun getAdvice(request: AdvisorRequest): AdvisorResponse =
        CircuitAdvisorEngine.analyze(request = request, source = AdvisorSource.OFFLINE_HEURISTIC)
}
