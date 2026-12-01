package io.appfactory.ohmbench.domain.engine

import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.domain.model.VoltageDividerMatch
import kotlin.math.abs
import kotlin.math.pow

object VoltageDividerEngine {
    /**
     * Finds optimal standard E-series (R1, R2) resistor pairs for Vout = Vin * R2 / (R1 + R2)
     * across practical bench decades (100 Ω to 1 MΩ), sorted by lowest percentage error.
     */
    fun findOptimalPairs(
        vin: Double,
        targetVout: Double,
        series: ESeries = ESeries.E24,
        maxErrorPercent: Double = 2.0,
        limit: Int = 6,
    ): List<VoltageDividerMatch> {
        if (!isValidDividerRange(vin, targetVout)) return emptyList()
        val candidates = buildCandidates(series)
        val matches = ArrayList<VoltageDividerMatch>()
        for (r1 in candidates) {
            val idealR2 = r1 * targetVout / (vin - targetVout)
            if (idealR2 < 10.0 || idealR2 > 10_000_000.0) continue
            val nearestR2 = ResistorEngine.findNearestStandard(idealR2, series).standardOhms
            val actualVout = vin * nearestR2 / (r1 + nearestR2)
            val errPct = abs(actualVout - targetVout) / targetVout * 100.0
            if (errPct <= maxErrorPercent) {
                val iq = vin / (r1 + nearestR2)
                matches.add(
                    VoltageDividerMatch(
                        r1Ohms = r1,
                        r2Ohms = nearestR2,
                        actualVout = actualVout,
                        errorPercent = errPct,
                        quiescentCurrentA = iq,
                        totalPowerW = vin * iq,
                    ),
                )
            }
        }
        return matches
            .distinctBy { match ->
                val r1Str = EngineeringFormat.formatResistance(match.r1Ohms)
                val r2Str = EngineeringFormat.formatResistance(match.r2Ohms)
                "$r1Str:$r2Str"
            }.sortedWith(compareBy<VoltageDividerMatch> { it.errorPercent }.thenBy { it.totalPowerW })
            .take(limit)
    }

    private fun isValidDividerRange(
        vin: Double,
        targetVout: Double,
    ): Boolean = vin.isFinite() && targetVout.isFinite() && vin > 0.0 && targetVout > 0.0 && targetVout < vin

    private fun buildCandidates(series: ESeries): List<Double> {
        val base = ResistorEngine.seriesTable(series)
        val result = ArrayList<Double>(base.size * 4)
        for (decade in 2..5) {
            val mult = 10.0.pow(decade)
            for (m in base) {
                result.add(m * mult)
            }
        }
        return result
    }
}
