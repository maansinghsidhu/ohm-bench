package io.appfactory.ohmbench.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.domain.model.BodePoint
import io.appfactory.ohmbench.domain.model.WaveformSample
import io.appfactory.ohmbench.ui.theme.EnigGoldDark
import io.appfactory.ohmbench.ui.theme.LogicProbeCyanDark
import io.appfactory.ohmbench.ui.theme.OscilloscopeGraticuleBg
import io.appfactory.ohmbench.ui.theme.PhosphorTraceDark
import io.appfactory.ohmbench.ui.theme.SilkscreenOutlineDark

@Composable
fun Timer555OscilloscopeCanvas(samples: List<WaveformSample>, modifier: Modifier = Modifier) {
    val cdText = stringResource(R.string.timer_canvas_cd)
    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(OscilloscopeGraticuleBg)
            .border(1.dp, SilkscreenOutlineDark, RoundedCornerShape(14.dp))
            .testTag("timer_555_oscilloscope_canvas")
            .semantics { contentDescription = cdText },
    ) {
        drawGraticule()
        if (samples.size < 2) return@Canvas
        val padX = 12.dp.toPx()
        val padY = 18.dp.toPx()
        val plotW = size.width - padX * 2f
        val plotH = size.height - padY * 2f

        // 1/3 Vcc and 2/3 Vcc threshold guide rails
        val yTwoThirds = padY + plotH * (1f - 2f / 3f)
        val yOneThird = padY + plotH * (1f - 1f / 3f)
        drawLine(
            color = EnigGoldDark.copy(alpha = 0.4f),
            start = Offset(padX, yTwoThirds),
            end = Offset(padX + plotW, yTwoThirds),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = EnigGoldDark.copy(alpha = 0.4f),
            start = Offset(padX, yOneThird),
            end = Offset(padX + plotW, yOneThird),
            strokeWidth = 1.dp.toPx(),
        )

        val outPath = Path()
        val capPath = Path()
        samples.forEachIndexed { idx, s ->
            val x = padX + s.timeNormalized * plotW
            val outY = padY + (1f - s.outputLevel) * plotH
            val capY = padY + (1f - s.capVoltageNormalized) * plotH
            if (idx == 0) {
                outPath.moveTo(x, outY)
                capPath.moveTo(x, capY)
            } else {
                outPath.lineTo(x, outY)
                capPath.lineTo(x, capY)
            }
        }

        drawPath(
            path = capPath,
            color = LogicProbeCyanDark,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = outPath,
            color = PhosphorTraceDark,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter),
        )
    }
}

@Composable
fun BodePlotCanvas(points: List<BodePoint>, modifier: Modifier = Modifier) {
    val cdText = stringResource(R.string.filter_canvas_cd)
    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(OscilloscopeGraticuleBg)
            .border(1.dp, SilkscreenOutlineDark, RoundedCornerShape(14.dp))
            .testTag("filter_bode_canvas")
            .semantics { contentDescription = cdText },
    ) {
        drawGraticule()
        if (points.size < 2) return@Canvas
        val padX = 12.dp.toPx()
        val padY = 16.dp.toPx()
        val plotW = size.width - padX * 2f
        val plotH = size.height - padY * 2f

        val minDb = -48f
        val maxDb = 12f
        val yMinus3Db = padY + ((maxDb - (-3f)) / (maxDb - minDb)) * plotH
        val cutoffX = padX + plotW * 0.5f

        drawLine(
            color = EnigGoldDark.copy(alpha = 0.55f),
            start = Offset(cutoffX, padY),
            end = Offset(cutoffX, padY + plotH),
            strokeWidth = 1.2.dp.toPx(),
        )
        drawLine(
            color = EnigGoldDark.copy(alpha = 0.45f),
            start = Offset(padX, yMinus3Db),
            end = Offset(padX + plotW, yMinus3Db),
            strokeWidth = 1.dp.toPx(),
        )

        val curve = Path()
        var started = false
        points.forEachIndexed { idx, pt ->
            val rawDb = pt.gainDb.toFloat()
            if (!rawDb.isFinite()) return@forEachIndexed
            val x = padX + (idx.toFloat() / (points.size - 1)) * plotW
            val clamped = rawDb.coerceIn(minDb, maxDb)
            val y = padY + ((maxDb - clamped) / (maxDb - minDb)) * plotH
            if (!started) {
                curve.moveTo(x, y)
                started = true
            } else {
                curve.lineTo(x, y)
            }
        }
        drawPath(
            path = curve,
            color = PhosphorTraceDark,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

private fun DrawScope.drawGraticule() {
    val gridColor = Color(0xFF1A3A2E)
    val cols = 8
    val rows = 4
    for (i in 1 until cols) {
        val x = size.width * i / cols
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
    }
    for (j in 1 until rows) {
        val y = size.height * j / rows
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
    }
}
