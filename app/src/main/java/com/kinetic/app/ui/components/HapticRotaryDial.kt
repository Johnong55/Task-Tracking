package com.kinetic.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.kinetic.app.ui.theme.KineticColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private const val MIN_MINUTES = 5
private const val MAX_MINUTES = 120
private const val STEP_MINUTES = 5
private const val IGNITION_HOLD_MS = 1500L
private val MAJOR_DETENTS = setOf(15, 25, 45, 60, 90)

/**
 * Tactile monochrome rotary timer inspired by precision physical timers.
 * - Tap preset chips or drag the outer ring (haptic tick every 5 min).
 * - Press & hold the center button for 1.5s to start with haptic confirmation.
 */
@Composable
fun HapticRotaryDial(
    selectedMinutes: Int,
    onMinutesChanged: (newMinutes: Int, isMajorDetent: Boolean) -> Unit,
    onIgnitionRampTick: (progress: Float) -> Unit,
    onIgniteCommitted: (minutes: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentMinutes by rememberUpdatedState(selectedMinutes)
    val onMinutesChangedState by rememberUpdatedState(onMinutesChanged)
    val onRampTickState by rememberUpdatedState(onIgnitionRampTick)
    val onIgniteState by rememberUpdatedState(onIgniteCommitted)

    var isHoldingIgnition by remember { mutableStateOf(false) }
    val ignitionProgress = remember { Animatable(0f) }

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

                val hapticStep = (elapsedMs / 120L).toInt()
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
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Effortless 1-tap preset chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(15, 25, 45, 60, 90).forEach { preset ->
                val isActive = selectedMinutes == preset
                val shape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(if (isActive) KineticColors.PrimaryIvory else KineticColors.ElevatedGlass)
                        .border(
                            width = 1.dp,
                            color = if (isActive) KineticColors.PrimaryIvory else KineticColors.BlueprintBorder,
                            shape = shape
                        )
                        .clickable {
                            if (currentMinutes != preset) {
                                onMinutesChangedState(preset, true)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "${preset}m",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isActive) KineticColors.Obsidian else KineticColors.TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Box(
            modifier = Modifier
                .size(268.dp)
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
                                isHoldingIgnition = true
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val activePointer = event.changes.firstOrNull { it.id == down.id }
                                        if (activePointer == null || !activePointer.pressed) break
                                        val dist = hypot(
                                            activePointer.position.x - center.x,
                                            activePointer.position.y - center.y
                                        )
                                        if (dist > coreRadius * 1.25f) break
                                        activePointer.consume()
                                    }
                                } finally {
                                    isHoldingIgnition = false
                                }
                            } else {
                                fun updateFromTouch(pos: Offset) {
                                    val rad = atan2(
                                        (pos.y - center.y).toDouble(),
                                        (pos.x - center.x).toDouble()
                                    )
                                    var deg = Math.toDegrees(rad).toFloat() + 90f
                                    if (deg < 0f) deg += 360f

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
                val outerR = size.minDimension * 0.47f
                val trackR = size.minDimension * 0.39f
                val coreR = size.minDimension * 0.27f

                // Matte dial face
                drawCircle(color = KineticColors.CharcoalSurface, radius = outerR, center = center)
                drawCircle(
                    color = KineticColors.BlueprintBorder,
                    radius = outerR,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Hairline Braun-style ticks
                val totalSteps = (MAX_MINUTES - MIN_MINUTES) / STEP_MINUTES
                for (step in 0..totalSteps) {
                    val mins = MIN_MINUTES + step * STEP_MINUTES
                    val angleDeg = (step.toFloat() / totalSteps.toFloat()) * 360f - 90f
                    val angleRad = Math.toRadians(angleDeg.toDouble())
                    val isMajor = mins in MAJOR_DETENTS
                    val isPassed = mins <= selectedMinutes

                    val tickInner = outerR - if (isMajor) 12.dp.toPx() else 7.dp.toPx()
                    val tickOuter = outerR - 2.dp.toPx()

                    drawLine(
                        color = when {
                            isPassed && isMajor -> KineticColors.PrimaryIvory
                            isPassed -> KineticColors.AmberPrimary
                            isMajor -> KineticColors.TextMuted
                            else -> KineticColors.BlueprintBorder
                        },
                        start = Offset(
                            center.x + (tickInner * cos(angleRad)).toFloat(),
                            center.y + (tickInner * sin(angleRad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (tickOuter * cos(angleRad)).toFloat(),
                            center.y + (tickOuter * sin(angleRad)).toFloat()
                        ),
                        strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Track + warm sand sweep arc
                val selectedFraction = (selectedMinutes - MIN_MINUTES).toFloat() /
                    (MAX_MINUTES - MIN_MINUTES).toFloat()
                val sweepDeg = (selectedFraction * 360f).coerceAtLeast(8f)

                drawCircle(
                    color = KineticColors.ElevatedGlass,
                    radius = trackR,
                    center = center,
                    style = Stroke(width = 6.dp.toPx())
                )
                drawArc(
                    color = KineticColors.AmberPrimary,
                    startAngle = -90f,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(center.x - trackR, center.y - trackR),
                    size = Size(trackR * 2f, trackR * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Matte thumb dot
                val thumbRad = Math.toRadians((sweepDeg - 90f).toDouble())
                val thumbPos = Offset(
                    center.x + (trackR * cos(thumbRad)).toFloat(),
                    center.y + (trackR * sin(thumbRad)).toFloat()
                )
                drawCircle(color = KineticColors.PrimaryIvory, radius = 8.dp.toPx(), center = thumbPos)
                drawCircle(color = KineticColors.Obsidian, radius = 3.dp.toPx(), center = thumbPos)

                // Center Press & Hold Start Ring
                val charge = ignitionProgress.value
                drawCircle(
                    color = if (charge > 0f) KineticColors.ElevatedGlass else KineticColors.Obsidian,
                    radius = coreR,
                    center = center
                )
                drawCircle(
                    color = if (charge > 0f) KineticColors.PrimaryIvory else KineticColors.BlueprintBorder,
                    radius = coreR,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                if (charge > 0.005f) {
                    drawArc(
                        color = KineticColors.PrimaryIvory,
                        startAngle = -90f,
                        sweepAngle = charge * 360f,
                        useCenter = false,
                        topLeft = Offset(center.x - coreR, center.y - coreR),
                        size = Size(coreR * 2f, coreR * 2f),
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format("%02d:00", selectedMinutes),
                    style = MaterialTheme.typography.displayMedium,
                    color = KineticColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (ignitionProgress.value > 0f) {
                        "Starting ${(ignitionProgress.value * 100).roundToInt()}%"
                    } else {
                        "Hold to start"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ignitionProgress.value > 0f) {
                        KineticColors.PrimaryIvory
                    } else {
                        KineticColors.TextSecondary
                    }
                )
            }
        }
    }
}
