@file:Suppress("TooManyFunctions")

package io.appfactory.ohmbench.ui.screens.bench

import android.app.Activity
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.ohmbench.R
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
import io.appfactory.ohmbench.platform.BillingCatalogState
import io.appfactory.ohmbench.platform.BillingPlanOption
import io.appfactory.ohmbench.platform.CloudSyncRepository
import io.appfactory.ohmbench.platform.CloudSyncState
import io.appfactory.ohmbench.platform.DeleteAccountResult
import io.appfactory.ohmbench.platform.EntitlementRepository
import io.appfactory.ohmbench.platform.EntitlementSource
import io.appfactory.ohmbench.ui.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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

data class AuthUiStatus(val isBusy: Boolean = false, val errorMessage: UiText? = null, val infoMessage: UiText? = null)

data class DeleteAccountUiState(
    val step: DeleteAccountStep = DeleteAccountStep.NONE,
    val isBusy: Boolean = false,
    val errorMessage: UiText? = null,
    val reauthProvider: AuthProvider = AuthProvider.NONE,
    val reauthEmail: String = "",
    val clearLocalData: Boolean = false,
)

data class BenchUiState(
    val calculations: List<SavedCalculationEntity> = emptyList(),
    val bomItems: List<BomItemEntity> = emptyList(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val selectedBillingPlan: BillingPlanOption = BillingPlanOption.YEARLY,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val isBillingLive: Boolean = false,
    val userPrefs: UserPrefs = UserPrefs(),
    val prefsLoaded: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val authCapabilities: AuthCapabilities = AuthCapabilities(isSignInSupported = false),
    val syncState: CloudSyncState = CloudSyncState(),
    val bomDraft: BomDraft = BomDraft(),
    val exportMessage: UiText? = null,
    val statusMessage: UiText? = null,
    val authStatus: AuthUiStatus = AuthUiStatus(),
    val deleteState: DeleteAccountUiState = DeleteAccountUiState(),
)

class BenchViewModel(
    private val benchRepository: BenchRepository,
    private val userPrefsRepository: UserPrefsRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val bomDraft = MutableStateFlow(restoreBomDraft(savedStateHandle))
    private val exportMessage = MutableStateFlow<UiText?>(null)
    private val statusMessage = MutableStateFlow<UiText?>(null)
    private val authStatus = MutableStateFlow(AuthUiStatus())
    private val deleteState = MutableStateFlow(DeleteAccountUiState())

    private val entitlementFlow =
        combine(
            entitlementRepository.tier,
            entitlementRepository.source,
            entitlementRepository.selectedPlan,
            entitlementRepository.billingCatalog,
        ) { tier, source, selectedPlan, catalog ->
            EntitlementData(tier, source, selectedPlan, catalog)
        }

    private val coreDataFlow =
        combine(
            benchRepository.calculations,
            benchRepository.bomItems,
            entitlementFlow,
            userPrefsRepository.prefs,
        ) { calcs, boms, entitlement, prefs ->
            CoreBenchData(calcs, boms, entitlement, prefs)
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
                tier = core.entitlement.tier,
                entitlementSource = core.entitlement.source,
                selectedBillingPlan = core.entitlement.selectedPlan,
                billingCatalog = core.entitlement.billingCatalog,
                isBillingLive = entitlementRepository.isBillingLive,
                userPrefs = core.prefs,
                prefsLoaded = true,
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
                bomDraft = bomDraft.value,
            ),
        )

    fun setProPreview(enabled: Boolean) {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
        }
    }

    fun selectBillingPlan(plan: BillingPlanOption) {
        viewModelScope.launch {
            entitlementRepository.selectPlan(plan)
        }
    }

    fun refreshEntitlements() {
        viewModelScope.launch {
            entitlementRepository.refreshEntitlements()
        }
    }

    fun activateProPlan(plan: BillingPlanOption, activity: Activity?, planLabel: String) {
        viewModelScope.launch {
            val result = entitlementRepository.purchaseOrPreviewUpgrade(plan, activity)
            result.fold(
                onSuccess = { newTier ->
                    if (newTier == AppTier.PRO) {
                        statusMessage.value =
                            if (entitlementRepository.isBillingLive) {
                                UiText.Resource(R.string.bench_status_pro_activated_live, planLabel)
                            } else {
                                UiText.Resource(R.string.bench_status_pro_activated_preview, planLabel)
                            }
                    }
                },
                onFailure = { err ->
                    val message = err.message
                    if (!message.isNullOrBlank()) {
                        statusMessage.value = UiText.Dynamic(message)
                    }
                },
            )
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            val result = entitlementRepository.restorePurchases()
            statusMessage.value =
                result.fold(
                    onSuccess = { tier ->
                        if (tier == AppTier.PRO) {
                            UiText.Resource(R.string.bench_status_restore_success)
                        } else {
                            UiText.Resource(R.string.bench_status_restore_none)
                        }
                    },
                    onFailure = { err ->
                        err.message?.let { UiText.Dynamic(it) }
                            ?: UiText.Resource(R.string.bench_status_restore_none)
                    },
                )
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
        persistBomDraft(savedStateHandle, draft)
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
            bomDraft.update { current ->
                val next = current.copy(refDes = incrementRefDes(current.refDes))
                persistBomDraft(savedStateHandle, next)
                next
            }
            exportMessage.value = UiText.Resource(R.string.bench_export_bom_added, d.refDes, d.value)
        }
    }

    fun deleteBomItem(id: Long) {
        viewModelScope.launch { benchRepository.deleteBomItem(id) }
    }

    fun clearLocalBenchData() {
        viewModelScope.launch {
            benchRepository.clearAllData()
            statusMessage.value = UiText.Resource(R.string.bench_status_cleared)
        }
    }

    fun exportCsv(context: Context, onReady: (File) -> Unit = {}) {
        viewModelScope.launch {
            @Suppress("TooGenericExceptionCaught")
            try {
                val (items, file) =
                    withContext(Dispatchers.IO) {
                        val currentItems = benchRepository.bomItems.first()
                        currentItems to BomExporter.writeCsvFile(context, currentItems)
                    }
                exportMessage.value = UiText.Resource(R.string.bench_export_csv_done, items.size, file.name)
                ShareHelper.shareExportFile(
                    context,
                    file,
                    "text/csv",
                    context.getString(R.string.bench_export_csv_chooser),
                )
                onReady(file)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                exportMessage.value = UiText.Resource(R.string.bench_export_error)
            }
        }
    }

    fun exportPdf(context: Context, onReady: (File) -> Unit = {}) {
        viewModelScope.launch {
            @Suppress("TooGenericExceptionCaught")
            try {
                val file =
                    withContext(Dispatchers.IO) {
                        val items = benchRepository.bomItems.first()
                        val calcs = benchRepository.calculations.first()
                        BomExporter.writeSchematicSpecPdf(context, items, calcs)
                    }
                exportMessage.value = UiText.Resource(R.string.bench_export_pdf_done, file.name)
                ShareHelper.shareExportFile(
                    context,
                    file,
                    "application/pdf",
                    context.getString(R.string.bench_export_pdf_chooser),
                )
                onReady(file)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                exportMessage.value = UiText.Resource(R.string.bench_export_error)
            }
        }
    }

    fun exportJsonBackup(context: Context, onReady: (File) -> Unit = {}) {
        viewModelScope.launch {
            @Suppress("TooGenericExceptionCaught")
            try {
                val file =
                    withContext(Dispatchers.IO) {
                        val snapshot = benchRepository.snapshot()
                        BomExporter.writeJsonBackupFile(context, snapshot)
                    }
                statusMessage.value = UiText.Resource(R.string.bench_export_json_done, file.name)
                ShareHelper.shareExportFile(
                    context,
                    file,
                    "application/json",
                    context.getString(R.string.bench_export_json_chooser),
                )
                onReady(file)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = UiText.Resource(R.string.bench_export_error)
            }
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
                            infoMessage = UiText.Resource(R.string.bench_auth_reset_sent, email.trim()),
                        )
                    },
                    onFailure = { err ->
                        AuthUiStatus(
                            isBusy = false,
                            errorMessage =
                            err.message?.let { UiText.Dynamic(it) }
                                ?: UiText.Resource(R.string.bench_auth_reset_failed),
                        )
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
                    onSuccess = {
                        it.message?.let { msg -> UiText.Dynamic(msg) }
                            ?: UiText.Resource(R.string.bench_sync_up_to_date)
                    },
                    onFailure = {
                        it.message?.let { msg -> UiText.Dynamic(msg) }
                            ?: UiText.Resource(R.string.bench_sync_failed)
                    },
                )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            accountAuthRepository.signOut()
            cloudSyncRepository.clearLocalSyncMetadata()
            statusMessage.value = UiText.Resource(R.string.bench_signout_done)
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
                        errorMessage =
                        reauth.exceptionOrNull()?.message?.let { msg -> UiText.Dynamic(msg) }
                            ?: UiText.Resource(R.string.bench_reauth_google_failed),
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
                        errorMessage =
                        reauth.exceptionOrNull()?.message?.let { msg -> UiText.Dynamic(msg) }
                            ?: UiText.Resource(R.string.bench_reauth_password_failed),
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
                        UiText.Resource(R.string.bench_delete_done_all)
                    } else {
                        UiText.Resource(R.string.bench_delete_done_cloud)
                    }
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                deleteState.update {
                    it.copy(
                        step = DeleteAccountStep.REAUTH_REQUIRED,
                        isBusy = false,
                        reauthProvider = result.provider,
                        reauthEmail = result.email,
                        errorMessage = UiText.Dynamic(result.message),
                    )
                }
            }
            is DeleteAccountResult.Failure -> {
                deleteState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = UiText.Dynamic(result.message),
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
                statusMessage.value = UiText.Resource(R.string.bench_signin_success, signedIn.displayName)
                onSuccess()
            },
            onFailure = { err ->
                authStatus.value =
                    AuthUiStatus(
                        isBusy = false,
                        errorMessage =
                        err.message?.let { UiText.Dynamic(it) }
                            ?: UiText.Resource(R.string.bench_signin_failed),
                    )
            },
        )
    }

    private data class EntitlementData(
        val tier: AppTier,
        val source: EntitlementSource,
        val selectedPlan: BillingPlanOption,
        val billingCatalog: BillingCatalogState,
    )

    private data class CoreBenchData(
        val calculations: List<SavedCalculationEntity>,
        val bomItems: List<BomItemEntity>,
        val entitlement: EntitlementData,
        val prefs: UserPrefs,
    )

    private data class AccountOverlayData(
        val accountState: AccountState,
        val syncState: CloudSyncState,
        val authStatus: AuthUiStatus,
        val deleteState: DeleteAccountUiState,
    )

    private companion object {
        const val KEY_BOM_PROJECT = "bench_bom_project"
        const val KEY_BOM_REFDES = "bench_bom_refdes"
        const val KEY_BOM_VALUE = "bench_bom_value"
        const val KEY_BOM_PACKAGE = "bench_bom_package"
        const val KEY_BOM_QUANTITY = "bench_bom_quantity"

        fun restoreBomDraft(handle: SavedStateHandle): BomDraft = BomDraft(
            projectName = handle.get<String>(KEY_BOM_PROJECT) ?: "555 Blinker",
            refDes = handle.get<String>(KEY_BOM_REFDES) ?: "R1",
            value = handle.get<String>(KEY_BOM_VALUE) ?: "10 kΩ 1%",
            packageType = handle.get<String>(KEY_BOM_PACKAGE) ?: "0805",
            quantity = handle.get<String>(KEY_BOM_QUANTITY) ?: "2",
        )

        fun persistBomDraft(handle: SavedStateHandle, draft: BomDraft) {
            handle[KEY_BOM_PROJECT] = draft.projectName
            handle[KEY_BOM_REFDES] = draft.refDes
            handle[KEY_BOM_VALUE] = draft.value
            handle[KEY_BOM_PACKAGE] = draft.packageType
            handle[KEY_BOM_QUANTITY] = draft.quantity
        }
    }
}

private fun incrementRefDes(current: String): String {
    val prefix = current.takeWhile { it.isLetter() }.ifEmpty { "R" }
    val num = current.drop(prefix.length).toIntOrNull() ?: 1
    return "$prefix${num + 1}"
}
