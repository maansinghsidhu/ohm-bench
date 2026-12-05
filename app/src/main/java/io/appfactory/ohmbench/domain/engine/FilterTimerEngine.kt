package io.appfactory.ohmbench.domain.engine

import io.appfactory.ohmbench.domain.model.BodePoint
import io.appfactory.ohmbench.domain.model.FilterResult
import io.appfactory.ohmbench.domain.model.FilterTopology
import io.appfactory.ohmbench.domain.model.Timer555Mode
import io.appfactory.ohmbench.domain.model.Timer555Result
import io.appfactory.ohmbench.domain.model.WaveformSample
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

object FilterTimerEngine {
    private val ln2 = ln(2.0)

    fun solveFilter(
        topology: FilterTopology,
        resistanceOhms: Double,
        capacitanceFarads: Double,
        inductanceHenries: Double = 1e-3,
    ): FilterResult? {
        val solved =
            computeCutoffAndTau(
                topology = topology,
                validR = positiveOrNull(resistanceOhms),
                validC = positiveOrNull(capacitanceFarads),
                validL = positiveOrNull(inductanceHenries),
            )
        return solved
            ?.takeIf { (cutoffHz, tau) -> isPositive(cutoffHz) && isPositive(tau) }
            ?.let { (cutoffHz, tau) ->
                val bodePoints = generateBodePoints(topology, cutoffHz)
                val allFinite =
                    bodePoints.all {
                        it.frequencyHz.isFinite() && it.gainDb.isFinite() && it.phaseDeg.isFinite()
                    }
                if (allFinite) {
                    FilterResult(
                        topology = topology,
                        cutoffHz = cutoffHz,
                        timeConstantSec = tau,
                        bodePoints = bodePoints,
                    )
                } else {
                    null
                }
            }
    }

    private fun computeCutoffAndTau(
        topology: FilterTopology,
        validR: Double?,
        validC: Double?,
        validL: Double?,
    ): Pair<Double, Double>? = when (topology) {
        FilterTopology.RC_LOW_PASS, FilterTopology.RC_HIGH_PASS -> computeRcCutoffAndTau(validR, validC)
        FilterTopology.RL_LOW_PASS -> computeRlCutoffAndTau(validR, validL)
        FilterTopology.LC_RESONANT -> computeLcCutoffAndTau(validL, validC)
    }

    private fun positiveOrNull(value: Double): Double? = value.takeIf { it.isFinite() && it > 0.0 }

    private fun generateBodePoints(topology: FilterTopology, cutoffHz: Double): List<BodePoint> {
        val count = 41
        val startLog = log10(cutoffHz) - 2.0
        val endLog = log10(cutoffHz) + 2.0
        return List(count) { idx ->
            val frac = idx.toDouble() / (count - 1)
            val freq = 10.0.pow(startLog + frac * (endLog - startLog))
            val ratio = freq / cutoffHz
            val (mag, phaseDeg) =
                when (topology) {
                    FilterTopology.RC_LOW_PASS, FilterTopology.RL_LOW_PASS -> {
                        val m = 1.0 / sqrt(1.0 + ratio * ratio)
                        m to (-atan(ratio) * 180.0 / PI)
                    }
                    FilterTopology.RC_HIGH_PASS -> {
                        val m = ratio / sqrt(1.0 + ratio * ratio)
                        m to (90.0 - atan(ratio) * 180.0 / PI)
                    }
                    FilterTopology.LC_RESONANT -> {
                        val q = 4.0
                        val denom = sqrt((1.0 - ratio * ratio).pow(2) + (ratio / q).pow(2))
                        val m = if (denom.isFinite() && denom > 0.0) (1.0 / denom).coerceIn(0.01, 10.0) else 0.01
                        val rawPhase = -atan((ratio / q) / (1.0 - ratio * ratio + 1e-9)) * 180.0 / PI
                        val phase = if (rawPhase.isFinite()) rawPhase else 0.0
                        m to phase
                    }
                }
            val gainDb = (20.0 * log10(mag.coerceAtLeast(1e-4))).coerceIn(-48.0, 18.0)
            BodePoint(frequencyHz = freq, gainDb = gainDb, phaseDeg = phaseDeg)
        }
    }

    fun solve555Timer(mode: Timer555Mode, r1Ohms: Double, r2Ohms: Double, capacitanceFarads: Double): Timer555Result? {
        val validBase = isPositive(r1Ohms) && isPositive(capacitanceFarads)
        return when {
            !validBase -> null
            mode == Timer555Mode.ASTABLE && !isPositive(r2Ohms) -> null
            mode == Timer555Mode.ASTABLE -> buildAstableResult(r1Ohms, r2Ohms, capacitanceFarads)
            else -> buildMonostableResult(r1Ohms, capacitanceFarads)
        }
    }

