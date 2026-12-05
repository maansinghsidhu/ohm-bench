package io.appfactory.ohmbench.domain.engine

import androidx.annotation.StringRes
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.domain.model.LedResistorResult
import io.appfactory.ohmbench.domain.model.OhmsLawResult
import io.appfactory.ohmbench.domain.model.SeriesParallelResult
import kotlin.math.sqrt

object OhmsLawLedEngine {
    fun solveOhmsLaw(
        voltageV: Double? = null,
        currentA: Double? = null,
        resistanceOhms: Double? = null,
        powerW: Double? = null,
    ): OhmsLawResult? {
        val v = positiveOrNull(voltageV)
        val i = positiveOrNull(currentA)
        val r = positiveOrNull(resistanceOhms)
        val p = positiveOrNull(powerW)
        val solved =
            (solveVoltageBased(v, i, r, p) ?: solveNonVoltageBased(i, r, p))
                ?.takeIf(::isValidQuad)
        return solved?.let {
            OhmsLawResult(
                voltageV = it.v,
                currentA = it.i,
                resistanceOhms = it.r,
                powerW = it.p,
                recommendedWattageRating = recommendResistorWattage(it.p),
            )
        }
    }

    fun solveSeriesParallel(values: List<Double>, isCapacitorMode: Boolean): SeriesParallelResult? {
        val positive = values.filter { it.isFinite() && it > 0.0 }
        if (positive.isEmpty()) return null
        val sum = positive.sum()
        val reciprocalSum = positive.sumOf { 1.0 / it }
        val reciprocal = if (reciprocalSum.isFinite() && reciprocalSum > 0.0) 1.0 / reciprocalSum else Double.NaN
        if (!sum.isFinite() || sum <= 0.0 || !reciprocal.isFinite() || reciprocal <= 0.0) {
            return null
        }
        return if (isCapacitorMode) {
            SeriesParallelResult(seriesValue = reciprocal, parallelValue = sum, isCapacitorMode = true)
        } else {
            SeriesParallelResult(seriesValue = sum, parallelValue = reciprocal, isCapacitorMode = false)
        }
    }

    fun solveLedResistor(
        supplyVoltageV: Double,
        ledForwardVoltageV: Double,
        ledCurrentMa: Double,
        ledCountInSeries: Int = 1,
    ): LedResistorResult? {
        val inputsValid =
            positiveOrNull(supplyVoltageV) != null &&
                positiveOrNull(ledForwardVoltageV) != null &&
                positiveOrNull(ledCurrentMa) != null &&
                ledCountInSeries >= 1
        if (!inputsValid) return null
        val totalDrop = ledForwardVoltageV * ledCountInSeries
        return when {
            !totalDrop.isFinite() -> null
            supplyVoltageV <= totalDrop -> buildUnderVoltageLedResult(supplyVoltageV, totalDrop)
            else -> buildNormalLedResult(supplyVoltageV, totalDrop, ledCurrentMa)
        }
    }

    fun recommendResistorWattage(powerW: Double): String {
        if (!powerW.isFinite() || powerW < 0.0) return "N/A"
        val derated = powerW * 2.0
        return when {
            derated <= 0.0625 -> "1/16 W (0402 SMD)"
            derated <= 0.1 -> "1/10 W (0603 SMD)"
            derated <= 0.125 -> "1/8 W (0805 SMD)"
            derated <= 0.25 -> "1/4 W (Axial / 1206)"
            derated <= 0.5 -> "1/2 W (Axial)"
            derated <= 1.0 -> "1 W (Power Film)"
            derated <= 2.0 -> "2 W (Metal Oxide)"
            derated <= 5.0 -> "5 W (Wirewound)"
            else -> "10 W+ (Heatsink Power)"
        }
    }

