package com.kinetic.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.kinetic.app.core.sensors.TiltReading
import com.kinetic.app.domain.model.RelicArchetype
import com.kinetic.app.domain.model.UnlockedRelic
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTelemetryTag
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom [Modifier] applying subtle, realistic 3D perspective tilt and brushed-metal specular sheen
 * driven by device gyroscope/accelerometer data (with smooth drag fallback).
 */
fun Modifier.gyroscope3DRelic(
    tilt: TiltReading,
    primaryGlint: Color,
    secondaryGlint: Color,
    maxTiltDegrees: Float = 12f,
    enableTouchTiltFallback: Boolean = true
): Modifier = composed {
    var touchPitch by remember { mutableFloatStateOf(0f) }
    var touchRoll by remember { mutableFloatStateOf(0f) }

    val effectivePitch = (tilt.pitch + touchPitch).coerceIn(-1f, 1f)
    val effectiveRoll = (tilt.roll + touchRoll).coerceIn(-1f, 1f)

    val touchModifier = if (enableTouchTiltFallback) {
        Modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = {
                    touchPitch = 0f
                    touchRoll = 0f
                },
                onDragCancel = {
                    touchPitch = 0f
                    touchRoll = 0f
                }
            ) { change, dragAmount ->
                change.consume()
                touchRoll = (touchRoll + dragAmount.x / 200f).coerceIn(-1f, 1f)
                touchPitch = (touchPitch - dragAmount.y / 200f).coerceIn(-1f, 1f)
            }
        }
    } else {
        Modifier
    }

    this
        .then(touchModifier)
        .graphicsLayer {
            rotationX = effectivePitch * maxTiltDegrees
            rotationY = effectiveRoll * maxTiltDegrees
            cameraDistance = 16f * density
        }
        .drawWithContent {
            drawContent()

            // Soft realistic brushed-aluminum specular light highlight
            val lightCenter = Offset(
                x = size.width * (0.5f + effectiveRoll * 0.55f),
                y = size.height * (0.5f - effectivePitch * 0.55f)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.12f),
                        primaryGlint.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = lightCenter,
                    radius = size.maxDimension * 0.85f
                ),
                blendMode = BlendMode.Screen
            )

            // Subtle diagonal brushed satin band
            val streakShift = (effectiveRoll - effectivePitch) * size.width * 0.4f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.06f),
                        secondaryGlint.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    start = Offset(streakShift - size.width * 0.2f, 0f),
                    end = Offset(streakShift + size.width * 0.4f, size.height)
                ),
                blendMode = BlendMode.Plus
            )
        }
}

/**
 * Refined matte anodized metal Milestone Badge Card with gyroscope 3D tilt & subtle satin sheen.
 */
@Composable
fun GyroscopeRelicCard(
    relic: UnlockedRelic,
    tilt: TiltReading,
    modifier: Modifier = Modifier
) {
    val primaryColor = Color(relic.primaryColorHex)
    val secondaryColor = Color(relic.secondaryColorHex)
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .gyroscope3DRelic(
                tilt = tilt,
                primaryGlint = primaryColor,
                secondaryGlint = secondaryColor
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF232326),
                        Color(0xFF19191B),
                        Color(0xFF1F1F22)
                    )
                )
            )
            .border(1.dp, KineticColors.BlueprintBorder, shape)
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KineticTelemetryTag(
                    text = "${relic.rarityTier.label} · ${relic.archetype.label}",
                    accentColor = primaryColor
                )
                Text(
                    text = "${relic.rpmAtUnlock} RPM",
                    style = MaterialTheme.typography.labelSmall,
                    color = KineticColors.TextSecondary
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(104.dp)) {
                    val parallax = Offset(tilt.roll * 7f, -tilt.pitch * 7f)
                    drawMinimalEmblem(
                        archetype = relic.archetype,
                        primary = primaryColor,
                        secondary = secondaryColor,
                        parallax = parallax
                    )
                }
            }

            Column {
                Text(
                    text = relic.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = KineticColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = relic.inscription,
                    style = MaterialTheme.typography.labelSmall,
                    color = KineticColors.TextMuted
                )
            }
        }
    }
}

