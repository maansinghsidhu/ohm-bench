package io.appfactory.ohmbench.domain.engine

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

object EngineeringFormat {
    fun formatResistance(ohms: Double): String {
        if (!ohms.isFinite() || ohms < 0.0) return "—"
        return when {
            ohms == 0.0 -> "0 Ω"
            ohms >= 1_000_000_000.0 -> "${trimNumber(ohms / 1_000_000_000.0)} GΩ"
            ohms >= 1_000_000.0 -> "${trimNumber(ohms / 1_000_000.0)} MΩ"
            ohms >= 1_000.0 -> "${trimNumber(ohms / 1_000.0)} kΩ"
            ohms < 1.0 -> "${trimNumber(ohms * 1_000.0)} mΩ"
            else -> "${trimNumber(ohms)} Ω"
        }
    }

    fun formatCapacitance(farads: Double): String {
        if (!farads.isFinite() || farads <= 0.0) return "—"
        return when {
            farads >= 1.0 -> "${trimNumber(farads)} F"
            farads >= 1e-3 -> "${trimNumber(farads * 1e3)} mF"
            farads >= 1e-6 -> "${trimNumber(farads * 1e6)} µF"
            farads >= 1e-9 -> "${trimNumber(farads * 1e9)} nF"
            else -> "${trimNumber(farads * 1e12)} pF"
        }
    }

    fun formatFrequency(hz: Double): String {
        if (!hz.isFinite() || hz <= 0.0) return "—"
        return when {
            hz >= 1_000_000.0 -> "${trimNumber(hz / 1_000_000.0)} MHz"
            hz >= 1_000.0 -> "${trimNumber(hz / 1_000.0)} kHz"
            else -> "${trimNumber(hz)} Hz"
        }
    }

    fun formatCurrent(amps: Double): String {
        if (!amps.isFinite() || amps < 0.0) return "—"
        return when {
            amps == 0.0 -> "0 A"
            amps >= 1.0 -> "${trimNumber(amps)} A"
            amps >= 1e-3 -> "${trimNumber(amps * 1e3)} mA"
            else -> "${trimNumber(amps * 1e6)} µA"
        }
    }

    fun formatPower(watts: Double): String {
        if (!watts.isFinite() || watts < 0.0) return "—"
        return when {
            watts == 0.0 -> "0 W"
            watts >= 1.0 -> "${trimNumber(watts)} W"
            watts >= 1e-3 -> "${trimNumber(watts * 1e3)} mW"
            else -> "${trimNumber(watts * 1e6)} µW"
        }
    }

    fun formatVoltage(volts: Double): String {
        if (!volts.isFinite()) return "—"
        return if (abs(volts) < 1.0 && volts != 0.0) {
            "${trimNumber(volts * 1e3)} mV"
        } else {
            "${trimNumber(volts)} V"
        }
    }

    fun formatTime(seconds: Double): String {
        if (!seconds.isFinite() || seconds <= 0.0) return "—"
        return when {
            seconds >= 1.0 -> "${trimNumber(seconds)} s"
            seconds >= 1e-3 -> "${trimNumber(seconds * 1e3)} ms"
            seconds >= 1e-6 -> "${trimNumber(seconds * 1e6)} µs"
            else -> "${trimNumber(seconds * 1e9)} ns"
        }
    }

    fun formatPercent(pct: Double): String {
        if (!pct.isFinite()) return "—"
        return "${trimNumber(pct)}%"
    }

    fun trimNumber(value: Double): String {
        if (!value.isFinite()) return "—"
        val rounded =
            when {
                abs(value) >= 100.0 -> String.format(java.util.Locale.US, "%.1f", value)
                abs(value) >= 10.0 -> String.format(java.util.Locale.US, "%.2f", value)
                else -> String.format(java.util.Locale.US, "%.3f", value)
            }
        return rounded.trimEnd('0').trimEnd('.')
    }

    fun parseResistanceInput(raw: String): Double? {
        val cleaned = raw.trim().replace(" ", "").replace("Ω", "").replace("ohm", "", ignoreCase = true)
        if (cleaned.isEmpty()) return null
        val suffix = cleaned.last()
        val (numPart, multiplier) =
            when (suffix) {
                'k', 'K' -> cleaned.dropLast(1) to 1_000.0
                'm' -> cleaned.dropLast(1) to 1e-3
                'M' -> cleaned.dropLast(1) to 1_000_000.0
                'g', 'G' -> cleaned.dropLast(1) to 1_000_000_000.0
                'r', 'R' -> cleaned.dropLast(1) to 1.0
                else -> cleaned to 1.0
            }
        val base = numPart.toDoubleOrNull() ?: return null
        if (base < 0.0 || !base.isFinite()) return null
        return base * multiplier
    }

    fun decadeAndMantissa(value: Double): Pair<Int, Double> {
        val exp = kotlin.math.floor(log10(value)).toInt()
        val mantissa = value / 10.0.pow(exp)
        return exp to mantissa
    }
}
