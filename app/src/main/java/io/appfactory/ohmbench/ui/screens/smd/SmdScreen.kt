package io.appfactory.ohmbench.ui.screens.smd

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import io.appfactory.ohmbench.domain.engine.SmdResistorEngine
import io.appfactory.ohmbench.domain.model.SmdCodeFormat
import io.appfactory.ohmbench.domain.model.SmdDecodeResult
import io.appfactory.ohmbench.ui.components.MetricPill
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.components.SmdChipCanvas
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle
import io.appfactory.ohmbench.ui.theme.MonoReadoutStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmdScreen(
    uiState: SmdUiState,
    onCodeChange: (String) -> Unit,
    onSaveToBench: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SmdChipHeaderCard(
            uiState = uiState,
            onCodeChange = onCodeChange,
            onSaveToBench = onSaveToBench,
        )

        SilkscreenCard {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.smd_presets_title),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SmdResistorEngine.quickSampleCodes.forEach { sample ->
                        AssistChip(
                            onClick = { onCodeChange(sample) },
                            label = { Text(sample, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("smd_sample_$sample"),
                        )
                    }
                }
            }
        }

        Eia96MultiplierReferenceCard()
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SmdChipHeaderCard(uiState: SmdUiState, onCodeChange: (String) -> Unit, onSaveToBench: () -> Unit) {
    val decoded = uiState.result
    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmdChipCanvas(
                codeText = uiState.codeInput,
                isValid = decoded != null,
            )

            OutlinedTextField(
                value = uiState.codeInput,
                onValueChange = onCodeChange,
                label = {
                    Text(
                        text = stringResource(R.string.smd_input_label),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("smd_code_input"),
            )

            if (decoded != null) {
                SmdDecodedSummaryBlock(decoded = decoded, onSaveToBench = onSaveToBench)
            } else {
                Text(
                    text = stringResource(R.string.smd_invalid_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("smd_invalid_hint"),
                )
            }

            uiState.savedBanner?.let {
                Text(
                    text = it.asString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("smd_saved_banner"),
                )
            }
        }
    }
}

@Composable
private fun SmdDecodedSummaryBlock(decoded: SmdDecodeResult, onSaveToBench: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = EngineeringFormat.formatResistance(decoded.ohms),
                style = MonoReadoutStyle.copy(textDirection = TextDirection.Ltr),
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("smd_result_readout"),
            )
            Text(
                text = localizedSmdExplanation(decoded),
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(
            onClick = onSaveToBench,
            modifier = Modifier.testTag("smd_save_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.BookmarkAdd,
                contentDescription = stringResource(R.string.smd_cd_save),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MetricPill(
            label = stringResource(R.string.smd_metric_format),
            value = stringResource(decoded.format.labelRes),
            modifier = Modifier.weight(1f),
        )
        MetricPill(
            label = stringResource(R.string.smd_metric_tolerance),
            value = stringResource(decoded.format.toleranceHintRes),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun localizedSmdExplanation(decoded: SmdDecodeResult): String = when (decoded.format) {
    SmdCodeFormat.ZERO_OHM -> stringResource(R.string.smd_exp_zero_ohm)
    SmdCodeFormat.EIA_96 -> {
        val prefix = decoded.normalizedCode.substring(0, 2)
        val base = SmdResistorEngine.eia96CodeValues[prefix.toInt() - 1]
        val mult = decoded.ohms / base
        stringResource(R.string.smd_exp_eia96, prefix, base, EngineeringFormat.trimNumber(mult))
    }
    SmdCodeFormat.R_NOTATION -> {
        val marker = decoded.normalizedCode.first { it == 'R' || it == 'K' || it == 'M' }
        stringResource(
            R.string.smd_exp_r_notation,
            marker.toString(),
            EngineeringFormat.formatResistance(decoded.ohms),
        )
    }
    SmdCodeFormat.THREE_DIGIT -> {
        val sig = decoded.normalizedCode.substring(0, 2).toInt()
        val exp = decoded.normalizedCode[2].digitToInt()
        stringResource(R.string.smd_exp_digit, sig, exp, EngineeringFormat.formatResistance(decoded.ohms))
    }
    SmdCodeFormat.FOUR_DIGIT -> {
        val sig = decoded.normalizedCode.substring(0, 3).toInt()
        val exp = decoded.normalizedCode[3].digitToInt()
        stringResource(R.string.smd_exp_digit, sig, exp, EngineeringFormat.formatResistance(decoded.ohms))
    }
}

@Composable
private fun Eia96MultiplierReferenceCard() {
    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.smd_eia96_ref_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                "Z = ×0.001   Y/R = ×0.01   X/S = ×0.1   A = ×1\n" +
                    "B/H = ×10   C = ×100   D = ×1k   E = ×10k   F = ×100k",
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
