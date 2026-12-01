package io.appfactory.ohmbench.domain.engine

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
        val validV = voltageV?.takeIf { it.isFinite() && it > 0.0 }
        val validI = currentA?.takeIf { it.isFinite() && it > 0.0 }
        val validR = resistanceOhms?.takeIf { it.isFinite() && it > 0.0 }
        val validP = powerW?.takeIf { it.isFinite() && it > 0.0 }

        val solved =
            when {
                validV != null && validI != null ->
                    Quad(validV, validI, validV / validI, validV * validI)
                validV != null && validR != null ->
                    Quad(validV, validV / validR, validR, (validV * validV) / validR)
                validV != null && validP != null ->
                    Quad(validV, validP / validV, (validV * validV) / validP, validP)
                validI != null && validR != null ->
                    Quad(validI * validR, validI, validR, validI * validI * validR)
                validI != null && validP != null ->
                    Quad(validP / validI, validI, validP / (validI * validI), validP)
                validR != null && validP != null ->
                    Quad(sqrt(validP * validR), sqrt(validP / validR), validR, validP)
                else -> return null
            }

        return OhmsLawResult(
            voltageV = solved.v,
            currentA = solved.i,
            resistanceOhms = solved.r,
            powerW = solved.p,
            recommendedWattageRating = recommendResistorWattage(solved.p),
        )
    }

    fun solveSeriesParallel(
        values: List<Double>,
        isCapacitorMode: Boolean,
    ): SeriesParallelResult? {
        val positive = values.filter { it.isFinite() && it > 0.0 }
        if (positive.isEmpty()) return null
        val sum = positive.sum()
        val reciprocalSum = positive.sumOf { 1.0 / it }
        val reciprocal = if (reciprocalSum > 0.0) 1.0 / reciprocalSum else 0.0
        return if (isCapacitorMode) {
            // Capacitors add in parallel and combine reciprocally in series
            SeriesParallelResult(
                seriesValue = reciprocal,
                parallelValue = sum,
                isCapacitorMode = true,
            )
        } else {
            SeriesParallelResult(
                seriesValue = sum,
                parallelValue = reciprocal,
                isCapacitorMode = false,
            )
        }
    }

    fun solveLedResistor(
        supplyVoltageV: Double,
        ledForwardVoltageV: Double,
        ledCurrentMa: Double,
        ledCountInSeries: Int = 1,
    ): LedResistorResult? {
        if (!supplyVoltageV.isFinite() || !ledForwardVoltageV.isFinite() || !ledCurrentMa.isFinite()) return null
        if (supplyVoltageV <= 0.0 || ledForwardVoltageV <= 0.0 || ledCurrentMa <= 0.0 || ledCountInSeries < 1) {
            return null
        }
        val totalDrop = ledForwardVoltageV * ledCountInSeries
        val currentA = ledCurrentMa / 1000.0
        if (supplyVoltageV <= totalDrop) {
            return LedResistorResult(
                exactOhms = 0.0,
                nearestE24Ohms = 0.0,
                actualCurrentMa = 0.0,
                resistorPowerW = 0.0,
                recommendedWattage = "N/A",
                totalDropV = totalDrop,
                warning = "Supply voltage (${EngineeringFormat.formatVoltage(supplyVoltageV)}) must exceed total LED " +
                    "forward drop (${EngineeringFormat.formatVoltage(totalDrop)}).",
            )
        }
        val voltageAcrossResistor = supplyVoltageV - totalDrop
        val exactOhms = voltageAcrossResistor / currentA
        val nearestE24 = ResistorEngine.findNearestStandard(exactOhms, ESeries.E24).standardOhms
        val safeE24 = if (nearestE24 > 0.0) nearestE24 else exactOhms
        val actualCurrentA = voltageAcrossResistor / safeE24
        val powerW = voltageAcrossResistor * actualCurrentA
        val warning =
            if (voltageAcrossResistor < 0.5) {
                "Small headroom (< 0.5 V): LED current will be sensitive to supply drift."
            } else {
                null
            }
        return LedResistorResult(
            exactOhms = exactOhms,
            nearestE24Ohms = safeE24,
            actualCurrentMa = actualCurrentA * 1000.0,
            resistorPowerW = powerW,
            recommendedWattage = recommendResistorWattage(powerW),
            totalDropV = totalDrop,
            warning = warning,
        )
    }

    fun recommendResistorWattage(powerW: Double): String {
        val derated = powerW * 2.0 // 2x thermal derating safety margin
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

    private data class Quad(
        val v: Double,
        val i: Double,
        val r: Double,
        val p: Double,
    )
}
