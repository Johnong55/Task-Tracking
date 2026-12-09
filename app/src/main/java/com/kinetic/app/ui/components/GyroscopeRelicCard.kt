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
 * Custom Jetpack Compose [Modifier] implementing real-time 3D card perspective tilt and
 * dynamic metallic specular light reflection driven by [SensorManager] gyroscope/rotation data.
 *
 * Also supports direct finger-drag tilt override so users on emulators or flat desks can inspect
 * the holographic glare smoothly.
 */
fun Modifier.gyroscope3DRelic(
    tilt: TiltReading,
    primaryGlint: Color,
    secondaryGlint: Color,
    maxTiltDegrees: Float = 16f,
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
                touchRoll = (touchRoll + dragAmount.x / 180f).coerceIn(-1f, 1f)
                touchPitch = (touchPitch - dragAmount.y / 180f).coerceIn(-1f, 1f)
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
            cameraDistance = 14f * density
        }
        .drawWithContent {
            drawContent()

            // Dynamic specular glare band shifting across the card surface with physical tilt
            val lightCenter = Offset(
                x = size.width * (0.5f + effectiveRoll * 0.58f),
                y = size.height * (0.5f - effectivePitch * 0.58f)
            )
            val sheenRadius = size.maxDimension * 0.85f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        primaryGlint.copy(alpha = 0.14f),
                        secondaryGlint.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = lightCenter,
                    radius = sheenRadius
                ),
                blendMode = BlendMode.Screen
            )

            // Crisp diagonal anisotropic brushed-metal reflection streak
            val streakShift = (effectiveRoll - effectivePitch) * size.width * 0.45f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.11f),
                        secondaryGlint.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    start = Offset(streakShift - size.width * 0.25f, 0f),
                    end = Offset(streakShift + size.width * 0.45f, size.height)
                ),
                blendMode = BlendMode.Plus
            )
        }
}

/**
 * Collectible 3D Milestone Artifact Card rendered with geometric blueprint vector sculpture
 * and real-time gyroscope tilt/glare via [Modifier.gyroscope3DRelic].
 */
@Composable
fun GyroscopeRelicCard(
    relic: UnlockedRelic,
    tilt: TiltReading,
    modifier: Modifier = Modifier
) {
    val primaryColor = Color(relic.primaryColorHex)
    val secondaryColor = Color(relic.secondaryColorHex)
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
            .gyroscope3DRelic(
                tilt = tilt,
                primaryGlint = primaryColor,
                secondaryGlint = secondaryColor
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        KineticColors.ElevatedGlass,
                        KineticColors.Obsidian,
                        KineticColors.CharcoalSurface
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.9f),
                        KineticColors.BlueprintBorder,
                        secondaryColor.copy(alpha = 0.9f)
                    )
                ),
                shape = shape
            )
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Telemetry Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KineticTelemetryTag(
                    text = "${relic.rarityTier.label} · ${relic.archetype.label.uppercase()}",
                    accentColor = primaryColor
                )
                Text(
                    text = "${relic.rpmAtUnlock} RPM",
                    style = MaterialTheme.typography.labelMedium,
                    color = secondaryColor
                )
            }

            // Center Geometric Relic Sculpture with subtle parallax offset
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(134.dp)) {
                    val parallax = Offset(tilt.roll * 10f, -tilt.pitch * 10f)
                    drawRelicArchetypeGeometry(
                        archetype = relic.archetype,
                        primary = primaryColor,
                        secondary = secondaryColor,
                        parallax = parallax
                    )
                }
            }

            // Bottom Engraving & Inscription
            Column {
                Text(
                    text = relic.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = KineticColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = relic.inscription,
                    style = MaterialTheme.typography.labelSmall,
                    color = KineticColors.TextSecondary
                )
            }
        }
    }
}

