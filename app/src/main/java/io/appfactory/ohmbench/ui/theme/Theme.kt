package io.appfactory.ohmbench.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val OhmBenchLightColors =
    lightColorScheme(
        primary = EnigAmberLight,
        onPrimary = OnEnigAmberLight,
        primaryContainer = EnigAmberContainerLight,
        onPrimaryContainer = OnEnigAmberContainerLight,
        secondary = LabTraceEmeraldLight,
        onSecondary = OnLabTraceEmeraldLight,
        secondaryContainer = LabTraceContainerLight,
        onSecondaryContainer = OnLabTraceContainerLight,
        tertiary = BlueprintProbeLight,
        onTertiary = OnBlueprintProbeLight,
        tertiaryContainer = BlueprintProbeContainerLight,
        onTertiaryContainer = OnBlueprintProbeContainerLight,
        error = OverloadCrimsonLight,
        onError = OnOverloadCrimsonLight,
        errorContainer = OverloadContainerLight,
        onErrorContainer = OnOverloadContainerLight,
        background = VellumBg,
        onBackground = TechPenInkLight,
        surface = VellumBg,
        onSurface = TechPenInkLight,
        surfaceVariant = BlueprintCardSurface,
        onSurfaceVariant = DimensionInkLight,
        surfaceContainerLowest = SpecSheetLowest,
        surfaceContainerLow = DraftingTableLow,
        surfaceContainer = BlueprintCardSurface,
        surfaceContainerHigh = ControlWellHigh,
        surfaceContainerHighest = KeycapHighest,
        outline = BlueprintOutlineLight,
        outlineVariant = BlueprintHairlineLight,
    )

private val OhmBenchDarkColors =
    darkColorScheme(
        primary = EnigGoldDark,
        onPrimary = OnEnigGoldDark,
        primaryContainer = EnigGoldContainerDark,
        onPrimaryContainer = OnEnigGoldContainerDark,
        secondary = PhosphorTraceDark,
        onSecondary = OnPhosphorTraceDark,
        secondaryContainer = PhosphorContainerDark,
        onSecondaryContainer = OnPhosphorContainerDark,
        tertiary = LogicProbeCyanDark,
        onTertiary = OnLogicProbeCyanDark,
        tertiaryContainer = LogicProbeContainerDark,
        onTertiaryContainer = OnLogicProbeContainerDark,
        error = ThermalOverloadDark,
        onError = OnThermalOverloadDark,
        errorContainer = ThermalContainerDark,
        onErrorContainer = OnThermalContainerDark,
        background = SolderMaskBg,
        onBackground = SilkscreenInkDark,
        surface = SolderMaskBg,
        onSurface = SilkscreenInkDark,
        surfaceVariant = PcbCardSurface,
        onSurfaceVariant = SilkscreenLegendDark,
        surfaceContainerLowest = OscilloscopeGraticuleBg,
        surfaceContainerLow = PcbSubstrateLow,
        surfaceContainer = PcbCardSurface,
        surfaceContainerHigh = PcbControlDeckHigh,
        surfaceContainerHighest = PcbActiveRailHighest,
        outline = SilkscreenOutlineDark,
        outlineVariant = SilkscreenHairlineDark,
    )

@Composable
fun OhmBenchTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> OhmBenchDarkColors
            else -> OhmBenchLightColors
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OhmBenchTypography,
        shapes = OhmBenchShapes,
        content = content,
    )
}

@Composable
fun AppFactoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    OhmBenchTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
