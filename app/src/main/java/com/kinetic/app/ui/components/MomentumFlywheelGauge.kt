package com.kinetic.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.kinetic.app.domain.model.FlywheelState
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTelemetryTag
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Restrained Braun-inspired Momentum Flywheel gauge.
 * Compact, scannable layout with a quiet mechanical rotor and clear plain-English telemetry.
 */
@Composable
fun MomentumFlywheelGauge(
    flywheelState: FlywheelState,
    modifier: Modifier = Modifier
) {
    var rotorAngleDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(flywheelState.currentRpm) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = nowNanos
            val degPerSec = if (flywheelState.currentRpm <= 0f) 0f else (14f + flywheelState.normalizedLoad * 150f)
            rotorAngleDeg = (rotorAngleDeg + degPerSec * dt) % 360f
        }
    }

    val accent = if (flywheelState.normalizedLoad >= 0.65f) {
        KineticColors.CyanCompleted
    } else {
        KineticColors.AmberPrimary
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Minimalist matte mechanical rotor dial
        Box(
            modifier = Modifier.size(92.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.45f
                val innerR = size.minDimension * 0.28f

                // Track arc
                drawArc(
                    color = KineticColors.ElevatedGlass,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active load arc
                drawArc(
                    color = accent,
                    startAngle = 135f,
                    sweepAngle = (flywheelState.normalizedLoad * 270f).coerceAtLeast(4f),
                    useCenter = false,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Quiet machined rotor spokes
                rotate(degrees = rotorAngleDeg, pivot = center) {
                    drawCircle(
                        color = KineticColors.BlueprintBorder,
                        radius = innerR,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    for (i in 0 until 3) {
                        val rad = Math.toRadians(i * 120.0)
                        drawLine(
                            color = KineticColors.TextMuted,
                            start = center,
                            end = Offset(
                                center.x + (innerR * cos(rad)).toFloat(),
                                center.y + (innerR * sin(rad)).toFloat()
                            ),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                drawCircle(color = KineticColors.TextPrimary, radius = 3.dp.toPx(), center = center)
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${flywheelState.currentRpm.roundToInt()} RPM",
                    style = MaterialTheme.typography.titleLarge,
                    color = KineticColors.TextPrimary
                )
                KineticTelemetryTag(
                    text = String.format("%.2fx · %s", flywheelState.multiplier, flywheelState.tier.label),
                    accentColor = accent
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (flywheelState.currentRpm > 0f) {
                    "${flywheelState.activeDaysLast14} active days in the last 2 weeks. Taking a day off coasts gently to ${flywheelState.nextDayProjectedRpmIfSkipped.roundToInt()} RPM."
                } else {
                    "Complete a focus session to build steady momentum — missed days never reset you to zero."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = KineticColors.TextSecondary
            )
        }
    }
}
