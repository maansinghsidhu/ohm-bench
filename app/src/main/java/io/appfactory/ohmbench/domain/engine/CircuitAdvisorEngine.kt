package io.appfactory.ohmbench.domain.engine

import io.appfactory.ohmbench.domain.model.AdvisorRequest
import io.appfactory.ohmbench.domain.model.AdvisorResponse
import io.appfactory.ohmbench.domain.model.AdvisorSource
import io.appfactory.ohmbench.domain.model.AdvisorTopic
import io.appfactory.ohmbench.domain.model.ESeries
import kotlin.math.abs

/**
 * 100% offline deterministic electronics heuristic advisor.
 * Used directly by the FOSS flavor and as automatic local preview fallback in Play flavor.
 */
object CircuitAdvisorEngine {
    fun analyze(
        request: AdvisorRequest,
        source: AdvisorSource = AdvisorSource.OFFLINE_HEURISTIC,
    ): AdvisorResponse =
        when (request.topic) {
            AdvisorTopic.RESISTOR_SUBSTITUTION -> adviseResistorSubstitution(request, source)
            AdvisorTopic.THERMAL_DERATING -> adviseThermalDerating(request, source)
            AdvisorTopic.TIMER_AND_FILTER -> adviseTimerAndFilter(request, source)
            AdvisorTopic.PCB_AND_POWER -> advisePcbAndPower(request, source)
        }

    private fun adviseResistorSubstitution(
        request: AdvisorRequest,
        source: AdvisorSource,
    ): AdvisorResponse {
        val targetOhms = EngineeringFormat.parseResistanceInput(request.targetValue) ?: 10_000.0
        val e12 = ResistorEngine.findNearestStandard(targetOhms, ESeries.E12)
        val e24 = ResistorEngine.findNearestStandard(targetOhms, ESeries.E24)
        val e96 = ResistorEngine.findNearestStandard(targetOhms, ESeries.E96)
        val parallelPair = findBestParallelPair(targetOhms)

        val recs =
            buildList {
                add(
                    "E96 (1%) single part: ${EngineeringFormat.formatResistance(e96.standardOhms)} " +
                        "(error ${EngineeringFormat.formatPercent(e96.errorPercent)})",
                )
                add(
                    "E24 (5%) single part: ${EngineeringFormat.formatResistance(e24.standardOhms)} " +
                        "(error ${EngineeringFormat.formatPercent(e24.errorPercent)})",
                )
                add(
                    "E12 (10%) single part: ${EngineeringFormat.formatResistance(e12.standardOhms)} " +
                        "(error ${EngineeringFormat.formatPercent(e12.errorPercent)})",
                )
                if (parallelPair != null) {
                    val (ra, rb, combined) = parallelPair
                    val err = abs(combined - targetOhms) / targetOhms * 100.0
                    add(
                        "2× E24 Parallel combo: ${EngineeringFormat.formatResistance(ra)} || " +
                            "${EngineeringFormat.formatResistance(rb)} = " +
                            "${EngineeringFormat.formatResistance(combined)} " +
                            "(error ${EngineeringFormat.formatPercent(err)})",
                    )
                }
            }
        return AdvisorResponse(
            title = "E-Series Substitution for ${EngineeringFormat.formatResistance(targetOhms)}",
            summary = "Matched against E12, E24, E96 tables and 2-resistor parallel bench combinations.",
            recommendations = recs,
            cautions =
                listOf(
                    "When paralleling two equal resistors, total power dissipation capability doubles.",
                    "For precision voltage dividers or op-amp gain, prefer E96 1% metal-film (≤ 50 ppm/°C).",
                ),
            source = source,
        )
    }

