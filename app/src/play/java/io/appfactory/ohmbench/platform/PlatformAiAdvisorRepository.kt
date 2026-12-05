package io.appfactory.ohmbench.platform

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import io.appfactory.ohmbench.domain.engine.CircuitAdvisorEngine
import io.appfactory.ohmbench.domain.model.AdvisorRequest
import io.appfactory.ohmbench.domain.model.AdvisorResponse
import io.appfactory.ohmbench.domain.model.AdvisorSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Play-flavor Circuit & Component Advisor backed by Firebase AI Logic (Gemini).
 * Automatically falls back to the deterministic local heuristic preview engine when
 * `src/play/google-services.json` is not provisioned or offline.
 */
class PlatformAiAdvisorRepository(private val context: Context) : AiAdvisorRepository {
    override val isCloudAiConfigured: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    override suspend fun getAdvice(request: AdvisorRequest): AdvisorResponse {
        val fallback =
            CircuitAdvisorEngine.analyze(
                request = request,
                source = AdvisorSource.LOCAL_PREVIEW,
            )
        if (!isCloudAiConfigured) return fallback

        return withContext(Dispatchers.IO) {
            @Suppress("TooGenericExceptionCaught")
            try {
                val model =
                    Firebase
                        .ai(backend = GenerativeBackend.googleAI())
                        .generativeModel(modelName = "gemini-3.5-flash-lite")
                val prompt = buildPrompt(request)
                val text =
                    model
                        .generateContent(prompt)
                        .text
                        ?.trim()
                        .orEmpty()
                if (text.isBlank()) {
                    fallback
                } else {
                    parseGeminiResponse(request, text, fallback)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                fallback
            }
        }
    }

    private fun buildPrompt(request: AdvisorRequest): String = buildString {
        appendLine("You are OhmBench, a concise senior electronics hardware engineer.")
        appendLine("Topic: ${request.topic.label}")
        appendLine("Target value: ${request.targetValue}")
        appendLine("Circuit context: ${request.circuitContext}")
        request.supplyVoltageV?.let { appendLine("Supply voltage: $it V") }
        request.currentMa?.let { appendLine("Current: $it mA") }
        appendLine(
            "Return 3 concise actionable bullet points starting with '- ' and 1 caution starting with '! '.",
        )
    }

    private fun parseGeminiResponse(
        request: AdvisorRequest,
        rawText: String,
        fallback: AdvisorResponse,
    ): AdvisorResponse {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val recs =
            lines
                .filter { it.startsWith("-") || it.startsWith("*") }
                .map { it.removePrefix("-").removePrefix("*").trim() }
                .take(4)
        val cautions =
            lines
                .filter { it.startsWith("!") }
                .map { it.removePrefix("!").trim() }
                .take(2)
        return AdvisorResponse(
            title = "Gemini Lab Advisor: ${request.topic.label}",
            summary =
            lines.firstOrNull { !it.startsWith("-") && !it.startsWith("*") && !it.startsWith("!") }
                ?: fallback.summary,
            recommendations = recs.ifEmpty { listOf(rawText.take(260)) },
            cautions = cautions.ifEmpty { fallback.cautions },
            source = AdvisorSource.GEMINI_CLOUD,
        )
    }
}
