package com.kinetic.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kinetic.app.ui.theme.KineticColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class FocusVisualizerMode(val label: String) {
    BREATHING_RING("BREATHING RING"),
    PARTICLE_HOURGLASS("SAND HOURGLASS")
}

private data class FallingSandGrain(
    var x: Float,
    var y: Float,
    var vy: Float,
    val radius: Float,
    val hueMix: Float
)

/**
 * Frame-rate-independent Live Focus Session visualizer supporting two tactile modes:
 * - [FocusVisualizerMode.BREATHING_RING]: Harmonic precision breathing ring & countdown arc.
 * - [FocusVisualizerMode.PARTICLE_HOURGLASS]: Real-time 2D falling sand particle simulation.
 */
@Composable
fun KineticFocusVisualizer(
    mode: FocusVisualizerMode,
    progressFraction: Float, // 0f at start -> 1f at completion
    remainingSeconds: Int,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    var elapsedClockSec by remember { mutableFloatStateOf(0f) }

    // Deterministic sand grain pool updated with frame-delta physics
    val sandGrains = remember {
        List(44) { idx ->
            FallingSandGrain(
                x = ((idx % 7) - 3) * 1.4f,
                y = (idx / 44f),
                vy = 0.28f + (idx % 5) * 0.06f,
                radius = 1.8f + (idx % 3) * 0.7f,
                hueMix = (idx % 10) / 10f
            )
        }
    }

    LaunchedEffect(isPaused) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = nowNanos
            if (!isPaused) {
                elapsedClockSec += dt
                for (grain in sandGrains) {
                    grain.vy = (grain.vy + 0.55f * dt).coerceAtMost(1.35f)
                    grain.y += grain.vy * dt
                    if (grain.y >= 1f) {
                        grain.y = 0f
                        grain.vy = 0.22f + ((elapsedClockSec * 13f + grain.hueMix * 7f) % 0.35f)
                        grain.x = sin((elapsedClockSec * 19f + grain.hueMix * 17f).toDouble()).toFloat() * 5.5f
                    }
                }
            }
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formattedClock = String.format("%02d:%02d", mins, secs)

    Box(
        modifier = modifier.size(290.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (mode) {
                FocusVisualizerMode.BREATHING_RING -> {
                    drawBreathingRing(
                        progress = progressFraction.coerceIn(0f, 1f),
                        timeSec = elapsedClockSec
                    )
                }

                FocusVisualizerMode.PARTICLE_HOURGLASS -> {
                    drawParticleHourglass(
                        progress = progressFraction.coerceIn(0f, 1f),
                        grains = sandGrains
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formattedClock,
                style = MaterialTheme.typography.displayLarge,
                color = KineticColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isPaused) "PAUSED · HOLD STEADY" else "${(progressFraction * 100).toInt()}% COMPLETE",
                style = MaterialTheme.typography.labelMedium,
                color = if (isPaused) KineticColors.AmberPrimary else KineticColors.CyanCompleted
            )
        }
    }
}

private fun DrawScope.drawBreathingRing(progress: Float, timeSec: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val baseRadius = size.minDimension * 0.41f

    // 10-second calm harmonic breathing envelope (inhale/exhale)
    val breath = 0.5f + 0.5f * sin((timeSec * (2.0 * PI / 10.0)).toDouble()).toFloat()
    val haloRadius = baseRadius * (0.86f + breath * 0.24f)

    // Deep ambient breathing glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                KineticColors.AmberPrimary.copy(alpha = 0.14f + breath * 0.14f),
                KineticColors.CyanCompleted.copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = center,
            radius = haloRadius * 1.18f
        ),
        radius = haloRadius * 1.18f,
        center = center
    )

    // Precision drafting ticks (60 seconds ring)
    val tickRingRadius = baseRadius + 14.dp.toPx()
    for (i in 0 until 60) {
        val deg = i * 6f - 90f
        val rad = Math.toRadians(deg.toDouble())
        val isFive = i % 5 == 0
        val inner = tickRingRadius - if (isFive) 8.dp.toPx() else 4.dp.toPx()
        val p1 = Offset(center.x + (inner * cos(rad)).toFloat(), center.y + (inner * sin(rad)).toFloat())
        val p2 = Offset(center.x + (tickRingRadius * cos(rad)).toFloat(), center.y + (tickRingRadius * sin(rad)).toFloat())
        drawLine(
            color = if (isFive) KineticColors.BlueprintCrosshair else KineticColors.BlueprintGridLine,
            start = p1,
            end = p2,
            strokeWidth = if (isFive) 2f else 1f
        )
    }

    // Track ring
    drawCircle(
        color = KineticColors.ElevatedGlass,
        radius = baseRadius,
        center = center,
        style = Stroke(width = 7.dp.toPx())
    )

    // Progress arc
    drawArc(
        brush = Brush.sweepGradient(
            colors = listOf(
                KineticColors.AmberPrimary,
                KineticColors.AmberBright,
                KineticColors.CyanCompleted
            ),
            center = center
        ),
        startAngle = -90f,
        sweepAngle = (progress * 360f).coerceAtLeast(3f),
        useCenter = false,
        topLeft = Offset(center.x - baseRadius, center.y - baseRadius),
        size = Size(baseRadius * 2f, baseRadius * 2f),
        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
    )

    // Inner breathing geometric ring
    drawCircle(
        color = KineticColors.CyanCompleted.copy(alpha = 0.25f + breath * 0.35f),
        radius = baseRadius * (0.76f + breath * 0.06f),
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )
}

