package io.appfactory.ohmbench.ui.screens.lab

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.data.repository.BenchRepository
import io.appfactory.ohmbench.domain.engine.EngineeringFormat
import io.appfactory.ohmbench.domain.engine.FilterTimerEngine
import io.appfactory.ohmbench.domain.model.AdvisorRequest
import io.appfactory.ohmbench.domain.model.AdvisorResponse
import io.appfactory.ohmbench.domain.model.AdvisorTopic
import io.appfactory.ohmbench.domain.model.FilterResult
import io.appfactory.ohmbench.domain.model.FilterTopology
import io.appfactory.ohmbench.domain.model.Timer555Mode
import io.appfactory.ohmbench.domain.model.Timer555Result
import io.appfactory.ohmbench.platform.AiAdvisorRepository
import io.appfactory.ohmbench.ui.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LabTab(val label: String, val isPro: Boolean) {
    PINOUTS("Pinouts", false),
    SIMULATOR("555 & Filters", true),
    AI_ADVISOR("AI Advisor", true),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                PINOUTS -> R.string.lab_tab_pinouts
                SIMULATOR -> R.string.lab_tab_simulator
                AI_ADVISOR -> R.string.lab_tab_ai_advisor
            }
}

data class LabUiState(
    val activeTab: LabTab = LabTab.PINOUTS,
    val pinoutQuery: String = "",
    val timerMode: Timer555Mode = Timer555Mode.ASTABLE,
    val timerR1Input: String = "10k",
    val timerR2Input: String = "47k",
    val timerCapUfInput: String = "10",
    val timerResult: Timer555Result? = FilterTimerEngine.solve555Timer(Timer555Mode.ASTABLE, 10_000.0, 47_000.0, 10e-6),
    val filterTopology: FilterTopology = FilterTopology.RC_LOW_PASS,
    val filterRInput: String = "10k",
    val filterCapNfInput: String = "100",
    val filterIndMhInput: String = "10",
    val filterResult: FilterResult? =
        FilterTimerEngine.solveFilter(FilterTopology.RC_LOW_PASS, 10_000.0, 100e-9, 10e-3),
    val advisorTopic: AdvisorTopic = AdvisorTopic.RESISTOR_SUBSTITUTION,
    val advisorTargetValue: String = "3.75k",
    val advisorContext: String = "Feedback divider on 5V rail",
    val advisorSupplyV: String = "5.0",
    val advisorCurrentMa: String = "25",
    val advisorLoading: Boolean = false,
    val advisorResponse: AdvisorResponse? = null,
    val savedBanner: UiText? = null,
)

