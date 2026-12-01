package io.appfactory.ohmbench.platform

import io.appfactory.ohmbench.domain.model.AdvisorRequest
import io.appfactory.ohmbench.domain.model.AdvisorResponse

/**
 * Pro-tier AI Circuit & Component Advisor interface.
 * - `foss`: 100% offline rule-based Smart Heuristic Engine (zero network / zero Firebase).
 * - `play`: Firebase AI Logic (Gemini) with automatic local preview fallback when unprovisioned.
 */
interface AiAdvisorRepository {
    val isCloudAiConfigured: Boolean

    suspend fun getAdvice(request: AdvisorRequest): AdvisorResponse
}
