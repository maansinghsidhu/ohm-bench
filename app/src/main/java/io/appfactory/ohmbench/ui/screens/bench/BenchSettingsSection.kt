package io.appfactory.ohmbench.ui.screens.bench

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.data.local.ThemeMode
import io.appfactory.ohmbench.platform.AccountState
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.platform.DistributionInfo
import io.appfactory.ohmbench.ui.components.ProBadgeChip
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle

@Composable
fun BenchSettingsCard(
    uiState: BenchUiState,
    onToggleProPreview: (Boolean) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleSignIn: () -> Unit,
) {
    val isPro = uiState.tier == AppTier.PRO
    SilkscreenCard(modifier = Modifier.testTag("bench_settings_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProPreviewToggleRow(isPro = isPro, onToggleProPreview = onToggleProPreview)
            HorizontalDivider()
            AppearanceSettingsBlock(
                themeMode = uiState.userPrefs.themeMode,
                dynamicColor = uiState.userPrefs.dynamicColor,
                onSelectTheme = onSelectTheme,
                onToggleDynamicColor = onToggleDynamicColor,
            )
            HorizontalDivider()
            AccountDistributionRow(accountState = uiState.accountState, onToggleSignIn = onToggleSignIn)
        }
    }
}

@Composable
private fun ProPreviewToggleRow(
    isPro: Boolean,
    onToggleProPreview: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Pro Preview Mode", style = MaterialTheme.typography.titleMedium)
                ProBadgeChip(isProUnlocked = isPro)
            }
            Text(
                text = "Switch Free <-> Pro Preview to test Divider, 555/Filter Sim, PCB, BOM & AI Advisor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = isPro,
            onCheckedChange = onToggleProPreview,
            modifier = Modifier.testTag("pro_preview_switch"),
        )
    }
}

@Composable
private fun AppearanceSettingsBlock(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
) {
    Text("Appearance", style = MaterialTheme.typography.titleSmall)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThemeMode.entries.forEach { mode ->
            FilterChip(
                selected = themeMode == mode,
                onClick = { onSelectTheme(mode) },
                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Material You Dynamic Color", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Optional Android 12+ wallpaper palette (off by default for PCB Solder-Mask identity)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = dynamicColor,
            onCheckedChange = onToggleDynamicColor,
            modifier = Modifier.testTag("dynamic_color_switch"),
        )
    }
}

@Composable
private fun AccountDistributionRow(
    accountState: AccountState,
    onToggleSignIn: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Channel: ${DistributionInfo.CHANNEL}", style = MonoCaptionStyle)
            val accountLabel =
                when (accountState) {
                    is AccountState.SignedIn -> "${accountState.displayName} (${accountState.provider})"
                    AccountState.SignedOut -> "Offline local mode (no account needed)"
                }
            Text(
                text = accountLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(
            onClick = onToggleSignIn,
            modifier = Modifier.testTag("account_toggle_button"),
        ) {
            val btnText = if (accountState is AccountState.SignedIn) "Sign Out" else "Profile"
            Text(btnText, maxLines = 1)
        }
    }
}
