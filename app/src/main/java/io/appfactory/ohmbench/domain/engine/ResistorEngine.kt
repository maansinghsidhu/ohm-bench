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

private enum class BandRole(
    val label: String,
) {
    FIRST_DIGIT("1st Digit"),
    SECOND_DIGIT("2nd Digit"),
    THIRD_DIGIT("3rd Digit"),
    MULTIPLIER("Multiplier"),
    TOLERANCE("Tolerance"),
    TEMP_CO("Temp Coeff"),
}

object ResistorEngine {
    val e12Values: List<Double> =
        listOf(1.0, 1.2, 1.5, 1.8, 2.2, 2.7, 3.3, 3.9, 4.7, 5.6, 6.8, 8.2)

    val e24Values: List<Double> =
        listOf(
            1.0,
            1.1,
            1.2,
            1.3,
            1.5,
            1.6,
            1.8,
            2.0,
            2.2,
            2.4,
            2.7,
            3.0,
            3.3,
            3.6,
            3.9,
            4.3,
            4.7,
            5.1,
            5.6,
            6.2,
            6.8,
            7.5,
            8.2,
            9.1,
        )

    val e96Values: List<Double> =
        listOf(
            1.00,
            1.02,
            1.05,
            1.07,
            1.10,
            1.13,
            1.15,
            1.18,
            1.21,
            1.24,
            1.27,
            1.30,
            1.33,
            1.37,
            1.40,
            1.43,
            1.47,
            1.50,
            1.54,
            1.58,
            1.62,
            1.65,
            1.69,
            1.74,
            1.78,
            1.82,
            1.87,
            1.91,
            1.96,
            2.00,
            2.05,
            2.10,
            2.15,
            2.21,
            2.26,
            2.32,
            2.37,
            2.43,
            2.49,
            2.55,
            2.61,
            2.67,
            2.74,
            2.80,
            2.87,
            2.94,
            3.01,
            3.09,
            3.16,
            3.24,
            3.32,
            3.40,
            3.48,
            3.57,
            3.65,
            3.74,
            3.83,
            3.92,
            4.02,
            4.12,
            4.22,
            4.32,
            4.42,
            4.53,
            4.64,
            4.75,
            4.87,
            4.99,
            5.11,
            5.23,
            5.36,
            5.49,
            5.62,
            5.76,
            5.90,
            6.04,
            6.19,
            6.34,
            6.49,
            6.65,
            6.81,
            6.98,
            7.15,
            7.32,
            7.50,
            7.68,
            7.87,
            8.06,
            8.25,
            8.45,
            8.66,
            8.87,
            9.09,
            9.31,
            9.53,
            9.76,
        )

    private val rolesByBandCount: Map<BandCount, List<BandRole>> =
        mapOf(
            BandCount.FOUR to
                listOf(BandRole.FIRST_DIGIT, BandRole.SECOND_DIGIT, BandRole.MULTIPLIER, BandRole.TOLERANCE),
            BandCount.FIVE to
                listOf(
                    BandRole.FIRST_DIGIT,
                    BandRole.SECOND_DIGIT,
                    BandRole.THIRD_DIGIT,
                    BandRole.MULTIPLIER,
                    BandRole.TOLERANCE,
                ),
            BandCount.SIX to
                listOf(
                    BandRole.FIRST_DIGIT,
                    BandRole.SECOND_DIGIT,
                    BandRole.THIRD_DIGIT,
                    BandRole.MULTIPLIER,
                    BandRole.TOLERANCE,
                    BandRole.TEMP_CO,
                ),
        )

