package io.appfactory.ohmbench.ui.screens.bench

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.platform.AccountState
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.platform.DistributionInfo
import io.appfactory.ohmbench.ui.components.ProBadgeChip
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle

@Composable
fun BenchSettingsCard(uiState: BenchUiState, onOpenSettings: () -> Unit, onOpenSubscription: () -> Unit) {
    val isPro = uiState.tier == AppTier.PRO
    val accountSummary =
        when (val account = uiState.accountState) {
            is AccountState.SignedIn -> "${account.displayName} (${stringResource(account.provider.labelRes)})"
            AccountState.SignedOut ->
                stringResource(
                    if (DistributionInfo.IS_FOSS) {
                        R.string.bench_account_summary_foss
                    } else {
                        R.string.bench_account_summary_play_offline
                    },
                )
        }

    SilkscreenCard(modifier = Modifier.testTag("bench_settings_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.bench_settings_card_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = accountSummary,
                        style = MonoCaptionStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ProBadgeChip(isProUnlocked = isPro)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f).testTag("bench_open_settings_button"),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = null)
                    Text(
                        text = stringResource(R.string.bench_btn_settings),
                        modifier = Modifier.padding(start = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onOpenSubscription,
                    modifier = Modifier.weight(1f).testTag("bench_open_subscription_button"),
                ) {
                    Icon(Icons.Outlined.WorkspacePremium, contentDescription = null)
                    Text(
                        text = stringResource(if (isPro) R.string.bench_btn_pro_plan else R.string.bench_btn_plans),
                        modifier = Modifier.padding(start = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
