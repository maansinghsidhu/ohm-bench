package io.appfactory.ohmbench.platform

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.appfactory.ohmbench.MainActivity
import io.appfactory.ohmbench.data.local.UserPrefsRepository
import kotlinx.coroutines.flow.first

class OhmBenchWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val prefs = UserPrefsRepository(context).prefs.first()
        provideContent {
            OhmBenchWidgetContent(
                context = context,
                lastReading = prefs.lastDecodedResistor,
                lastBands = prefs.lastDecodedBands,
            )
        }
    }
}

@Composable
private fun OhmBenchWidgetContent(
    context: Context,
    lastReading: String,
    lastBands: String,
) {
    val openResistor =
        Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_ROUTE, MainActivity.ROUTE_RESISTOR)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
    val openSmd =
        Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_ROUTE, MainActivity.ROUTE_SMD)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(Color(0xFF0C1A16))
                .padding(12.dp)
                .clickable(actionStartActivity(openResistor)),
    ) {
        Text(
            text = "OHMBENCH LAB",
            style =
                TextStyle(
                    color = ColorProvider(Color(0xFFF59E0B)),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = lastReading,
            style =
                TextStyle(
                    color = ColorProvider(Color(0xFF22C55E)),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                ),
        )
        Text(
            text = lastBands,
            style = TextStyle(color = ColorProvider(Color(0xFFE6F1EC)), fontSize = 11.sp),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = "Ohm's Law: V = I·R  |  P = V·I = I²R",
            style = TextStyle(color = ColorProvider(Color(0xFF9AB5AA)), fontSize = 11.sp),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = "[Bands]",
                style =
                    TextStyle(
                        color = ColorProvider(Color(0xFFFDE68A)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                modifier = GlanceModifier.clickable(actionStartActivity(openResistor)).padding(end = 12.dp),
            )
            Text(
                text = "[SMD]",
                style =
                    TextStyle(
                        color = ColorProvider(Color(0xFFBBF7D0)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                modifier = GlanceModifier.clickable(actionStartActivity(openSmd)),
            )
        }
    }
}

class OhmBenchWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OhmBenchWidget()
}
