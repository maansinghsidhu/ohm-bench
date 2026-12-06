package io.appfactory.ohmbench.ui.screens.bench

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.ui.components.ProBadgeChip
import io.appfactory.ohmbench.ui.components.ProUpgradeGateCard
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle
import io.appfactory.ohmbench.ui.theme.MonoMetricStyle

@Composable
fun BenchScreen(
    uiState: BenchUiState,
    viewModel: BenchViewModel,
    onOpenSettings: () -> Unit,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPro = uiState.tier == AppTier.PRO
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BenchSettingsCard(
            uiState = uiState,
            onOpenSettings = onOpenSettings,
            onOpenSubscription = onOpenSubscription,
        )

        if (isPro) {
            BomNotebookProCard(uiState = uiState, viewModel = viewModel)
        } else {
            ProUpgradeGateCard(
                featureTitle = stringResource(R.string.bench_gate_bom_title),
                description = stringResource(R.string.bench_gate_bom_desc),
                onEnableProPreview = { viewModel.setProPreview(true) },
                onViewPlans = onOpenSubscription,
            )
        }

        SavedCalculationsCard(uiState = uiState, onDelete = viewModel::deleteCalculation)
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun BomNotebookProCard(uiState: BenchUiState, viewModel: BenchViewModel) {
    val context = LocalContext.current
    val draft = uiState.bomDraft

    SilkscreenCard(modifier = Modifier.testTag("pro_bom_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProBadgeChip(isProUnlocked = true)
                Text(stringResource(R.string.bench_bom_title), style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.projectName,
                    onValueChange = { viewModel.updateBomDraft(draft.copy(projectName = it)) },
                    label = { Text(stringResource(R.string.bench_bom_label_project), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f).testTag("bom_project_input"),
                )
                OutlinedTextField(
                    value = draft.refDes,
                    onValueChange = { viewModel.updateBomDraft(draft.copy(refDes = it)) },
                    label = { Text(stringResource(R.string.bench_bom_label_refdes), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f).testTag("bom_refdes_input"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.value,
                    onValueChange = { viewModel.updateBomDraft(draft.copy(value = it)) },
                    label = { Text(stringResource(R.string.bench_bom_label_value), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f).testTag("bom_value_input"),
                )
                OutlinedTextField(
                    value = draft.packageType,
                    onValueChange = { viewModel.updateBomDraft(draft.copy(packageType = it)) },
                    label = { Text(stringResource(R.string.bench_bom_label_pkg), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f).testTag("bom_pkg_input"),
                )
                OutlinedTextField(
                    value = draft.quantity,
                    onValueChange = { viewModel.updateBomDraft(draft.copy(quantity = it)) },
                    label = { Text(stringResource(R.string.bench_bom_label_qty), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f).testTag("bom_qty_input"),
                )
            }
            BomActionButtonsRow(
                onAdd = viewModel::addBomItem,
                onExportCsv = { viewModel.exportCsv(context) },
                onExportPdf = { viewModel.exportPdf(context) },
            )
            uiState.exportMessage?.let { msg ->
                Text(
                    msg.asString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.testTag("bom_export_message"),
                )
            }
            BomItemsListSection(items = uiState.bomItems, onDelete = viewModel::deleteBomItem)
        }
    }
}

@Composable
private fun BomActionButtonsRow(onAdd: () -> Unit, onExportCsv: () -> Unit, onExportPdf: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = onAdd, modifier = Modifier.testTag("bom_add_button")) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Text(
                stringResource(R.string.bench_bom_btn_add),
                modifier = Modifier.padding(start = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(onClick = onExportCsv, modifier = Modifier.testTag("bom_export_csv_button")) {
            Icon(Icons.Outlined.Description, contentDescription = null)
            Text(
                stringResource(R.string.bench_bom_btn_csv),
                modifier = Modifier.padding(start = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(onClick = onExportPdf, modifier = Modifier.testTag("bom_export_pdf_button")) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
            Text(
                stringResource(R.string.bench_bom_btn_pdf),
                modifier = Modifier.padding(start = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BomItemsListSection(
    items: List<io.appfactory.ohmbench.data.local.db.BomItemEntity>,
    onDelete: (Long) -> Unit,
) {
    if (items.isEmpty()) {
        Text(
            text = stringResource(R.string.bench_bom_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    HorizontalDivider()
    items.forEachIndexed { idx, item ->
        val summaryLine =
            "${item.referenceDesignator} • ${item.componentValue} (${item.packageType}) ×${item.quantity}"
        Row(
            modifier = Modifier.fillMaxWidth().testTag("bom_item_row_$idx"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summaryLine,
                    style = MonoMetricStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.projectName,
                    style = MonoCaptionStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = { onDelete(item.id) },
                modifier = Modifier.testTag("bom_delete_button_$idx"),
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.bench_bom_cd_delete))
            }
        }
    }
}

@Composable
private fun SavedCalculationsCard(uiState: BenchUiState, onDelete: (Long) -> Unit) {
    SilkscreenCard(modifier = Modifier.testTag("saved_calculations_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.bench_saved_calcs_title, uiState.calculations.size),
                style = MaterialTheme.typography.titleMedium,
            )
            if (uiState.calculations.isEmpty()) {
                Text(
                    text = stringResource(R.string.bench_saved_calcs_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                uiState.calculations.forEachIndexed { idx, calc ->
                    val localizedCat = localizedCategoryLabel(calc.category)
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("calc_item_row_$idx"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "[$localizedCat] ${calc.title}",
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = calc.summary,
                                style = MonoCaptionStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { onDelete(calc.id) },
                            modifier = Modifier.testTag("calc_delete_button_$idx"),
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.bench_saved_calcs_cd_delete),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun localizedCategoryLabel(raw: String): String {
    val resId =
        when (raw) {
            "Resistor" -> R.string.nav_resistor
            "SMD" -> R.string.nav_smd
            "Ohm's Law" -> R.string.calc_tool_ohms_law
            "LED" -> R.string.calc_tool_led
            "Divider" -> R.string.calc_tool_divider
            "Capacitors" -> R.string.bench_cat_capacitors
            "Resistors" -> R.string.bench_cat_resistors
            "PCB Trace" -> R.string.bench_cat_pcb_trace
            "Battery" -> R.string.bench_cat_battery
            "555 Timer" -> R.string.bench_cat_timer_555
            "Filter" -> R.string.bench_cat_filter
            else -> null
        }
    return resId?.let { stringResource(it) } ?: raw
}
