package io.appfactory.ohmbench.ui.screens.lab

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.domain.engine.EngineeringFormat
import io.appfactory.ohmbench.domain.model.AdvisorTopic
import io.appfactory.ohmbench.domain.model.FilterTopology
import io.appfactory.ohmbench.domain.model.Timer555Mode
import io.appfactory.ohmbench.ui.components.BodePlotCanvas
import io.appfactory.ohmbench.ui.components.MetricPill
import io.appfactory.ohmbench.ui.components.ProBadgeChip
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.components.Timer555OscilloscopeCanvas
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle

@Composable
fun SimulatorProSection(uiState: LabUiState, viewModel: LabViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Timer555SimulatorCard(uiState, viewModel)
        FilterBodeSimulatorCard(uiState, viewModel)
    }
}

@Composable
private fun Timer555SimulatorCard(uiState: LabUiState, viewModel: LabViewModel) {
    SilkscreenCard(modifier = Modifier.testTag("pro_555_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProBadgeChip(isProUnlocked = true)
                Text("555 Timer Oscilloscope", style = MaterialTheme.typography.titleMedium)
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Timer555Mode.entries.forEach { mode ->
                    FilterChip(
                        selected = uiState.timerMode == mode,
                        onClick = {
                            viewModel.updateTimer(
                                mode,
                                uiState.timerR1Input,
                                uiState.timerR2Input,
                                uiState.timerCapUfInput,
                            )
                        },
                        modifier = Modifier.testTag("timer_mode_${mode.name.lowercase()}"),
                        label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.timerR1Input,
                    onValueChange = {
                        viewModel.updateTimer(uiState.timerMode, it, uiState.timerR2Input, uiState.timerCapUfInput)
                    },
                    label = { Text("R1 (Ω/k)", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                if (uiState.timerMode == Timer555Mode.ASTABLE) {
                    OutlinedTextField(
                        value = uiState.timerR2Input,
                        onValueChange = {
                            viewModel.updateTimer(uiState.timerMode, uiState.timerR1Input, it, uiState.timerCapUfInput)
                        },
                        label = { Text("R2 (Ω/k)", maxLines = 1) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = uiState.timerCapUfInput,
                    onValueChange = {
                        viewModel.updateTimer(uiState.timerMode, uiState.timerR1Input, uiState.timerR2Input, it)
                    },
                    label = { Text("C (µF)", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            uiState.timerResult?.let { res ->
                Timer555MetricsBlock(res = res, onSave = viewModel::saveTimerToBench)
            }
        }
    }
}

@Composable
private fun Timer555MetricsBlock(res: io.appfactory.ohmbench.domain.model.Timer555Result, onSave: () -> Unit) {
    Timer555OscilloscopeCanvas(samples = res.samples)
    Text(
        text = "Green: Pin 3 OUT  |  Cyan: Pin 2/6 Vcap  |  Gold: 1/3 & 2/3 Vcc",
        style = MonoCaptionStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill("Freq", EngineeringFormat.formatFrequency(res.frequencyHz), Modifier.weight(1f))
        MetricPill("Duty", EngineeringFormat.formatPercent(res.dutyCyclePercent), Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill("T-High", EngineeringFormat.formatTime(res.highTimeSec), Modifier.weight(1f))
        MetricPill("T-Low", EngineeringFormat.formatTime(res.lowTimeSec), Modifier.weight(1f))
    }
    Button(onClick = onSave) {
        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
        Text("Save 555 Timing", modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun FilterBodeSimulatorCard(uiState: LabUiState, viewModel: LabViewModel) {
    SilkscreenCard(modifier = Modifier.testTag("pro_filter_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("RC / RL / LC Filter Bode Plot", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterTopology.entries.forEach { topo ->
                    FilterChip(
                        selected = uiState.filterTopology == topo,
                        onClick = {
                            viewModel.updateFilter(
                                topo,
                                uiState.filterRInput,
                                uiState.filterCapNfInput,
                                uiState.filterIndMhInput,
                            )
                        },
                        label = { Text(topo.label, maxLines = 1) },
                    )
                }
            }
            FilterInputsRow(uiState = uiState, viewModel = viewModel)
            uiState.filterResult?.let { res ->
                BodePlotCanvas(points = res.bodePoints)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("Cutoff / f0", EngineeringFormat.formatFrequency(res.cutoffHz), Modifier.weight(1f))
                    MetricPill("Tau (τ)", EngineeringFormat.formatTime(res.timeConstantSec), Modifier.weight(1f))
                }
                Button(onClick = viewModel::saveFilterToBench, modifier = Modifier.testTag("filter_save_button")) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
                    Text("Save Filter Spec", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun FilterInputsRow(uiState: LabUiState, viewModel: LabViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = uiState.filterRInput,
            onValueChange = { r ->
                viewModel.updateFilter(
                    uiState.filterTopology,
                    r,
                    uiState.filterCapNfInput,
                    uiState.filterIndMhInput,
                )
            },
            label = { Text("R (Ω/k)", maxLines = 1) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = uiState.filterCapNfInput,
            onValueChange = { c ->
                viewModel.updateFilter(
                    uiState.filterTopology,
                    uiState.filterRInput,
                    c,
                    uiState.filterIndMhInput,
                )
            },
            label = { Text("C (nF)", maxLines = 1) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = uiState.filterIndMhInput,
            onValueChange = { l ->
                viewModel.updateFilter(
                    uiState.filterTopology,
                    uiState.filterRInput,
                    uiState.filterCapNfInput,
                    l,
                )
            },
            label = { Text("L (mH)", maxLines = 1) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun AiAdvisorProSection(uiState: LabUiState, isCloudConfigured: Boolean, viewModel: LabViewModel) {
    SilkscreenCard(modifier = Modifier.testTag("pro_ai_advisor_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProBadgeChip(isProUnlocked = true)
                Text("AI Circuit & Component Advisor", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text =
                if (isCloudConfigured) {
                    "Engine: Firebase AI Logic (Gemini) with offline fallback"
                } else {
                    "Engine: 100% Offline Lab Heuristic Advisor (zero cloud required)"
                },
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AdvisorTopicChipsRow(uiState = uiState, viewModel = viewModel)
            OutlinedTextField(
                value = uiState.advisorTargetValue,
                onValueChange = { v ->
                    viewModel.updateAdvisorInputs(
                        uiState.advisorTopic,
                        v,
                        uiState.advisorContext,
                        uiState.advisorSupplyV,
                        uiState.advisorCurrentMa,
                    )
                },
                label = { Text("Target Value (e.g. 3.75k, 220, 1kHz)", maxLines = 1) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = uiState.advisorContext,
                onValueChange = { ctx ->
                    viewModel.updateAdvisorInputs(
                        uiState.advisorTopic,
                        uiState.advisorTargetValue,
                        ctx,
                        uiState.advisorSupplyV,
                        uiState.advisorCurrentMa,
                    )
                },
                label = { Text("Circuit Notes (rail, package, tolerance)", maxLines = 1) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = viewModel::runAdvisor,
                enabled = !uiState.advisorLoading,
                modifier = Modifier.testTag("ai_advisor_run_button"),
            ) {
                if (uiState.advisorLoading) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(end = 8.dp))
                } else {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                }
                Text("Analyze Circuit", modifier = Modifier.padding(start = 6.dp))
            }

            uiState.advisorResponse?.let { resp ->
                AdvisorResponseBlock(resp)
            }
        }
    }
}

@Composable
private fun AdvisorTopicChipsRow(uiState: LabUiState, viewModel: LabViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AdvisorTopic.entries.forEach { topic ->
            FilterChip(
                selected = uiState.advisorTopic == topic,
                onClick = {
                    viewModel.updateAdvisorInputs(
                        topic,
                        uiState.advisorTargetValue,
                        uiState.advisorContext,
                        uiState.advisorSupplyV,
                        uiState.advisorCurrentMa,
                    )
                },
                label = { Text(topic.label, maxLines = 1) },
            )
        }
    }
}

@Composable
private fun AdvisorResponseBlock(resp: io.appfactory.ohmbench.domain.model.AdvisorResponse) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag("ai_advisor_response"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "${resp.title} [${resp.source.badge}]",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(resp.summary, style = MaterialTheme.typography.bodySmall)
        resp.recommendations.forEach { rec ->
            Text("• $rec", style = MaterialTheme.typography.bodySmall)
        }
        resp.cautions.forEach { warn ->
            Text("! $warn", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