private fun DrawScope.drawParticleHourglass(
    progress: Float,
    grains: List<FallingSandGrain>
) {
    val cx = size.width / 2f
    val topY = size.height * 0.10f
    val midY = size.height * 0.50f
    val botY = size.height * 0.90f
    val halfW = size.width * 0.28f
    val neckHalfW = 7.dp.toPx()

    // Upper & lower glass chambers
    val upperGlass = Path().apply {
        moveTo(cx - halfW, topY)
        lineTo(cx + halfW, topY)
        lineTo(cx + neckHalfW, midY)
        lineTo(cx - neckHalfW, midY)
        close()
    }
    val lowerGlass = Path().apply {
        moveTo(cx - neckHalfW, midY)
        lineTo(cx + neckHalfW, midY)
        lineTo(cx + halfW, botY)
        lineTo(cx - halfW, botY)
        close()
    }

    drawPath(upperGlass, color = KineticColors.ElevatedGlass.copy(alpha = 0.45f))
    drawPath(lowerGlass, color = KineticColors.ElevatedGlass.copy(alpha = 0.45f))

    // Remaining sand volume in top bulb
    val remaining = (1f - progress).coerceIn(0f, 1f)
    if (remaining > 0.01f) {
        val sandTopY = midY - (midY - topY) * remaining
        val widthAtSandTop = neckHalfW + (halfW - neckHalfW) * remaining
        val topSandPath = Path().apply {
            moveTo(cx - widthAtSandTop, sandTopY)
            lineTo(cx + widthAtSandTop, sandTopY)
            lineTo(cx + neckHalfW, midY)
            lineTo(cx - neckHalfW, midY)
            close()
        }
        drawPath(
            path = topSandPath,
            brush = Brush.verticalGradient(
                colors = listOf(KineticColors.AmberBright, KineticColors.AmberPrimary),
                startY = sandTopY,
                endY = midY
            )
        )
    }

    // Accumulated sand cone in bottom bulb
    val pileHeight = (botY - midY) * progress.coerceIn(0f, 1f)
    if (pileHeight > 2f) {
        val pileTopY = botY - pileHeight
        val bottomSandPath = Path().apply {
            moveTo(cx, pileTopY)
            lineTo(cx + halfW * (0.35f + 0.65f * progress), botY)
            lineTo(cx - halfW * (0.35f + 0.65f * progress), botY)
            close()
        }
        drawPath(
            path = bottomSandPath,
            brush = Brush.verticalGradient(
                colors = listOf(KineticColors.CyanCompleted, KineticColors.EmeraldCompleted),
                startY = pileTopY,
                endY = botY
            )
        )
    }

    // Falling stream of kinetic particles between neck and pile crest
    if (remaining > 0.01f) {
        val fallSpan = (botY - pileHeight - midY).coerceAtLeast(8f)
        for (grain in grains) {
            val py = midY + grain.y * fallSpan
            val px = cx + grain.x * (0.35f + grain.y * 0.65f)
            val color = if (grain.hueMix > 0.5f) KineticColors.AmberBright else KineticColors.CyanCompleted
            drawCircle(
                color = color.copy(alpha = 0.85f),
                radius = grain.radius,
                center = Offset(px, py)
            )
        }
    }

    // Crisp glass blueprint walls and machined end-caps
    val borderStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    drawPath(upperGlass, color = KineticColors.BlueprintBorder, style = borderStroke)
    drawPath(lowerGlass, color = KineticColors.BlueprintBorder, style = borderStroke)
    drawLine(
        color = KineticColors.AmberPrimary,
        start = Offset(cx - halfW - 12f, topY),
        end = Offset(cx + halfW + 12f, topY),
        strokeWidth = 3.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = KineticColors.CyanCompleted,
        start = Offset(cx - halfW - 12f, botY),
        end = Offset(cx + halfW + 12f, botY),
        strokeWidth = 3.dp.toPx(),
        cap = StrokeCap.Round
    )
}
