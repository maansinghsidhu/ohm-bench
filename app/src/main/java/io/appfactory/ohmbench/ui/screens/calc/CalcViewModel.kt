package io.appfactory.ohmbench.ui.screens.calc

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.data.repository.BenchRepository
import io.appfactory.ohmbench.domain.engine.EngineeringFormat
import io.appfactory.ohmbench.domain.engine.OhmsLawLedEngine
import io.appfactory.ohmbench.domain.engine.PcbBatteryEngine
import io.appfactory.ohmbench.domain.engine.VoltageDividerEngine
import io.appfactory.ohmbench.domain.model.BatteryLifeResult
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.domain.model.LedResistorResult
import io.appfactory.ohmbench.domain.model.OhmsLawResult
import io.appfactory.ohmbench.domain.model.PcbTraceResult
import io.appfactory.ohmbench.domain.model.SeriesParallelResult
import io.appfactory.ohmbench.domain.model.VoltageDividerMatch
import io.appfactory.ohmbench.ui.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CalcTool(val label: String, val isPro: Boolean) {
    OHMS_LAW("Ohm's Law", false),
    SERIES_PARALLEL("Series/Parallel", false),
    LED_RESISTOR("LED", false),
    VOLTAGE_DIVIDER("Divider", true),
    PCB_BATTERY("PCB & Battery", true),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                OHMS_LAW -> R.string.calc_tool_ohms_law
                SERIES_PARALLEL -> R.string.calc_tool_series_parallel
                LED_RESISTOR -> R.string.calc_tool_led
                VOLTAGE_DIVIDER -> R.string.calc_tool_divider
                PCB_BATTERY -> R.string.calc_tool_pcb_battery
            }
}

data class CalcUiState(
    val activeTool: CalcTool = CalcTool.OHMS_LAW,
    val voltageInput: String = "5",
    val currentMaInput: String = "20",
    val resistanceInput: String = "",
    val powerInput: String = "",
    val ohmsResult: OhmsLawResult? = OhmsLawLedEngine.solveOhmsLaw(voltageV = 5.0, currentA = 0.02),
    val spValuesInput: String = "1000, 1000",
    val spCapacitorMode: Boolean = false,
    val spResult: SeriesParallelResult? = OhmsLawLedEngine.solveSeriesParallel(listOf(1000.0, 1000.0), false),
    val ledSupplyInput: String = "5",
    val ledForwardInput: String = "2.0",
    val ledCurrentMaInput: String = "20",
    val ledCountInput: String = "1",
    val ledResult: LedResistorResult? = OhmsLawLedEngine.solveLedResistor(5.0, 2.0, 20.0, 1),
    val divVinInput: String = "5.0",
    val divVoutInput: String = "3.3",
    val divSeries: ESeries = ESeries.E24,
    val divMatches: List<VoltageDividerMatch> = VoltageDividerEngine.findOptimalPairs(5.0, 3.3, ESeries.E24),
    val pcbCurrentInput: String = "1.5",
    val pcbTempRiseInput: String = "10",
    val pcbCopperOzInput: String = "1.0",
    val pcbResult: PcbTraceResult? = PcbBatteryEngine.solvePcbTrace(1.5, 10.0, 1.0),
    val battCapInput: String = "2000",
    val battActiveMaInput: String = "45",
    val battSleepMaInput: String = "0.5",
    val battDutyInput: String = "20",
    val battResult: BatteryLifeResult? = PcbBatteryEngine.solveBatteryLife(2000.0, 45.0, 0.5, 20.0),
    val savedBanner: UiText? = null,
)

