package io.appfactory.ohmbench.domain.engine

import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.domain.model.ResistorColor
import io.appfactory.ohmbench.domain.model.ResistorDecodeResult
import io.appfactory.ohmbench.domain.model.StandardValueMatch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

object ResistorEngine {
    val e12Values: List<Double> =
        listOf(1.0, 1.2, 1.5, 1.8, 2.2, 2.7, 3.3, 3.9, 4.7, 5.6, 6.8, 8.2)

    val e24Values: List<Double> =
        listOf(
            1.0, 1.1, 1.2, 1.3, 1.5, 1.6, 1.8, 2.0, 2.2, 2.4, 2.7, 3.0,
            3.3, 3.6, 3.9, 4.3, 4.7, 5.1, 5.6, 6.2, 6.8, 7.5, 8.2, 9.1,
        )

    val e96Values: List<Double> =
        listOf(
            1.00, 1.02, 1.05, 1.07, 1.10, 1.13, 1.15, 1.18, 1.21, 1.24, 1.27, 1.30,
            1.33, 1.37, 1.40, 1.43, 1.47, 1.50, 1.54, 1.58, 1.62, 1.65, 1.69, 1.74,
            1.78, 1.82, 1.87, 1.91, 1.96, 2.00, 2.05, 2.10, 2.15, 2.21, 2.26, 2.32,
            2.37, 2.43, 2.49, 2.55, 2.61, 2.67, 2.74, 2.80, 2.87, 2.94, 3.01, 3.09,
            3.16, 3.24, 3.32, 3.40, 3.48, 3.57, 3.65, 3.74, 3.83, 3.92, 4.02, 4.12,
            4.22, 4.32, 4.42, 4.53, 4.64, 4.75, 4.87, 4.99, 5.11, 5.23, 5.36, 5.49,
            5.62, 5.76, 5.90, 6.04, 6.19, 6.34, 6.49, 6.65, 6.81, 6.98, 7.15, 7.32,
            7.50, 7.68, 7.87, 8.06, 8.25, 8.45, 8.66, 8.87, 9.09, 9.31, 9.53, 9.76,
        )

    fun validColorsForBand(bandCount: BandCount, bandIndex: Int): List<ResistorColor> =
        when (bandCount) {
            BandCount.FOUR ->
                when (bandIndex) {
                    0 -> ResistorColor.entries.filter { it.digit != null && it.digit > 0 }
                    1 -> ResistorColor.entries.filter { it.digit != null }
                    2 -> ResistorColor.entries.filter { it.multiplier != null }
                    else -> ResistorColor.entries.filter { it.tolerancePercent != null }
                }
            BandCount.FIVE ->
                when (bandIndex) {
                    0 -> ResistorColor.entries.filter { it.digit != null && it.digit > 0 }
                    1, 2 -> ResistorColor.entries.filter { it.digit != null }
                    3 -> ResistorColor.entries.filter { it.multiplier != null }
                    else -> ResistorColor.entries.filter { it.tolerancePercent != null }
                }
            BandCount.SIX ->
                when (bandIndex) {
                    0 -> ResistorColor.entries.filter { it.digit != null && it.digit > 0 }
                    1, 2 -> ResistorColor.entries.filter { it.digit != null }
                    3 -> ResistorColor.entries.filter { it.multiplier != null }
                    4 -> ResistorColor.entries.filter { it.tolerancePercent != null }
                    else -> ResistorColor.entries.filter { it.tempCoPpm != null }
                }
        }

    fun defaultBands(bandCount: BandCount): List<ResistorColor> =
        when (bandCount) {
            BandCount.FOUR ->
                listOf(ResistorColor.BROWN, ResistorColor.BLACK, ResistorColor.ORANGE, ResistorColor.GOLD)
            BandCount.FIVE ->
                listOf(
                    ResistorColor.BROWN,
                    ResistorColor.BLACK,
                    ResistorColor.BLACK,
                    ResistorColor.RED,
                    ResistorColor.BROWN,
                )
            BandCount.SIX ->
                listOf(
                    ResistorColor.BROWN,
                    ResistorColor.BLACK,
                    ResistorColor.BLACK,
                    ResistorColor.RED,
                    ResistorColor.BROWN,
                    ResistorColor.BROWN,
                )
        }

    fun decode(bandCount: BandCount, bands: List<ResistorColor>): ResistorDecodeResult {
        require(bands.size == bandCount.count) {
            "Expected ${bandCount.count} bands for $bandCount, got ${bands.size}"
        }
        val (sigValue, multiplier, tolerance, tempCo) =
            when (bandCount) {
                BandCount.FOUR -> {
                    val d1 = bands[0].digit ?: 1
                    val d2 = bands[1].digit ?: 0
                    val mult = bands[2].multiplier ?: 1.0
                    val tol = bands[3].tolerancePercent ?: 5.0
                    Quad(d1 * 10 + d2, mult, tol, null)
                }
                BandCount.FIVE -> {
                    val d1 = bands[0].digit ?: 1
                    val d2 = bands[1].digit ?: 0
                    val d3 = bands[2].digit ?: 0
                    val mult = bands[3].multiplier ?: 1.0
                    val tol = bands[4].tolerancePercent ?: 1.0
                    Quad(d1 * 100 + d2 * 10 + d3, mult, tol, null)
                }
                BandCount.SIX -> {
                    val d1 = bands[0].digit ?: 1
                    val d2 = bands[1].digit ?: 0
                    val d3 = bands[2].digit ?: 0
                    val mult = bands[3].multiplier ?: 1.0
                    val tol = bands[4].tolerancePercent ?: 1.0
                    val ppm = bands[5].tempCoPpm ?: 100
                    Quad(d1 * 100 + d2 * 10 + d3, mult, tol, ppm)
                }
            }
        val ohms = sigValue * multiplier
        val delta = ohms * (tolerance / 100.0)
        return ResistorDecodeResult(
            ohms = ohms,
            tolerancePercent = tolerance,
            minOhms = (ohms - delta).coerceAtLeast(0.0),
            maxOhms = ohms + delta,
            tempCoPpm = tempCo,
            bands = bands,
            nearestE12 = findNearestStandard(ohms, ESeries.E12),
            nearestE24 = findNearestStandard(ohms, ESeries.E24),
            nearestE96 = findNearestStandard(ohms, ESeries.E96),
        )
    }

