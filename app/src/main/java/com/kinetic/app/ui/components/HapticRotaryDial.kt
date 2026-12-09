package com.kinetic.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTelemetryTag
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private const val MIN_MINUTES = 5
private const val MAX_MINUTES = 120
private const val STEP_MINUTES = 5
private const val IGNITION_HOLD_MS = 1500L
private val MAJOR_DETENTS = setOf(25, 45, 60, 90)

/**
 * Tactile Focus Ritual controller combining:
 * 1. An outer **Haptic Rotary Dial** (drag radially to set 5m..120m with mechanical click detents).
 * 2. A center **1.5-Second Press & Hold Ignition Ring** with escalating haptic ramp and radial charge sweep.
 */
@Composable
fun HapticRotaryDial(
    selectedMinutes: Int,
    onMinutesChanged: (newMinutes: Int, isMajorDetent: Boolean) -> Unit,
    onIgnitionRampTick: (progress: Float) -> Unit,
    onIgniteCommitted: (minutes: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val currentMinutes by rememberUpdatedState(selectedMinutes)
    val onMinutesChangedState by rememberUpdatedState(onMinutesChanged)
    val onRampTickState by rememberUpdatedState(onIgnitionRampTick)
    val onIgniteState by rememberUpdatedState(onIgniteCommitted)

    var isHoldingIgnition by remember { mutableStateOf(false) }
    val ignitionProgress = remember { Animatable(0f) }
    var lastDetentAngle by remember { mutableFloatStateOf(minutesToAngleDeg(selectedMinutes)) }

    // Drive the 1.5-second press-and-hold ignition loop deterministically via frame nanos
    LaunchedEffect(isHoldingIgnition) {
        if (isHoldingIgnition) {
            val startNanos = withFrameNanos { it }
            var lastHapticStep = -1
            var committed = false
            while (isHoldingIgnition && !committed) {
                val nowNanos = withFrameNanos { it }
                val elapsedMs = (nowNanos - startNanos) / 1_000_000L
                val progress = (elapsedMs.toFloat() / IGNITION_HOLD_MS.toFloat()).coerceIn(0f, 1f)
                ignitionProgress.snapTo(progress)

                // Emit escalating mechanical ramp vibration every ~115ms
                val hapticStep = (elapsedMs / 115L).toInt()
                if (hapticStep != lastHapticStep && progress < 1f) {
                    lastHapticStep = hapticStep
                    onRampTickState(progress)
                }

                if (progress >= 1f) {
                    committed = true
                    isHoldingIgnition = false
                    onIgniteState(currentMinutes)
                }
            }
        } else {
            ignitionProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Quick precision preset chips that also click the dial
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(25, 45, 60, 90).forEach { preset ->
                val isActive = selectedMinutes == preset
                KineticTelemetryTag(
                    text = "${preset}M",
                    accentColor = if (isActive) KineticColors.AmberPrimary else KineticColors.TextMuted,
                    modifier = Modifier.pointerInput(preset) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            if (currentMinutes != preset) {
                                onMinutesChangedState(preset, true)
                            }
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .size(310.dp)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxRadius = minOf(size.width, size.height) / 2f
                            val coreRadius = maxRadius * 0.56f
                            val downDist = hypot(down.position.x - center.x, down.position.y - center.y)

                            if (downDist <= coreRadius) {
                                // Center Ignition Core: Press & Hold 1.5s
                                isHoldingIgnition = true
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val activePointer = event.changes.firstOrNull { it.id == down.id }
                                        if (activePointer == null || !activePointer.pressed) {
                                            break
                                        }
                                        val dist = hypot(
                                            activePointer.position.x - center.x,
                                            activePointer.position.y - center.y
                                        )
                                        if (dist > coreRadius * 1.25f) {
                                            break
                                        }
                                        activePointer.consume()
                                    }
                                } finally {
                                    isHoldingIgnition = false
                                }
                            } else {
                                // Outer Rotary Bezel: Drag radially to dial duration
                                fun updateFromTouch(pos: Offset) {
                                    val rad = atan2(
                                        (pos.y - center.y).toDouble(),
                                        (pos.x - center.x).toDouble()
                                    )
                                    // Convert standard math angle so 12 o'clock (-90deg) = 0deg clockwise
                                    var deg = Math.toDegrees(rad).toFloat() + 90f
                                    if (deg < 0f) deg += 360f
                                    lastDetentAngle = deg

                                    val stepCount = (MAX_MINUTES - MIN_MINUTES) / STEP_MINUTES
                                    val normalized = (deg / 360f).coerceIn(0f, 0.9999f)
                                    val snappedSteps = (normalized * stepCount).roundToInt()
                                    val newMinutes = (MIN_MINUTES + snappedSteps * STEP_MINUTES)
                                        .coerceIn(MIN_MINUTES, MAX_MINUTES)

                                    if (newMinutes != currentMinutes) {
                                        onMinutesChangedState(newMinutes, newMinutes in MAJOR_DETENTS)
                                    }
                                }

                                updateFromTouch(down.position)
                                down.consume()

                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) break
                                    updateFromTouch(change.position)
                                    change.consume()
                                }
                            }
                        }
                    }
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension * 0.47f
                val trackRadius = size.minDimension * 0.39f
                val ignitionRadius = size.minDimension * 0.27f

                // 1. Machined outer bezel ring
                drawCircle(
                    color = KineticColors.CharcoalSurface,
                    radius = outerRadius,
                    center = center
                )
                drawCircle(
                    color = KineticColors.BlueprintBorder,
                    radius = outerRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                // 2. Precision tick marks around the perimeter (every 5 minutes)
                val totalSteps = (MAX_MINUTES - MIN_MINUTES) / STEP_MINUTES
                for (step in 0..totalSteps) {
                    val mins = MIN_MINUTES + step * STEP_MINUTES
                    val angleDeg = (step.toFloat() / totalSteps.toFloat()) * 360f - 90f
                    val angleRad = Math.toRadians(angleDeg.toDouble())
                    val isMajor = mins in MAJOR_DETENTS
                    val isPassed = mins <= selectedMinutes

                    val tickInner = outerRadius - if (isMajor) 16.dp.toPx() else 9.dp.toPx()
                    val tickOuter = outerRadius - 3.dp.toPx()

                    val start = Offset(
                        center.x + (tickInner * cos(angleRad)).toFloat(),
                        center.y + (tickInner * sin(angleRad)).toFloat()
                    )
                    val end = Offset(
                        center.x + (tickOuter * cos(angleRad)).toFloat(),
                        center.y + (tickOuter * sin(angleRad)).toFloat()
                    )
                    drawLine(
                        color = when {
                            isPassed && isMajor -> KineticColors.AmberBright
                            isPassed -> KineticColors.AmberPrimary.copy(alpha = 0.85f)
                            isMajor -> KineticColors.TextSecondary.copy(alpha = 0.7f)
                            else -> KineticColors.SlateLocked
                        },
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 2.6.dp.toPx() else 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // 3. Rotary selection sweep arc & tactile thumb notch
                val selectedFraction = (selectedMinutes - MIN_MINUTES).toFloat() /
                    (MAX_MINUTES - MIN_MINUTES).toFloat()
                val sweepDeg = (selectedFraction * 360f).coerceAtLeast(10f)

                drawCircle(
                    color = KineticColors.ElevatedGlass,
                    radius = trackRadius,
                    center = center,
                    style = Stroke(width = 8.dp.toPx())
                )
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
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                    size = Size(trackRadius * 2f, trackRadius * 2f),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )

                val thumbRad = Math.toRadians((sweepDeg - 90f).toDouble())
                val thumbPos = Offset(
                    center.x + (trackRadius * cos(thumbRad)).toFloat(),
                    center.y + (trackRadius * sin(thumbRad)).toFloat()
                )
                drawCircle(
                    color = KineticColors.Obsidian,
                    radius = 11.dp.toPx(),
                    center = thumbPos
                )
                drawCircle(
                    color = KineticColors.AmberBright,
                    radius = 11.dp.toPx(),
                    center = thumbPos,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.5.dp.toPx(),
                    center = thumbPos
                )

                // 4. Center 1.5s Press & Hold Ignition Ring
                val charge = ignitionProgress.value
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (charge > 0f) {
                                KineticColors.AmberPrimary.copy(alpha = 0.25f + charge * 0.35f)
                            } else {
                                KineticColors.ElevatedGlass
                            },
                            KineticColors.Obsidian
                        ),
                        center = center,
                        radius = ignitionRadius
                    ),
                    radius = ignitionRadius,
                    center = center
                )
                drawCircle(
                    color = if (charge > 0f) KineticColors.AmberBright else KineticColors.BlueprintBorder,
                    radius = ignitionRadius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                if (charge > 0.005f) {
                    val chargeSweep = charge * 360f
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
                        sweepAngle = chargeSweep,
                        useCenter = false,
                        topLeft = Offset(center.x - ignitionRadius, center.y - ignitionRadius),
                        size = Size(ignitionRadius * 2f, ignitionRadius * 2f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Orbiting ignition spark tip
                    val tipRad = Math.toRadians((chargeSweep - 90f).toDouble())
                    val tipPos = Offset(
                        center.x + (ignitionRadius * cos(tipRad)).toFloat(),
                        center.y + (ignitionRadius * sin(tipRad)).toFloat()
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 5.dp.toPx(),
                        center = tipPos
                    )
                }
            }

            // Center Monospace Duration & Hold Prompt Overlay
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = String.format("%02d:00", selectedMinutes),
                    style = MaterialTheme.typography.displayMedium,
                    color = if (ignitionProgress.value > 0f) {
                        KineticColors.AmberBright
                    } else {
                        KineticColors.TextPrimary
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (ignitionProgress.value > 0f) {
                        "IGNITING ${(ignitionProgress.value * 100).roundToInt()}%"
                    } else {
                        "HOLD 1.5S TO IGNITE"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ignitionProgress.value > 0f) {
                        KineticColors.CyanCompleted
                    } else {
                        KineticColors.AmberPrimary
                    }
                )
            }
        }
    }
}

private fun minutesToAngleDeg(minutes: Int): Float {
    val fraction = (minutes - MIN_MINUTES).toFloat() / (MAX_MINUTES - MIN_MINUTES).toFloat()
    return (fraction * 360f).coerceIn(0f, 360f)
}