class CalcViewModel(private val benchRepository: BenchRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CalcUiState())
    val uiState: StateFlow<CalcUiState> = _uiState.asStateFlow()

    fun selectTool(tool: CalcTool) {
        _uiState.update { it.copy(activeTool = tool, savedBanner = null) }
    }

    fun updateOhmsInputs(v: String, iMa: String, r: String, p: String) {
        val solved =
            OhmsLawLedEngine.solveOhmsLaw(
                voltageV = v.toDoubleOrNull(),
                currentA = iMa.toDoubleOrNull()?.div(1000.0),
                resistanceOhms = EngineeringFormat.parseResistanceInput(r),
                powerW = p.toDoubleOrNull(),
            )
        _uiState.update {
            it.copy(
                voltageInput = v,
                currentMaInput = iMa,
                resistanceInput = r,
                powerInput = p,
                ohmsResult = solved,
                savedBanner = null,
            )
        }
    }

    fun updateSeriesParallel(rawValues: String, capacitorMode: Boolean) {
        val parsed =
            rawValues
                .split(",", " ", ";")
                .mapNotNull { it.trim().toDoubleOrNull() }
                .filter { it > 0.0 }
        val res = OhmsLawLedEngine.solveSeriesParallel(parsed, capacitorMode)
        _uiState.update {
            it.copy(
                spValuesInput = rawValues,
                spCapacitorMode = capacitorMode,
                spResult = res,
                savedBanner = null,
            )
        }
    }

    fun updateLedInputs(supply: String, forward: String, currentMa: String, count: String) {
        val res =
            OhmsLawLedEngine.solveLedResistor(
                supplyVoltageV = supply.toDoubleOrNull() ?: 0.0,
                ledForwardVoltageV = forward.toDoubleOrNull() ?: 0.0,
                ledCurrentMa = currentMa.toDoubleOrNull() ?: 0.0,
                ledCountInSeries = count.toIntOrNull() ?: 1,
            )
        _uiState.update {
            it.copy(
                ledSupplyInput = supply,
                ledForwardInput = forward,
                ledCurrentMaInput = currentMa,
                ledCountInput = count,
                ledResult = res,
                savedBanner = null,
            )
        }
    }

    fun updateDividerInputs(vin: String, vout: String, series: ESeries) {
        val matches =
            VoltageDividerEngine.findOptimalPairs(
                vin = vin.toDoubleOrNull() ?: 0.0,
                targetVout = vout.toDoubleOrNull() ?: 0.0,
                series = series,
            )
        _uiState.update {
            it.copy(
                divVinInput = vin,
                divVoutInput = vout,
                divSeries = series,
                divMatches = matches,
                savedBanner = null,
            )
        }
    }

    fun updatePcbInputs(currentA: String, tempRiseC: String, copperOz: String) {
        val res =
            PcbBatteryEngine.solvePcbTrace(
                currentAmps = currentA.toDoubleOrNull() ?: 0.0,
                tempRiseC = tempRiseC.toDoubleOrNull() ?: 0.0,
                copperWeightOz = copperOz.toDoubleOrNull() ?: 0.0,
            )
        _uiState.update {
            it.copy(
                pcbCurrentInput = currentA,
                pcbTempRiseInput = tempRiseC,
                pcbCopperOzInput = copperOz,
                pcbResult = res,
                savedBanner = null,
            )
        }
    }

    fun updateBatteryInputs(capMah: String, activeMa: String, sleepMa: String, dutyPct: String) {
        val res =
            PcbBatteryEngine.solveBatteryLife(
                capacityMah = capMah.toDoubleOrNull() ?: 0.0,
                activeCurrentMa = activeMa.toDoubleOrNull() ?: 0.0,
                sleepCurrentMa = sleepMa.toDoubleOrNull() ?: 0.0,
                activeDutyPercent = dutyPct.toDoubleOrNull() ?: 100.0,
            )
        _uiState.update {
            it.copy(
                battCapInput = capMah,
                battActiveMaInput = activeMa,
                battSleepMaInput = sleepMa,
                battDutyInput = dutyPct,
                battResult = res,
                savedBanner = null,
            )
        }
    }

    fun saveActiveCalculation() {
        val state = _uiState.value
        val entry =
            when (state.activeTool) {
                CalcTool.OHMS_LAW ->
                    state.ohmsResult?.let {
                        Triple(
                            "Ohm's Law",
                            "${EngineeringFormat.formatVoltage(it.voltageV)} / " +
                                "${EngineeringFormat.formatCurrent(it.currentA)}",
                            "R=${EngineeringFormat.formatResistance(it.resistanceOhms)} • " +
                                "P=${EngineeringFormat.formatPower(it.powerW)}",
                        )
                    }
                CalcTool.LED_RESISTOR ->
                    state.ledResult?.let {
                        Triple(
                            "LED",
                            "LED R = ${EngineeringFormat.formatResistance(it.nearestE24Ohms)} (E24)",
                            "Actual ${EngineeringFormat.trimNumber(it.actualCurrentMa)} mA • ${it.recommendedWattage}",
                        )
                    }
                CalcTool.VOLTAGE_DIVIDER ->
                    state.divMatches.firstOrNull()?.let {
                        Triple(
                            "Divider",
                            "${state.divVinInput}V -> ${EngineeringFormat.formatVoltage(it.actualVout)}",
                            "R1=${EngineeringFormat.formatResistance(it.r1Ohms)}, " +
                                "R2=${EngineeringFormat.formatResistance(it.r2Ohms)}",
                        )
                    }
                CalcTool.SERIES_PARALLEL ->
                    state.spResult?.let {
                        val fmt: (Double) -> String =
                            if (it.isCapacitorMode) {
                                { v -> EngineeringFormat.formatCapacitance(v * 1e-6) }
                            } else {
                                { v -> EngineeringFormat.formatResistance(v) }
                            }
                        Triple(
                            if (it.isCapacitorMode) "Capacitors" else "Resistors",
                            "S=${fmt(it.seriesValue)} | P=${fmt(it.parallelValue)}",
                            "Values: ${state.spValuesInput}",
                        )
                    }
                CalcTool.PCB_BATTERY ->
                    state.pcbResult?.let { pcb ->
                        Triple(
                            "PCB Trace",
                            "${state.pcbCurrentInput}A -> ${EngineeringFormat.trimNumber(pcb.externalWidthMil)} mil",
                            "Internal ${EngineeringFormat.trimNumber(pcb.internalWidthMil)} mil • " +
                                "Via ${EngineeringFormat.trimNumber(pcb.viaCurrentCapacityA)} A",
                        )
                    }
            } ?: return

        viewModelScope.launch {
            benchRepository.saveCalculation(
                category = entry.first,
                title = entry.second,
                summary = entry.third,
            )
            _uiState.update { it.copy(savedBanner = UiText.Resource(R.string.calc_saved_banner, entry.first)) }
        }
    }

    fun saveBatteryRuntimeToBench() {
        val res = _uiState.value.battResult ?: return
        val hours = "${EngineeringFormat.trimNumber(res.estimatedHours)} h"
        val days = "${EngineeringFormat.trimNumber(res.estimatedDays)} d"
        viewModelScope.launch {
            benchRepository.saveCalculation(
                category = "Battery",
                title = "${_uiState.value.battCapInput} mAh -> $hours ($days)",
                summary =
                "Active ${_uiState.value.battActiveMaInput} mA • Sleep ${_uiState.value.battSleepMaInput} mA • " +
                    "${_uiState.value.battDutyInput}% duty",
            )
            _uiState.update { it.copy(savedBanner = UiText.Resource(R.string.calc_saved_battery_banner)) }
        }
    }
}
