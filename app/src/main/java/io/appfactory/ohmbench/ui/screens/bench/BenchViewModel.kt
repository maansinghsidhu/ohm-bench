package io.appfactory.ohmbench.ui.screens.bench

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.ohmbench.data.export.BomExporter
import io.appfactory.ohmbench.data.local.ThemeMode
import io.appfactory.ohmbench.data.local.UserPrefs
import io.appfactory.ohmbench.data.local.UserPrefsRepository
import io.appfactory.ohmbench.data.local.db.BomItemEntity
import io.appfactory.ohmbench.data.local.db.SavedCalculationEntity
import io.appfactory.ohmbench.data.repository.BenchRepository
import io.appfactory.ohmbench.platform.AccountAuthRepository
import io.appfactory.ohmbench.platform.AccountState
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.platform.EntitlementRepository
import io.appfactory.ohmbench.platform.EntitlementSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class BomDraft(
    val projectName: String = "555 Blinker",
    val refDes: String = "R1",
    val value: String = "10 kΩ 1%",
    val packageType: String = "0805",
    val quantity: String = "2",
)

data class BenchUiState(
    val calculations: List<SavedCalculationEntity> = emptyList(),
    val bomItems: List<BomItemEntity> = emptyList(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val userPrefs: UserPrefs = UserPrefs(),
    val accountState: AccountState = AccountState.SignedOut,
    val bomDraft: BomDraft = BomDraft(),
    val exportMessage: String? = null,
)

class BenchViewModel(
    private val benchRepository: BenchRepository,
    private val userPrefsRepository: UserPrefsRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
) : ViewModel() {
    private val bomDraft = MutableStateFlow(BomDraft())
    private val exportMessage = MutableStateFlow<String?>(null)

    private val coreDataFlow =
        combine(
            benchRepository.calculations,
            benchRepository.bomItems,
            entitlementRepository.tier,
            entitlementRepository.source,
            userPrefsRepository.prefs,
        ) { calcs, boms, tier, source, prefs ->
            CoreBenchData(calcs, boms, tier, source, prefs)
        }

    val uiState: StateFlow<BenchUiState> =
        combine(
            coreDataFlow,
            accountAuthRepository.accountState,
            bomDraft,
            exportMessage,
        ) { core, account, draft, msg ->
            BenchUiState(
                calculations = core.calculations,
                bomItems = core.bomItems,
                tier = core.tier,
                entitlementSource = core.source,
                userPrefs = core.prefs,
                accountState = account,
                bomDraft = draft,
                exportMessage = msg,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BenchUiState(),
        )

    fun setProPreview(enabled: Boolean) {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            userPrefsRepository.setThemeMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            userPrefsRepository.setDynamicColor(enabled)
        }
    }

    fun deleteCalculation(id: Long) {
        viewModelScope.launch {
            benchRepository.deleteCalculation(id)
        }
    }

    fun updateBomDraft(draft: BomDraft) {
        bomDraft.value = draft
        exportMessage.value = null
    }

    fun addBomItem() {
        val d = bomDraft.value
        if (d.value.isBlank()) return
        viewModelScope.launch {
            benchRepository.addBomItem(
                BomItemEntity(
                    projectName = d.projectName,
                    referenceDesignator = d.refDes,
                    componentValue = d.value,
                    packageType = d.packageType,
                    quantity = d.quantity.toIntOrNull() ?: 1,
                    notes = "",
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )
            bomDraft.update { it.copy(refDes = incrementRefDes(it.refDes)) }
            exportMessage.value = "Added ${d.refDes} (${d.value}) to BOM"
        }
    }

    fun deleteBomItem(id: Long) {
        viewModelScope.launch {
            benchRepository.deleteBomItem(id)
        }
    }

    fun exportCsv(context: Context, onReady: (File) -> Unit = {}) {
        val items = uiState.value.bomItems
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { BomExporter.writeCsvFile(context, items) }
            exportMessage.value = "Exported CSV (${items.size} lines): ${file.name}"
            onReady(file)
        }
    }

    fun exportPdf(context: Context, onReady: (File) -> Unit = {}) {
        val items = uiState.value.bomItems
        val calcs = uiState.value.calculations
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { BomExporter.writeSchematicSpecPdf(context, items, calcs) }
            exportMessage.value = "Generated Schematic PDF: ${file.name}"
            onReady(file)
        }
    }

    fun toggleSignIn(activity: Activity? = null) {
        viewModelScope.launch {
            if (uiState.value.accountState is AccountState.SignedIn) {
                accountAuthRepository.signOut()
            } else {
                accountAuthRepository.signIn(activity)
            }
        }
    }

    private data class CoreBenchData(
        val calculations: List<SavedCalculationEntity>,
        val bomItems: List<BomItemEntity>,
        val tier: AppTier,
        val source: EntitlementSource,
        val prefs: UserPrefs,
    )
}

private fun incrementRefDes(current: String): String {
    val prefix = current.takeWhile { it.isLetter() }.ifEmpty { "R" }
    val num = current.drop(prefix.length).toIntOrNull() ?: 1
    return "$prefix${num + 1}"
}
