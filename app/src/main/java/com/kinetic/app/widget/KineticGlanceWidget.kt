package com.kinetic.app.widget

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
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.kinetic.app.KineticApplication
import com.kinetic.app.MainActivity
import com.kinetic.app.domain.engine.MomentumFlywheelEngine
import kotlin.math.roundToInt

private data class WidgetTelemetry(
    val rpm: Int,
    val multiplierText: String,
    val tierLabel: String,
    val nextNodeId: Long?,
    val nextNodeTitle: String,
    val nextNodeMinutes: Int
)

/**
 * Clean neutral matte Home Screen Widget built with Jetpack Glance API.
 */
class KineticGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? KineticApplication
        val telemetry = if (app != null) {
            val container = app.container
            container.repository.seedInitialDataIfEmpty()
            val bundles = container.repository.getPlanBundlesSnapshot()
            val sessions = container.repository.getAllSessionsSnapshot()
            val flywheel = MomentumFlywheelEngine.calculate(sessions)
            val activeBundle = bundles.firstOrNull { it.plan.isActive } ?: bundles.firstOrNull()
            val nextNode = activeBundle?.nextUnlockedNode

            WidgetTelemetry(
                rpm = flywheel.currentRpm.roundToInt(),
                multiplierText = String.format("%.2fx", flywheel.multiplier),
                tierLabel = flywheel.tier.label,
                nextNodeId = nextNode?.id,
                nextNodeTitle = nextNode?.title ?: "All tasks complete",
                nextNodeMinutes = nextNode?.estimatedMinutes ?: 25
            )
        } else {
            WidgetTelemetry(
                rpm = 0,
                multiplierText = "1.00x",
                tierLabel = "Resting",
                nextNodeId = null,
                nextNodeTitle = "Open Kinetic",
                nextNodeMinutes = 25
            )
        }

        provideContent {
            KineticWidgetContent(context = context, telemetry = telemetry)
        }
    }
}

@Composable
private fun KineticWidgetContent(
    context: Context,
    telemetry: WidgetTelemetry
) {
    val bgCharcoal = ColorProvider(Color(0xFF161618))
    val pillSurface = ColorProvider(Color(0xFF242427))
    val ivory = ColorProvider(Color(0xFFECEAE4))
    val sand = ColorProvider(Color(0xFFC8A97E))
    val darkInk = ColorProvider(Color(0xFF121213))
    val textPrimary = ColorProvider(Color(0xFFF2F1EE))
    val textMuted = ColorProvider(Color(0xFF9A9AA0))

    val launchFocusIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_LAUNCH_FOCUS
        putExtra(MainActivity.EXTRA_NODE_ID, telemetry.nextNodeId ?: -1L)
        putExtra(MainActivity.EXTRA_DURATION_MINUTES, telemetry.nextNodeMinutes)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgCharcoal)
            .cornerRadius(18.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kinetic · ${telemetry.tierLabel}",
                style = TextStyle(
                    color = textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Box(
                modifier = GlanceModifier
                    .background(pillSurface)
                    .cornerRadius(6.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = telemetry.multiplierText,
                    style = TextStyle(
                        color = sand,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.padding(end = 14.dp)) {
                Text(
                    text = "${telemetry.rpm}",
                    style = TextStyle(
                        color = textPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
                Text(
                    text = "RPM",
                    style = TextStyle(
                        color = textMuted,
                        fontSize = 10.sp
                    )
                )
            }

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Up next · ${telemetry.nextNodeMinutes} min",
                    style = TextStyle(
                        color = textMuted,
                        fontSize = 10.sp
                    )
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = telemetry.nextNodeTitle,
                    maxLines = 1,
                    style = TextStyle(
                        color = textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ivory)
                .cornerRadius(10.dp)
                .clickable(actionStartActivity(launchFocusIntent))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Start focus",
                style = TextStyle(
                    color = darkInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}