    fun validColorsForBand(
        bandCount: BandCount,
        bandIndex: Int,
    ): List<ResistorColor> =
        when (resolveRole(bandCount, bandIndex)) {
            BandRole.FIRST_DIGIT -> ResistorColor.entries.filter { (it.digit ?: 0) > 0 }
            BandRole.SECOND_DIGIT, BandRole.THIRD_DIGIT -> ResistorColor.entries.filter { it.digit != null }
            BandRole.MULTIPLIER -> ResistorColor.entries.filter { it.multiplier != null }
            BandRole.TOLERANCE -> ResistorColor.entries.filter { it.tolerancePercent != null }
            BandRole.TEMP_CO -> ResistorColor.entries.filter { it.tempCoPpm != null }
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

    fun decode(
        bandCount: BandCount,
        bands: List<ResistorColor>,
    ): ResistorDecodeResult {
        require(bands.size == bandCount.count) {
            "Expected ${bandCount.count} bands for $bandCount, got ${bands.size}"
        }
        val parts = extractParts(bandCount, bands)
        val ohms = parts.sigValue * parts.multiplier
        val delta = ohms * (parts.tolerance / 100.0)
        return ResistorDecodeResult(
            ohms = ohms,
            tolerancePercent = parts.tolerance,
            minOhms = (ohms - delta).coerceAtLeast(0.0),
            maxOhms = ohms + delta,
            tempCoPpm = parts.tempCo,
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
        val inRange = targetOhms.isFinite() && targetOhms >= 0.1 && targetOhms <= 999_000_000_000.0
        if (!inRange) return null
        val (scaled, multExp) = normalizeToSignificantDigits(targetOhms, bandCount)
        val multColor = multiplierColorForExponent(multExp)
        return multColor?.let { mult ->
            val digits = scaled.toString().map { digitToColor(it.digitToInt()) }
            val safeTol = toleranceColor.takeIf { it.tolerancePercent != null } ?: ResistorColor.GOLD
            val safeTemp = tempCoColor.takeIf { it.tempCoPpm != null } ?: ResistorColor.BROWN
            when (bandCount) {
                BandCount.FOUR -> listOf(digits[0], digits[1], mult, safeTol)
                BandCount.FIVE -> listOf(digits[0], digits[1], digits[2], mult, safeTol)
                BandCount.SIX -> listOf(digits[0], digits[1], digits[2], mult, safeTol, safeTemp)
            }
        }
    }

    fun findNearestStandard(
        ohms: Double,
        series: ESeries,
    ): StandardValueMatch {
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
        return StandardValueMatch(series = series, standardOhms = bestValue, errorPercent = bestError)
    }

    fun seriesTable(series: ESeries): List<Double> =
        when (series) {
            ESeries.E12 -> e12Values
            ESeries.E24 -> e24Values
            ESeries.E96 -> e96Values
        }

    fun bandRoleLabel(
        bandCount: BandCount,
        index: Int,
    ): String = resolveRole(bandCount, index).label

    private fun resolveRole(
        bandCount: BandCount,
        index: Int,
    ): BandRole {
        val roles = rolesByBandCount.getValue(bandCount)
        return roles[index.coerceIn(0, roles.lastIndex)]
    }

    private fun extractParts(
        bandCount: BandCount,
        bands: List<ResistorColor>,
    ): DecodedParts {
        val d1 = bands[0].digit ?: 1
        val d2 = bands[1].digit ?: 0
        return if (bandCount == BandCount.FOUR) {
            DecodedParts(
                sigValue = d1 * 10 + d2,
                multiplier = bands[2].multiplier ?: 1.0,
                tolerance = bands[3].tolerancePercent ?: 5.0,
                tempCo = null,
            )
        } else {
            val d3 = bands[2].digit ?: 0
            DecodedParts(
                sigValue = d1 * 100 + d2 * 10 + d3,
                multiplier = bands[3].multiplier ?: 1.0,
                tolerance = bands[4].tolerancePercent ?: 1.0,
                tempCo = if (bandCount == BandCount.SIX) (bands[5].tempCoPpm ?: 100) else null,
            )
        }
    }

    private fun normalizeToSignificantDigits(
        targetOhms: Double,
        bandCount: BandCount,
    ): Pair<Int, Int> {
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
        return scaled.coerceAtLeast(minSig) to multExp
    }

    private data class DecodedParts(
        val sigValue: Int,
        val multiplier: Double,
        val tolerance: Double,
        val tempCo: Int?,
    )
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
