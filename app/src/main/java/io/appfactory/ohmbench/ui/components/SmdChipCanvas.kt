package io.appfactory.ohmbench.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.ui.theme.IbmPlexMonoFamily
import io.appfactory.ohmbench.ui.theme.SmdCeramicBody
import io.appfactory.ohmbench.ui.theme.SmdSolderPad

@Composable
fun SmdChipCanvas(codeText: String, isValid: Boolean, modifier: Modifier = Modifier) {
    val accent = if (isValid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
    val display = codeText.ifBlank { "---" }.uppercase().take(6)
    val cdText = stringResource(R.string.smd_canvas_cd, display)

    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .height(112.dp)
            .testTag("smd_chip_canvas")
            .semantics { contentDescription = cdText },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val chipW = size.width * 0.68f
            val chipH = size.height * 0.72f
            val left = (size.width - chipW) / 2f
            val top = (size.height - chipH) / 2f
            val padW = chipW * 0.16f

            // Brushed silver end terminations
            drawRoundRect(
                color = SmdSolderPad,
                topLeft = Offset(left, top),
                size = Size(chipW, chipH),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            )
            // Matte black ceramic resistor body
            drawRect(
                color = SmdCeramicBody,
                topLeft = Offset(left + padW, top + 2.dp.toPx()),
                size = Size(chipW - padW * 2f, chipH - 4.dp.toPx()),
            )
            // Status outline halo
            drawRoundRect(
                color = accent.copy(alpha = 0.7f),
                topLeft = Offset(left - 3.dp.toPx(), top - 3.dp.toPx()),
                size = Size(chipW + 6.dp.toPx(), chipH + 6.dp.toPx()),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        Text(
            text = display,
            color = Color(0xFFF3F4F6),
            fontFamily = IbmPlexMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 24.sp,
            letterSpacing = 2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 44.dp),
        )
    }
}