class LabViewModel(
    private val aiAdvisorRepository: AiAdvisorRepository,
    private val benchRepository: BenchRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(restoreInitialState(savedStateHandle))
    val uiState: StateFlow<LabUiState> = _uiState.asStateFlow()

    val isCloudAiConfigured: Boolean
        get() = aiAdvisorRepository.isCloudAiConfigured

    fun selectTab(tab: LabTab) {
        savedStateHandle[KEY_ACTIVE_TAB] = tab.name
        _uiState.update { it.copy(activeTab = tab, savedBanner = null) }
    }

    fun updatePinoutQuery(query: String) {
        savedStateHandle[KEY_PINOUT_QUERY] = query
        _uiState.update { it.copy(pinoutQuery = query) }
    }

    fun updateTimer(mode: Timer555Mode, r1: String, r2: String, capUf: String) {
        savedStateHandle[KEY_TIMER_MODE] = mode.name
        savedStateHandle[KEY_TIMER_R1] = r1
        savedStateHandle[KEY_TIMER_R2] = r2
        savedStateHandle[KEY_TIMER_CAP] = capUf
        val res = solveTimer(mode, r1, r2, capUf)
        _uiState.update {
            it.copy(
                timerMode = mode,
                timerR1Input = r1,
                timerR2Input = r2,
                timerCapUfInput = capUf,
                timerResult = res,
                savedBanner = null,
            )
        }
    }

    fun updateFilter(topology: FilterTopology, r: String, capNf: String, indMh: String) {
        savedStateHandle[KEY_FILTER_TOPOLOGY] = topology.name
        savedStateHandle[KEY_FILTER_R] = r
        savedStateHandle[KEY_FILTER_CAP] = capNf
        savedStateHandle[KEY_FILTER_IND] = indMh
        val res = solveFilter(topology, r, capNf, indMh)
        _uiState.update {
            it.copy(
                filterTopology = topology,
                filterRInput = r,
                filterCapNfInput = capNf,
                filterIndMhInput = indMh,
                filterResult = res,
                savedBanner = null,
            )
        }
    }

    fun saveTimerToBench() {
        val res = _uiState.value.timerResult ?: return
        viewModelScope.launch {
            benchRepository.saveCalculation(
                category = "555 Timer",
                title = "${res.mode.label}: ${EngineeringFormat.formatFrequency(res.frequencyHz)}",
                summary =
                "Duty ${EngineeringFormat.formatPercent(res.dutyCyclePercent)} • " +
                    "T=${EngineeringFormat.formatTime(res.periodSec)}",
            )
            _uiState.update { it.copy(savedBanner = UiText.Resource(R.string.lab_saved_timer_banner)) }
        }
    }

    fun saveFilterToBench() {
        val res = _uiState.value.filterResult ?: return
        viewModelScope.launch {
            benchRepository.saveCalculation(
                category = "Filter",
                title = "${res.topology.label}: fc=${EngineeringFormat.formatFrequency(res.cutoffHz)}",
                summary = "Tau=${EngineeringFormat.formatTime(res.timeConstantSec)}",
            )
            _uiState.update { it.copy(savedBanner = UiText.Resource(R.string.lab_saved_filter_banner)) }
        }
    }

    fun updateAdvisorInputs(
        topic: AdvisorTopic,
        targetValue: String,
        context: String,
        supplyV: String,
        currentMa: String,
    ) {
        savedStateHandle[KEY_ADVISOR_TOPIC] = topic.name
        savedStateHandle[KEY_ADVISOR_TARGET] = targetValue
        savedStateHandle[KEY_ADVISOR_CONTEXT] = context
        savedStateHandle[KEY_ADVISOR_SUPPLY] = supplyV
        savedStateHandle[KEY_ADVISOR_CURRENT] = currentMa
        _uiState.update {
            it.copy(
                advisorTopic = topic,
                advisorTargetValue = targetValue,
                advisorContext = context,
                advisorSupplyV = supplyV,
                advisorCurrentMa = currentMa,
            )
        }
    }

    fun runAdvisor() {
        val state = _uiState.value
        val request =
            AdvisorRequest(
                topic = state.advisorTopic,
                circuitContext = state.advisorContext,
                targetValue = state.advisorTargetValue,
                supplyVoltageV = state.advisorSupplyV.toDoubleOrNull(),
                currentMa = state.advisorCurrentMa.toDoubleOrNull(),
            )
        _uiState.update { it.copy(advisorLoading = true) }
        viewModelScope.launch {
            @Suppress("TooGenericExceptionCaught")
            try {
                val response = aiAdvisorRepository.getAdvice(request)
                _uiState.update { it.copy(advisorResponse = response) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep UI responsive and reset loading indicator below.
            } finally {
                _uiState.update { it.copy(advisorLoading = false) }
            }
        }
    }

    private companion object {
        const val KEY_ACTIVE_TAB = "lab_active_tab"
        const val KEY_PINOUT_QUERY = "lab_pinout_query"
        const val KEY_TIMER_MODE = "lab_timer_mode"
        const val KEY_TIMER_R1 = "lab_timer_r1"
        const val KEY_TIMER_R2 = "lab_timer_r2"
        const val KEY_TIMER_CAP = "lab_timer_cap"
        const val KEY_FILTER_TOPOLOGY = "lab_filter_topology"
        const val KEY_FILTER_R = "lab_filter_r"
        const val KEY_FILTER_CAP = "lab_filter_cap"
        const val KEY_FILTER_IND = "lab_filter_ind"
        const val KEY_ADVISOR_TOPIC = "lab_advisor_topic"
        const val KEY_ADVISOR_TARGET = "lab_advisor_target"
        const val KEY_ADVISOR_CONTEXT = "lab_advisor_context"
        const val KEY_ADVISOR_SUPPLY = "lab_advisor_supply"
        const val KEY_ADVISOR_CURRENT = "lab_advisor_current"

        fun solveTimer(mode: Timer555Mode, r1: String, r2: String, capUf: String): Timer555Result? {
            val r1Ohms = EngineeringFormat.parseResistanceInput(r1) ?: 0.0
            val r2Ohms = EngineeringFormat.parseResistanceInput(r2) ?: 0.0
            val capFarads = (capUf.toDoubleOrNull() ?: 0.0) * 1e-6
            return FilterTimerEngine.solve555Timer(mode, r1Ohms, r2Ohms, capFarads)
        }

        fun solveFilter(topology: FilterTopology, r: String, capNf: String, indMh: String): FilterResult? {
            val rOhms = EngineeringFormat.parseResistanceInput(r) ?: 0.0
            val cFarads = (capNf.toDoubleOrNull() ?: 0.0) * 1e-9
            val lHenries = (indMh.toDoubleOrNull() ?: 0.0) * 1e-3
            return FilterTimerEngine.solveFilter(topology, rOhms, cFarads, lHenries)
        }

        fun restoreInitialState(handle: SavedStateHandle): LabUiState {
            val activeTab =
                handle
                    .get<String>(KEY_ACTIVE_TAB)
                    ?.let { name -> runCatching { LabTab.valueOf(name) }.getOrNull() }
                    ?: LabTab.PINOUTS
            val pinoutQuery = handle.get<String>(KEY_PINOUT_QUERY) ?: ""
            val timerMode =
                handle
                    .get<String>(KEY_TIMER_MODE)
                    ?.let { name -> runCatching { Timer555Mode.valueOf(name) }.getOrNull() }
                    ?: Timer555Mode.ASTABLE
            val timerR1 = handle.get<String>(KEY_TIMER_R1) ?: "10k"
            val timerR2 = handle.get<String>(KEY_TIMER_R2) ?: "47k"
            val timerCap = handle.get<String>(KEY_TIMER_CAP) ?: "10"
            val filterTopology =
                handle
                    .get<String>(KEY_FILTER_TOPOLOGY)
                    ?.let { name -> runCatching { FilterTopology.valueOf(name) }.getOrNull() }
                    ?: FilterTopology.RC_LOW_PASS
            val filterR = handle.get<String>(KEY_FILTER_R) ?: "10k"
            val filterCap = handle.get<String>(KEY_FILTER_CAP) ?: "100"
            val filterInd = handle.get<String>(KEY_FILTER_IND) ?: "10"
            val advisorTopic =
                handle
                    .get<String>(KEY_ADVISOR_TOPIC)
                    ?.let { name -> runCatching { AdvisorTopic.valueOf(name) }.getOrNull() }
                    ?: AdvisorTopic.RESISTOR_SUBSTITUTION
            val advisorTarget = handle.get<String>(KEY_ADVISOR_TARGET) ?: "3.75k"
            val advisorContext = handle.get<String>(KEY_ADVISOR_CONTEXT) ?: "Feedback divider on 5V rail"
            val advisorSupply = handle.get<String>(KEY_ADVISOR_SUPPLY) ?: "5.0"
            val advisorCurrent = handle.get<String>(KEY_ADVISOR_CURRENT) ?: "25"

            return LabUiState(
                activeTab = activeTab,
                pinoutQuery = pinoutQuery,
                timerMode = timerMode,
                timerR1Input = timerR1,
                timerR2Input = timerR2,
                timerCapUfInput = timerCap,
                timerResult = solveTimer(timerMode, timerR1, timerR2, timerCap),
                filterTopology = filterTopology,
                filterRInput = filterR,
                filterCapNfInput = filterCap,
                filterIndMhInput = filterInd,
                filterResult = solveFilter(filterTopology, filterR, filterCap, filterInd),
                advisorTopic = advisorTopic,
                advisorTargetValue = advisorTarget,
                advisorContext = advisorContext,
                advisorSupplyV = advisorSupply,
                advisorCurrentMa = advisorCurrent,
            )
        }
    }
}
