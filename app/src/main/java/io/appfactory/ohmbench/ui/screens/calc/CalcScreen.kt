package io.appfactory.ohmbench.ui.screens.calc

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
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.domain.engine.EngineeringFormat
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
                        featureTitle = "Voltage Divider E-Series Optimizer",
                        description =
                        "Finds exact 2-resistor E12/E24/E96 combinations ranked by lowest % error and " +
                            "quiescent current.",
                        onEnableProPreview = onEnableProPreview,
                        onViewPlans = onViewPlans,
                    )
                }
            CalcTool.PCB_BATTERY ->
                if (isProUnlocked) {
                    PcbAndBatteryProSection(uiState, viewModel)
                } else {
                    ProUpgradeGateCard(
                        featureTitle = "IPC-2221 PCB Trace & Battery Runtime",
                        description =
                        "Computes external/internal PCB copper trace widths, via current capacity, " +
                            "and duty-cycled battery runtime.",
                        onEnableProPreview = onEnableProPreview,
                        onViewPlans = onViewPlans,
                    )
                }
        }

        uiState.savedBanner?.let { msg ->
            Text(text = msg, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun CalcToolSelectorRow(activeTool: CalcTool, isProUnlocked: Boolean, onSelect: (CalcTool) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CalcTool.entries.forEach { tool ->
            FilterChip(
                selected = activeTool == tool,
                onClick = { onSelect(tool) },
                modifier = Modifier.testTag("calc_tool_${tool.name.lowercase()}"),
                label = {
                    val suffix = if (tool.isPro && !isProUnlocked) " • PRO" else ""
                    Text(text = "${tool.label}$suffix", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                text = "Ohm's Law & Power Solver (Enter Any 2)",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.voltageInput,
                    onValueChange = { v ->
                        viewModel.updateOhmsInputs(
                            v,
                            uiState.currentMaInput,
                            uiState.resistanceInput,
                            uiState.powerInput,
                        )
                    },
                    label = { Text("Voltage (V)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("ohms_voltage_input"),
                )
                OutlinedTextField(
                    value = uiState.currentMaInput,
                    onValueChange = { i ->
                        viewModel.updateOhmsInputs(uiState.voltageInput, i, uiState.resistanceInput, uiState.powerInput)
                    },
                    label = { Text("Current (mA)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("ohms_current_input"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.resistanceInput,
                    onValueChange = { r ->
                        viewModel.updateOhmsInputs(uiState.voltageInput, uiState.currentMaInput, r, uiState.powerInput)
                    },
                    label = { Text("Resistance (Ω/k)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("ohms_resistance_input"),
                )
                OutlinedTextField(
                    value = uiState.powerInput,
                    onValueChange = { p ->
                        viewModel.updateOhmsInputs(
                            uiState.voltageInput,
                            uiState.currentMaInput,
                            uiState.resistanceInput,
                            p,
                        )
                    },
                    label = { Text("Power (W)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("ohms_power_input"),
                )
            }
            OhmsResultBlock(result = uiState.ohmsResult, onSave = viewModel::saveActiveCalculation)
        }
    }
}

@Composable
private fun OhmsResultBlock(result: OhmsLawResult?, onSave: () -> Unit) {
    if (result == null) {
        Text(
            text = "Enter any two positive values to solve V, I, R, and P.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill("Voltage", EngineeringFormat.formatVoltage(result.voltageV), Modifier.weight(1f))
        MetricPill("Current", EngineeringFormat.formatCurrent(result.currentA), Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill(
            "Resistance",
            EngineeringFormat.formatResistance(result.resistanceOhms),
            Modifier.weight(1f).testTag("ohms_solved_resistance"),
        )
        MetricPill("Power", EngineeringFormat.formatPower(result.powerW), Modifier.weight(1f))
    }
    MetricPill("Recommended Rating (2× Margin)", result.recommendedWattageRating, Modifier.fillMaxWidth())
    Button(onClick = onSave, modifier = Modifier.testTag("ohms_save_button")) {
        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
        Text("Save to Bench", modifier = Modifier.padding(start = 6.dp))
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
                    text = if (uiState.spCapacitorMode) "Capacitors (µF)" else "Resistors (Ω)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Cap Mode", style = MaterialTheme.typography.labelMedium)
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
                label = { Text("Values (e.g. 1000, 2200, 4700)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                    MetricPill("Series Equivalent", fmt(res.seriesValue), Modifier.weight(1f))
                    MetricPill("Parallel Equivalent", fmt(res.parallelValue), Modifier.weight(1f))
                }
                Button(onClick = viewModel::saveActiveCalculation, modifier = Modifier.testTag("sp_save_button")) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
                    Text("Save to Bench", modifier = Modifier.padding(start = 6.dp))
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
            Text("LED Current-Limiting Resistor", style = MaterialTheme.typography.titleMedium)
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
                    label = { Text("Vs (V)", maxLines = 1) },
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
                    label = { Text("Vf (V)", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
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
                    label = { Text("If (mA)", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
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
                    label = { Text("LEDs in Series", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            LedResultBlock(result = uiState.ledResult, onSave = viewModel::saveActiveCalculation)
        }
    }
}

@Composable
private fun LedPresetChipsRow(uiState: CalcUiState, viewModel: CalcViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("Red 2.0V" to "2.0", "Green 2.2V" to "2.2", "White 3.2V" to "3.2").forEach { (lbl, vf) ->
            AssistChip(
                onClick = {
                    viewModel.updateLedInputs(
                        uiState.ledSupplyInput,
                        vf,
                        uiState.ledCurrentMaInput,
                        uiState.ledCountInput,
                    )
                },
                label = { Text(lbl, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun LedResultBlock(result: LedResistorResult?, onSave: () -> Unit) {
    if (result == null) return
    result.warning?.let { warn ->
        Text(warn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill("Nearest E24", EngineeringFormat.formatResistance(result.nearestE24Ohms), Modifier.weight(1f))
        MetricPill("Exact R", EngineeringFormat.formatResistance(result.exactOhms), Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill("Actual I", "${EngineeringFormat.trimNumber(result.actualCurrentMa)} mA", Modifier.weight(1f))
        MetricPill("Wattage", result.recommendedWattage, Modifier.weight(1f))
    }
    Button(onClick = onSave) {
        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
        Text("Save LED Spec", modifier = Modifier.padding(start = 6.dp))
    }
}
