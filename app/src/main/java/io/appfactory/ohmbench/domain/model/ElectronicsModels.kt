package io.appfactory.ohmbench.domain.model

import androidx.annotation.StringRes
import io.appfactory.ohmbench.R

enum class BandCount(val count: Int, val label: String) {
    FOUR(4, "4-Band"),
    FIVE(5, "5-Band"),
    SIX(6, "6-Band"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                FOUR -> R.string.band_count_4
                FIVE -> R.string.band_count_5
                SIX -> R.string.band_count_6
            }
}

enum class ESeries(val label: String, val defaultTolerancePercent: Double) {
    E12("E12 (±10%)", 10.0),
    E24("E24 (±5%)", 5.0),
    E96("E96 (±1%)", 1.0),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                E12 -> R.string.eseries_e12
                E24 -> R.string.eseries_e24
                E96 -> R.string.eseries_e96
            }
}

enum class ResistorColor(
    val displayName: String,
    val digit: Int?,
    val multiplier: Double?,
    val tolerancePercent: Double?,
    val tempCoPpm: Int?,
    val argbHex: Long,
) {
    BLACK("Black", 0, 1.0, null, 250, 0xFF1A1A1A),
    BROWN("Brown", 1, 10.0, 1.0, 100, 0xFF7B3F00),
    RED("Red", 2, 100.0, 2.0, 50, 0xFFDC2626),
    ORANGE("Orange", 3, 1_000.0, null, 15, 0xFFEA580C),
    YELLOW("Yellow", 4, 10_000.0, null, 25, 0xFFEAB308),
    GREEN("Green", 5, 100_000.0, 0.5, 20, 0xFF16A34A),
    BLUE("Blue", 6, 1_000_000.0, 0.25, 10, 0xFF2563EB),
    VIOLET("Violet", 7, 10_000_000.0, 0.1, 5, 0xFF7C3AED),
    GREY("Grey", 8, 100_000_000.0, 0.05, 1, 0xFF6B7280),
    WHITE("White", 9, 1_000_000_000.0, null, null, 0xFFF3F4F6),
    GOLD("Gold", null, 0.1, 5.0, null, 0xFFD99B26),
    SILVER("Silver", null, 0.01, 10.0, null, 0xFFB8C0CC),
    ;

    val isDarkSwatch: Boolean
        get() = this != YELLOW && this != WHITE && this != GOLD && this != SILVER

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                BLACK -> R.string.color_black
                BROWN -> R.string.color_brown
                RED -> R.string.color_red
                ORANGE -> R.string.color_orange
                YELLOW -> R.string.color_yellow
                GREEN -> R.string.color_green
                BLUE -> R.string.color_blue
                VIOLET -> R.string.color_violet
                GREY -> R.string.color_grey
                WHITE -> R.string.color_white
                GOLD -> R.string.color_gold
                SILVER -> R.string.color_silver
            }
}

data class ResistorDecodeResult(
    val ohms: Double,
    val tolerancePercent: Double,
    val minOhms: Double,
    val maxOhms: Double,
    val tempCoPpm: Int?,
    val bands: List<ResistorColor>,
    val nearestE12: StandardValueMatch,
    val nearestE24: StandardValueMatch,
    val nearestE96: StandardValueMatch,
)

data class StandardValueMatch(val series: ESeries, val standardOhms: Double, val errorPercent: Double)

enum class SmdCodeFormat(val label: String) {
    THREE_DIGIT("3-Digit"),
    FOUR_DIGIT("4-Digit"),
    R_NOTATION("R-Notation"),
    EIA_96("EIA-96 (1%)"),
    ZERO_OHM("0 Ω Jumper"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                THREE_DIGIT -> R.string.smd_format_three_digit
                FOUR_DIGIT -> R.string.smd_format_four_digit
                R_NOTATION -> R.string.smd_format_r_notation
                EIA_96 -> R.string.smd_format_eia_96
                ZERO_OHM -> R.string.smd_format_zero_ohm
            }

    @get:StringRes
    val toleranceHintRes: Int
        get() =
            when (this) {
                THREE_DIGIT -> R.string.smd_tol_three_digit
                FOUR_DIGIT -> R.string.smd_tol_four_digit
                R_NOTATION -> R.string.smd_tol_r_notation
                EIA_96 -> R.string.smd_tol_eia96
                ZERO_OHM -> R.string.smd_tol_zero_ohm
            }
}

data class SmdDecodeResult(
    val rawCode: String,
    val normalizedCode: String,
    val ohms: Double,
    val format: SmdCodeFormat,
    val toleranceHint: String,
    val explanation: String,
)

data class OhmsLawResult(
    val voltageV: Double,
    val currentA: Double,
    val resistanceOhms: Double,
    val powerW: Double,
    val recommendedWattageRating: String,
)

data class SeriesParallelResult(val seriesValue: Double, val parallelValue: Double, val isCapacitorMode: Boolean)

data class LedResistorResult(
    val exactOhms: Double,
    val nearestE24Ohms: Double,
    val actualCurrentMa: Double,
    val resistorPowerW: Double,
    val recommendedWattage: String,
    val totalDropV: Double,
    val warning: String?,
)

data class VoltageDividerMatch(
    val r1Ohms: Double,
    val r2Ohms: Double,
    val actualVout: Double,
    val errorPercent: Double,
    val quiescentCurrentA: Double,
    val totalPowerW: Double,
)

enum class FilterTopology(val label: String) {
    RC_LOW_PASS("RC Low-Pass"),
    RC_HIGH_PASS("RC High-Pass"),
    RL_LOW_PASS("RL Low-Pass"),
    LC_RESONANT("LC Resonant"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                RC_LOW_PASS -> R.string.filter_rc_low_pass
                RC_HIGH_PASS -> R.string.filter_rc_high_pass
                RL_LOW_PASS -> R.string.filter_rl_low_pass
                LC_RESONANT -> R.string.filter_lc_resonant
            }
}

data class BodePoint(val frequencyHz: Double, val gainDb: Double, val phaseDeg: Double)

data class FilterResult(
    val topology: FilterTopology,
    val cutoffHz: Double,
    val timeConstantSec: Double,
    val bodePoints: List<BodePoint>,
)

enum class Timer555Mode(val label: String) {
    ASTABLE("Astable (Oscillator)"),
    MONOSTABLE("Monostable (One-Shot)"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                ASTABLE -> R.string.timer_astable
                MONOSTABLE -> R.string.timer_monostable
            }
}

data class WaveformSample(val timeNormalized: Float, val outputLevel: Float, val capVoltageNormalized: Float)

data class Timer555Result(
    val mode: Timer555Mode,
    val frequencyHz: Double,
    val periodSec: Double,
    val highTimeSec: Double,
    val lowTimeSec: Double,
    val dutyCyclePercent: Double,
    val samples: List<WaveformSample>,
)

data class PcbTraceResult(
    val externalWidthMil: Double,
    val externalWidthMm: Double,
    val internalWidthMil: Double,
    val internalWidthMm: Double,
    val crossSectionMilSq: Double,
    val viaCurrentCapacityA: Double,
)

data class BatteryLifeResult(val estimatedHours: Double, val estimatedDays: Double, val effectiveCapacityMah: Double)
