package com.kinetic.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.NodeType
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticMonoFamily
import com.kinetic.app.ui.theme.KineticSansFamily
import com.kinetic.app.ui.theme.KineticTactileButton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Represents an animated light-and-particle energy pulse traveling along the cubic Bézier
 * connection from a newly completed node to its newly illuminated dependent node.
 */
data class CircuitPulse(
    val id: Long,
    val fromNodeId: Long,
    val toNodeId: Long,
    val startNanos: Long
)

private const val PULSE_DURATION_NANOS = 1_350_000_000L // 1.35 seconds

/**
 * Interactive zoomable & pannable 2D Spatial Constellation / Circuit Roadmap.
 *
 * - Pan & pinch-zoom smoothly with [detectTransformGestures].
 * - Tap any Milestone or Task node to inspect, focus, or complete it.
 * - Completing a node fires [CircuitPulse] particle streams along the cubic Bézier trace,
 *   physically illuminating the unlocked path.
 */
@Composable
fun ConstellationMapCanvas(
    nodes: List<MilestoneNode>,
    selectedNodeId: Long?,
    activePulses: List<CircuitPulse>,
    onNodeTapped: (MilestoneNode) -> Unit,
    onPulsesExpired: (List<Long>) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableFloatStateOf(0.88f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var hasInitializedCamera by remember { mutableStateOf(false) }

    // Continuous frame clock for subtle active-node breathing and Bézier particle travel
    var frameNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { now ->
                frameNanos = now
            }
        }
    }

    // Automatically prune finished pulses once their animation window elapses
    LaunchedEffect(activePulses, frameNanos) {
        if (activePulses.isNotEmpty() && frameNanos > 0L) {
            val expired = activePulses
                .filter { frameNanos - it.startNanos > PULSE_DURATION_NANOS }
                .map { it.id }
            if (expired.isNotEmpty()) {
                onPulsesExpired(expired)
            }
        }
    }

    // Center camera onto the first unlocked active node once viewport dimensions are known
    fun recenterOnActiveNode() {
        if (viewportSize.width == 0 || nodes.isEmpty()) return
        val focusNode = nodes.firstOrNull { it.status == NodeStatus.UNLOCKED }
            ?: nodes.lastOrNull { it.status == NodeStatus.COMPLETED }
            ?: nodes.first()
        scale = 0.90f
        panOffset = Offset(
            x = viewportSize.width * 0.45f - focusNode.mapX * scale,
            y = viewportSize.height * 0.50f - focusNode.mapY * scale
        )
    }

    LaunchedEffect(viewportSize, nodes.firstOrNull()?.planId) {
        if (viewportSize.width > 0 && nodes.isNotEmpty()) {
            recenterOnActiveNode()
            hasInitializedCamera = true
        }
    }

    val nodeById = remember(nodes) { nodes.associateBy { it.id } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KineticColors.Obsidian)
            .onSizeChanged { viewportSize = it }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(nodes) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val previousScale = scale
                        val newScale = (scale * zoom).coerceIn(0.45f, 2.25f)
                        val zoomDelta = newScale / previousScale

                        // Keep pinch centroid anchored smoothly in world space
                        panOffset = Offset(
                            x = centroid.x - (centroid.x - panOffset.x) * zoomDelta + pan.x,
                            y = centroid.y - (centroid.y - panOffset.y) * zoomDelta + pan.y
                        )
                        scale = newScale
                    }
                }
                .pointerInput(nodes, scale, panOffset) {
                    detectTapGestures(
                        onDoubleTap = { recenterOnActiveNode() },
                        onTap = { tapScreenPos ->
                            val worldTap = Offset(
                                x = (tapScreenPos.x - panOffset.x) / scale,
                                y = (tapScreenPos.y - panOffset.y) / scale
                            )
                            val hit = nodes.minByOrNull { node ->
                                hypot(worldTap.x - node.mapX, worldTap.y - node.mapY)
                            }
                            if (hit != null) {
                                val hitRadius = if (hit.nodeType == NodeType.MILESTONE) 62f else 50f
                                val dist = hypot(worldTap.x - hit.mapX, worldTap.y - hit.mapY)
                                if (dist <= hitRadius) {
                                    onNodeTapped(hit)
                                }
                            }
                        }
                    )
                }
        ) {
            val timeSeconds = (frameNanos % 1_000_000_000_000L) / 1_000_000_000f

            // 1. World-space blueprint coordinate grid
            drawWorldBlueprintGrid(panOffset, scale)

            withTransform({
                translate(left = panOffset.x, top = panOffset.y)
                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                // 2. Cubic Bézier circuit traces connecting prerequisite -> dependent nodes
                for (node in nodes) {
                    val prereqId = node.prerequisiteNodeId ?: continue
                    val fromNode = nodeById[prereqId] ?: continue
                    val p0 = Offset(fromNode.mapX, fromNode.mapY)
                    val p3 = Offset(node.mapX, node.mapY)
                    val dx = (p3.x - p0.x) * 0.48f
                    val p1 = Offset(p0.x + dx, p0.y)
                    val p2 = Offset(p3.x - dx, p3.y)

                    val path = Path().apply {
                        moveTo(p0.x, p0.y)
                        cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
                    }

                    val bothCompleted = fromNode.status == NodeStatus.COMPLETED &&
                        node.status == NodeStatus.COMPLETED
                    val activeFrontier = fromNode.status == NodeStatus.COMPLETED &&
                        node.status == NodeStatus.UNLOCKED

                    when {
                        bothCompleted -> {
                            // Wide emerald/cyan glow aura + crisp illuminated core trace
                            drawPath(
                                path = path,
                                color = KineticColors.CyanCompleted.copy(alpha = 0.22f),
                                style = Stroke(width = 11f, cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = path,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        KineticColors.EmeraldCompleted,
                                        KineticColors.CyanCompleted
                                    ),
                                    start = p0,
                                    end = p3
                                ),
                                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                            )
                        }

                        activeFrontier -> {
                            drawPath(
                                path = path,
                                color = KineticColors.AmberPrimary.copy(alpha = 0.20f),
                                style = Stroke(width = 9f, cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = path,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        KineticColors.CyanCompleted,
                                        KineticColors.AmberPrimary
                                    ),
                                    start = p0,
                                    end = p3
                                ),
                                style = Stroke(width = 3f, cap = StrokeCap.Round)
                            )
                            // Ambient slow signal bead gliding along active frontier path
                            val ambientT = (timeSeconds * 0.35f) % 1f
                            val bead = evalCubicBezier(p0, p1, p2, p3, ambientT)
                            drawCircle(
                                color = KineticColors.AmberBright.copy(alpha = 0.85f),
                                radius = 5.5f,
                                center = bead
                            )
                        }

                        else -> {
                            // Locked circuit trace (muted dashed schematic line)
                            drawPath(
                                path = path,
                                color = KineticColors.SlateLocked.copy(alpha = 0.65f),
                                style = Stroke(
                                    width = 2.2f,
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                )
                            )
                        }
                    }

                    // 3. Active illumination light-pulse + trailing spark particles on completion
                    val matchingPulse = activePulses.firstOrNull {
                        it.fromNodeId == fromNode.id && it.toNodeId == node.id
                    }
                    if (matchingPulse != null && frameNanos > 0L) {
                        val rawT = ((frameNanos - matchingPulse.startNanos).toFloat() /
                            PULSE_DURATION_NANOS.toFloat()).coerceIn(0f, 1f)
                        val easedT = 1f - (1f - rawT).pow(3) // Ease-out cubic surge
                        drawBezierPulseParticles(p0, p1, p2, p3, easedT)
                    }
                }

                // 4. Render constellation nodes (Milestones as octagonal hubs, Tasks as precision sockets)
                for (node in nodes) {
                    drawConstellationNode(
                        node = node,
                        isSelected = node.id == selectedNodeId,
                        timeSeconds = timeSeconds,
                        textMeasurer = textMeasurer
                    )
                }
            }
        }

        // Floating HUD control to re-center onto the active frontier node
        if (hasInitializedCamera) {
            KineticTactileButton(
                label = "CENTER ACTIVE",
                leadingGlyph = "◎",
                accentColor = KineticColors.AmberPrimary,
                onClick = { recenterOnActiveNode() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }
}

private fun DrawScope.drawWorldBlueprintGrid(panOffset: Offset, scale: Float) {
    val spacing = 72f * scale
    if (spacing < 14f) return

    val startX = ((panOffset.x % spacing) + spacing) % spacing
    val startY = ((panOffset.y % spacing) + spacing) % spacing

    var x = startX
    while (x <= size.width) {
        drawLine(
            color = KineticColors.BlueprintGridLine.copy(alpha = 0.55f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 1f
        )
        x += spacing
    }

    var y = startY
    while (y <= size.height) {
        drawLine(
            color = KineticColors.BlueprintGridLine.copy(alpha = 0.55f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
        y += spacing
    }
}

private fun DrawScope.drawBezierPulseParticles(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    headT: Float
) {
    // Draw illuminated plasma trail behind head
    val samples = 18
    for (i in 0 until samples) {
        val frac = i.toFloat() / samples.toFloat()
        val t = (headT - frac * 0.28f).coerceIn(0f, 1f)
        if (t <= 0f) continue
        val pt = evalCubicBezier(p0, p1, p2, p3, t)
        val alpha = (1f - frac).pow(1.6f)
        val radius = (11f * (1f - frac * 0.65f)).coerceAtLeast(2.5f)
        // Subtle deterministic orthogonal scatter for spark texture
        val jitterAngle = (i * 2.39996f) + headT * 14f
        val scatter = frac * 11f
        val sparkOffset = Offset(
            x = pt.x + cos(jitterAngle) * scatter,
            y = pt.y + sin(jitterAngle) * scatter
        )
        drawCircle(
            color = KineticColors.CyanCompleted.copy(alpha = alpha * 0.75f),
            radius = radius * 0.55f,
            center = sparkOffset
        )
        drawCircle(
            color = KineticColors.AmberBright.copy(alpha = alpha * 0.55f),
            radius = radius,
            center = pt
        )
    }

    // Blazing energy head
    val headPos = evalCubicBezier(p0, p1, p2, p3, headT)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White,
                KineticColors.CyanCompleted.copy(alpha = 0.85f),
                KineticColors.AmberPrimary.copy(alpha = 0.35f),
                Color.Transparent
            ),
            center = headPos,
            radius = 34f
        ),
        radius = 34f,
        center = headPos
    )
}

private fun DrawScope.drawConstellationNode(
    node: MilestoneNode,
    isSelected: Boolean,
    timeSeconds: Float,
    textMeasurer: TextMeasurer
) {
    val center = Offset(node.mapX, node.mapY)
    val isMilestone = node.nodeType == NodeType.MILESTONE
    val baseRadius = if (isMilestone) 34f else 24f

    val accentColor = when (node.status) {
        NodeStatus.COMPLETED -> KineticColors.CyanCompleted
        NodeStatus.UNLOCKED -> KineticColors.AmberPrimary
        NodeStatus.LOCKED -> KineticColors.SlateLocked
    }

    // Active breathing halo for UNLOCKED nodes
    if (node.status == NodeStatus.UNLOCKED) {
        val pulse = 0.5f + 0.5f * sin(timeSeconds * 3.2f)
        val haloRadius = baseRadius + 16f + pulse * 14f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    KineticColors.AmberPrimary.copy(alpha = 0.36f * (1f - pulse * 0.35f)),
                    Color.Transparent
                ),
                center = center,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = center
        )

        // Slow rotating blueprint target reticle
        val reticleRadius = baseRadius + 10f
        val startAngleDeg = (timeSeconds * 34f) % 360f
        for (arcIdx in 0 until 4) {
            drawArc(
                color = KineticColors.AmberBright.copy(alpha = 0.72f),
                startAngle = startAngleDeg + arcIdx * 90f,
                sweepAngle = 38f,
                useCenter = false,
                topLeft = Offset(center.x - reticleRadius, center.y - reticleRadius),
                size = androidx.compose.ui.geometry.Size(reticleRadius * 2f, reticleRadius * 2f),
                style = Stroke(width = 2.2f, cap = StrokeCap.Round)
            )
        }
    } else if (node.status == NodeStatus.COMPLETED) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    KineticColors.CyanCompleted.copy(alpha = 0.28f),
                    Color.Transparent
                ),
                center = center,
                radius = baseRadius + 20f
            ),
            radius = baseRadius + 20f,
            center = center
        )
    }

    // Selection ring highlight
    if (isSelected) {
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = baseRadius + 14f,
            center = center,
            style = Stroke(
                width = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        )
    }

    // Node body: Machined Octagon for Milestones, Precision Circle for Task Sessions
    if (isMilestone) {
        val octagon = buildRegularPolygonPath(center, baseRadius, sides = 8, rotationDeg = 22.5f)
        drawPath(
            path = octagon,
            color = KineticColors.CharcoalSurface
        )
        drawPath(
            path = octagon,
            color = accentColor,
            style = Stroke(width = 3.2f, join = StrokeJoin.Miter)
        )
        val innerDiamond = buildRegularPolygonPath(center, baseRadius * 0.52f, sides = 4, rotationDeg = 0f)
        drawPath(
            path = innerDiamond,
            color = accentColor.copy(alpha = if (node.status == NodeStatus.LOCKED) 0.22f else 0.85f)
        )
    } else {
        drawCircle(
            color = KineticColors.CharcoalSurface,
            radius = baseRadius,
            center = center
        )
        drawCircle(
            color = accentColor,
            radius = baseRadius,
            center = center,
            style = Stroke(width = 2.6f)
        )
        drawCircle(
            color = accentColor.copy(alpha = if (node.status == NodeStatus.LOCKED) 0.25f else 0.90f),
            radius = baseRadius * 0.42f,
            center = center
        )
    }

    // Crisp vector checkmark inside completed nodes
    if (node.status == NodeStatus.COMPLETED) {
        val checkPath = Path().apply {
            moveTo(center.x - 9f, center.y + 1f)
            lineTo(center.x - 2f, center.y + 8f)
            lineTo(center.x + 11f, center.y - 7f)
        }
        drawPath(
            path = checkPath,
            color = KineticColors.Obsidian,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Node Title & Telemetry Duration Label
    val titleLayout = textMeasurer.measure(
        text = node.title,
        style = TextStyle(
            fontFamily = KineticSansFamily,
            fontWeight = if (isMilestone) FontWeight.Bold else FontWeight.Medium,
            fontSize = if (isMilestone) 13.sp else 11.5.sp,
            color = if (node.status == NodeStatus.LOCKED) {
                KineticColors.TextMuted
            } else {
                KineticColors.TextPrimary
            }
        )
    )
    drawText(
        textLayoutResult = titleLayout,
        topLeft = Offset(
            x = center.x - titleLayout.size.width / 2f,
            y = center.y + baseRadius + 14f
        )
    )

    val metaText = if (isMilestone) {
        "◆ MILESTONE · ${node.estimatedMinutes}M"
    } else {
        "${node.estimatedMinutes}M"
    }
    val metaLayout = textMeasurer.measure(
        text = metaText,
        style = TextStyle(
            fontFamily = KineticMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            color = accentColor.copy(alpha = if (node.status == NodeStatus.LOCKED) 0.65f else 0.95f)
        )
    )
    drawText(
        textLayoutResult = metaLayout,
        topLeft = Offset(
            x = center.x - metaLayout.size.width / 2f,
            y = center.y + baseRadius + 16f + titleLayout.size.height
        )
    )
}

private fun buildRegularPolygonPath(
    center: Offset,
    radius: Float,
    sides: Int,
    rotationDeg: Float
): Path {
    val path = Path()
    for (i in 0 until sides) {
        val angleRad = Math.toRadians((rotationDeg + (360f / sides) * i).toDouble())
        val x = center.x + (radius * cos(angleRad)).toFloat()
        val y = center.y + (radius * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun evalCubicBezier(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    t: Float
): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    val x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x
    val y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y
    return Offset(x, y)
}
