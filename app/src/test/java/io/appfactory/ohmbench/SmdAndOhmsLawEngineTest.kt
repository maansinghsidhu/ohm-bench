package io.appfactory.ohmbench

import io.appfactory.ohmbench.domain.engine.OhmsLawLedEngine
import io.appfactory.ohmbench.domain.engine.SmdResistorEngine
import io.appfactory.ohmbench.domain.model.SmdCodeFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmdAndOhmsLawEngineTest {
    @Test
    fun smdDecode_threeAndFourDigitCodes_computeExpectedOhms() {
        val threeDigit = SmdResistorEngine.decode("472")
        assertNotNull(threeDigit)
        assertEquals(SmdCodeFormat.THREE_DIGIT, threeDigit!!.format)
        assertEquals(4_700.0, threeDigit.ohms, 1e-6)

        val fourDigit = SmdResistorEngine.decode("1002")
        assertNotNull(fourDigit)
        assertEquals(SmdCodeFormat.FOUR_DIGIT, fourDigit!!.format)
        assertEquals(10_000.0, fourDigit.ohms, 1e-6)
    }

    @Test
    fun smdDecode_rNotationAndZeroOhm_computeExpectedOhms() {
        val r47 = SmdResistorEngine.decode("4R7")
        assertEquals(SmdCodeFormat.R_NOTATION, r47?.format)
        assertEquals(4.7, r47!!.ohms, 1e-6)

        val subOhm = SmdResistorEngine.decode("0R22")
        assertEquals(SmdCodeFormat.R_NOTATION, subOhm?.format)
        assertEquals(0.22, subOhm!!.ohms, 1e-6)

        val kilo = SmdResistorEngine.decode(" 2k2 ")
        assertEquals(SmdCodeFormat.R_NOTATION, kilo?.format)
        assertEquals(2_200.0, kilo!!.ohms, 1e-6)

        val zeroOhm = SmdResistorEngine.decode("000")
        assertEquals(SmdCodeFormat.ZERO_OHM, zeroOhm?.format)
        assertEquals(0.0, zeroOhm!!.ohms, 1e-6)
    }

    @Test
    fun smdDecode_eia96Codes_lookupTableAndMultiplier() {
        val c01 = SmdResistorEngine.decode("01C")
        assertEquals(SmdCodeFormat.EIA_96, c01?.format)
        assertEquals(10_000.0, c01!!.ohms, 1e-6)

        val b68 = SmdResistorEngine.decode("68B")
        assertEquals(SmdCodeFormat.EIA_96, b68?.format)
        assertEquals(4_990.0, b68!!.ohms, 1e-6)

        val a96 = SmdResistorEngine.decode("96A")
        assertEquals(SmdCodeFormat.EIA_96, a96?.format)
        assertEquals(976.0, a96!!.ohms, 1e-6)
    }

    @Test
    fun smdDecode_invalidCodes_returnNull() {
        val invalidInputs = listOf("", "   ", "12", "12345", "ABC", "00A", "97A", "01Q", "4RR7", "R")
        invalidInputs.forEach { code ->
            assertNull("Expected null for '$code'", SmdResistorEngine.decode(code))
        }
    }

    @Test
    fun solveOhmsLaw_allSixPairs_produceConsistentResults() {
        val pairs =
            listOf(
                OhmsLawLedEngine.solveOhmsLaw(voltageV = 12.0, currentA = 0.5),
                OhmsLawLedEngine.solveOhmsLaw(voltageV = 12.0, resistanceOhms = 24.0),
                OhmsLawLedEngine.solveOhmsLaw(voltageV = 12.0, powerW = 6.0),
                OhmsLawLedEngine.solveOhmsLaw(currentA = 0.5, resistanceOhms = 24.0),
                OhmsLawLedEngine.solveOhmsLaw(currentA = 0.5, powerW = 6.0),
                OhmsLawLedEngine.solveOhmsLaw(resistanceOhms = 24.0, powerW = 6.0),
            )
        pairs.forEach { res ->
            assertNotNull(res)
            assertEquals(12.0, res!!.voltageV, 1e-6)
            assertEquals(0.5, res.currentA, 1e-6)
            assertEquals(24.0, res.resistanceOhms, 1e-6)
            assertEquals(6.0, res.powerW, 1e-6)
        }
    }

    @Test
    fun solveOhmsLaw_insufficientOrInvalidInputs_returnsNull() {
        assertNull(OhmsLawLedEngine.solveOhmsLaw(voltageV = 5.0))
        assertNull(OhmsLawLedEngine.solveOhmsLaw(voltageV = 0.0, currentA = 1.0))
        assertNull(OhmsLawLedEngine.solveOhmsLaw(voltageV = -5.0, resistanceOhms = 10.0))
        assertNull(OhmsLawLedEngine.solveOhmsLaw(voltageV = Double.NaN, powerW = 1.0))
    }

    @Test
    fun solveSeriesParallel_resistorAndCapacitorModes_behaveDualistically() {
        val resistors = OhmsLawLedEngine.solveSeriesParallel(listOf(100.0, 100.0), isCapacitorMode = false)
        assertNotNull(resistors)
        assertEquals(200.0, resistors!!.seriesValue, 1e-6)
        assertEquals(50.0, resistors.parallelValue, 1e-6)

        val capacitors = OhmsLawLedEngine.solveSeriesParallel(listOf(10e-6, 10e-6), isCapacitorMode = true)
        assertNotNull(capacitors)
        assertEquals(5e-6, capacitors!!.seriesValue, 1e-12)
        assertEquals(20e-6, capacitors.parallelValue, 1e-12)

        assertNull(OhmsLawLedEngine.solveSeriesParallel(listOf(0.0, -2.0, Double.NaN), isCapacitorMode = false))
    }

    @Test
    fun solveLedResistor_nominalSeriesAndWarnings() {
        val nominal =
            OhmsLawLedEngine.solveLedResistor(
                supplyVoltageV = 5.0,
                ledForwardVoltageV = 2.0,
                ledCurrentMa = 20.0,
                ledCountInSeries = 1,
            )
        assertNotNull(nominal)
        assertEquals(150.0, nominal!!.exactOhms, 1e-6)
        assertEquals(150.0, nominal.nearestE24Ohms, 1e-6)
        assertEquals(20.0, nominal.actualCurrentMa, 1e-6)
        assertEquals(0.06, nominal.resistorPowerW, 1e-6)
        assertNull(nominal.warning)

        val lowHeadroom =
            OhmsLawLedEngine.solveLedResistor(
                supplyVoltageV = 3.3,
                ledForwardVoltageV = 3.0,
                ledCurrentMa = 15.0,
            )
        assertNotNull(lowHeadroom?.warning)
        assertTrue(lowHeadroom!!.warning!!.contains("Small headroom"))

        val insufficient =
            OhmsLawLedEngine.solveLedResistor(
                supplyVoltageV = 3.3,
                ledForwardVoltageV = 2.0,
                ledCurrentMa = 20.0,
                ledCountInSeries = 2,
            )
        assertEquals(0.0, insufficient!!.exactOhms, 1e-6)
        assertEquals("N/A", insufficient.recommendedWattage)
        assertTrue(insufficient.warning!!.contains("must exceed"))

        assertNull(OhmsLawLedEngine.solveLedResistor(5.0, 2.0, 20.0, ledCountInSeries = 0))
        assertNull(OhmsLawLedEngine.solveLedResistor(-5.0, 2.0, 20.0))
    }
}