    private fun buildAstableResult(r1Ohms: Double, r2Ohms: Double, capacitanceFarads: Double): Timer555Result? {
        val tHigh = ln2 * (r1Ohms + r2Ohms) * capacitanceFarads
        val tLow = ln2 * r2Ohms * capacitanceFarads
        val period = tHigh + tLow
        val freq = 1.0 / period
        val duty = (tHigh / period) * 100.0
        val finite = period.isFinite() && period > 0.0 && freq.isFinite() && duty.isFinite()
        return if (!finite) {
            null
        } else {
            Timer555Result(
                mode = Timer555Mode.ASTABLE,
                frequencyHz = freq,
                periodSec = period,
                highTimeSec = tHigh,
                lowTimeSec = tLow,
                dutyCyclePercent = duty,
                samples = generateAstableSamples(duty / 100.0),
            )
        }
    }

    private fun buildMonostableResult(r1Ohms: Double, capacitanceFarads: Double): Timer555Result? {
        val pulseWidth = 1.1 * r1Ohms * capacitanceFarads
        val period = pulseWidth * 2.0
        val freq = 1.0 / period
        val finite = pulseWidth.isFinite() && pulseWidth > 0.0 && freq.isFinite()
        return if (!finite) {
            null
        } else {
            Timer555Result(
                mode = Timer555Mode.MONOSTABLE,
                frequencyHz = freq,
                periodSec = period,
                highTimeSec = pulseWidth,
                lowTimeSec = pulseWidth,
                dutyCyclePercent = 50.0,
                samples = generateMonostableSamples(),
            )
        }
    }

    private fun isPositive(value: Double): Boolean = value.isFinite() && value > 0.0

    private fun generateAstableSamples(dutyFraction: Double): List<WaveformSample> {
        val totalSamples = 120
        val cycles = 2.0
        val safeDuty = dutyFraction.coerceIn(0.51, 0.99)
        return List(totalSamples) { i ->
            val tNorm = i.toFloat() / (totalSamples - 1)
            val cyclePhase = (tNorm * cycles) % 1.0
            val isHigh = cyclePhase < safeDuty
            val capV =
                if (isHigh) {
                    val u = cyclePhase / safeDuty
                    (1.0 - (2.0 / 3.0) * exp(-ln2 * u)).toFloat()
                } else {
                    val u = (cyclePhase - safeDuty) / (1.0 - safeDuty)
                    ((2.0 / 3.0) * exp(-ln2 * u)).toFloat()
                }
            WaveformSample(
                timeNormalized = tNorm,
                outputLevel = if (isHigh) 1.0f else 0.0f,
                capVoltageNormalized = capV.coerceIn(0.0f, 1.0f),
            )
        }
    }

    private fun generateMonostableSamples(): List<WaveformSample> {
        val totalSamples = 120
        return List(totalSamples) { i ->
            val tNorm = i.toFloat() / (totalSamples - 1)
            val isHigh = tNorm in 0.15f..0.65f
            val capV =
                when {
                    tNorm < 0.15f -> 0.0f
                    tNorm <= 0.65f -> (1.0 - exp(-1.1 * ((tNorm - 0.15f) / 0.50f))).toFloat()
                    else -> 0.0f
                }
            WaveformSample(
                timeNormalized = tNorm,
                outputLevel = if (isHigh) 1.0f else 0.0f,
                capVoltageNormalized = capV.coerceIn(0.0f, 1.0f),
            )
        }
    }
}

private fun computeRcCutoffAndTau(validR: Double?, validC: Double?): Pair<Double, Double>? =
    if (validR != null && validC != null) {
        (1.0 / (2.0 * PI * validR * validC)) to (validR * validC)
    } else {
        null
    }

private fun computeRlCutoffAndTau(validR: Double?, validL: Double?): Pair<Double, Double>? =
    if (validR != null && validL != null) {
        (validR / (2.0 * PI * validL)) to (validL / validR)
    } else {
        null
    }

private fun computeLcCutoffAndTau(validL: Double?, validC: Double?): Pair<Double, Double>? {
    if (validL == null || validC == null) return null
    val lcSqrt = sqrt(validL) * sqrt(validC)
    val fc = if (lcSqrt.isFinite() && lcSqrt > 0.0) 1.0 / (2.0 * PI * lcSqrt) else Double.NaN
    val tau = if (fc.isFinite() && fc > 0.0) 1.0 / (2.0 * PI * fc) else Double.NaN
    return if (fc.isFinite() && tau.isFinite()) fc to tau else null
}