    private fun adviseThermalDerating(
        request: AdvisorRequest,
        source: AdvisorSource,
    ): AdvisorResponse {
        val ohms = EngineeringFormat.parseResistanceInput(request.targetValue) ?: 220.0
        val v = request.supplyVoltageV ?: 5.0
        val i = (request.currentMa ?: (v / ohms * 1000.0)) / 1000.0
        val powerW = i * i * ohms
        val recommended = OhmsLawLedEngine.recommendResistorWattage(powerW)
        val deratedW = powerW * 2.0

        val cautions =
            buildList {
                if (powerW > 0.25) {
                    add("Dissipation exceeds standard 1/4 W axial rating — elevate resistor 3 mm off PCB for airflow.")
                }
                if (powerW > 0.125) {
                    add("Avoid 0603/0805 SMD packages at this load; use 1206/2512 or parallel two resistors.")
                }
                add("Above 70 °C ambient, derate carbon/thick-film resistors linearly down to 0 W at 155 °C.")
            }
        return AdvisorResponse(
            title = "Thermal Derating: ${EngineeringFormat.formatPower(powerW)} Dissipation",
            summary =
                "At ${EngineeringFormat.formatCurrent(i)} through ${EngineeringFormat.formatResistance(ohms)}, " +
                    "apply a 2× safety margin (${EngineeringFormat.formatPower(deratedW)} minimum rating).",
            recommendations =
                listOf(
                    "Recommended package: $recommended",
                    "Actual power dissipated: ${EngineeringFormat.formatPower(powerW)}",
                    "Voltage drop across part: ${EngineeringFormat.formatVoltage(i * ohms)}",
                ),
            cautions = cautions,
            source = source,
        )
    }

    private fun adviseTimerAndFilter(
        request: AdvisorRequest,
        source: AdvisorSource,
    ): AdvisorResponse {
        val contextNote = request.circuitContext.ifBlank { "555 / RC network" }
        return AdvisorResponse(
            title = "555 Timer & RC Filter Bench Tuning",
            summary = "Practical component-selection guidelines for $contextNote (target: ${request.targetValue}).",
            recommendations =
                listOf(
                    "Keep 555 R1 >= 1 kΩ to prevent excessive Pin 7 discharge current on low output.",
                    "Keep R1 + R2 <= 1 MΩ so capacitor leakage does not skew frequency or stall oscillation.",
                    "For < 50% duty on NE555, add a Schottky diode (1N5819) across R2 (cathode to Pin 6).",
                    "Use C0G/NP0 ceramic or film capacitors for timing and filters instead of Y5V/Z5U.",
                ),
            cautions =
                listOf(
                    "Always decouple NE555 Pin 5 (CTRL) to GND with 10 nF and Pin 8 (VCC) with 100 nF + 10 µF.",
                    "Buffer passive RC filters with a unity-gain op-amp if the downstream load impedance is < 10× R.",
                ),
            source = source,
        )
    }

    private fun advisePcbAndPower(
        request: AdvisorRequest,
        source: AdvisorSource,
    ): AdvisorResponse {
        val currentA = ((request.currentMa ?: 1000.0) / 1000.0).coerceAtLeast(0.05)
        val trace = PcbBatteryEngine.solvePcbTrace(currentAmps = currentA, tempRiseC = 10.0, copperWeightOz = 1.0)
        val extMil = trace?.externalWidthMil ?: 10.0
        val extMm = trace?.externalWidthMm ?: 0.254
        return AdvisorResponse(
            title = "PCB Copper & Power Rail Guidance (${EngineeringFormat.formatCurrent(currentA)})",
            summary =
                "IPC-2221 1 oz copper at 10 °C rise recommends ≥ ${EngineeringFormat.trimNumber(extMil)} mil " +
                    "(${EngineeringFormat.trimNumber(extMm)} mm) external trace width.",
            recommendations =
                listOf(
                    "External 1 oz trace: ${EngineeringFormat.trimNumber(extMil)} mil " +
                        "(${EngineeringFormat.trimNumber(extMm)} mm).",
                    "Internal 1 oz layer needs ~2× width due to lower convective cooling.",
                    "Stitch multiple 0.3 mm vias in parallel whenever transitioning > 1 A between layers.",
                ),
            cautions =
                listOf(
                    "Keep high-current return paths over an unbroken ground plane to minimize loop inductance.",
                    "Derate Li-Ion / NiMH battery capacity by 15% for real-world cutoff voltage and regulator losses.",
                ),
            source = source,
        )
    }

    private fun findBestParallelPair(targetOhms: Double): Triple<Double, Double, Double>? {
        if (targetOhms <= 0.0 || !targetOhms.isFinite()) return null
        val rHigh = ResistorEngine.findNearestStandard(targetOhms * 2.0, ESeries.E24).standardOhms
        val idealOther = if (rHigh > targetOhms) (rHigh * targetOhms) / (rHigh - targetOhms) else rHigh
        val rOther = ResistorEngine.findNearestStandard(idealOther, ESeries.E24).standardOhms
        val combined = (rHigh * rOther) / (rHigh + rOther)
        return Triple(rHigh, rOther, combined)
    }
}
