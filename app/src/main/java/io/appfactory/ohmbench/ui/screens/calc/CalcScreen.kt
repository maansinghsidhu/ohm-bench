package io.appfactory.ohmbench.ui.screens.calc

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.domain.engine.EngineeringFormat
import io.appfactory.ohmbench.domain.engine.OhmsLawLedEngine
import io.appfactory.ohmbench.domain.model.LedResistorResult
import io.appfactory.ohmbench.domain.model.OhmsLawResult
import io.appfactory.ohmbench.ui.components.MetricPill
import io.appfactory.ohmbench.ui.components.ProUpgradeGateCard
import io.appfactory.ohmbench.ui.components.SilkscreenCard

@Composable
fun CalcScreen(
    uiState: CalcUiState,
    isProUnlocked: Boolean,
    onEnableProPreview: () -> Unit,
    viewModel: CalcViewModel,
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
        CalcToolSelectorRow(
            activeTool = uiState.activeTool,
            isProUnlocked = isProUnlocked,
            onSelect = viewModel::selectTool,
        )

        when (uiState.activeTool) {
            CalcTool.OHMS_LAW -> OhmsLawSection(uiState, viewModel)
            CalcTool.SERIES_PARALLEL -> SeriesParallelSection(uiState, viewModel)
            CalcTool.LED_RESISTOR -> LedResistorSection(uiState, viewModel)
            CalcTool.VOLTAGE_DIVIDER ->
                if (isProUnlocked) {
                    VoltageDividerProSection(uiState, viewModel)
                } else {
                    ProUpgradeGateCard(
                        featureTitle = stringResource(R.string.calc_gate_divider_title),
                        description = stringResource(R.string.calc_gate_divider_desc),
                        onEnableProPreview = onEnableProPreview,
                        onViewPlans = onViewPlans,
                    )
                }
            CalcTool.PCB_BATTERY ->
                if (isProUnlocked) {
                    PcbAndBatteryProSection(uiState, viewModel)
                } else {
                    ProUpgradeGateCard(
                        featureTitle = stringResource(R.string.calc_gate_pcb_title),
                        description = stringResource(R.string.calc_gate_pcb_desc),
                        onEnableProPreview = onEnableProPreview,
                        onViewPlans = onViewPlans,
                    )
                }
        }

        uiState.savedBanner?.let { msg ->
            Text(
                text = msg.asString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("calc_saved_banner"),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalcToolSelectorRow(activeTool: CalcTool, isProUnlocked: Boolean, onSelect: (CalcTool) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CalcTool.entries.forEach { tool ->
            FilterChip(
                selected = activeTool == tool,
                onClick = { onSelect(tool) },
                modifier = Modifier.testTag("calc_tool_${tool.name.lowercase()}"),
                label = {
                    val baseLabel = stringResource(tool.labelRes)
                    val display =
                        if (tool.isPro && !isProUnlocked) {
                            stringResource(R.string.calc_tool_pro_suffix, baseLabel)
                        } else {
                            baseLabel
                        }
                    Text(text = display, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
            )
        }
    }
}

@Composable
private fun OhmsLawSection(uiState: CalcUiState, viewModel: CalcViewModel) {
    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.ohms_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            OhmsInputsGrid(uiState = uiState, viewModel = viewModel)
            OhmsResultBlock(
                result = uiState.ohmsResult,
                onSave = viewModel::saveActiveCalculation,
                onClear = { viewModel.updateOhmsInputs("", "", "", "") },
            )
        }
    }
}

@Composable
private fun OhmsInputsGrid(uiState: CalcUiState, viewModel: CalcViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OhmsInputField(
                value = uiState.voltageInput,
                onValueChange = { v ->
                    viewModel.updateOhmsInputs(v, uiState.currentMaInput, uiState.resistanceInput, uiState.powerInput)
                },
                labelRes = R.string.ohms_label_voltage,
                tag = "ohms_voltage_input",
                modifier = Modifier.weight(1f),
            )
            OhmsInputField(
                value = uiState.currentMaInput,
                onValueChange = { i ->
                    viewModel.updateOhmsInputs(uiState.voltageInput, i, uiState.resistanceInput, uiState.powerInput)
                },
                labelRes = R.string.ohms_label_current,
                tag = "ohms_current_input",
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OhmsInputField(
                value = uiState.resistanceInput,
                onValueChange = { r ->
                    viewModel.updateOhmsInputs(uiState.voltageInput, uiState.currentMaInput, r, uiState.powerInput)
                },
                labelRes = R.string.ohms_label_resistance,
                tag = "ohms_resistance_input",
                modifier = Modifier.weight(1f),
            )
            OhmsInputField(
                value = uiState.powerInput,
                onValueChange = { p ->
                    viewModel.updateOhmsInputs(uiState.voltageInput, uiState.currentMaInput, uiState.resistanceInput, p)
                },
                labelRes = R.string.ohms_label_power,
                tag = "ohms_power_input",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OhmsInputField(
    value: String,
    onValueChange: (String) -> Unit,
    labelRes: Int,
    tag: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(
                stringResource(labelRes),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        singleLine = true,
        modifier = modifier.testTag(tag),
    )
}

@Composable
private fun OhmsResultBlock(result: OhmsLawResult?, onSave: () -> Unit, onClear: () -> Unit) {
    if (result == null) {
        Text(
            text = stringResource(R.string.ohms_hint_enter_two),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("ohms_hint_enter_two"),
        )
        OutlinedButton(onClick = onClear, modifier = Modifier.testTag("ohms_clear_button")) {
            Text(stringResource(R.string.action_clear), maxLines = 1)
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill(
            stringResource(R.string.ohms_metric_voltage),
            EngineeringFormat.formatVoltage(result.voltageV),
            Modifier.weight(1f),
        )
        MetricPill(
            stringResource(R.string.ohms_metric_current),
            EngineeringFormat.formatCurrent(result.currentA),
            Modifier.weight(1f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill(
            stringResource(R.string.ohms_metric_resistance),
            EngineeringFormat.formatResistance(result.resistanceOhms),
            Modifier.weight(1f).testTag("ohms_solved_resistance"),
        )
        MetricPill(
            stringResource(R.string.ohms_metric_power),
            EngineeringFormat.formatPower(result.powerW),
            Modifier.weight(1f),
        )
    }
    MetricPill(
        stringResource(R.string.ohms_metric_recommended_rating),
        stringResource(OhmsLawLedEngine.recommendWattageRes(result.powerW)),
        Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onSave, modifier = Modifier.testTag("ohms_save_button")) {
            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
            Text(stringResource(R.string.action_save_to_bench), modifier = Modifier.padding(start = 6.dp))
        }
        OutlinedButton(onClick = onClear, modifier = Modifier.testTag("ohms_clear_button")) {
            Text(stringResource(R.string.action_clear), maxLines = 1)
        }
    }
}

@Composable
private fun SeriesParallelSection(uiState: CalcUiState, viewModel: CalcViewModel) {
    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (uiState.spCapacitorMode) R.string.sp_title_capacitors else R.string.sp_title_resistors,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.sp_cap_mode), style = MaterialTheme.typography.labelMedium)
                    Switch(
                        checked = uiState.spCapacitorMode,
                        onCheckedChange = { viewModel.updateSeriesParallel(uiState.spValuesInput, it) },
                        modifier = Modifier.testTag("sp_capacitor_switch"),
                    )
                }
            }
            OutlinedTextField(
                value = uiState.spValuesInput,
                onValueChange = { viewModel.updateSeriesParallel(it, uiState.spCapacitorMode) },
                label = {
                    Text(
                        stringResource(R.string.sp_values_label),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("sp_values_input"),
            )
            uiState.spResult?.let { res ->
                val fmt: (Double) -> String =
                    if (res.isCapacitorMode) {
                        { EngineeringFormat.formatCapacitance(it * 1e-6) }
                    } else {
                        { EngineeringFormat.formatResistance(it) }
                    }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill(
                        stringResource(R.string.sp_metric_series),
                        fmt(res.seriesValue),
                        Modifier.weight(1f).testTag("sp_series_pill"),
                    )
                    MetricPill(
                        stringResource(R.string.sp_metric_parallel),
                        fmt(res.parallelValue),
                        Modifier.weight(1f).testTag("sp_parallel_pill"),
                    )
                }
                Button(onClick = viewModel::saveActiveCalculation, modifier = Modifier.testTag("sp_save_button")) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
                    Text(stringResource(R.string.action_save_to_bench), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun LedResistorSection(uiState: CalcUiState, viewModel: CalcViewModel) {
    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.led_title), style = MaterialTheme.typography.titleMedium)
            LedPresetChipsRow(uiState = uiState, viewModel = viewModel)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.ledSupplyInput,
                    onValueChange = { vs ->
                        viewModel.updateLedInputs(
                            vs,
                            uiState.ledForwardInput,
                            uiState.ledCurrentMaInput,
                            uiState.ledCountInput,
                        )
                    },
                    label = { Text(stringResource(R.string.led_label_vs), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("led_supply_input"),
                )
                OutlinedTextField(
                    value = uiState.ledForwardInput,
                    onValueChange = { vf ->
                        viewModel.updateLedInputs(
                            uiState.ledSupplyInput,
                            vf,
                            uiState.ledCurrentMaInput,
                            uiState.ledCountInput,
                        )
                    },
                    label = { Text(stringResource(R.string.led_label_vf), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("led_forward_input"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.ledCurrentMaInput,
                    onValueChange = { cur ->
                        viewModel.updateLedInputs(
                            uiState.ledSupplyInput,
                            uiState.ledForwardInput,
                            cur,
                            uiState.ledCountInput,
                        )
                    },
                    label = { Text(stringResource(R.string.led_label_if), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("led_current_input"),
                )
                OutlinedTextField(
                    value = uiState.ledCountInput,
                    onValueChange = { cnt ->
                        viewModel.updateLedInputs(
                            uiState.ledSupplyInput,
                            uiState.ledForwardInput,
                            uiState.ledCurrentMaInput,
                            cnt,
                        )
                    },
                    label = { Text(stringResource(R.string.led_label_count), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("led_count_input"),
                )
            }
            LedResultBlock(
                result = uiState.ledResult,
                supplyVoltageV = uiState.ledSupplyInput.toDoubleOrNull() ?: 0.0,
                onSave = viewModel::saveActiveCalculation,
            )
        }
    }
}

@Composable
private fun LedPresetChipsRow(uiState: CalcUiState, viewModel: CalcViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val presets =
            listOf(
                Triple("red", R.string.led_preset_red, "2.0"),
                Triple("green", R.string.led_preset_green, "2.2"),
                Triple("white", R.string.led_preset_white, "3.2"),
            )
        presets.forEach { (tagSuffix, labelRes, vf) ->
            AssistChip(
                onClick = {
                    viewModel.updateLedInputs(
                        uiState.ledSupplyInput,
                        vf,
                        uiState.ledCurrentMaInput,
                        uiState.ledCountInput,
                    )
                },
                modifier = Modifier.testTag("led_preset_$tagSuffix"),
                label = { Text(stringResource(labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun LedResultBlock(result: LedResistorResult?, supplyVoltageV: Double, onSave: () -> Unit) {
    if (result == null) return
    if (result.warning != null) {
        val warningText =
            if (result.exactOhms == 0.0) {
                stringResource(
                    R.string.led_warning_under_voltage,
                    EngineeringFormat.formatVoltage(supplyVoltageV),
                    EngineeringFormat.formatVoltage(result.totalDropV),
                )
            } else {
                stringResource(R.string.led_warning_low_headroom)
            }
        Text(warningText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill(
            stringResource(R.string.led_metric_nearest_e24),
            EngineeringFormat.formatResistance(result.nearestE24Ohms),
            Modifier.weight(1f),
        )
        MetricPill(
            stringResource(R.string.led_metric_exact_r),
            EngineeringFormat.formatResistance(result.exactOhms),
            Modifier.weight(1f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill(
            stringResource(R.string.led_metric_actual_i),
            "${EngineeringFormat.trimNumber(result.actualCurrentMa)} mA",
            Modifier.weight(1f),
        )
        val wattageText =
            if (result.exactOhms == 0.0) {
                stringResource(R.string.wattage_na)
            } else {
                stringResource(OhmsLawLedEngine.recommendWattageRes(result.resistorPowerW))
            }
        MetricPill(stringResource(R.string.led_metric_wattage), wattageText, Modifier.weight(1f))
    }
    Button(onClick = onSave, modifier = Modifier.testTag("led_save_button")) {
        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
        Text(stringResource(R.string.led_save_button), modifier = Modifier.padding(start = 6.dp))
    }
}
