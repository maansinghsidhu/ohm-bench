package io.appfactory.ohmbench.ui.screens.calc

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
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

class CalcViewModel(
    private val benchRepository: BenchRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(restoreInitialState(savedStateHandle))
    val uiState: StateFlow<CalcUiState> = _uiState.asStateFlow()

    val hasUserSelectedESeries: Boolean
        get() = savedStateHandle.get<Boolean>(KEY_USER_SELECTED_ESERIES) ?: false

    fun selectTool(tool: CalcTool) {
        savedStateHandle[KEY_ACTIVE_TOOL] = tool.name
        _uiState.update { it.copy(activeTool = tool, savedBanner = null) }
    }

    fun applyDefaultESeries(series: ESeries) {
        if (!hasUserSelectedESeries && _uiState.value.divSeries != series) {
            val state = _uiState.value
            val matches =
                VoltageDividerEngine.findOptimalPairs(
                    vin = state.divVinInput.toDoubleOrNull() ?: 0.0,
                    targetVout = state.divVoutInput.toDoubleOrNull() ?: 0.0,
                    series = series,
                )
            savedStateHandle[KEY_DIV_SERIES] = series.name
            _uiState.update { it.copy(divSeries = series, divMatches = matches) }
        }
    }

    fun updateOhmsInputs(v: String, iMa: String, r: String, p: String) {
        savedStateHandle[KEY_VOLTAGE] = v
        savedStateHandle[KEY_CURRENT_MA] = iMa
        savedStateHandle[KEY_RESISTANCE] = r
        savedStateHandle[KEY_POWER] = p
        val solved = solveOhms(v, iMa, r, p)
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
        savedStateHandle[KEY_SP_VALUES] = rawValues
        savedStateHandle[KEY_SP_CAP_MODE] = capacitorMode
        val res = solveSeriesParallel(rawValues, capacitorMode)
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
        savedStateHandle[KEY_LED_SUPPLY] = supply
        savedStateHandle[KEY_LED_FORWARD] = forward
        savedStateHandle[KEY_LED_CURRENT_MA] = currentMa
        savedStateHandle[KEY_LED_COUNT] = count
        val res = solveLed(supply, forward, currentMa, count)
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
        savedStateHandle[KEY_USER_SELECTED_ESERIES] = true
        savedStateHandle[KEY_DIV_VIN] = vin
        savedStateHandle[KEY_DIV_VOUT] = vout
        savedStateHandle[KEY_DIV_SERIES] = series.name
        val matches = solveDivider(vin, vout, series)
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
        savedStateHandle[KEY_PCB_CURRENT] = currentA
        savedStateHandle[KEY_PCB_TEMP_RISE] = tempRiseC
        savedStateHandle[KEY_PCB_COPPER_OZ] = copperOz
        val res = solvePcb(currentA, tempRiseC, copperOz)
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
        savedStateHandle[KEY_BATT_CAP] = capMah
        savedStateHandle[KEY_BATT_ACTIVE_MA] = activeMa
        savedStateHandle[KEY_BATT_SLEEP_MA] = sleepMa
        savedStateHandle[KEY_BATT_DUTY] = dutyPct
        val res = solveBattery(capMah, activeMa, sleepMa, dutyPct)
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

    private companion object {
        const val KEY_ACTIVE_TOOL = "calc_active_tool"
        const val KEY_VOLTAGE = "calc_voltage"
        const val KEY_CURRENT_MA = "calc_current_ma"
        const val KEY_RESISTANCE = "calc_resistance"
        const val KEY_POWER = "calc_power"
        const val KEY_SP_VALUES = "calc_sp_values"
        const val KEY_SP_CAP_MODE = "calc_sp_cap_mode"
        const val KEY_LED_SUPPLY = "calc_led_supply"
        const val KEY_LED_FORWARD = "calc_led_forward"
        const val KEY_LED_CURRENT_MA = "calc_led_current_ma"
        const val KEY_LED_COUNT = "calc_led_count"
        const val KEY_DIV_VIN = "calc_div_vin"
        const val KEY_DIV_VOUT = "calc_div_vout"
        const val KEY_DIV_SERIES = "calc_div_series"
        const val KEY_USER_SELECTED_ESERIES = "calc_user_selected_eseries"
        const val KEY_PCB_CURRENT = "calc_pcb_current"
        const val KEY_PCB_TEMP_RISE = "calc_pcb_temp_rise"
        const val KEY_PCB_COPPER_OZ = "calc_pcb_copper_oz"
        const val KEY_BATT_CAP = "calc_batt_cap"
        const val KEY_BATT_ACTIVE_MA = "calc_batt_active_ma"
        const val KEY_BATT_SLEEP_MA = "calc_batt_sleep_ma"
        const val KEY_BATT_DUTY = "calc_batt_duty"

        fun solveOhms(v: String, iMa: String, r: String, p: String): OhmsLawResult? = OhmsLawLedEngine.solveOhmsLaw(
            voltageV = v.toDoubleOrNull(),
            currentA = iMa.toDoubleOrNull()?.div(1000.0),
            resistanceOhms = EngineeringFormat.parseResistanceInput(r),
            powerW = p.toDoubleOrNull(),
        )

        fun solveSeriesParallel(rawValues: String, capacitorMode: Boolean): SeriesParallelResult? {
            val parsed =
                rawValues
                    .split(",", " ", ";")
                    .mapNotNull { it.trim().toDoubleOrNull() }
                    .filter { it.isFinite() && it > 0.0 }
            return OhmsLawLedEngine.solveSeriesParallel(parsed, capacitorMode)
        }

        fun solveLed(supply: String, forward: String, currentMa: String, count: String): LedResistorResult? =
            OhmsLawLedEngine.solveLedResistor(
                supplyVoltageV = supply.toDoubleOrNull() ?: 0.0,
                ledForwardVoltageV = forward.toDoubleOrNull() ?: 0.0,
                ledCurrentMa = currentMa.toDoubleOrNull() ?: 0.0,
                ledCountInSeries = count.toIntOrNull() ?: 1,
            )

        fun solveDivider(vin: String, vout: String, series: ESeries): List<VoltageDividerMatch> =
            VoltageDividerEngine.findOptimalPairs(
                vin = vin.toDoubleOrNull() ?: 0.0,
                targetVout = vout.toDoubleOrNull() ?: 0.0,
                series = series,
            )

        fun solvePcb(currentA: String, tempRiseC: String, copperOz: String): PcbTraceResult? =
            PcbBatteryEngine.solvePcbTrace(
                currentAmps = currentA.toDoubleOrNull() ?: 0.0,
                tempRiseC = tempRiseC.toDoubleOrNull() ?: 0.0,
                copperWeightOz = copperOz.toDoubleOrNull() ?: 0.0,
            )

        fun solveBattery(
            capMah: String,
            activeMa: String,
            sleepMa: String,
            dutyPct: String,
        ): BatteryLifeResult? = PcbBatteryEngine.solveBatteryLife(
            capacityMah = capMah.toDoubleOrNull() ?: 0.0,
            activeCurrentMa = activeMa.toDoubleOrNull() ?: 0.0,
            sleepCurrentMa = sleepMa.toDoubleOrNull() ?: 0.0,
            activeDutyPercent = dutyPct.toDoubleOrNull() ?: 100.0,
        )

        fun restoreInitialState(handle: SavedStateHandle): CalcUiState {
            val activeTool =
                handle
                    .get<String>(KEY_ACTIVE_TOOL)
                    ?.let { name -> runCatching { CalcTool.valueOf(name) }.getOrNull() }
                    ?: CalcTool.OHMS_LAW
            val v = handle.get<String>(KEY_VOLTAGE) ?: "5"
            val iMa = handle.get<String>(KEY_CURRENT_MA) ?: "20"
            val r = handle.get<String>(KEY_RESISTANCE) ?: ""
            val p = handle.get<String>(KEY_POWER) ?: ""
            val spValues = handle.get<String>(KEY_SP_VALUES) ?: "1000, 1000"
            val spCap = handle.get<Boolean>(KEY_SP_CAP_MODE) ?: false
            val ledSupply = handle.get<String>(KEY_LED_SUPPLY) ?: "5"
            val ledForward = handle.get<String>(KEY_LED_FORWARD) ?: "2.0"
            val ledCurrent = handle.get<String>(KEY_LED_CURRENT_MA) ?: "20"
            val ledCount = handle.get<String>(KEY_LED_COUNT) ?: "1"
            val divVin = handle.get<String>(KEY_DIV_VIN) ?: "5.0"
            val divVout = handle.get<String>(KEY_DIV_VOUT) ?: "3.3"
            val divSeries =
                handle
                    .get<String>(KEY_DIV_SERIES)
                    ?.let { name -> runCatching { ESeries.valueOf(name) }.getOrNull() }
                    ?: ESeries.E24
            val pcbCur = handle.get<String>(KEY_PCB_CURRENT) ?: "1.5"
            val pcbTemp = handle.get<String>(KEY_PCB_TEMP_RISE) ?: "10"
            val pcbCu = handle.get<String>(KEY_PCB_COPPER_OZ) ?: "1.0"
            val battCap = handle.get<String>(KEY_BATT_CAP) ?: "2000"
            val battActive = handle.get<String>(KEY_BATT_ACTIVE_MA) ?: "45"
            val battSleep = handle.get<String>(KEY_BATT_SLEEP_MA) ?: "0.5"
            val battDuty = handle.get<String>(KEY_BATT_DUTY) ?: "20"

            return CalcUiState(
                activeTool = activeTool,
                voltageInput = v,
                currentMaInput = iMa,
                resistanceInput = r,
                powerInput = p,
                ohmsResult = solveOhms(v, iMa, r, p),
                spValuesInput = spValues,
                spCapacitorMode = spCap,
                spResult = solveSeriesParallel(spValues, spCap),
                ledSupplyInput = ledSupply,
                ledForwardInput = ledForward,
                ledCurrentMaInput = ledCurrent,
                ledCountInput = ledCount,
                ledResult = solveLed(ledSupply, ledForward, ledCurrent, ledCount),
                divVinInput = divVin,
                divVoutInput = divVout,
                divSeries = divSeries,
                divMatches = solveDivider(divVin, divVout, divSeries),
                pcbCurrentInput = pcbCur,
                pcbTempRiseInput = pcbTemp,
                pcbCopperOzInput = pcbCu,
                pcbResult = solvePcb(pcbCur, pcbTemp, pcbCu),
                battCapInput = battCap,
                battActiveMaInput = battActive,
                battSleepMaInput = battSleep,
                battDutyInput = battDuty,
                battResult = solveBattery(battCap, battActive, battSleep, battDuty),
            )
        }
    }
}