    @StringRes
    fun recommendWattageRes(powerW: Double): Int {
        if (!powerW.isFinite() || powerW < 0.0) return R.string.wattage_na
        val derated = powerW * 2.0
        return when {
            derated <= 0.0625 -> R.string.wattage_1_16
            derated <= 0.1 -> R.string.wattage_1_10
            derated <= 0.125 -> R.string.wattage_1_8
            derated <= 0.25 -> R.string.wattage_1_4
            derated <= 0.5 -> R.string.wattage_1_2
            derated <= 1.0 -> R.string.wattage_1
            derated <= 2.0 -> R.string.wattage_2
            derated <= 5.0 -> R.string.wattage_5
            else -> R.string.wattage_10_plus
        }
    }

    private fun positiveOrNull(value: Double?): Double? = value?.takeIf { it.isFinite() && it > 0.0 }

    private fun isValidQuad(quad: Quad): Boolean = quad.v.isFinite() &&
        quad.v > 0.0 &&
        quad.i.isFinite() &&
        quad.i > 0.0 &&
        quad.r.isFinite() &&
        quad.r > 0.0 &&
        quad.p.isFinite() &&
        quad.p > 0.0

    private fun solveVoltageBased(v: Double?, i: Double?, r: Double?, p: Double?): Quad? = when {
        v != null && i != null -> Quad(v, i, v / i, v * i)
        v != null && r != null -> Quad(v, v / r, r, (v * v) / r)
        v != null && p != null -> Quad(v, p / v, (v * v) / p, p)
        else -> null
    }

    private fun solveNonVoltageBased(i: Double?, r: Double?, p: Double?): Quad? = when {
        i != null && r != null -> Quad(i * r, i, r, i * i * r)
        i != null && p != null -> Quad(p / i, i, p / (i * i), p)
        r != null && p != null -> Quad(sqrt(p * r), sqrt(p / r), r, p)
        else -> null
    }

    private fun buildUnderVoltageLedResult(supplyVoltageV: Double, totalDrop: Double): LedResistorResult =
        LedResistorResult(
            exactOhms = 0.0,
            nearestE24Ohms = 0.0,
            actualCurrentMa = 0.0,
            resistorPowerW = 0.0,
            recommendedWattage = "N/A",
            totalDropV = totalDrop,
            warning =
            "Supply voltage (${EngineeringFormat.formatVoltage(supplyVoltageV)}) must exceed total LED " +
                "forward drop (${EngineeringFormat.formatVoltage(totalDrop)}).",
        )

    private fun buildNormalLedResult(
        supplyVoltageV: Double,
        totalDrop: Double,
        ledCurrentMa: Double,
    ): LedResistorResult? {
        val voltageAcrossResistor = supplyVoltageV - totalDrop
        val currentA = ledCurrentMa / 1000.0
        val exactOhms = if (currentA > 0.0) voltageAcrossResistor / currentA else Double.NaN
        if (!exactOhms.isFinite() || exactOhms <= 0.0) return null
        val nearestE24 = ResistorEngine.findNearestStandard(exactOhms, ESeries.E24).standardOhms
        val safeE24 = if (nearestE24.isFinite() && nearestE24 > 0.0) nearestE24 else exactOhms
        val actualCurrentA = voltageAcrossResistor / safeE24
        val actualCurrentMa = actualCurrentA * 1000.0
        val powerW = voltageAcrossResistor * actualCurrentA
        if (!actualCurrentMa.isFinite() || !powerW.isFinite()) return null
        val warning =
            if (voltageAcrossResistor < 0.5) {
                "Small headroom (< 0.5 V): LED current will be sensitive to supply drift."
            } else {
                null
            }
        return LedResistorResult(
            exactOhms = exactOhms,
            nearestE24Ohms = safeE24,
            actualCurrentMa = actualCurrentMa,
            resistorPowerW = powerW,
            recommendedWattage = recommendResistorWattage(powerW),
            totalDropV = totalDrop,
            warning = warning,
        )
    }

    private data class Quad(val v: Double, val i: Double, val r: Double, val p: Double)
}
