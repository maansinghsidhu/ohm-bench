package io.appfactory.ohmbench.ui.screens.resistor

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.domain.engine.EngineeringFormat
import io.appfactory.ohmbench.domain.engine.ResistorEngine
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ResistorColor
import io.appfactory.ohmbench.domain.model.ResistorDecodeResult
import io.appfactory.ohmbench.ui.components.AxialResistorCanvas
import io.appfactory.ohmbench.ui.components.MetricPill
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle
import io.appfactory.ohmbench.ui.theme.MonoReadoutStyle

@Composable
fun ResistorScreen(
    uiState: ResistorUiState,
    showOnboardingTip: Boolean,
    hapticsEnabled: Boolean = true,
    onDismissOnboarding: () -> Unit,
    onSelectBandCount: (BandCount) -> Unit,
    onSelectBandIndex: (Int) -> Unit,
    onSelectColor: (ResistorColor) -> Unit,
    onReverseInputChange: (String) -> Unit,
    onApplyReverse: () -> Unit,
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
        if (showOnboardingTip) {
            OnboardingBenchBanner(onDismiss = onDismissOnboarding)
        }
        BandCountSelector(
            selected = uiState.bandCount,
            onSelect = onSelectBandCount,
        )
        ResistorReadoutCard(
            uiState = uiState,
            hapticsEnabled = hapticsEnabled,
            onSelectBandIndex = onSelectBandIndex,
            onSaveToBench = onSaveToBench,
        )
        BandColorPaletteCard(
            bandCount = uiState.bandCount,
            selectedBandIndex = uiState.selectedBandIndex,
            activeColor = uiState.bands.getOrElse(uiState.selectedBandIndex) { ResistorColor.BROWN },
            hapticsEnabled = hapticsEnabled,
            onSelectColor = onSelectColor,
        )
        ReverseLookupCard(
            input = uiState.reverseInput,
            error = uiState.reverseError,
            onInputChange = onReverseInputChange,
            onApply = onApplyReverse,
        )
        StandardSeriesCard(result = uiState.result)
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun OnboardingBenchBanner(onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("onboarding_tip_banner"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.resistor_onboarding_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_onboarding_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.resistor_cd_dismiss_tip),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun BandCountSelector(selected: BandCount, onSelect: (BandCount) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        BandCount.entries.forEachIndexed { idx, count ->
            SegmentedButton(
                selected = selected == count,
                onClick = { onSelect(count) },
                shape = SegmentedButtonDefaults.itemShape(idx, BandCount.entries.size),
                modifier = Modifier.testTag("band_count_${count.count}"),
            ) {
                Text(
                    text = stringResource(count.labelRes),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ResistorReadoutCard(
    uiState: ResistorUiState,
    hapticsEnabled: Boolean,
    onSelectBandIndex: (Int) -> Unit,
    onSaveToBench: () -> Unit,
) {
    val result = uiState.result
    val formatted = EngineeringFormat.formatResistance(result.ohms)
    val tolText = "±${EngineeringFormat.trimNumber(result.tolerancePercent)}%"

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
                Column(modifier = Modifier.weight(1f)) {
                    AnimatedContent(targetState = "$formatted $tolText", label = "resistor_value_roll") { reading ->
                        Text(
                            text = reading,
                            style = MonoReadoutStyle.copy(textDirection = TextDirection.Ltr),
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("resistor_value_readout"),
                        )
                    }
                    val rangeText =
                        "${EngineeringFormat.formatResistance(result.minOhms)} – " +
                            EngineeringFormat.formatResistance(result.maxOhms)
                    val ppmSuffix = result.tempCoPpm?.let { stringResource(R.string.resistor_ppm_suffix, it) }.orEmpty()
                    Text(
                        text = "$rangeText$ppmSuffix",
                        style = MonoCaptionStyle.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onSaveToBench,
                    modifier = Modifier.testTag("resistor_save_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkAdd,
                        contentDescription = stringResource(R.string.resistor_cd_save),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            AxialResistorCanvas(
                bandCount = uiState.bandCount,
                bands = uiState.bands,
                selectedBandIndex = uiState.selectedBandIndex,
                onSelectBand = onSelectBandIndex,
                hapticsEnabled = hapticsEnabled,
            )

            ResistorBandChipsRow(
                bands = uiState.bands,
                selectedBandIndex = uiState.selectedBandIndex,
                onSelectBandIndex = onSelectBandIndex,
            )

            uiState.savedBannerMessage?.let { msg ->
                Text(
                    text = msg.asString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("resistor_saved_banner"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResistorBandChipsRow(
    bands: List<ResistorColor>,
    selectedBandIndex: Int,
    onSelectBandIndex: (Int) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        bands.forEachIndexed { idx, color ->
            FilterChip(
                selected = idx == selectedBandIndex,
                onClick = { onSelectBandIndex(idx) },
                modifier = Modifier.testTag("band_slot_$idx"),
                leadingIcon = {
                    Box(
                        modifier =
                        Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(color.argbHex))
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                },
                label = {
                    Text(
                        text = stringResource(
                            R.string.resistor_band_chip_label,
                            idx + 1,
                            stringResource(color.displayNameRes),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BandColorPaletteCard(
    bandCount: BandCount,
    selectedBandIndex: Int,
    activeColor: ResistorColor,
    hapticsEnabled: Boolean,
    onSelectColor: (ResistorColor) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val validColors = ResistorEngine.validColorsForBand(bandCount, selectedBandIndex)
    val roleLabel = stringResource(ResistorEngine.bandRoleLabelRes(bandCount, selectedBandIndex))

    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.resistor_band_palette_title, selectedBandIndex + 1, roleLabel),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                validColors.forEach { color ->
                    val isSelected = color == activeColor
                    val textColor = if (color.isDarkSwatch) Color.White else Color(0xFF111827)
                    Surface(
                        modifier =
                        Modifier
                            .testTag("color_swatch_${color.name.lowercase()}")
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                if (hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelectColor(color)
                            },
                        shape = MaterialTheme.shapes.small,
                        color = Color(color.argbHex),
                        border =
                        if (isSelected) {
                            BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        },
                    ) {
                        Text(
                            text = stringResource(color.displayNameRes),
                            color = textColor,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReverseLookupCard(
    input: String,
    error: io.appfactory.ohmbench.ui.UiText?,
    onInputChange: (String) -> Unit,
    onApply: () -> Unit,
) {
    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.resistor_reverse_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    label = {
                        Text(
                            stringResource(R.string.resistor_reverse_label),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier.weight(1f).testTag("reverse_ohms_input"),
                )
                Button(
                    onClick = onApply,
                    modifier = Modifier.testTag("reverse_apply_button"),
                ) {
                    Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                    Text(
                        stringResource(R.string.resistor_reverse_find),
                        maxLines = 1,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
            error?.let {
                Text(
                    text = it.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("resistor_reverse_error"),
                )
            }
        }
    }
}

@Composable
private fun StandardSeriesCard(result: ResistorDecodeResult) {
    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.resistor_standard_series_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricPill(
                    label = stringResource(
                        R.string.resistor_series_pill_label,
                        "E12",
                        EngineeringFormat.formatPercent(result.nearestE12.errorPercent),
                    ),
                    value = EngineeringFormat.formatResistance(result.nearestE12.standardOhms),
                    modifier = Modifier.weight(1f),
                )
                MetricPill(
                    label = stringResource(
                        R.string.resistor_series_pill_label,
                        "E24",
                        EngineeringFormat.formatPercent(result.nearestE24.errorPercent),
                    ),
                    value = EngineeringFormat.formatResistance(result.nearestE24.standardOhms),
                    modifier = Modifier.weight(1f),
                )
                MetricPill(
                    label = stringResource(
                        R.string.resistor_series_pill_label,
                        "E96",
                        EngineeringFormat.formatPercent(result.nearestE96.errorPercent),
                    ),
                    value = EngineeringFormat.formatResistance(result.nearestE96.standardOhms),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
