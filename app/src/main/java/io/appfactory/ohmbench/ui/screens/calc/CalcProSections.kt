package io.appfactory.ohmbench.ui.screens.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.domain.engine.EngineeringFormat
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.ui.components.MetricPill
import io.appfactory.ohmbench.ui.components.ProBadgeChip
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle
import io.appfactory.ohmbench.ui.theme.MonoMetricStyle

@Composable
fun VoltageDividerProSection(uiState: CalcUiState, viewModel: CalcViewModel) {
    SilkscreenCard(modifier = Modifier.testTag("pro_divider_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProBadgeChip(isProUnlocked = true)
                Text(
                    text = stringResource(R.string.calc_gate_divider_title),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.divVinInput,
                    onValueChange = { viewModel.updateDividerInputs(it, uiState.divVoutInput, uiState.divSeries) },
                    label = { Text(stringResource(R.string.div_label_vin), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("div_vin_input"),
                )
                OutlinedTextField(
                    value = uiState.divVoutInput,
                    onValueChange = { viewModel.updateDividerInputs(uiState.divVinInput, it, uiState.divSeries) },
                    label = { Text(stringResource(R.string.div_label_vout), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("div_vout_input"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ESeries.entries.forEach { series ->
                    FilterChip(
                        selected = uiState.divSeries == series,
                        onClick = { viewModel.updateDividerInputs(uiState.divVinInput, uiState.divVoutInput, series) },
                        modifier = Modifier.testTag("div_series_${series.name.lowercase()}"),
                        label = { Text(series.name, maxLines = 1) },
                    )
                }
            }
            VoltageDividerMatchesList(
                matches = uiState.divMatches,
                onSave = viewModel::saveActiveCalculation,
            )
        }
    }
}

@Composable
private fun VoltageDividerMatchesList(
    matches: List<io.appfactory.ohmbench.domain.model.VoltageDividerMatch>,
    onSave: () -> Unit,
) {
    if (matches.isEmpty()) {
        Text(
            text = stringResource(R.string.div_empty_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    matches.forEach { match ->
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text(
                text =
                "R1: ${EngineeringFormat.formatResistance(match.r1Ohms)}  |  " +
                    "R2: ${EngineeringFormat.formatResistance(match.r2Ohms)}",
                style = MonoMetricStyle.copy(textDirection = TextDirection.Ltr),
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    R.string.div_match_vout_format,
                    EngineeringFormat.formatVoltage(match.actualVout),
                    EngineeringFormat.formatPercent(match.errorPercent),
                    EngineeringFormat.formatCurrent(match.quiescentCurrentA),
                ),
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    Button(onClick = onSave, modifier = Modifier.testTag("div_save_button")) {
        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
        Text(stringResource(R.string.div_save_button), modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
fun PcbAndBatteryProSection(uiState: CalcUiState, viewModel: CalcViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PcbTraceCard(uiState, viewModel)
        BatteryRuntimeCard(uiState, viewModel)
    }
}

@Composable
private fun PcbTraceCard(uiState: CalcUiState, viewModel: CalcViewModel) {
    SilkscreenCard(modifier = Modifier.testTag("pro_pcb_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProBadgeChip(isProUnlocked = true)
                Text(stringResource(R.string.pcb_card_title), style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.pcbCurrentInput,
                    onValueChange = { cur ->
                        viewModel.updatePcbInputs(cur, uiState.pcbTempRiseInput, uiState.pcbCopperOzInput)
                    },
                    label = { Text(stringResource(R.string.pcb_label_current), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("pcb_current_input"),
                )
                OutlinedTextField(
                    value = uiState.pcbTempRiseInput,
                    onValueChange = { rise ->
                        viewModel.updatePcbInputs(uiState.pcbCurrentInput, rise, uiState.pcbCopperOzInput)
                    },
                    label = { Text(stringResource(R.string.pcb_label_rise), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("pcb_rise_input"),
                )
                OutlinedTextField(
                    value = uiState.pcbCopperOzInput,
                    onValueChange = { oz ->
                        viewModel.updatePcbInputs(uiState.pcbCurrentInput, uiState.pcbTempRiseInput, oz)
                    },
                    label = { Text(stringResource(R.string.pcb_label_copper), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("pcb_copper_input"),
                )
            }
            uiState.pcbResult?.let { res ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill(
                        stringResource(R.string.pcb_metric_external),
                        "${EngineeringFormat.trimNumber(res.externalWidthMil)} mil / " +
                            "${EngineeringFormat.trimNumber(res.externalWidthMm)} mm",
                        Modifier.weight(1f),
                    )
                    MetricPill(
                        stringResource(R.string.pcb_metric_internal),
                        "${EngineeringFormat.trimNumber(res.internalWidthMil)} mil / " +
                            "${EngineeringFormat.trimNumber(res.internalWidthMm)} mm",
                        Modifier.weight(1f),
                    )
                }
                MetricPill(
                    stringResource(R.string.pcb_metric_via),
                    "${EngineeringFormat.trimNumber(res.viaCurrentCapacityA)} A",
                    Modifier.fillMaxWidth(),
                )
                Button(onClick = viewModel::saveActiveCalculation, modifier = Modifier.testTag("pcb_save_button")) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
                    Text(stringResource(R.string.pcb_save_button), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun BatteryRuntimeCard(uiState: CalcUiState, viewModel: CalcViewModel) {
    SilkscreenCard(modifier = Modifier.testTag("pro_battery_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.batt_card_title), style = MaterialTheme.typography.titleMedium)
            BatteryInputsBlock(uiState = uiState, viewModel = viewModel)
            uiState.battResult?.let { res ->
                val hours = "${EngineeringFormat.trimNumber(res.estimatedHours)} h"
                val days = "${EngineeringFormat.trimNumber(res.estimatedDays)} d"
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill(stringResource(R.string.batt_metric_hours), hours, Modifier.weight(1f))
                    MetricPill(stringResource(R.string.batt_metric_days), days, Modifier.weight(1f))
                }
                Button(
                    onClick = viewModel::saveBatteryRuntimeToBench,
                    modifier = Modifier.testTag("battery_save_button"),
                ) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
                    Text(stringResource(R.string.batt_save_button), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun BatteryInputsBlock(uiState: CalcUiState, viewModel: CalcViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = uiState.battCapInput,
            onValueChange = { cap ->
                viewModel.updateBatteryInputs(
                    cap,
                    uiState.battActiveMaInput,
                    uiState.battSleepMaInput,
                    uiState.battDutyInput,
                )
            },
            label = { Text(stringResource(R.string.batt_label_cap), maxLines = 1) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("batt_cap_input"),
        )
        OutlinedTextField(
            value = uiState.battActiveMaInput,
            onValueChange = { act ->
                viewModel.updateBatteryInputs(
                    uiState.battCapInput,
                    act,
                    uiState.battSleepMaInput,
                    uiState.battDutyInput,
                )
            },
            label = { Text(stringResource(R.string.batt_label_active), maxLines = 1) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("batt_active_input"),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = uiState.battSleepMaInput,
            onValueChange = { slp ->
                viewModel.updateBatteryInputs(
                    uiState.battCapInput,
                    uiState.battActiveMaInput,
                    slp,
                    uiState.battDutyInput,
                )
            },
            label = { Text(stringResource(R.string.batt_label_sleep), maxLines = 1) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("batt_sleep_input"),
        )
        OutlinedTextField(
            value = uiState.battDutyInput,
            onValueChange = { duty ->
                viewModel.updateBatteryInputs(
                    uiState.battCapInput,
                    uiState.battActiveMaInput,
                    uiState.battSleepMaInput,
                    duty,
                )
            },
            label = { Text(stringResource(R.string.batt_label_duty), maxLines = 1) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("batt_duty_input"),
        )
    }
}
