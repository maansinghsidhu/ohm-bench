package io.appfactory.ohmbench.domain.model

enum class AdvisorTopic(
    val label: String,
) {
    RESISTOR_SUBSTITUTION("E-Series Substitution"),
    THERMAL_DERATING("Thermal & Power Derating"),
    TIMER_AND_FILTER("555 & RC Filter Tuning"),
    PCB_AND_POWER("PCB Trace & Battery"),
}

enum class AdvisorSource(
    val badge: String,
) {
    GEMINI_CLOUD("Gemini AI Logic"),
    OFFLINE_HEURISTIC("Offline Lab Heuristic"),
    LOCAL_PREVIEW("Local Preview Heuristic"),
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
