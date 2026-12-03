package io.appfactory.ohmbench.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ResistorColor
import io.appfactory.ohmbench.ui.theme.CarbonFilmBody
import io.appfactory.ohmbench.ui.theme.CarbonFilmShadow
import io.appfactory.ohmbench.ui.theme.MetalFilmBody
import io.appfactory.ohmbench.ui.theme.MetalFilmShadow
import io.appfactory.ohmbench.ui.theme.TinnedCopperLead
import kotlin.math.abs

@Composable
fun AxialResistorCanvas(
    bandCount: BandCount,
    bands: List<ResistorColor>,
    selectedBandIndex: Int,
    onSelectBand: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    val currentBandCount by rememberUpdatedState(bandCount)
    val currentOnSelect by rememberUpdatedState(onSelectBand)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val highlightColor = MaterialTheme.colorScheme.primary
    val borderColor = MaterialTheme.colorScheme.outline
    val bandCountLabel = stringResource(bandCount.labelRes)
    val bandNames = bands.map { stringResource(it.displayNameRes) }.joinToString()
    val cdText = stringResource(R.string.resistor_canvas_cd, bandCountLabel, bandNames)

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(128.dp)
            .testTag("resistor_body_canvas")
            .semantics { contentDescription = cdText }.pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    val positions = bandPositions(currentBandCount, size.width.toFloat())
                    val nearest = positions.indices.minByOrNull { abs(positions[it] - tapOffset.x) }
                    if (nearest != null) {
                        if (currentHaptics) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        currentOnSelect(nearest)
                    }
                }
            },
    ) {
        drawAxialBody(bandCount, borderColor)
        drawColorBands(bandCount, bands, selectedBandIndex, highlightColor)
    }
}

private fun DrawScope.drawAxialBody(bandCount: BandCount, borderColor: Color) {
    val centerY = size.height / 2f
    val leadHeight = 10.dp.toPx()
    val bodyLeft = size.width * 0.14f
    val bodyWidth = size.width * 0.72f
    val bodyHeight = size.height * 0.54f
    val bodyTop = centerY - bodyHeight / 2f

    // Tinned copper axial leads
    drawRoundRect(
        color = TinnedCopperLead,
        topLeft = Offset(0f, centerY - leadHeight / 2f),
        size = Size(size.width, leadHeight),
        cornerRadius = CornerRadius(leadHeight / 2f, leadHeight / 2f),
    )

    val topBody = if (bandCount == BandCount.FOUR) CarbonFilmBody else MetalFilmBody
    val bottomBody = if (bandCount == BandCount.FOUR) CarbonFilmShadow else MetalFilmShadow

    // Cylindrical axial resistor body with specular highlight
    drawRoundRect(
        brush =
        Brush.verticalGradient(
            colors = listOf(topBody, topBody.copy(alpha = 0.92f), bottomBody),
            startY = bodyTop,
            endY = bodyTop + bodyHeight,
        ),
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyWidth, bodyHeight),
        cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
    )

    drawRoundRect(
        color = borderColor.copy(alpha = 0.45f),
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyWidth, bodyHeight),
        cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx()),
    )
}

private fun DrawScope.drawColorBands(
    bandCount: BandCount,
    bands: List<ResistorColor>,
    selectedBandIndex: Int,
    highlightColor: Color,
) {
    val centerY = size.height / 2f
    val bodyHeight = size.height * 0.54f
    val bodyTop = centerY - bodyHeight / 2f
    val positions = bandPositions(bandCount, size.width)
    val bandWidth = (size.width * 0.055f).coerceIn(14.dp.toPx(), 24.dp.toPx())

    bands.forEachIndexed { index, color ->
        if (index >= positions.size) return@forEachIndexed
        val cx = positions[index]
        val left = cx - bandWidth / 2f

        drawRect(
            color = Color(color.argbHex),
            topLeft = Offset(left, bodyTop + 1.dp.toPx()),
            size = Size(bandWidth, bodyHeight - 2.dp.toPx()),
        )

        if (index == selectedBandIndex) {
            drawRoundRect(
                color = highlightColor,
                topLeft = Offset(left - 4.dp.toPx(), bodyTop - 6.dp.toPx()),
                size = Size(bandWidth + 8.dp.toPx(), bodyHeight + 12.dp.toPx()),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 2.5.dp.toPx()),
            )
            // Indicator dot above active band
            drawCircle(
                color = highlightColor,
                radius = 4.dp.toPx(),
                center = Offset(cx, bodyTop - 14.dp.toPx()),
            )
        }
    }
}

private fun bandPositions(bandCount: BandCount, totalWidth: Float): List<Float> {
    val bodyLeft = totalWidth * 0.14f
    val bodyWidth = totalWidth * 0.72f
    val fractions =
        when (bandCount) {
            BandCount.FOUR -> listOf(0.20f, 0.36f, 0.52f, 0.78f)
            BandCount.FIVE -> listOf(0.16f, 0.30f, 0.44f, 0.58f, 0.80f)
            BandCount.SIX -> listOf(0.13f, 0.25f, 0.37f, 0.49f, 0.67f, 0.84f)
        }
    return fractions.map { f -> bodyLeft + bodyWidth * f }
}
