package io.appfactory.ohmbench.ui.screens.lab

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.domain.model.PinoutCard
import io.appfactory.ohmbench.domain.model.PinoutCatalog
import io.appfactory.ohmbench.ui.components.ProUpgradeGateCard
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle
import io.appfactory.ohmbench.ui.theme.MonoMetricStyle

@Composable
fun LabScreen(
    uiState: LabUiState,
    isProUnlocked: Boolean,
    onEnableProPreview: () -> Unit,
    viewModel: LabViewModel,
    modifier: Modifier = Modifier,
    onViewPlans: (() -> Unit)? = null,
) {
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LabTab.entries.forEach { tab ->
                FilterChip(
                    selected = uiState.activeTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    modifier = Modifier.testTag("lab_tab_${tab.name.lowercase()}"),
                    label = {
                        val baseLabel = stringResource(tab.labelRes)
                        val display =
                            if (tab.isPro && !isProUnlocked) {
                                stringResource(R.string.calc_tool_pro_suffix, baseLabel)
                            } else {
                                baseLabel
                            }
                        Text(display, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                )
            }
        }

        when (uiState.activeTab) {
            LabTab.PINOUTS -> PinoutsSection(query = uiState.pinoutQuery, onQueryChange = viewModel::updatePinoutQuery)
            LabTab.SIMULATOR ->
                if (isProUnlocked) {
                    SimulatorProSection(uiState = uiState, viewModel = viewModel)
                } else {
                    ProUpgradeGateCard(
                        featureTitle = stringResource(R.string.lab_gate_sim_title),
                        description = stringResource(R.string.lab_gate_sim_desc),
                        onEnableProPreview = onEnableProPreview,
                        onViewPlans = onViewPlans,
                    )
                }
            LabTab.AI_ADVISOR ->
                if (isProUnlocked) {
                    AiAdvisorProSection(
                        uiState = uiState,
                        isCloudConfigured = viewModel.isCloudAiConfigured,
                        viewModel = viewModel,
                    )
                } else {
                    ProUpgradeGateCard(
                        featureTitle = stringResource(R.string.lab_gate_ai_title),
                        description = stringResource(R.string.lab_gate_ai_desc),
                        onEnableProPreview = onEnableProPreview,
                        onViewPlans = onViewPlans,
                    )
                }
        }

        uiState.savedBanner?.let {
            Text(it.asString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PinoutsSection(query: String, onQueryChange: (String) -> Unit) {
    val q = query.trim().lowercase()
    val filtered =
        if (q.isEmpty()) {
            PinoutCatalog.allCards
        } else {
            PinoutCatalog.allCards.filter { card ->
                card.title.lowercase().contains(q) ||
                    card.packageType.lowercase().contains(q) ||
                    card.summary.lowercase().contains(q) ||
                    card.pins.any { it.name.lowercase().contains(q) || it.role.lowercase().contains(q) }
            }
        }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = {
            Text(
                text = stringResource(R.string.pinout_search_label),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("pinout_search_input"),
    )

    if (filtered.isEmpty()) {
        SilkscreenCard {
            Text(
                text = stringResource(R.string.pinout_empty_match, query),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp),
            )
        }
    } else {
        filtered.forEach { card ->
            PinoutDetailCard(card)
        }
    }
}

@Composable
private fun PinoutDetailCard(card: PinoutCard) {
    val localizedTitle = PinoutCatalog.titleRes(card.id)?.let { stringResource(it) } ?: card.title
    val localizedSummary = PinoutCatalog.summaryRes(card.id)?.let { stringResource(it) } ?: card.summary
    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = localizedTitle,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = card.packageType,
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
            Text(
                text = localizedSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = card.keyRatings,
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.secondary,
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            card.pins.forEach { pin ->
                val localizedRole =
                    PinoutCatalog.pinRoleRes(card.id, pin.pinNumber)?.let { stringResource(it) } ?: pin.role
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = pin.pinNumber,
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Text(
                        text = pin.name,
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = localizedRole,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
