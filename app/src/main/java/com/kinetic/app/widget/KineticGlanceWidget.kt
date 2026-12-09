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
import androidx.glance.layout.width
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
    val nextNodeMinutes: Int,
    val planTitle: String
)

/**
 * Minimalist dark-blueprint Home Screen Widget built with Jetpack Glance API.
 * Surfaces current Momentum Flywheel RPM, today's next unlocked node,
 * and a 1-tap launch straight into Focus Mode.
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
                nextNodeTitle = nextNode?.title ?: "All nodes illuminated",
                nextNodeMinutes = nextNode?.estimatedMinutes ?: 25,
                planTitle = activeBundle?.plan?.title ?: "KINETIC"
            )
        } else {
            WidgetTelemetry(
                rpm = 0,
                multiplierText = "1.00x",
                tierLabel = "STANDBY",
                nextNodeId = null,
                nextNodeTitle = "Open KINETIC",
                nextNodeMinutes = 25,
                planTitle = "KINETIC"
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
    val obsidian = ColorProvider(Color(0xFF0D0F12))
    val panelGlass = ColorProvider(Color(0xFF171C24))
    val amber = ColorProvider(Color(0xFFF5A623))
    val cyan = ColorProvider(Color(0xFF00E5C3))
    val textPrimary = ColorProvider(Color(0xFFF1F5F9))
    val textMuted = ColorProvider(Color(0xFF94A3B8))

    val launchFocusIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_LAUNCH_FOCUS
        putExtra(MainActivity.EXTRA_NODE_ID, telemetry.nextNodeId ?: -1L)
        putExtra(MainActivity.EXTRA_DURATION_MINUTES, telemetry.nextNodeMinutes)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(obsidian)
            .cornerRadius(18.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Top Header: Brand + Multiplier
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "KINETIC // ${telemetry.tierLabel}",
                style = TextStyle(
                    color = textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Box(
                modifier = GlanceModifier
                    .background(panelGlass)
                    .cornerRadius(6.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = telemetry.multiplierText,
                    style = TextStyle(
                        color = cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        // Middle Row: Flywheel RPM + Next Node Info
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.padding(end = 12.dp)) {
                Text(
                    text = "${telemetry.rpm}",
                    style = TextStyle(
                        color = amber,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
                Text(
                    text = "FLYWHEEL RPM",
                    style = TextStyle(
                        color = textMuted,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                )
            }

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "NEXT NODE · ${telemetry.nextNodeMinutes}M",
                    style = TextStyle(
                        color = cyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace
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

        // 1-Tap Focus Mode Ignition Strip
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(amber)
                .cornerRadius(10.dp)
                .clickable(actionStartActivity(launchFocusIntent))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "▶  IGNITE FOCUS MODE",
                style = TextStyle(
                    color = obsidian,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
        }
    }
}