    fun encodeFromOhms(
        targetOhms: Double,
        bandCount: BandCount,
        toleranceColor: ResistorColor = if (bandCount == BandCount.FOUR) ResistorColor.GOLD else ResistorColor.BROWN,
        tempCoColor: ResistorColor = ResistorColor.BROWN,
    ): List<ResistorColor>? {
        if (!targetOhms.isFinite() || targetOhms < 0.1 || targetOhms > 999_000_000_000.0) return null
        val sigDigits = if (bandCount == BandCount.FOUR) 2 else 3
        val minSig = if (sigDigits == 2) 10 else 100
        val maxSig = if (sigDigits == 2) 99 else 999
        val exp = floor(log10(targetOhms)).toInt() - (sigDigits - 1)
        var scaled = (targetOhms / 10.0.pow(exp)).roundToInt()
        var multExp = exp
        if (scaled > maxSig) {
            scaled /= 10
            multExp += 1
        }
        if (scaled < minSig) {
            scaled = minSig
        }
        val multColor = multiplierColorForExponent(multExp) ?: return null
        val digitColors =
            scaled.toString().map { ch ->
                digitToColor(ch.digitToInt())
            }
        val safeTol = if (toleranceColor.tolerancePercent != null) toleranceColor else ResistorColor.GOLD
        val safeTemp = if (tempCoColor.tempCoPpm != null) tempCoColor else ResistorColor.BROWN
        return when (bandCount) {
            BandCount.FOUR -> listOf(digitColors[0], digitColors[1], multColor, safeTol)
            BandCount.FIVE -> listOf(digitColors[0], digitColors[1], digitColors[2], multColor, safeTol)
            BandCount.SIX -> listOf(digitColors[0], digitColors[1], digitColors[2], multColor, safeTol, safeTemp)
        }
    }

    fun findNearestStandard(ohms: Double, series: ESeries): StandardValueMatch {
        if (!ohms.isFinite() || ohms <= 0.0) {
            return StandardValueMatch(series = series, standardOhms = 0.0, errorPercent = 0.0)
        }
        val table = seriesTable(series)
        val decade = floor(log10(ohms)).toInt()
        var bestValue = table.first() * 10.0.pow(decade)
        var bestError = Double.MAX_VALUE
        for (d in (decade - 1)..(decade + 1)) {
            val scale = 10.0.pow(d)
            for (mantissa in table) {
                val candidate = mantissa * scale
                val error = abs(candidate - ohms) / ohms * 100.0
                if (error < bestError) {
                    bestError = error
                    bestValue = candidate
                }
            }
        }
        return StandardValueMatch(
            series = series,
            standardOhms = bestValue,
            errorPercent = bestError,
        )
    }

    fun seriesTable(series: ESeries): List<Double> =
        when (series) {
            ESeries.E12 -> e12Values
            ESeries.E24 -> e24Values
            ESeries.E96 -> e96Values
        }

    fun bandRoleLabel(bandCount: BandCount, index: Int): String =
        when (bandCount) {
            BandCount.FOUR ->
                when (index) {
                    0 -> "1st Digit"
                    1 -> "2nd Digit"
                    2 -> "Multiplier"
                    else -> "Tolerance"
                }
            BandCount.FIVE ->
                when (index) {
                    0 -> "1st Digit"
                    1 -> "2nd Digit"
                    2 -> "3rd Digit"
                    3 -> "Multiplier"
                    else -> "Tolerance"
                }
            BandCount.SIX ->
                when (index) {
                    0 -> "1st Digit"
                    1 -> "2nd Digit"
                    2 -> "3rd Digit"
                    3 -> "Multiplier"
                    4 -> "Tolerance"
                    else -> "Temp Coeff"
                }
        }

    private fun digitToColor(digit: Int): ResistorColor =
        ResistorColor.entries.firstOrNull { it.digit == digit } ?: ResistorColor.BLACK

    private fun multiplierColorForExponent(exp: Int): ResistorColor? =
        when (exp) {
            -2 -> ResistorColor.SILVER
            -1 -> ResistorColor.GOLD
            0 -> ResistorColor.BLACK
            1 -> ResistorColor.BROWN
            2 -> ResistorColor.RED
            3 -> ResistorColor.ORANGE
            4 -> ResistorColor.YELLOW
            5 -> ResistorColor.GREEN
            6 -> ResistorColor.BLUE
            7 -> ResistorColor.VIOLET
            8 -> ResistorColor.GREY
            9 -> ResistorColor.WHITE
            else -> null
        }

    private data class Quad(
        val sigValue: Int,
        val multiplier: Double,
        val tolerance: Double,
        val tempCo: Int?,
    )
}
