package io.appfactory.ohmbench.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.BuildConfig
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.data.local.ThemeMode
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.platform.AccountState
import io.appfactory.ohmbench.platform.AppLocaleManager
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.platform.CloudSyncStatus
import io.appfactory.ohmbench.platform.DistributionInfo
import io.appfactory.ohmbench.ui.components.ProBadgeChip
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.screens.bench.BenchUiState
import io.appfactory.ohmbench.ui.screens.bench.BenchViewModel
import io.appfactory.ohmbench.ui.screens.bench.ShareHelper
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: BenchUiState,
    viewModel: BenchViewModel,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg.resolve(context))
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("settings_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { SettingsTopBar(onBack = onBack) },
    ) { innerPadding ->
        SettingsContentColumn(
            uiState = uiState,
            viewModel = viewModel,
            onOpenAuth = onOpenAuth,
            onOpenSubscription = onOpenSubscription,
            onOpenLegal = onOpenLegal,
            onOpenLanguagePicker = { showLanguageDialog = true },
            onRequestLogout = { showLogoutDialog = true },
            onRequestClearData = { showClearCacheDialog = true },
            modifier = Modifier.padding(innerPadding),
        )
    }

    SettingsDialogCoordinator(
        uiState = uiState,
        viewModel = viewModel,
        showLogoutDialog = showLogoutDialog,
        showClearCacheDialog = showClearCacheDialog,
        showLanguageDialog = showLanguageDialog,
        onDismissLogout = { showLogoutDialog = false },
        onDismissClearCache = { showClearCacheDialog = false },
        onDismissLanguage = { showLanguageDialog = false },
        onReauthGoogle = { viewModel.reauthWithGoogleAndDelete(context) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsTopBar(onBack: () -> Unit) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
        },
        title = { Text(stringResource(R.string.settings_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
    )
}

@Composable
private fun SettingsContentColumn(
    uiState: BenchUiState,
    viewModel: BenchViewModel,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestClearData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AccountAndSyncSection(
            uiState = uiState,
            onOpenAuth = onOpenAuth,
            onSyncNow = viewModel::syncNow,
            onRequestLogout = onRequestLogout,
            onRequestDelete = viewModel::startDeleteAccount,
        )
        SubscriptionSection(tier = uiState.tier, onOpenSubscription = onOpenSubscription)
        AppPreferencesSection(uiState = uiState, viewModel = viewModel)
        LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker)
        DataAndPrivacySection(
            onExportJson = { viewModel.exportJsonBackup(context) },
            onRequestClearData = onRequestClearData,
            onOpenPrivacy = { onOpenLegal(LegalDocumentType.PRIVACY_POLICY) },
            onOpenTerms = { onOpenLegal(LegalDocumentType.TERMS_OF_SERVICE) },
        )
        AboutAndGrowthSection(onOpenLicenses = { onOpenLegal(LegalDocumentType.OPEN_SOURCE_LICENSES) })
        if (BuildConfig.DEBUG || BuildConfig.FLAVOR == "foss") {
            DeveloperPreviewSection(
                isPro = uiState.tier == AppTier.PRO,
                onToggleProPreview = viewModel::setProPreview,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SettingsDialogCoordinator(
    uiState: BenchUiState,
    viewModel: BenchViewModel,
    showLogoutDialog: Boolean,
    showClearCacheDialog: Boolean,
    showLanguageDialog: Boolean,
    onDismissLogout: () -> Unit,
    onDismissClearCache: () -> Unit,
    onDismissLanguage: () -> Unit,
    onReauthGoogle: () -> Unit,
) {
    if (showLogoutDialog) {
        LogoutConfirmDialog(
            onDismiss = onDismissLogout,
            onConfirm = {
                onDismissLogout()
                viewModel.signOut()
            },
        )
    }
    if (showClearCacheDialog) {
        ClearBenchDataDialog(
            onDismiss = onDismissClearCache,
            onConfirm = {
                onDismissClearCache()
                viewModel.clearLocalBenchData()
            },
        )
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
    DeleteAccountHostDialog(
        deleteState = uiState.deleteState,
        onToggleClearLocal = viewModel::setDeleteClearLocalData,
        onAdvanceFinal = viewModel::advanceDeleteAccountToFinalStep,
        onConfirmDelete = viewModel::confirmDeleteAccount,
        onReauthGoogle = onReauthGoogle,
        onReauthEmail = viewModel::reauthWithEmailAndDelete,
        onDismiss = viewModel::dismissDeleteAccountDialog,
    )
}

@Composable
private fun AccountAndSyncSection(
    uiState: BenchUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    SilkscreenCard(modifier = Modifier.testTag("settings_account_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.settings_account_title), style = MaterialTheme.typography.titleMedium)
            if (!uiState.authCapabilities.isSignInSupported) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.settings_foss_title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = stringResource(R.string.settings_foss_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                when (val account = uiState.accountState) {
                    AccountState.SignedOut ->
                        SignedOutAccountBlock(onOpenAuth = onOpenAuth)
                    is AccountState.SignedIn ->
                        SignedInAccountBlock(
                            account = account,
                            uiState = uiState,
                            onSyncNow = onSyncNow,
                            onRequestLogout = onRequestLogout,
                            onRequestDelete = onRequestDelete,
                        )
                }
            }
            if (!DistributionInfo.IS_FOSS) {
                AccountPolicyLinksRow()
            }
        }
    }
}

@Composable
private fun AccountPolicyLinksRow() {
    val context = LocalContext.current
    val privacyUrl = stringResource(R.string.privacy_policy_url)
    val deleteUrl = stringResource(R.string.delete_account_url)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(
            onClick = { ShareHelper.openExternalUrl(context, privacyUrl) },
            modifier = Modifier.testTag("settings_account_privacy_web_button"),
        ) {
            Text(stringResource(R.string.settings_privacy_title), maxLines = 1)
        }
        TextButton(
            onClick = { ShareHelper.openExternalUrl(context, deleteUrl) },
            modifier = Modifier.testTag("settings_account_delete_web_button"),
        ) {
            Text(stringResource(R.string.settings_btn_delete_account), maxLines = 1)
        }
    }
}

@Composable
private fun SignedOutAccountBlock(onOpenAuth: () -> Unit) {
    Text(
        text = stringResource(R.string.settings_signed_out_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(
        onClick = onOpenAuth,
        modifier = Modifier.fillMaxWidth().testTag("settings_sign_in_button"),
    ) {
        Icon(Icons.Outlined.CloudSync, contentDescription = null)
        Text(
            stringResource(R.string.settings_btn_sign_in),
            modifier = Modifier.padding(start = 8.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun SignedInAccountBlock(
    account: AccountState.SignedIn,
    uiState: BenchUiState,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    SignedInProfileHeader(account = account, syncState = uiState.syncState)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onSyncNow,
            enabled = uiState.syncState.status != CloudSyncStatus.SYNCING,
            modifier = Modifier.weight(1f).testTag("settings_sync_now_button"),
        ) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null)
            Text(
                text = stringResource(
                    if (uiState.syncState.status == CloudSyncStatus.SYNCING) {
                        R.string.settings_btn_syncing
                    } else {
                        R.string.settings_btn_sync_now
                    },
                ),
                modifier = Modifier.padding(start = 6.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onRequestLogout,
            modifier = Modifier.weight(1f).testTag("settings_logout_button"),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
            Text(stringResource(R.string.settings_btn_log_out), modifier = Modifier.padding(start = 6.dp), maxLines = 1)
        }
    }
    OutlinedButton(
        onClick = onRequestDelete,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().testTag("settings_delete_account_button"),
    ) {
        Icon(Icons.Outlined.DeleteForever, contentDescription = null)
        Text(
            stringResource(R.string.settings_btn_delete_account),
            modifier = Modifier.padding(start = 6.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun SignedInProfileHeader(
    account: AccountState.SignedIn,
    syncState: io.appfactory.ohmbench.platform.CloudSyncState,
) {
    val initials =
        account.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "OB" }
    val providerLabel = stringResource(account.provider.labelRes)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = account.email.ifBlank { providerLabel },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val syncLabel = formatSyncLabel(syncState.status, syncState.lastSyncedAtMs)
            Text(
                text = "$providerLabel • $syncLabel",
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SubscriptionSection(tier: AppTier, onOpenSubscription: () -> Unit) {
    val isPro = tier == AppTier.PRO
    SilkscreenCard(modifier = Modifier.testTag("settings_subscription_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.WorkspacePremium, contentDescription = null)
                    Text(stringResource(R.string.settings_sub_title), style = MaterialTheme.typography.titleMedium)
                }
                ProBadgeChip(isProUnlocked = isPro)
            }
            Text(
                text = stringResource(if (isPro) R.string.settings_sub_desc_pro else R.string.settings_sub_desc_free),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpenSubscription,
                modifier = Modifier.fillMaxWidth().testTag("settings_open_subscription_button"),
            ) {
                Text(
                    stringResource(R.string.settings_btn_manage_plan),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppPreferencesSection(uiState: BenchUiState, viewModel: BenchViewModel) {
    val prefs = uiState.userPrefs
    SilkscreenCard(modifier = Modifier.testTag("settings_preferences_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.settings_prefs_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_prefs_theme), style = MaterialTheme.typography.titleSmall)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                        label = { Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            SettingsSwitchRow(
                title = stringResource(R.string.settings_prefs_dynamic_title),
                subtitle = stringResource(R.string.settings_prefs_dynamic_desc),
                checked = prefs.dynamicColor,
                testTag = "dynamic_color_switch",
                onCheckedChange = viewModel::setDynamicColor,
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_prefs_haptics_title),
                subtitle = stringResource(R.string.settings_prefs_haptics_desc),
                checked = prefs.hapticsEnabled,
                testTag = "settings_haptics_switch",
                onCheckedChange = viewModel::setHapticsEnabled,
            )
            Text(stringResource(R.string.settings_prefs_defaults), style = MaterialTheme.typography.titleSmall)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BandCount.entries.forEach { count ->
                    FilterChip(
                        selected = prefs.defaultBandCount == count,
                        onClick = { viewModel.setDefaultBandCount(count) },
                        modifier = Modifier.testTag("default_band_${count.count}"),
                        label = { Text(stringResource(count.labelRes), maxLines = 1) },
                    )
                }
                ESeries.entries.forEach { series ->
                    FilterChip(
                        selected = prefs.defaultESeries == series,
                        onClick = { viewModel.setDefaultESeries(series) },
                        modifier = Modifier.testTag("default_eseries_${series.name.lowercase()}"),
                        label = { Text(series.name, maxLines = 1) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageSectionCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    Surface(
        onClick = onOpenLanguagePicker,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("settings_language_card"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DataAndPrivacySection(
    onExportJson: () -> Unit,
    onRequestClearData: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    SilkscreenCard(modifier = Modifier.testTag("settings_data_privacy_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(R.string.settings_data_title), style = MaterialTheme.typography.titleMedium)
            SettingsActionRow(
                icon = Icons.Outlined.Download,
                title = stringResource(R.string.settings_export_json_title),
                subtitle = stringResource(R.string.settings_export_json_desc),
                testTag = "settings_export_backup_button",
                onClick = onExportJson,
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.DeleteForever,
                title = stringResource(R.string.settings_clear_data_title),
                subtitle = stringResource(R.string.settings_clear_data_desc),
                testTag = "settings_clear_cache_button",
                onClick = onRequestClearData,
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Policy,
                title = stringResource(R.string.settings_privacy_title),
                subtitle = stringResource(R.string.settings_privacy_desc),
                testTag = "settings_privacy_button",
                onClick = onOpenPrivacy,
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Description,
                title = stringResource(R.string.settings_terms_title),
                subtitle = stringResource(R.string.settings_terms_desc),
                testTag = "settings_terms_button",
                onClick = onOpenTerms,
            )
        }
    }
}

@Composable
private fun AboutAndGrowthSection(onOpenLicenses: () -> Unit) {
    val context = LocalContext.current
    SilkscreenCard(modifier = Modifier.testTag("settings_about_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(R.string.settings_about_title), style = MaterialTheme.typography.titleMedium)
            SettingsActionRow(
                icon = Icons.Outlined.StarOutline,
                title = stringResource(
                    if (DistributionInfo.IS_FOSS) R.string.settings_star_github else R.string.settings_rate_app,
                ),
                subtitle = stringResource(
                    if (DistributionInfo.IS_FOSS) {
                        R.string.settings_star_github_desc
                    } else {
                        R.string.settings_rate_app_desc
                    },
                ),
                testTag = "settings_rate_button",
                onClick = {
                    val urlRes = if (DistributionInfo.IS_FOSS) R.string.github_repo_url else R.string.play_store_url
                    ShareHelper.openExternalUrl(context, context.getString(urlRes))
                },
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Share,
                title = stringResource(R.string.settings_share_title),
                subtitle = stringResource(R.string.settings_share_desc),
                testTag = "settings_share_button",
                onClick = { ShareHelper.shareAppText(context, DistributionInfo.IS_FOSS) },
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Feedback,
                title = stringResource(R.string.settings_feedback_title),
                subtitle = stringResource(R.string.settings_feedback_desc),
                testTag = "settings_feedback_button",
                onClick = {
                    ShareHelper.sendFeedbackEmail(context, BuildConfig.VERSION_NAME, DistributionInfo.CHANNEL)
                },
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Code,
                title = stringResource(
                    R.string.settings_version_title,
                    BuildConfig.VERSION_NAME,
                    DistributionInfo.CHANNEL,
                ),
                subtitle = stringResource(R.string.settings_version_desc),
                testTag = "settings_licenses_button",
                onClick = onOpenLicenses,
            )
        }
    }
}

@Composable
private fun DeveloperPreviewSection(isPro: Boolean, onToggleProPreview: (Boolean) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    SilkscreenCard(modifier = Modifier.testTag("settings_developer_card")) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("settings_developer_toggle")
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_dev_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(R.string.settings_dev_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.settings_cd_collapse else R.string.settings_cd_expand,
                    ),
                )
            }

            if (expanded) {
                HorizontalDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_pro_preview_title),
                    subtitle = stringResource(R.string.settings_pro_preview_desc),
                    checked = isPro,
                    testTag = "pro_preview_switch",
                    onCheckedChange = onToggleProPreview,
                )
                Text(
                    text = stringResource(
                        R.string.settings_channel_version_code,
                        DistributionInfo.CHANNEL,
                        BuildConfig.VERSION_CODE,
                    ),
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun formatSyncLabel(status: CloudSyncStatus, lastSyncedMs: Long?): String = when (status) {
    CloudSyncStatus.SYNCING -> stringResource(R.string.sync_status_syncing)
    CloudSyncStatus.ERROR -> stringResource(R.string.sync_status_paused)
    CloudSyncStatus.OFFLINE_ONLY -> stringResource(R.string.sync_status_offline)
    CloudSyncStatus.SYNCED -> {
        val time =
            lastSyncedMs?.let {
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
            }
        if (time != null) {
            stringResource(R.string.sync_status_synced_time, time)
        } else {
            stringResource(R.string.sync_status_synced)
        }
    }
    CloudSyncStatus.IDLE -> stringResource(R.string.sync_status_ready)
}
