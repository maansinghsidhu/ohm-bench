package io.appfactory.ohmbench.domain.model

import androidx.annotation.StringRes
import io.appfactory.ohmbench.R

enum class AdvisorTopic(val label: String) {
    RESISTOR_SUBSTITUTION("E-Series Substitution"),
    THERMAL_DERATING("Thermal & Power Derating"),
    TIMER_AND_FILTER("555 & RC Filter Tuning"),
    PCB_AND_POWER("PCB Trace & Battery"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                RESISTOR_SUBSTITUTION -> R.string.advisor_topic_resistor
                THERMAL_DERATING -> R.string.advisor_topic_thermal
                TIMER_AND_FILTER -> R.string.advisor_topic_timer_filter
                PCB_AND_POWER -> R.string.advisor_topic_pcb_power
            }
}

enum class AdvisorSource(val badge: String) {
    GEMINI_CLOUD("Gemini AI Logic"),
    OFFLINE_HEURISTIC("Offline Lab Heuristic"),
    LOCAL_PREVIEW("Local Preview Heuristic"),
    ;

    @get:StringRes
    val badgeRes: Int
        get() =
            when (this) {
                GEMINI_CLOUD -> R.string.advisor_source_gemini
                OFFLINE_HEURISTIC -> R.string.advisor_source_offline
                LOCAL_PREVIEW -> R.string.advisor_source_local_preview
            }
}

data class AdvisorRequest(
    val topic: AdvisorTopic,
    val circuitContext: String,
    val targetValue: String,
    val supplyVoltageV: Double? = null,
    val currentMa: Double? = null,
)

data class AdvisorResponse(
    val title: String,
    val summary: String,
    val recommendations: List<String>,
    val cautions: List<String>,
    val source: AdvisorSource,
)
