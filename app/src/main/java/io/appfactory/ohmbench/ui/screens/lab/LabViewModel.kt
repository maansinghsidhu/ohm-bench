package io.appfactory.ohmbench.ui.screens.lab

import androidx.annotation.StringRes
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
) : ViewModel() {
    private val _uiState = MutableStateFlow(LabUiState())
    val uiState: StateFlow<LabUiState> = _uiState.asStateFlow()

    val isCloudAiConfigured: Boolean
        get() = aiAdvisorRepository.isCloudAiConfigured

    fun selectTab(tab: LabTab) {
        _uiState.update { it.copy(activeTab = tab, savedBanner = null) }
    }

    fun updatePinoutQuery(query: String) {
        _uiState.update { it.copy(pinoutQuery = query) }
    }

    fun updateTimer(mode: Timer555Mode, r1: String, r2: String, capUf: String) {
        val r1Ohms = EngineeringFormat.parseResistanceInput(r1) ?: 0.0
        val r2Ohms = EngineeringFormat.parseResistanceInput(r2) ?: 0.0
        val capFarads = (capUf.toDoubleOrNull() ?: 0.0) * 1e-6
        val res = FilterTimerEngine.solve555Timer(mode, r1Ohms, r2Ohms, capFarads)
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
        val rOhms = EngineeringFormat.parseResistanceInput(r) ?: 0.0
        val cFarads = (capNf.toDoubleOrNull() ?: 0.0) * 1e-9
        val lHenries = (indMh.toDoubleOrNull() ?: 0.0) * 1e-3
        val res = FilterTimerEngine.solveFilter(topology, rOhms, cFarads, lHenries)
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
            val response = aiAdvisorRepository.getAdvice(request)
            _uiState.update {
                it.copy(
                    advisorLoading = false,
                    advisorResponse = response,
                )
            }
        }
    }
}
