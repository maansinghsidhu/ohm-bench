package io.appfactory.ohmbench.domain.engine

import io.appfactory.ohmbench.domain.model.SmdCodeFormat
import io.appfactory.ohmbench.domain.model.SmdDecodeResult
import kotlin.math.pow

object SmdResistorEngine {
    // Full 96-entry EIA-96 standard significant figures table (codes 01..96)
    val eia96CodeValues: List<Int> =
        listOf(
            100, 102, 105, 107, 110, 113, 115, 118, 121, 124, 127, 130,
            133, 137, 140, 143, 147, 150, 154, 158, 162, 165, 169, 174,
            178, 182, 187, 191, 196, 200, 205, 210, 215, 221, 226, 232,
            237, 243, 249, 255, 261, 267, 274, 280, 287, 294, 301, 309,
            316, 324, 332, 340, 348, 357, 365, 374, 383, 392, 402, 412,
            422, 432, 442, 453, 464, 475, 487, 499, 511, 523, 536, 549,
            562, 576, 590, 604, 619, 634, 649, 665, 681, 698, 715, 732,
            750, 768, 787, 806, 825, 845, 866, 887, 909, 931, 953, 976,
        )

    private val eia96Multipliers: Map<Char, Double> =
        mapOf(
            'Z' to 0.001,
            'Y' to 0.01,
            'R' to 0.01,
            'X' to 0.1,
            'S' to 0.1,
            'A' to 1.0,
            'B' to 10.0,
            'H' to 10.0,
            'C' to 100.0,
            'D' to 1_000.0,
            'E' to 10_000.0,
            'F' to 100_000.0,
        )

    fun decode(rawInput: String): SmdDecodeResult? {
        val code = rawInput.trim().uppercase()
        if (code.isEmpty()) return null
        if (code == "0" || code == "00" || code == "000" || code == "0000") {
            return SmdDecodeResult(
                rawCode = rawInput,
                normalizedCode = code,
                ohms = 0.0,
                format = SmdCodeFormat.ZERO_OHM,
                toleranceHint = "Jumper (< 50 mΩ)",
                explanation = "Zero-ohm SMD jumper link used for PCB routing bridges.",
            )
        }
        return decodeEia96(rawInput, code)
            ?: decodeRNotation(rawInput, code)
            ?: decodeDigitCode(rawInput, code)
    }

    private fun decodeEia96(rawInput: String, code: String): SmdDecodeResult? {
        if (code.length != 3) return null
        if (!code[0].isDigit() || !code[1].isDigit() || !code[2].isLetter()) return null
        val index = code.substring(0, 2).toIntOrNull() ?: return null
        if (index !in 1..96) return null
        val mult = eia96Multipliers[code[2]] ?: return null
        val baseValue = eia96CodeValues[index - 1]
        val ohms = baseValue * mult
        return SmdDecodeResult(
            rawCode = rawInput,
            normalizedCode = code,
            ohms = ohms,
            format = SmdCodeFormat.EIA_96,
            toleranceHint = "±1% (E96 Precision)",
            explanation = "EIA-96 code ${code.substring(0, 2)} = $baseValue × ${EngineeringFormat.trimNumber(mult)}",
        )
    }

    private fun decodeRNotation(rawInput: String, code: String): SmdDecodeResult? {
        val markerIndex = code.indexOfFirst { it == 'R' || it == 'K' || it == 'M' }
        if (markerIndex < 0) return null
        val marker = code[markerIndex]
        val rest = code.removeRange(markerIndex, markerIndex + 1)
        if (rest.isEmpty() || !rest.all { it.isDigit() }) return null
        val numericString =
            when {
                markerIndex == 0 -> "0.$rest"
                markerIndex == code.lastIndex -> rest
                else -> "${code.substring(0, markerIndex)}.${code.substring(markerIndex + 1)}"
            }
        val base = numericString.toDoubleOrNull() ?: return null
        val unitScale =
            when (marker) {
                'K' -> 1_000.0
                'M' -> 1_000_000.0
                else -> 1.0
            }
        val ohms = base * unitScale
        return SmdDecodeResult(
            rawCode = rawInput,
            normalizedCode = code,
            ohms = ohms,
            format = SmdCodeFormat.R_NOTATION,
            toleranceHint = "±1% to ±5%",
            explanation = "Decimal marker '$marker' denotes ${EngineeringFormat.formatResistance(ohms)}.",
        )
    }

    private fun decodeDigitCode(rawInput: String, code: String): SmdDecodeResult? {
        if (!code.all { it.isDigit() }) return null
        return when (code.length) {
            3 -> {
                val sig = code.substring(0, 2).toInt()
                val exp = code[2].digitToInt()
                val ohms = sig * 10.0.pow(exp)
                SmdDecodeResult(
                    rawCode = rawInput,
                    normalizedCode = code,
                    ohms = ohms,
                    format = SmdCodeFormat.THREE_DIGIT,
                    toleranceHint = "±5% (Standard)",
                    explanation = "$sig × 10^$exp = ${EngineeringFormat.formatResistance(ohms)}",
                )
            }
            4 -> {
                val sig = code.substring(0, 3).toInt()
                val exp = code[3].digitToInt()
                val ohms = sig * 10.0.pow(exp)
                SmdDecodeResult(
                    rawCode = rawInput,
                    normalizedCode = code,
                    ohms = ohms,
                    format = SmdCodeFormat.FOUR_DIGIT,
                    toleranceHint = "±1% (Precision)",
                    explanation = "$sig × 10^$exp = ${EngineeringFormat.formatResistance(ohms)}",
                )
            }
            else -> null
        }
    }

    val quickSampleCodes: List<String> = listOf("472", "103", "4R7", "01C", "1002", "68B", "000")
}
