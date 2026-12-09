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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.kinetic.app.domain.model.FlywheelState
import com.kinetic.app.domain.model.FlywheelTier
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTelemetryTag
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive mechanical **Momentum Flywheel** gauge.
 *
 * Visually communicates anti-burnout momentum:
 * - Inner machined rotor spins at angular velocity proportional to live [FlywheelState.currentRpm].
 * - Displays multiplier (`1.00x` -> `2.50x`) and gentle deceleration forecast if a day is rested.
 */
@Composable
fun MomentumFlywheelGauge(
    flywheelState: FlywheelState,
    modifier: Modifier = Modifier
) {
    var rotorAngleDeg by remember { mutableFloatStateOf(0f) }

    // Frame-rate-independent rotor spin proportional to current RPM
    LaunchedEffect(flywheelState.currentRpm) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = nowNanos
            // Visual angular velocity: 12 deg/s idle drift up to 240 deg/s at MAX_RPM
            val degPerSec = 12f + flywheelState.normalizedLoad * 228f
            rotorAngleDeg = (rotorAngleDeg + degPerSec * dt) % 360f
        }
    }

    val tierAccent = when (flywheelState.tier) {
        FlywheelTier.IDLE -> KineticColors.SlateLocked
        FlywheelTier.WARMING -> KineticColors.AmberPrimary
        FlywheelTier.CRUISING -> KineticColors.AmberBright
        FlywheelTier.OVERDRIVE -> KineticColors.EmeraldCompleted
        FlywheelTier.RESONANCE -> KineticColors.CyanCompleted
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(226.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.46f
                val rotorR = size.minDimension * 0.34f

                // Outer tachometer sweep track (260° arc)
                val startAngle = 140f
                val totalSweep = 260f

                drawArc(
                    color = KineticColors.ElevatedGlass,
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active RPM sweep
                val loadSweep = (flywheelState.normalizedLoad * totalSweep).coerceAtLeast(4f)
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            KineticColors.AmberPrimary,
                            KineticColors.AmberBright,
                            KineticColors.CyanCompleted
                        ),
                        center = center
                    ),
                    startAngle = startAngle,
                    sweepAngle = loadSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                )

                // Perimeter graduation ticks
                for (i in 0..24) {
                    val deg = startAngle + (i / 24f) * totalSweep
                    val rad = Math.toRadians(deg.toDouble())
                    val isMajor = i % 6 == 0
                    val r1 = outerR - if (isMajor) 14.dp.toPx() else 9.dp.toPx()
                    val r2 = outerR - 5.dp.toPx()
                    drawLine(
                        color = if (isMajor) KineticColors.TextSecondary else KineticColors.SlateLocked,
                        start = Offset(center.x + (r1 * cos(rad)).toFloat(), center.y + (r1 * sin(rad)).toFloat()),
                        end = Offset(center.x + (r2 * cos(rad)).toFloat(), center.y + (r2 * sin(rad)).toFloat()),
                        strokeWidth = if (isMajor) 2f else 1f
                    )
                }

                // Rotating Machined Kinetic Rotor Assembly
                rotate(degrees = rotorAngleDeg, pivot = center) {
                    drawCircle(
                        color = KineticColors.CharcoalSurface,
                        radius = rotorR,
                        center = center
                    )
                    drawCircle(
                        color = tierAccent.copy(alpha = 0.45f),
                        radius = rotorR,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // 6 machined radial counterweights / spokes
                    for (spoke in 0 until 6) {
                        val rad = Math.toRadians((spoke * 60.0))
                        val innerPt = Offset(
                            center.x + (rotorR * 0.46f * cos(rad)).toFloat(),
                            center.y + (rotorR * 0.46f * sin(rad)).toFloat()
                        )
                        val outerPt = Offset(
                            center.x + (rotorR * 0.94f * cos(rad)).toFloat(),
                            center.y + (rotorR * 0.94f * sin(rad)).toFloat()
                        )
                        drawLine(
                            color = KineticColors.BlueprintBorder,
                            start = innerPt,
                            end = outerPt,
                            strokeWidth = 5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Luminous mass marker on every second counterweight
                        if (spoke % 2 == 0) {
                            drawCircle(
                                color = tierAccent.copy(alpha = 0.85f),
                                radius = 3.dp.toPx(),
                                center = Offset(
                                    center.x + (rotorR * 0.82f * cos(rad)).toFloat(),
                                    center.y + (rotorR * 0.82f * sin(rad)).toFloat()
                                )
                            )
                        }
                    }
                }

                // Stationary center telemetry bezel
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            KineticColors.Obsidian,
                            KineticColors.CharcoalSurface
                        ),
                        center = center,
                        radius = rotorR * 0.64f
                    ),
                    radius = rotorR * 0.64f,
                    center = center
                )
                drawCircle(
                    color = KineticColors.BlueprintBorder,
                    radius = rotorR * 0.64f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Center Monospace RPM Readout
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = flywheelState.currentRpm.roundToInt().toString(),
                    style = MaterialTheme.typography.displayMedium,
                    color = KineticColors.TextPrimary
                )
                Text(
                    text = "RPM",
                    style = MaterialTheme.typography.labelSmall,
                    color = KineticColors.TextMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                KineticTelemetryTag(
                    text = String.format("%.2fx", flywheelState.multiplier),
                    accentColor = tierAccent
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            KineticTelemetryTag(
                text = "REGIME · ${flywheelState.tier.label}",
                accentColor = tierAccent
            )
            Text(
                text = if (flywheelState.currentRpm > 0f) {
                    "REST COAST: ${flywheelState.nextDayProjectedRpmIfSkipped.roundToInt()} RPM"
                } else {
                    "IGNITE TO SPIN UP"
                },
                style = MaterialTheme.typography.labelSmall,
                color = KineticColors.TextSecondary
            )
        }
    }
}
