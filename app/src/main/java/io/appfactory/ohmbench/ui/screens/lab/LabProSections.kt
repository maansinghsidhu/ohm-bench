package io.appfactory.ohmbench.ui.screens.lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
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

@OptIn(ExperimentalLayoutApi::class)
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
                Text(stringResource(R.string.timer_555_title), style = MaterialTheme.typography.titleMedium)
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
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
                        label = { Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.timerR1Input,
                    onValueChange = {
                        viewModel.updateTimer(uiState.timerMode, it, uiState.timerR2Input, uiState.timerCapUfInput)
                    },
                    label = { Text(stringResource(R.string.timer_label_r1), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("timer_r1_input"),
                )
                if (uiState.timerMode == Timer555Mode.ASTABLE) {
                    OutlinedTextField(
                        value = uiState.timerR2Input,
                        onValueChange = {
                            viewModel.updateTimer(uiState.timerMode, uiState.timerR1Input, it, uiState.timerCapUfInput)
                        },
                        label = { Text(stringResource(R.string.timer_label_r2), maxLines = 1) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("timer_r2_input"),
                    )
                }
                OutlinedTextField(
                    value = uiState.timerCapUfInput,
                    onValueChange = {
                        viewModel.updateTimer(uiState.timerMode, uiState.timerR1Input, uiState.timerR2Input, it)
                    },
                    label = { Text(stringResource(R.string.timer_label_c), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("timer_cap_input"),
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
        text = stringResource(R.string.timer_legend),
        style = MonoCaptionStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill(
            stringResource(R.string.timer_metric_freq),
            EngineeringFormat.formatFrequency(res.frequencyHz),
            Modifier.weight(1f),
        )
        MetricPill(
            stringResource(R.string.timer_metric_duty),
            EngineeringFormat.formatPercent(res.dutyCyclePercent),
            Modifier.weight(1f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill(
            stringResource(R.string.timer_metric_thigh),
            EngineeringFormat.formatTime(res.highTimeSec),
            Modifier.weight(1f),
        )
        MetricPill(
            stringResource(R.string.timer_metric_tlow),
            EngineeringFormat.formatTime(res.lowTimeSec),
            Modifier.weight(1f),
        )
    }
    Button(onClick = onSave, modifier = Modifier.testTag("timer_save_button")) {
        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
        Text(stringResource(R.string.timer_save_button), modifier = Modifier.padding(start = 6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterBodeSimulatorCard(uiState: LabUiState, viewModel: LabViewModel) {
    SilkscreenCard(modifier = Modifier.testTag("pro_filter_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.filter_bode_title), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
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
                        modifier = Modifier.testTag("filter_topo_${topo.name.lowercase()}"),
                        label = { Text(stringResource(topo.labelRes), maxLines = 1) },
                    )
                }
            }
            FilterInputsRow(uiState = uiState, viewModel = viewModel)
            uiState.filterResult?.let { res ->
                BodePlotCanvas(points = res.bodePoints)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill(
                        stringResource(R.string.filter_metric_cutoff),
                        EngineeringFormat.formatFrequency(res.cutoffHz),
                        Modifier.weight(1f),
                    )
                    MetricPill(
                        stringResource(R.string.filter_metric_tau),
                        EngineeringFormat.formatTime(res.timeConstantSec),
                        Modifier.weight(1f),
                    )
                }
                Button(onClick = viewModel::saveFilterToBench, modifier = Modifier.testTag("filter_save_button")) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = null)
                    Text(stringResource(R.string.filter_save_button), modifier = Modifier.padding(start = 6.dp))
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
            label = { Text(stringResource(R.string.filter_label_r), maxLines = 1) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("filter_r_input"),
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
            label = { Text(stringResource(R.string.filter_label_c), maxLines = 1) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("filter_cap_input"),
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
            label = { Text(stringResource(R.string.filter_label_l), maxLines = 1) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("filter_ind_input"),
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
                Text(stringResource(R.string.lab_gate_ai_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = stringResource(
                    if (isCloudConfigured) R.string.advisor_engine_cloud else R.string.advisor_engine_offline,
                ),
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
                label = { Text(stringResource(R.string.advisor_label_target), maxLines = 1) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("advisor_target_input"),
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
                label = { Text(stringResource(R.string.advisor_label_notes), maxLines = 1) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("advisor_notes_input"),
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
                Text(stringResource(R.string.advisor_btn_analyze), modifier = Modifier.padding(start = 6.dp))
            }

            uiState.advisorResponse?.let { resp ->
                AdvisorResponseBlock(resp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvisorTopicChipsRow(uiState: LabUiState, viewModel: LabViewModel) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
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
                modifier = Modifier.testTag("advisor_topic_${topic.name.lowercase()}"),
                label = { Text(stringResource(topic.labelRes), maxLines = 1) },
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
            text = "${resp.title} [${stringResource(resp.source.badgeRes)}]",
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