private fun DrawScope.drawRelicArchetypeGeometry(
    archetype: RelicArchetype,
    primary: Color,
    secondary: Color,
    parallax: Offset
) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val cFront = c + parallax
    val r = size.minDimension * 0.42f

    // Ambient energy halo behind the artifact
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = 0.28f), Color.Transparent),
            center = cFront,
            radius = r * 1.3f
        ),
        radius = r * 1.3f,
        center = cFront
    )

    when (archetype) {
        RelicArchetype.OCTAHEDRON_PRISM -> {
            val outer = polygonPath(c, r, 6, -90f)
            val inner = polygonPath(cFront, r * 0.62f, 4, 0f)
            drawPath(outer, color = secondary.copy(alpha = 0.7f), style = Stroke(2.2f))
            drawPath(inner, brush = Brush.linearGradient(listOf(primary, secondary)), style = Stroke(3f))
            // Facet ribs connecting outer hexagon to inner prism apexes
            for (i in 0 until 6) {
                val angle = Math.toRadians((-90f + i * 60f).toDouble())
                val vx = c.x + (r * cos(angle)).toFloat()
                val vy = c.y + (r * sin(angle)).toFloat()
                drawLine(primary.copy(alpha = 0.55f), Offset(vx, vy), cFront, strokeWidth = 1.6f)
            }
            drawCircle(Color.White, radius = 4f, center = cFront)
        }

        RelicArchetype.TORUS_REACTOR -> {
            drawCircle(secondary.copy(alpha = 0.55f), radius = r, center = c, style = Stroke(2.5f))
            drawCircle(primary, radius = r * 0.72f, center = cFront, style = Stroke(5f))
            drawCircle(secondary, radius = r * 0.36f, center = cFront, style = Stroke(2.5f))
            for (i in 0 until 12) {
                val a = Math.toRadians(i * 30.0)
                val p1 = Offset(c.x + (r * 0.78f * cos(a)).toFloat(), c.y + (r * 0.78f * sin(a)).toFloat())
                val p2 = Offset(c.x + (r * 1.02f * cos(a)).toFloat(), c.y + (r * 1.02f * sin(a)).toFloat())
                drawLine(primary.copy(alpha = 0.8f), p1, p2, strokeWidth = 2f, cap = StrokeCap.Round)
            }
        }

        RelicArchetype.HEX_CIRCUIT -> {
            drawPath(polygonPath(c, r, 6, 30f), color = primary, style = Stroke(2.8f))
            drawPath(polygonPath(cFront, r * 0.68f, 6, 30f), color = secondary, style = Stroke(2f))
            drawPath(polygonPath(cFront, r * 0.34f, 6, 0f), color = primary.copy(alpha = 0.8f))
        }

        RelicArchetype.CHRONO_ASTROLABE -> {
            drawCircle(primary.copy(alpha = 0.85f), radius = r, center = c, style = Stroke(2.2f))
            drawCircle(secondary.copy(alpha = 0.75f), radius = r * 0.76f, center = cFront, style = Stroke(2f))
            // Astrolabe ecliptic crosshairs
            drawLine(primary, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1.6f)
            drawLine(primary, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1.6f)
            drawPath(polygonPath(cFront, r * 0.52f, 3, -90f), color = secondary, style = Stroke(2.6f))
            drawPath(polygonPath(cFront, r * 0.52f, 3, 90f), color = primary, style = Stroke(2.6f))
        }

        RelicArchetype.QUANTUM_LATTICE -> {
            val step = r * 0.55f
            for (gx in -1..1) {
                for (gy in -1..1) {
                    val pt = Offset(cFront.x + gx * step, cFront.y + gy * step)
                    drawCircle(
                        color = if ((gx + gy) % 2 == 0) primary else secondary,
                        radius = 4.5f,
                        center = pt
                    )
                    if (gx < 1) {
                        drawLine(
                            primary.copy(alpha = 0.45f),
                            pt,
                            Offset(pt.x + step, pt.y),
                            1.5f
                        )
                    }
                    if (gy < 1) {
                        drawLine(
                            secondary.copy(alpha = 0.45f),
                            pt,
                            Offset(pt.x, pt.y + step),
                            1.5f
                        )
                    }
                }
            }
        }

        RelicArchetype.SOLAR_GYRO -> {
            drawCircle(primary, radius = r * 0.28f, center = cFront)
            for (ring in 1..3) {
                val rr = r * (0.45f + ring * 0.18f)
                drawCircle(
                    color = if (ring % 2 == 0) primary else secondary,
                    radius = rr,
                    center = Offset(c.x + parallax.x * ring * 0.4f, c.y + parallax.y * ring * 0.4f),
                    style = Stroke(2f)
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
