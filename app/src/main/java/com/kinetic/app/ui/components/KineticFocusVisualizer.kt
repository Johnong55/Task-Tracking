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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kinetic.app.ui.theme.KineticColors
import kotlin.math.PI
import kotlin.math.sin

enum class FocusVisualizerMode(val label: String) {
    BREATHING_RING("Ring"),
    PARTICLE_HOURGLASS("Hourglass")
}

private data class FallingSandGrain(
    var x: Float,
    var y: Float,
    var vy: Float,
    val radius: Float,
    val seed: Float
)

/**
 * Calm, understated focus visualizer in neutral monochrome & warm sand tones.
 */
@Composable
fun KineticFocusVisualizer(
    mode: FocusVisualizerMode,
    progressFraction: Float,
    remainingSeconds: Int,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    var elapsedClockSec by remember { mutableFloatStateOf(0f) }

    val sandGrains = remember {
        List(36) { idx ->
            FallingSandGrain(
                x = ((idx % 7) - 3) * 1.2f,
                y = idx / 36f,
                vy = 0.28f + (idx % 5) * 0.05f,
                radius = 1.6f + (idx % 2) * 0.6f,
                seed = (idx % 10) / 10f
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
                    grain.vy = (grain.vy + 0.55f * dt).coerceAtMost(1.3f)
                    grain.y += grain.vy * dt
                    if (grain.y >= 1f) {
                        grain.y = 0f
                        grain.vy = 0.22f + ((elapsedClockSec * 11f + grain.seed * 7f) % 0.30f)
                        grain.x = sin((elapsedClockSec * 17f + grain.seed * 13f).toDouble()).toFloat() * 4.5f
                    }
                }
            }
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formattedClock = String.format("%02d:%02d", mins, secs)

    Box(
        modifier = modifier.size(260.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (mode) {
                FocusVisualizerMode.BREATHING_RING -> drawMinimalRing(
                    progress = progressFraction.coerceIn(0f, 1f),
                    timeSec = elapsedClockSec
                )

                FocusVisualizerMode.PARTICLE_HOURGLASS -> drawMinimalHourglass(
                    progress = progressFraction.coerceIn(0f, 1f),
                    grains = sandGrains
                )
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
                text = if (isPaused) "Paused" else "${(progressFraction * 100).toInt()}% elapsed",
                style = MaterialTheme.typography.labelMedium,
                color = KineticColors.TextSecondary
            )
        }
    }
}

private fun DrawScope.drawMinimalRing(progress: Float, timeSec: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension * 0.42f
    val breath = 0.5f + 0.5f * sin((timeSec * (2.0 * PI / 10.0)).toDouble()).toFloat()

    // Subtle breathing hairline circle
    drawCircle(
        color = KineticColors.BlueprintBorder.copy(alpha = 0.45f + breath * 0.35f),
        radius = radius * (0.88f + breath * 0.04f),
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )

    // Base track
    drawCircle(
        color = KineticColors.ElevatedGlass,
        radius = radius,
        center = center,
        style = Stroke(width = 5.dp.toPx())
    )

    // Clean warm sand progress arc
    drawArc(
        color = KineticColors.AmberPrimary,
        startAngle = -90f,
        sweepAngle = (progress * 360f).coerceAtLeast(3f),
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawMinimalHourglass(
    progress: Float,
    grains: List<FallingSandGrain>
) {
    val cx = size.width / 2f
    val topY = size.height * 0.12f
    val midY = size.height * 0.50f
    val botY = size.height * 0.88f
    val halfW = size.width * 0.26f
    val neckHalfW = 5.dp.toPx()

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

    drawPath(upperGlass, color = KineticColors.CharcoalSurface)
    drawPath(lowerGlass, color = KineticColors.CharcoalSurface)

    val remaining = (1f - progress).coerceIn(0f, 1f)
    if (remaining > 0.01f) {
        val sandTopY = midY - (midY - topY) * remaining
        val wTop = neckHalfW + (halfW - neckHalfW) * remaining
        val topSand = Path().apply {
            moveTo(cx - wTop, sandTopY)
            lineTo(cx + wTop, sandTopY)
            lineTo(cx + neckHalfW, midY)
            lineTo(cx - neckHalfW, midY)
            close()
        }
        drawPath(topSand, color = KineticColors.AmberPrimary.copy(alpha = 0.72f))
    }

    val pileH = (botY - midY) * progress.coerceIn(0f, 1f)
    if (pileH > 2f) {
        val bottomSand = Path().apply {
            moveTo(cx, botY - pileH)
            lineTo(cx + halfW * (0.35f + 0.65f * progress), botY)
            lineTo(cx - halfW * (0.35f + 0.65f * progress), botY)
            close()
        }
        drawPath(bottomSand, color = KineticColors.CyanCompleted.copy(alpha = 0.72f))
    }

    if (remaining > 0.01f) {
        val fallSpan = (botY - pileH - midY).coerceAtLeast(8f)
        for (grain in grains) {
            val py = midY + grain.y * fallSpan
            val px = cx + grain.x * (0.3f + grain.y * 0.7f)
            drawCircle(
                color = KineticColors.AmberBright.copy(alpha = 0.75f),
                radius = grain.radius,
                center = Offset(px, py)
            )
        }
    }

    val outline = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
    drawPath(upperGlass, color = KineticColors.BlueprintBorder, style = outline)
    drawPath(lowerGlass, color = KineticColors.BlueprintBorder, style = outline)
}
