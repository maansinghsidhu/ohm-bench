package io.appfactory.ohmbench.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.BuildConfig
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.data.local.ThemeMode
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.platform.AccountState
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

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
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
        onDismissLogout = { showLogoutDialog = false },
        onDismissClearCache = { showClearCacheDialog = false },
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
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
        },
        title = { Text("Settings & Account", maxLines = 1, overflow = TextOverflow.Ellipsis) },
    )
}

@Composable
private fun SettingsContentColumn(
    uiState: BenchUiState,
    viewModel: BenchViewModel,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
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
        DataAndPrivacySection(
            onExportJson = { viewModel.exportJsonBackup(context) },
            onRequestClearData = onRequestClearData,
            onOpenPrivacy = { onOpenLegal(LegalDocumentType.PRIVACY_POLICY) },
            onOpenTerms = { onOpenLegal(LegalDocumentType.TERMS_OF_SERVICE) },
        )
        AboutAndGrowthSection(onOpenLicenses = { onOpenLegal(LegalDocumentType.OPEN_SOURCE_LICENSES) })
        DeveloperPreviewSection(
            isPro = uiState.tier == AppTier.PRO,
            onToggleProPreview = viewModel::setProPreview,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SettingsDialogCoordinator(
    uiState: BenchUiState,
    viewModel: BenchViewModel,
    showLogoutDialog: Boolean,
    showClearCacheDialog: Boolean,
    onDismissLogout: () -> Unit,
    onDismissClearCache: () -> Unit,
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
            Text("Account & Cloud Sync", style = MaterialTheme.typography.titleMedium)
            if (!uiState.authCapabilities.isSignInSupported) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("100% Offline FOSS Edition", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Zero internet permissions or cloud servers. Use local JSON/CSV/PDF backup below.",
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
        }
    }
}

@Composable
private fun SignedOutAccountBlock(onOpenAuth: () -> Unit) {
    Text(
        text =
        "Sign in optionally with Google or Email to back up saved calculations, BOM lists, and preferences " +
            "to your private cloud vault.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(
        onClick = onOpenAuth,
        modifier = Modifier.fillMaxWidth().testTag("settings_sign_in_button"),
    ) {
        Icon(Icons.Outlined.CloudSync, contentDescription = null)
        Text("Sign In / Create Account", modifier = Modifier.padding(start = 8.dp), maxLines = 1)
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
                text = if (uiState.syncState.status == CloudSyncStatus.SYNCING) "Syncing..." else "Sync Now",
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
            Text("Log Out", modifier = Modifier.padding(start = 6.dp), maxLines = 1)
        }
    }
    OutlinedButton(
        onClick = onRequestDelete,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().testTag("settings_delete_account_button"),
    ) {
        Icon(Icons.Outlined.DeleteForever, contentDescription = null)
        Text("Delete Account", modifier = Modifier.padding(start = 6.dp), maxLines = 1)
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
                text = account.email.ifBlank { account.provider.label },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val syncLabel = formatSyncLabel(syncState.status, syncState.lastSyncedAtMs)
            Text(
                text = "${account.provider.label} • $syncLabel",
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
                    Text("Subscription & Plan", style = MaterialTheme.typography.titleMedium)
                }
                ProBadgeChip(isProUnlocked = isPro)
            }
            Text(
                text =
                if (isPro) {
                    "OhmBench Pro active — all oscilloscope simulators, divider optimizer, BOM exports & AI Advisor."
                } else {
                    "Current plan: Free Core (ad-free). Explore Pro simulators, BOM PDF/CSV export & pricing."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpenSubscription,
                modifier = Modifier.fillMaxWidth().testTag("settings_open_subscription_button"),
            ) {
                Text("Manage Plan & Compare Features", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun AppPreferencesSection(uiState: BenchUiState, viewModel: BenchViewModel) {
    val prefs = uiState.userPrefs
    SilkscreenCard(modifier = Modifier.testTag("settings_preferences_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("App Preferences", style = MaterialTheme.typography.titleMedium)
            Text("Theme", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                        label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            SettingsSwitchRow(
                title = "Material You Dynamic Color",
                subtitle = "Use Android 12+ wallpaper palette instead of signature Solder-Mask colors",
                checked = prefs.dynamicColor,
                testTag = "dynamic_color_switch",
                onCheckedChange = viewModel::setDynamicColor,
            )
            SettingsSwitchRow(
                title = "Tactile Haptic Detents",
                subtitle = "Subtle vibration when tapping axial resistor bands and color swatches",
                checked = prefs.hapticsEnabled,
                testTag = "settings_haptics_switch",
                onCheckedChange = viewModel::setHapticsEnabled,
            )
            Text("Default Resistor Bands & E-Series", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BandCount.entries.forEach { count ->
                    FilterChip(
                        selected = prefs.defaultBandCount == count,
                        onClick = { viewModel.setDefaultBandCount(count) },
                        label = { Text(count.label, maxLines = 1) },
                    )
                }
                ESeries.entries.forEach { series ->
                    FilterChip(
                        selected = prefs.defaultESeries == series,
                        onClick = { viewModel.setDefaultESeries(series) },
                        label = { Text(series.name, maxLines = 1) },
                    )
                }
            }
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
            Text("Data & Privacy", style = MaterialTheme.typography.titleMedium)
            SettingsActionRow(
                icon = Icons.Outlined.Download,
                title = "Export Local Backup (JSON)",
                subtitle = "Save or share all calculations and BOM parts",
                testTag = "settings_export_backup_button",
                onClick = onExportJson,
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.DeleteForever,
                title = "Clear Local Calculations & BOM",
                subtitle = "Remove on-device saved history and BOM items",
                testTag = "settings_clear_cache_button",
                onClick = onRequestClearData,
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Policy,
                title = "Privacy Policy",
                subtitle = "How OhmBench protects your local & optional cloud data",
                testTag = "settings_privacy_button",
                onClick = onOpenPrivacy,
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Description,
                title = "Terms of Service",
                subtitle = "Apache 2.0 license and engineering disclaimer",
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
            Text("About & Growth", style = MaterialTheme.typography.titleMedium)
            SettingsActionRow(
                icon = Icons.Outlined.StarOutline,
                title = if (DistributionInfo.IS_FOSS) "Star on GitHub" else "Rate OhmBench",
                subtitle =
                if (DistributionInfo.IS_FOSS) {
                    "View source & releases"
                } else {
                    "Support indie open-source tools"
                },
                testTag = "settings_rate_button",
                onClick = {
                    val urlRes = if (DistributionInfo.IS_FOSS) R.string.github_repo_url else R.string.play_store_url
                    ShareHelper.openExternalUrl(context, context.getString(urlRes))
                },
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Share,
                title = "Share OhmBench",
                subtitle = "Send link to classmates, lab partners, or makers",
                testTag = "settings_share_button",
                onClick = { ShareHelper.shareAppText(context, DistributionInfo.IS_FOSS) },
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Feedback,
                title = "Send Feedback",
                subtitle = "Report a bug or suggest a new electronics calculator",
                testTag = "settings_feedback_button",
                onClick = {
                    ShareHelper.sendFeedbackEmail(context, BuildConfig.VERSION_NAME, DistributionInfo.CHANNEL)
                },
            )
            HorizontalDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Code,
                title = "Version ${BuildConfig.VERSION_NAME} (${DistributionInfo.CHANNEL})",
                subtitle = "Tap to view open-source licenses",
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
                    Text("Developer & Preview", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Test Free & Pro features before Play Billing goes live",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                )
            }

            if (expanded) {
                HorizontalDivider()
                SettingsSwitchRow(
                    title = "Pro Preview Mode",
                    subtitle = "Toggle Free <-> Pro Preview to test 555 Sim, Divider, PCB, BOM & AI Advisor",
                    checked = isPro,
                    testTag = "pro_preview_switch",
                    onCheckedChange = onToggleProPreview,
                )
                Text(
                    text = "Channel: ${DistributionInfo.CHANNEL} • VersionCode: ${BuildConfig.VERSION_CODE}",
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
            Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

private fun formatSyncLabel(status: CloudSyncStatus, lastSyncedMs: Long?): String = when (status) {
    CloudSyncStatus.SYNCING -> "Syncing..."
    CloudSyncStatus.ERROR -> "Sync paused"
    CloudSyncStatus.OFFLINE_ONLY -> "Offline only"
    CloudSyncStatus.SYNCED -> {
        val time =
            lastSyncedMs?.let {
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
            }
        if (time != null) "Synced $time" else "Synced"
    }
    CloudSyncStatus.IDLE -> "Ready to sync"
}