private fun DrawScope.drawMinimalEmblem(
    archetype: RelicArchetype,
    primary: Color,
    secondary: Color,
    parallax: Offset
) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val cFront = c + parallax
    val r = size.minDimension * 0.42f

    when (archetype) {
        RelicArchetype.OCTAHEDRON_PRISM -> {
            drawPath(polygonPath(c, r, 6, -90f), color = secondary.copy(alpha = 0.55f), style = Stroke(1.6f))
            drawPath(polygonPath(cFront, r * 0.58f, 4, 0f), color = primary, style = Stroke(2f))
            for (i in 0 until 6) {
                val angle = Math.toRadians((-90f + i * 60f).toDouble())
                val vx = c.x + (r * cos(angle)).toFloat()
                val vy = c.y + (r * sin(angle)).toFloat()
                drawLine(secondary.copy(alpha = 0.35f), Offset(vx, vy), cFront, strokeWidth = 1.1f)
            }
            drawCircle(primary, radius = 3f, center = cFront)
        }

        RelicArchetype.TORUS_REACTOR -> {
            drawCircle(secondary.copy(alpha = 0.45f), radius = r, center = c, style = Stroke(1.6f))
            drawCircle(primary, radius = r * 0.68f, center = cFront, style = Stroke(3f))
            drawCircle(secondary.copy(alpha = 0.7f), radius = r * 0.32f, center = cFront, style = Stroke(1.5f))
        }

        RelicArchetype.HEX_CIRCUIT -> {
            drawPath(polygonPath(c, r, 6, 30f), color = primary, style = Stroke(2f))
            drawPath(polygonPath(cFront, r * 0.64f, 6, 30f), color = secondary.copy(alpha = 0.75f), style = Stroke(1.5f))
            drawCircle(primary, radius = 3.5f, center = cFront)
        }

        RelicArchetype.CHRONO_ASTROLABE -> {
            drawCircle(primary.copy(alpha = 0.8f), radius = r, center = c, style = Stroke(1.6f))
            drawCircle(secondary.copy(alpha = 0.55f), radius = r * 0.74f, center = cFront, style = Stroke(1.4f))
            drawLine(secondary.copy(alpha = 0.5f), Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1.2f)
            drawLine(secondary.copy(alpha = 0.5f), Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1.2f)
            drawPath(polygonPath(cFront, r * 0.45f, 4, 0f), color = primary, style = Stroke(1.8f))
        }

        RelicArchetype.QUANTUM_LATTICE -> {
            val step = r * 0.54f
            for (gx in -1..1) {
                for (gy in -1..1) {
                    val pt = Offset(cFront.x + gx * step, cFront.y + gy * step)
                    drawCircle(
                        color = if ((gx + gy) % 2 == 0) primary else secondary,
                        radius = 3.2f,
                        center = pt
                    )
                    if (gx < 1) {
                        drawLine(secondary.copy(alpha = 0.35f), pt, Offset(pt.x + step, pt.y), 1.2f)
                    }
                    if (gy < 1) {
                        drawLine(secondary.copy(alpha = 0.35f), pt, Offset(pt.x, pt.y + step), 1.2f)
                    }
                }
            }
        }

        RelicArchetype.SOLAR_GYRO -> {
            drawCircle(primary, radius = r * 0.20f, center = cFront)
            for (ring in 1..3) {
                val rr = r * (0.44f + ring * 0.18f)
                drawCircle(
                    color = if (ring == 2) primary else secondary.copy(alpha = 0.5f),
                    radius = rr,
                    center = Offset(c.x + parallax.x * ring * 0.35f, c.y + parallax.y * ring * 0.35f),
                    style = Stroke(1.5f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun polygonPath(center: Offset, radius: Float, sides: Int, startDeg: Float): Path {
    val path = Path()
    for (i in 0 until sides) {
        val rad = Math.toRadians((startDeg + i * (360f / sides)).toDouble())
        val x = center.x + (radius * cos(rad)).toFloat()
        val y = center.y + (radius * sin(rad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
