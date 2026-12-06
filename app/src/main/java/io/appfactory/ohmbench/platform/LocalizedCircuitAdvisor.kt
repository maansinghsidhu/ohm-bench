package io.appfactory.ohmbench.platform

import android.content.Context
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.domain.engine.EngineeringFormat
import io.appfactory.ohmbench.domain.engine.OhmsLawLedEngine
import io.appfactory.ohmbench.domain.engine.PcbBatteryEngine
import io.appfactory.ohmbench.domain.engine.ResistorEngine
import io.appfactory.ohmbench.domain.model.AdvisorRequest
import io.appfactory.ohmbench.domain.model.AdvisorResponse
import io.appfactory.ohmbench.domain.model.AdvisorSource
import io.appfactory.ohmbench.domain.model.AdvisorTopic
import io.appfactory.ohmbench.domain.model.ESeries
import kotlin.math.abs

object LocalizedCircuitAdvisor {
    fun analyze(context: Context, request: AdvisorRequest, source: AdvisorSource): AdvisorResponse =
        when (request.topic) {
            AdvisorTopic.RESISTOR_SUBSTITUTION -> adviseResistor(context, request, source)
            AdvisorTopic.THERMAL_DERATING -> adviseThermal(context, request, source)
            AdvisorTopic.TIMER_AND_FILTER -> adviseTimer(context, request, source)
            AdvisorTopic.PCB_AND_POWER -> advisePcb(context, request, source)
        }

    private fun adviseResistor(context: Context, request: AdvisorRequest, source: AdvisorSource): AdvisorResponse {
        val targetOhms = EngineeringFormat.parseResistanceInput(request.targetValue) ?: 10_000.0
        val e12 = ResistorEngine.findNearestStandard(targetOhms, ESeries.E12)
        val e24 = ResistorEngine.findNearestStandard(targetOhms, ESeries.E24)
        val e96 = ResistorEngine.findNearestStandard(targetOhms, ESeries.E96)
        val recs =
            buildList {
                add(
                    context.getString(
                        R.string.advisor_res_rec_e96,
                        EngineeringFormat.formatResistance(e96.standardOhms),
                        EngineeringFormat.formatPercent(e96.errorPercent),
                    ),
                )
                add(
                    context.getString(
                        R.string.advisor_res_rec_e24,
                        EngineeringFormat.formatResistance(e24.standardOhms),
                        EngineeringFormat.formatPercent(e24.errorPercent),
                    ),
                )
                add(
                    context.getString(
                        R.string.advisor_res_rec_e12,
                        EngineeringFormat.formatResistance(e12.standardOhms),
                        EngineeringFormat.formatPercent(e12.errorPercent),
                    ),
                )
                findBestParallelPair(targetOhms)?.let { (ra, rb, combined) ->
                    val err = abs(combined - targetOhms) / targetOhms * 100.0
                    add(
                        context.getString(
                            R.string.advisor_res_rec_parallel,
                            EngineeringFormat.formatResistance(ra),
                            EngineeringFormat.formatResistance(rb),
                            EngineeringFormat.formatResistance(combined),
                            EngineeringFormat.formatPercent(err),
                        ),
                    )
                }
            }
        return AdvisorResponse(
            title = context.getString(R.string.advisor_res_title, EngineeringFormat.formatResistance(targetOhms)),
            summary = context.getString(R.string.advisor_res_summary),
            recommendations = recs,
            cautions =
            listOf(
                context.getString(R.string.advisor_res_caution_1),
                context.getString(R.string.advisor_res_caution_2),
            ),
            source = source,
        )
    }

    private fun adviseThermal(context: Context, request: AdvisorRequest, source: AdvisorSource): AdvisorResponse {
        val ohms = EngineeringFormat.parseResistanceInput(request.targetValue) ?: 220.0
        val v = request.supplyVoltageV ?: 5.0
        val i = (request.currentMa ?: (v / ohms * 1000.0)) / 1000.0
        val powerW = i * i * ohms
        val recommended = context.getString(OhmsLawLedEngine.recommendWattageRes(powerW))
        val cautions =
            buildList {
                if (powerW > 0.25) add(context.getString(R.string.advisor_therm_caution_quarter))
                if (powerW > 0.125) add(context.getString(R.string.advisor_therm_caution_smd))
                add(context.getString(R.string.advisor_therm_caution_ambient))
            }
        return AdvisorResponse(
            title = context.getString(R.string.advisor_therm_title, EngineeringFormat.formatPower(powerW)),
            summary =
            context.getString(
                R.string.advisor_therm_summary,
                EngineeringFormat.formatCurrent(i),
                EngineeringFormat.formatResistance(ohms),
                EngineeringFormat.formatPower(powerW * 2.0),
            ),
            recommendations =
            listOf(
                context.getString(R.string.advisor_therm_rec_pkg, recommended),
                context.getString(R.string.advisor_therm_rec_power, EngineeringFormat.formatPower(powerW)),
                context.getString(R.string.advisor_therm_rec_vdrop, EngineeringFormat.formatVoltage(i * ohms)),
            ),
            cautions = cautions,
            source = source,
        )
    }

    private fun adviseTimer(context: Context, request: AdvisorRequest, source: AdvisorSource): AdvisorResponse {
        val note = request.circuitContext.ifBlank { "555 / RC" }
        return AdvisorResponse(
            title = context.getString(R.string.advisor_timer_title),
            summary = context.getString(R.string.advisor_timer_summary, note, request.targetValue),
            recommendations =
            listOf(
                context.getString(R.string.advisor_timer_rec_1),
                context.getString(R.string.advisor_timer_rec_2),
                context.getString(R.string.advisor_timer_rec_3),
                context.getString(R.string.advisor_timer_rec_4),
            ),
            cautions =
            listOf(
                context.getString(R.string.advisor_timer_caution_1),
                context.getString(R.string.advisor_timer_caution_2),
            ),
            source = source,
        )
    }

    private fun advisePcb(context: Context, request: AdvisorRequest, source: AdvisorSource): AdvisorResponse {
        val currentA = ((request.currentMa ?: 1000.0) / 1000.0).coerceAtLeast(0.05)
        val trace = PcbBatteryEngine.solvePcbTrace(currentAmps = currentA, tempRiseC = 10.0, copperWeightOz = 1.0)
        val extMil = EngineeringFormat.trimNumber(trace?.externalWidthMil ?: 10.0)
        val extMm = EngineeringFormat.trimNumber(trace?.externalWidthMm ?: 0.254)
        return AdvisorResponse(
            title = context.getString(R.string.advisor_pcb_title, EngineeringFormat.formatCurrent(currentA)),
            summary = context.getString(R.string.advisor_pcb_summary, extMil, extMm),
            recommendations =
            listOf(
                context.getString(R.string.advisor_pcb_rec_1, extMil, extMm),
                context.getString(R.string.advisor_pcb_rec_2),
                context.getString(R.string.advisor_pcb_rec_3),
            ),
            cautions =
            listOf(
                context.getString(R.string.advisor_pcb_caution_1),
                context.getString(R.string.advisor_pcb_caution_2),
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
