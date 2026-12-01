package io.appfactory.ohmbench

import io.appfactory.ohmbench.data.export.BomExporter
import io.appfactory.ohmbench.data.local.db.BomItemEntity
import io.appfactory.ohmbench.domain.engine.CircuitAdvisorEngine
import io.appfactory.ohmbench.domain.engine.FilterTimerEngine
import io.appfactory.ohmbench.domain.engine.PcbBatteryEngine
import io.appfactory.ohmbench.domain.engine.VoltageDividerEngine
import io.appfactory.ohmbench.domain.model.AdvisorRequest
import io.appfactory.ohmbench.domain.model.AdvisorSource
import io.appfactory.ohmbench.domain.model.AdvisorTopic
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.domain.model.FilterTopology
import io.appfactory.ohmbench.domain.model.Timer555Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.sqrt

class ProEnginesTest {
    @Test
    fun voltageDivider_findsSortedPairsWithinErrorLimit() {
        val matches =
            VoltageDividerEngine.findOptimalPairs(
                vin = 5.0,
                targetVout = 3.3,
                series = ESeries.E24,
                maxErrorPercent = 2.0,
                limit = 5,
            )

        assertTrue(matches.isNotEmpty())
        assertTrue(matches.size <= 5)
        assertTrue(matches.all { it.errorPercent <= 2.0 && it.quiescentCurrentA > 0.0 })
        for (i in 0 until matches.lastIndex) {
            assertTrue(matches[i].errorPercent <= matches[i + 1].errorPercent)
        }
    }

    @Test
    fun voltageDivider_invalidInputs_returnEmpty() {
        assertTrue(VoltageDividerEngine.findOptimalPairs(vin = 5.0, targetVout = 5.0).isEmpty())
        assertTrue(VoltageDividerEngine.findOptimalPairs(vin = 5.0, targetVout = 6.0).isEmpty())
        assertTrue(VoltageDividerEngine.findOptimalPairs(vin = 0.0, targetVout = 1.0).isEmpty())
        assertTrue(VoltageDividerEngine.findOptimalPairs(vin = 5.0, targetVout = Double.NaN).isEmpty())
    }

    @Test
    fun solve555Timer_astableAndMonostable_computeTimingAndSamples() {
        val astable =
            FilterTimerEngine.solve555Timer(
                mode = Timer555Mode.ASTABLE,
                r1Ohms = 10_000.0,
                r2Ohms = 10_000.0,
                capacitanceFarads = 10e-6,
            )
        assertNotNull(astable)
        val expectedHigh = ln(2.0) * 20_000.0 * 10e-6
        val expectedLow = ln(2.0) * 10_000.0 * 10e-6
        assertEquals(expectedHigh, astable!!.highTimeSec, 1e-6)
        assertEquals(expectedLow, astable.lowTimeSec, 1e-6)
        assertEquals(1.0 / (expectedHigh + expectedLow), astable.frequencyHz, 1e-6)
        assertEquals((2.0 / 3.0) * 100.0, astable.dutyCyclePercent, 1e-4)
        assertEquals(120, astable.samples.size)

        val monostable =
            FilterTimerEngine.solve555Timer(
                mode = Timer555Mode.MONOSTABLE,
                r1Ohms = 10_000.0,
                r2Ohms = 0.0,
                capacitanceFarads = 100e-6,
            )
        assertNotNull(monostable)
        assertEquals(1.1, monostable!!.highTimeSec, 1e-6)
        assertEquals(50.0, monostable.dutyCyclePercent, 1e-6)
        assertEquals(120, monostable.samples.size)

        assertNull(FilterTimerEngine.solve555Timer(Timer555Mode.ASTABLE, 10_000.0, 0.0, 10e-6))
    }

    @Test
    fun solveFilter_allFourTopologies_computeCutoffAndBodeCurve() {
        val rcLow = FilterTimerEngine.solveFilter(FilterTopology.RC_LOW_PASS, 1_000.0, 1e-6)!!
        val expectedRcCutoff = 1.0 / (2.0 * PI * 1_000.0 * 1e-6)
        assertEquals(expectedRcCutoff, rcLow.cutoffHz, 1e-6)
        assertEquals(41, rcLow.bodePoints.size)
        assertTrue(rcLow.bodePoints.first().gainDb > rcLow.bodePoints.last().gainDb)

        val rcHigh = FilterTimerEngine.solveFilter(FilterTopology.RC_HIGH_PASS, 1_000.0, 1e-6)!!
        assertEquals(expectedRcCutoff, rcHigh.cutoffHz, 1e-6)
        assertTrue(rcHigh.bodePoints.first().gainDb < rcHigh.bodePoints.last().gainDb)

        val rlLow = FilterTimerEngine.solveFilter(FilterTopology.RL_LOW_PASS, 100.0, 0.0, 10e-3)!!
        assertEquals(100.0 / (2.0 * PI * 10e-3), rlLow.cutoffHz, 1e-6)

        val lc = FilterTimerEngine.solveFilter(FilterTopology.LC_RESONANT, 0.0, 1e-6, 10e-3)!!
        assertEquals(1.0 / (2.0 * PI * sqrt(10e-3 * 1e-6)), lc.cutoffHz, 1e-6)
        assertTrue(lc.bodePoints[20].gainDb > 0.0)

        assertNull(FilterTimerEngine.solveFilter(FilterTopology.RC_LOW_PASS, 0.0, 1e-6))
    }

