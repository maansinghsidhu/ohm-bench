@file:Suppress("TooManyFunctions")

package io.appfactory.ohmbench.ui.screens.bench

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
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.platform.AccountAuthRepository
import io.appfactory.ohmbench.platform.AccountState
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.platform.AuthCapabilities
import io.appfactory.ohmbench.platform.AuthProvider
import io.appfactory.ohmbench.platform.CloudSyncRepository
import io.appfactory.ohmbench.platform.CloudSyncState
import io.appfactory.ohmbench.platform.DeleteAccountResult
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

enum class DeleteAccountStep {
    NONE,
    CONFIRM_FIRST,
    CONFIRM_FINAL,
    REAUTH_REQUIRED,
}

data class BomDraft(
    val projectName: String = "555 Blinker",
    val refDes: String = "R1",
    val value: String = "10 kΩ 1%",
    val packageType: String = "0805",
    val quantity: String = "2",
)

data class AuthUiStatus(
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

data class DeleteAccountUiState(
    val step: DeleteAccountStep = DeleteAccountStep.NONE,
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val reauthProvider: AuthProvider = AuthProvider.NONE,
    val reauthEmail: String = "",
    val clearLocalData: Boolean = false,
)

data class BenchUiState(
    val calculations: List<SavedCalculationEntity> = emptyList(),
    val bomItems: List<BomItemEntity> = emptyList(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val userPrefs: UserPrefs = UserPrefs(),
    val accountState: AccountState = AccountState.SignedOut,
    val authCapabilities: AuthCapabilities = AuthCapabilities(isSignInSupported = false),
    val syncState: CloudSyncState = CloudSyncState(),
    val bomDraft: BomDraft = BomDraft(),
    val exportMessage: String? = null,
    val statusMessage: String? = null,
    val authStatus: AuthUiStatus = AuthUiStatus(),
    val deleteState: DeleteAccountUiState = DeleteAccountUiState(),
)

class BenchViewModel(
    private val benchRepository: BenchRepository,
    private val userPrefsRepository: UserPrefsRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
) : ViewModel() {
    private val bomDraft = MutableStateFlow(BomDraft())
    private val exportMessage = MutableStateFlow<String?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val authStatus = MutableStateFlow(AuthUiStatus())
    private val deleteState = MutableStateFlow(DeleteAccountUiState())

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

    private val accountFlow =
        combine(
            accountAuthRepository.accountState,
            cloudSyncRepository.syncState,
            authStatus,
            deleteState,
        ) { account, sync, auth, del ->
            AccountOverlayData(account, sync, auth, del)
        }

    val uiState: StateFlow<BenchUiState> =
        combine(
            coreDataFlow,
            accountFlow,
            bomDraft,
            exportMessage,
            statusMessage,
        ) { core, acc, draft, expMsg, statMsg ->
            BenchUiState(
                calculations = core.calculations,
                bomItems = core.bomItems,
                tier = core.tier,
                entitlementSource = core.source,
                isBillingLive = entitlementRepository.isBillingLive,
                userPrefs = core.prefs,
                accountState = acc.accountState,
                authCapabilities = accountAuthRepository.capabilities,
                syncState = acc.syncState,
                bomDraft = draft,
                exportMessage = expMsg,
                statusMessage = statMsg,
                authStatus = acc.authStatus,
                deleteState = acc.deleteState,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue =
            BenchUiState(
                isBillingLive = entitlementRepository.isBillingLive,
                authCapabilities = accountAuthRepository.capabilities,
            ),
        )

    fun setProPreview(enabled: Boolean) {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
        }
    }

    fun activateProPlan(planLabel: String) {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(AppTier.PRO)
            statusMessage.value =
                if (entitlementRepository.isBillingLive) {
                    "OhmBench Pro ($planLabel) activated."
                } else {
                    "OhmBench Pro ($planLabel) preview unlocked. Play Store billing opens soon."
                }
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            entitlementRepository.refreshEntitlements()
            val tier = entitlementRepository.tier.value
            statusMessage.value =
                if (tier == AppTier.PRO) {
                    "OhmBench Pro entitlement restored."
                } else {
                    "No active Play Store purchase found on this device."
                }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { userPrefsRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { userPrefsRepository.setDynamicColor(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { userPrefsRepository.setHapticsEnabled(enabled) }
    }

    fun setDefaultBandCount(bandCount: BandCount) {
        viewModelScope.launch { userPrefsRepository.setDefaultBandCount(bandCount) }
    }

    fun setDefaultESeries(series: ESeries) {
        viewModelScope.launch { userPrefsRepository.setDefaultESeries(series) }
    }

    fun deleteCalculation(id: Long) {
        viewModelScope.launch { benchRepository.deleteCalculation(id) }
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
        viewModelScope.launch { benchRepository.deleteBomItem(id) }
    }

    fun clearLocalBenchData() {
        viewModelScope.launch {
            benchRepository.clearAllData()
            statusMessage.value = "Cleared saved calculations and BOM items on this device."
        }
    }

    fun exportCsv(context: Context, onReady: (File) -> Unit = {}) {
        val items = uiState.value.bomItems
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { BomExporter.writeCsvFile(context, items) }
            exportMessage.value = "Exported CSV (${items.size} lines): ${file.name}"
            ShareHelper.shareExportFile(context, file, "text/csv", "Export BOM CSV")
            onReady(file)
        }
    }

    fun exportPdf(context: Context, onReady: (File) -> Unit = {}) {
        val items = uiState.value.bomItems
        val calcs = uiState.value.calculations
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { BomExporter.writeSchematicSpecPdf(context, items, calcs) }
            exportMessage.value = "Generated Schematic PDF: ${file.name}"
            ShareHelper.shareExportFile(context, file, "application/pdf", "Export Schematic Spec PDF")
            onReady(file)
        }
    }

    fun exportJsonBackup(context: Context, onReady: (File) -> Unit = {}) {
        viewModelScope.launch {
            val file =
                withContext(Dispatchers.IO) {
                    val snapshot = benchRepository.snapshot()
                    BomExporter.writeJsonBackupFile(context, snapshot)
                }
            statusMessage.value = "Exported local backup: ${file.name}"
            ShareHelper.shareExportFile(context, file, "application/json", "Export OhmBench Backup")
            onReady(file)
        }
    }

    fun signInWithGoogle(activityContext: Context, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            authStatus.value = AuthUiStatus(isBusy = true)
            val result = accountAuthRepository.signInWithGoogle(activityContext)
            handleAuthResult(result, onSuccess)
        }
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            authStatus.value = AuthUiStatus(isBusy = true)
            val result = accountAuthRepository.signInWithEmail(email, password)
            handleAuthResult(result, onSuccess)
        }
    }

    fun createAccountWithEmail(displayName: String, email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            authStatus.value = AuthUiStatus(isBusy = true)
            val result = accountAuthRepository.createAccountWithEmail(displayName, email, password)
            handleAuthResult(result, onSuccess)
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            authStatus.value = AuthUiStatus(isBusy = true)
            val result = accountAuthRepository.sendPasswordReset(email)
            authStatus.value =
                result.fold(
                    onSuccess = {
                        AuthUiStatus(
                            isBusy = false,
                            infoMessage = "Password reset link sent to ${email.trim()}. Check your inbox.",
                        )
                    },
                    onFailure = { err ->
                        AuthUiStatus(isBusy = false, errorMessage = err.message ?: "Unable to send reset email.")
                    },
                )
        }
    }

    fun clearAuthMessages() {
        authStatus.value = AuthUiStatus()
    }

    fun syncNow() {
        val signedIn = uiState.value.accountState as? AccountState.SignedIn ?: return
        viewModelScope.launch {
            val res = cloudSyncRepository.syncNow(signedIn.uid)
            statusMessage.value =
                res.fold(
                    onSuccess = { it.message ?: "Cloud backup is up to date." },
                    onFailure = { it.message ?: "Unable to sync right now." },
                )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            accountAuthRepository.signOut()
            cloudSyncRepository.clearLocalSyncMetadata()
            statusMessage.value = "Signed out. Your local bench data stays safe on this device."
        }
    }

    fun startDeleteAccount() {
        deleteState.value = DeleteAccountUiState(step = DeleteAccountStep.CONFIRM_FIRST)
    }

    fun setDeleteClearLocalData(clearLocal: Boolean) {
        deleteState.update { it.copy(clearLocalData = clearLocal) }
    }

    fun advanceDeleteAccountToFinalStep() {
        deleteState.update { it.copy(step = DeleteAccountStep.CONFIRM_FINAL, errorMessage = null) }
    }

    fun dismissDeleteAccountDialog() {
        deleteState.value = DeleteAccountUiState()
    }

    fun confirmDeleteAccount() {
        viewModelScope.launch {
            deleteState.update { it.copy(isBusy = true, errorMessage = null) }
            executeDeleteAccountFlow()
        }
    }

    fun reauthWithGoogleAndDelete(activityContext: Context) {
        viewModelScope.launch {
            deleteState.update { it.copy(isBusy = true, errorMessage = null) }
            val reauth = accountAuthRepository.reauthenticateWithGoogle(activityContext)
            if (reauth.isFailure) {
                deleteState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = reauth.exceptionOrNull()?.message ?: "Google verification failed.",
                    )
                }
            } else {
                executeDeleteAccountFlow()
            }
        }
    }

    fun reauthWithEmailAndDelete(password: String) {
        viewModelScope.launch {
            deleteState.update { it.copy(isBusy = true, errorMessage = null) }
            val reauth = accountAuthRepository.reauthenticateWithEmail(password)
            if (reauth.isFailure) {
                deleteState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = reauth.exceptionOrNull()?.message ?: "Password verification failed.",
                    )
                }
            } else {
                executeDeleteAccountFlow()
            }
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    private suspend fun executeDeleteAccountFlow() {
        val clearLocal = deleteState.value.clearLocalData
        val result =
            accountAuthRepository.deleteAccount { uid ->
                cloudSyncRepository.deleteCloudData(uid)
            }
        when (result) {
            DeleteAccountResult.Success -> {
                if (clearLocal) {
                    benchRepository.clearAllData()
                }
                cloudSyncRepository.clearLocalSyncMetadata()
                deleteState.value = DeleteAccountUiState()
                statusMessage.value =
                    if (clearLocal) {
                        "Account, cloud backup, and local data permanently deleted."
                    } else {
                        "Cloud account deleted. Local bench items remain safely on this device."
                    }
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                deleteState.update {
                    it.copy(
                        step = DeleteAccountStep.REAUTH_REQUIRED,
                        isBusy = false,
                        reauthProvider = result.provider,
                        reauthEmail = result.email,
                        errorMessage = result.message,
                    )
                }
            }
            is DeleteAccountResult.Failure -> {
                deleteState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    private suspend fun handleAuthResult(result: Result<AccountState.SignedIn>, onSuccess: () -> Unit) {
        result.fold(
            onSuccess = { signedIn ->
                cloudSyncRepository.syncNow(signedIn.uid)
                authStatus.value = AuthUiStatus(isBusy = false)
                statusMessage.value = "Signed in as ${signedIn.displayName}."
                onSuccess()
            },
            onFailure = { err ->
                authStatus.value =
                    AuthUiStatus(
                        isBusy = false,
                        errorMessage = err.message ?: "Unable to sign in right now.",
                    )
            },
        )
    }

    private data class CoreBenchData(
        val calculations: List<SavedCalculationEntity>,
        val bomItems: List<BomItemEntity>,
        val tier: AppTier,
        val source: EntitlementSource,
        val prefs: UserPrefs,
    )

    private data class AccountOverlayData(
        val accountState: AccountState,
        val syncState: CloudSyncState,
        val authStatus: AuthUiStatus,
        val deleteState: DeleteAccountUiState,
    )
}

private fun incrementRefDes(current: String): String {
    val prefix = current.takeWhile { it.isLetter() }.ifEmpty { "R" }
    val num = current.drop(prefix.length).toIntOrNull() ?: 1
    return "$prefix${num + 1}"
}
