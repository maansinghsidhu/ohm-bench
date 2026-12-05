package io.appfactory.ohmbench

import io.appfactory.ohmbench.data.export.BomExporter
import io.appfactory.ohmbench.data.local.db.BomItemEntity
import io.appfactory.ohmbench.domain.engine.FilterTimerEngine
import io.appfactory.ohmbench.domain.engine.OhmsLawLedEngine
import io.appfactory.ohmbench.domain.engine.SmdResistorEngine
import io.appfactory.ohmbench.domain.model.FilterTopology
import io.appfactory.ohmbench.domain.model.Timer555Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class P0EngineAndExportTest {
    @Test
    fun filterTimerEngine_extremeAndNonFiniteInputs_neverProduceNaNOrInfinity() {
        val extremeLcCases =
            listOf(
                Double.NaN to 1e-6,
                1e-3 to Double.POSITIVE_INFINITY,
                1e308 to 1e308,
                1e-308 to 1e-308,
                1e-200 to 1e-200,
                1e200 to 1e200,
            )
        for ((inductance, capacitance) in extremeLcCases) {
            val result =
                FilterTimerEngine.solveFilter(
                    topology = FilterTopology.LC_RESONANT,
                    resistanceOhms = 0.0,
                    capacitanceFarads = capacitance,
                    inductanceHenries = inductance,
                )
            if (result != null) {
                assertTrue(result.cutoffHz.isFinite() && result.cutoffHz > 0.0)
                assertTrue(result.timeConstantSec.isFinite() && result.timeConstantSec > 0.0)
                assertTrue(
                    result.bodePoints.all {
                        it.frequencyHz.isFinite() && it.gainDb.isFinite() && it.phaseDeg.isFinite()
                    },
                )
            }
        }

        assertNull(FilterTimerEngine.solveFilter(FilterTopology.RC_LOW_PASS, Double.NaN, 1e-6))
        assertNull(FilterTimerEngine.solveFilter(FilterTopology.RL_LOW_PASS, Double.POSITIVE_INFINITY, 0.0, 1e-3))
        assertNull(FilterTimerEngine.solve555Timer(Timer555Mode.ASTABLE, Double.NaN, 1e3, 1e-6))
        assertNull(FilterTimerEngine.solve555Timer(Timer555Mode.MONOSTABLE, Double.MAX_VALUE, 0.0, Double.MAX_VALUE))
    }

    @Test
    fun ohmsLawLedEngine_extremeAndNonFiniteInputs_returnNullOrFinite() {
        assertNull(OhmsLawLedEngine.solveOhmsLaw(voltageV = Double.MAX_VALUE, currentA = Double.MAX_VALUE))
        assertNull(OhmsLawLedEngine.solveOhmsLaw(voltageV = 1e250, resistanceOhms = 1e-250))
        assertNull(OhmsLawLedEngine.solveOhmsLaw(voltageV = Double.POSITIVE_INFINITY, resistanceOhms = 10.0))

        assertNull(
            OhmsLawLedEngine.solveSeriesParallel(
                listOf(Double.MAX_VALUE, Double.MAX_VALUE),
                isCapacitorMode = false,
            ),
        )
        assertNull(OhmsLawLedEngine.solveSeriesParallel(listOf(1e-320, 1e-320), isCapacitorMode = false))

        assertNull(
            OhmsLawLedEngine.solveLedResistor(
                supplyVoltageV = 12.0,
                ledForwardVoltageV = Double.MAX_VALUE,
                ledCurrentMa = 20.0,
                ledCountInSeries = 2,
            ),
        )
        assertNull(
            OhmsLawLedEngine.solveLedResistor(
                supplyVoltageV = Double.MAX_VALUE,
                ledForwardVoltageV = 2.0,
                ledCurrentMa = 1e-300,
                ledCountInSeries = 1,
            ),
        )

        assertEquals("N/A", OhmsLawLedEngine.recommendResistorWattage(Double.NaN))
        assertEquals("N/A", OhmsLawLedEngine.recommendResistorWattage(Double.POSITIVE_INFINITY))
        assertEquals("N/A", OhmsLawLedEngine.recommendResistorWattage(-0.5))
    }

    @Test
    fun smdResistorEngine_extremeRNotation_returnsNullInsteadOfInfinity() {
        assertNull(SmdResistorEngine.decode("${"9".repeat(310)}M"))
        assertNull(SmdResistorEngine.decode("${"9".repeat(308)}K"))
        assertNull(SmdResistorEngine.decode("1R${"9".repeat(400)}"))

        val valid = SmdResistorEngine.decode("4R7")
        assertNotNull(valid)
        assertTrue(valid!!.ohms.isFinite())
        assertEquals(4.7, valid.ohms, 1e-6)
    }

    @Test
    fun bomExporter_toCsv_neutralizesFormulaInjectionAndQuotesCarriageReturns() {
        val items =
            listOf(
                BomItemEntity(
                    id = 1L,
                    projectName = "=CMD()|'/C calc'!A0",
                    referenceDesignator = "+R1",
                    componentValue = "-10k",
                    packageType = "@SUM(A1)",
                    quantity = 2,
                    notes = "Line1\rLine2",
                    createdAtEpochMs = 1_700_000_000_000L,
                ),
                BomItemEntity(
                    id = 2L,
                    projectName = " =HYPERLINK(\"http://evil\")",
                    referenceDesignator = "\t=1",
                    componentValue = "4.7 kΩ",
                    packageType = "0805",
                    quantity = 1,
                    notes = "\r=EVIL()",
                    createdAtEpochMs = 1_700_000_000_001L,
                ),
            )
        val csv = BomExporter.toCsv(items)
        val lines = csv.split("\n").filter { it.isNotEmpty() }

        assertEquals("Project,RefDes,Value,Package,Qty,Notes", lines[0].trimEnd('\r'))
        assertTrue(csv.contains("'=CMD()|'/C calc'!A0"))
        assertTrue(csv.contains("'+R1,'-10k,'@SUM(A1),2,\"Line1\rLine2\""))
        assertTrue(csv.contains("\"' =HYPERLINK(\"\"http://evil\"\")\""))
        assertTrue(csv.contains("'\t=1"))
        assertTrue(csv.contains("\"'\r=EVIL()\""))
        assertFalse(lines[1].startsWith("="))
    }
}
