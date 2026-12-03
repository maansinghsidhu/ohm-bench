package io.appfactory.ohmbench.ui.screens.resistor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.data.local.UserPrefsRepository
import io.appfactory.ohmbench.data.repository.BenchRepository
import io.appfactory.ohmbench.domain.engine.EngineeringFormat
import io.appfactory.ohmbench.domain.engine.ResistorEngine
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ResistorColor
import io.appfactory.ohmbench.domain.model.ResistorDecodeResult
import io.appfactory.ohmbench.ui.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ResistorUiState(
    val bandCount: BandCount = BandCount.FOUR,
    val bands: List<ResistorColor> = ResistorEngine.defaultBands(BandCount.FOUR),
    val selectedBandIndex: Int = 0,
    val result: ResistorDecodeResult =
        ResistorEngine.decode(BandCount.FOUR, ResistorEngine.defaultBands(BandCount.FOUR)),
    val reverseInput: String = "",
    val reverseError: UiText? = null,
    val savedBannerMessage: UiText? = null,
)

class ResistorViewModel(
    private val benchRepository: BenchRepository,
    private val userPrefsRepository: UserPrefsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ResistorUiState())
    val uiState: StateFlow<ResistorUiState> = _uiState.asStateFlow()

    fun selectBandCount(bandCount: BandCount) {
        val defaults = ResistorEngine.defaultBands(bandCount)
        val decoded = ResistorEngine.decode(bandCount, defaults)
        _uiState.update {
            it.copy(
                bandCount = bandCount,
                bands = defaults,
                selectedBandIndex = 0,
                result = decoded,
                reverseError = null,
                savedBannerMessage = null,
            )
        }
        persistLatestForWidget(decoded)
    }

    fun selectBandIndex(index: Int) {
        _uiState.update { state ->
            val clamped = index.coerceIn(0, state.bandCount.count - 1)
            state.copy(selectedBandIndex = clamped, savedBannerMessage = null)
        }
    }

    fun selectColorForActiveBand(color: ResistorColor) {
        _uiState.update { state ->
            val idx = state.selectedBandIndex.coerceIn(0, state.bands.lastIndex)
            val updated = state.bands.toMutableList().apply { this[idx] = color }
            val decoded = ResistorEngine.decode(state.bandCount, updated)
            persistLatestForWidget(decoded)
            state.copy(
                bands = updated,
                result = decoded,
                reverseError = null,
                savedBannerMessage = null,
            )
        }
    }

    fun updateReverseInput(value: String) {
        _uiState.update { it.copy(reverseInput = value, reverseError = null) }
    }

    fun applyReverseLookup() {
        val state = _uiState.value
        val ohms = EngineeringFormat.parseResistanceInput(state.reverseInput)
        if (ohms == null || ohms < 0.1) {
            _uiState.update { it.copy(reverseError = UiText.Resource(R.string.resistor_error_invalid)) }
            return
        }
        val encoded = ResistorEngine.encodeFromOhms(ohms, state.bandCount)
        if (encoded == null) {
            _uiState.update { it.copy(reverseError = UiText.Resource(R.string.resistor_error_range)) }
            return
        }
        val decoded = ResistorEngine.decode(state.bandCount, encoded)
        _uiState.update {
            it.copy(
                bands = encoded,
                result = decoded,
                reverseError = null,
                savedBannerMessage = null,
            )
        }
        persistLatestForWidget(decoded)
    }

    fun saveCurrentToBench() {
        val res = _uiState.value.result
        val formatted = EngineeringFormat.formatResistance(res.ohms)
        val tol = "±${EngineeringFormat.trimNumber(res.tolerancePercent)}%"
        val bandNames = res.bands.joinToString(" • ") { it.displayName }
        viewModelScope.launch {
            benchRepository.saveCalculation(
                category = "Resistor",
                title = "$formatted $tol (${_uiState.value.bandCount.label})",
                summary = bandNames,
            )
            _uiState.update { it.copy(savedBannerMessage = UiText.Resource(R.string.resistor_saved_banner, formatted)) }
        }
    }

    private fun persistLatestForWidget(decoded: ResistorDecodeResult) {
        val ohmsText = EngineeringFormat.formatResistance(decoded.ohms)
        val tolText = EngineeringFormat.trimNumber(decoded.tolerancePercent)
        val reading = "$ohmsText ±$tolText%"
        val bandsLabel = decoded.bands.joinToString(" • ") { it.displayName }
        viewModelScope.launch {
            userPrefsRepository.saveLastDecodedResistor(reading, bandsLabel)
        }
    }
}
