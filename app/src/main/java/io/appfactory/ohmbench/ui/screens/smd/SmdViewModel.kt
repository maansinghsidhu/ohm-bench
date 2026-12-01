package io.appfactory.ohmbench.ui.screens.smd

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.ohmbench.data.repository.BenchRepository
import io.appfactory.ohmbench.domain.engine.EngineeringFormat
import io.appfactory.ohmbench.domain.engine.SmdResistorEngine
import io.appfactory.ohmbench.domain.model.SmdDecodeResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SmdUiState(
    val codeInput: String = "472",
    val result: SmdDecodeResult? = SmdResistorEngine.decode("472"),
    val savedBanner: String? = null,
)

class SmdViewModel(
    private val benchRepository: BenchRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SmdUiState())
    val uiState: StateFlow<SmdUiState> = _uiState.asStateFlow()

    fun updateCode(raw: String) {
        val cleaned = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
        _uiState.update {
            it.copy(
                codeInput = cleaned,
                result = SmdResistorEngine.decode(cleaned),
                savedBanner = null,
            )
        }
    }

    fun saveToBench() {
        val decoded = _uiState.value.result ?: return
        val formatted = EngineeringFormat.formatResistance(decoded.ohms)
        viewModelScope.launch {
            benchRepository.saveCalculation(
                category = "SMD",
                title = "SMD ${decoded.normalizedCode} = $formatted",
                summary = "${decoded.format.label} • ${decoded.toleranceHint}",
            )
            _uiState.update { it.copy(savedBanner = "Saved SMD ${decoded.normalizedCode} to Bench") }
        }
    }
}