    @Test
    fun pcbAndBatteryEngines_computeIpc2221AndRuntime() {
        val pcb = PcbBatteryEngine.solvePcbTrace(currentAmps = 2.0, tempRiseC = 10.0, copperWeightOz = 1.0)
        assertNotNull(pcb)
        assertTrue(pcb!!.internalWidthMil > pcb.externalWidthMil)
        assertEquals(pcb.externalWidthMil * 0.0254, pcb.externalWidthMm, 1e-6)
        assertTrue(pcb.viaCurrentCapacityA > 0.0)
        assertNull(PcbBatteryEngine.solvePcbTrace(currentAmps = 0.0))

        val battery =
            PcbBatteryEngine.solveBatteryLife(
                capacityMah = 2_000.0,
                activeCurrentMa = 100.0,
                sleepCurrentMa = 1.0,
                activeDutyPercent = 10.0,
                efficiencyFactor = 0.85,
            )
        assertNotNull(battery)
        assertEquals(1_700.0, battery!!.effectiveCapacityMah, 1e-6)
        assertEquals(1_700.0 / 10.9, battery.estimatedHours, 1e-6)
        assertEquals(battery.estimatedHours / 24.0, battery.estimatedDays, 1e-6)
        assertNull(PcbBatteryEngine.solveBatteryLife(capacityMah = -100.0, activeCurrentMa = 50.0))
    }

    @Test
    fun circuitAdvisor_allFourTopics_returnActionableGuidance() {
        val sub =
            CircuitAdvisorEngine.analyze(
                AdvisorRequest(AdvisorTopic.RESISTOR_SUBSTITUTION, "Op-amp gain", "5k"),
                AdvisorSource.OFFLINE_HEURISTIC,
            )
        assertTrue(sub.recommendations.size >= 4)
        assertEquals(AdvisorSource.OFFLINE_HEURISTIC, sub.source)

        val thermal =
            CircuitAdvisorEngine.analyze(
                AdvisorRequest(AdvisorTopic.THERMAL_DERATING, "Shunt", "10", supplyVoltageV = 5.0, currentMa = 500.0),
                AdvisorSource.LOCAL_PREVIEW,
            )
        assertTrue(thermal.cautions.any { it.contains("1/4 W") })
        assertEquals(AdvisorSource.LOCAL_PREVIEW, thermal.source)

        val timer =
            CircuitAdvisorEngine.analyze(
                AdvisorRequest(AdvisorTopic.TIMER_AND_FILTER, "NE555 clock", "1 kHz"),
            )
        assertTrue(timer.summary.contains("NE555 clock"))
        assertEquals(4, timer.recommendations.size)

        val pcb =
            CircuitAdvisorEngine.analyze(
                AdvisorRequest(AdvisorTopic.PCB_AND_POWER, "Motor rail", "2A", currentMa = 2_000.0),
            )
        assertTrue(pcb.summary.contains("IPC-2221"))
        assertEquals(3, pcb.recommendations.size)
    }

    @Test
    fun bomExporter_toCsv_formatsHeaderAndEscapesSpecialChars() {
        val items =
            listOf(
                BomItemEntity(
                    id = 1L,
                    projectName = "Bench, \"v1\"",
                    referenceDesignator = "R1",
                    componentValue = "4.7 kΩ",
                    packageType = "0805",
                    quantity = 2,
                    notes = "Pull-up\n1%",
                    createdAtEpochMs = 1_700_000_000_000L,
                ),
            )
        val csv = BomExporter.toCsv(items).replace("\r\n", "\n")
        val expected =
            "Project,RefDes,Value,Package,Qty,Notes\n" +
                "\"Bench, \"\"v1\"\"\",R1,4.7 kΩ,0805,2,\"Pull-up\n1%\"\n"
        assertEquals(expected, csv)
    }
}
