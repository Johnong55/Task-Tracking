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
import com.kinetic.app.ui.theme.KineticSansFamily
import com.kinetic.app.ui.theme.KineticTactileButton
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

data class CircuitPulse(
    val id: Long,
    val fromNodeId: Long,
    val toNodeId: Long,
    val startNanos: Long
)

private const val PULSE_DURATION_NANOS = 1_150_000_000L

/**
 * Calm, neutral 2D node map with smooth pinch/pan, clean cubic Bézier connectors,
 * and subtle ivory/sage light pulse animation along unlocked paths.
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

    var frameNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { now -> frameNanos = now }
        }
    }

    LaunchedEffect(activePulses, frameNanos) {
        if (activePulses.isNotEmpty() && frameNanos > 0L) {
            val expired = activePulses
                .filter { frameNanos - it.startNanos > PULSE_DURATION_NANOS }
                .map { it.id }
            if (expired.isNotEmpty()) onPulsesExpired(expired)
        }
    }

    fun recenterOnActiveNode() {
        if (viewportSize.width == 0 || nodes.isEmpty()) return
        val focusNode = nodes.firstOrNull { it.status == NodeStatus.UNLOCKED }
            ?: nodes.lastOrNull { it.status == NodeStatus.COMPLETED }
            ?: nodes.first()
        scale = 0.90f
        panOffset = Offset(
            x = viewportSize.width * 0.45f - focusNode.mapX * scale,
            y = viewportSize.height * 0.48f - focusNode.mapY * scale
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
                        val newScale = (scale * zoom).coerceIn(0.48f, 2.1f)
                        val zoomDelta = newScale / previousScale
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
                                val hitRadius = if (hit.nodeType == NodeType.MILESTONE) 58f else 48f
                                if (hypot(worldTap.x - hit.mapX, worldTap.y - hit.mapY) <= hitRadius) {
                                    onNodeTapped(hit)
                                }
                            }
                        }
                    )
                }
        ) {
            // Subtle dot grid for spatial reference (no heavy sci-fi gridlines)
            drawSubtleDotField(panOffset, scale)

            withTransform({
                translate(left = panOffset.x, top = panOffset.y)
                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                // Cubic Bézier paths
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
                            drawPath(
                                path = path,
                                color = KineticColors.CyanCompleted,
                                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                            )
                        }

                        activeFrontier -> {
                            drawPath(
                                path = path,
                                color = KineticColors.AmberPrimary.copy(alpha = 0.85f),
                                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                            )
                        }

                        else -> {
                            drawPath(
                                path = path,
                                color = KineticColors.SlateLocked,
                                style = Stroke(
                                    width = 1.8f,
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                                )
                            )
                        }
                    }

                    // Clean light pulse traveling along the Bézier curve on completion
                    val matchingPulse = activePulses.firstOrNull {
                        it.fromNodeId == fromNode.id && it.toNodeId == node.id
                    }
                    if (matchingPulse != null && frameNanos > 0L) {
                        val rawT = ((frameNanos - matchingPulse.startNanos).toFloat() /
                            PULSE_DURATION_NANOS.toFloat()).coerceIn(0f, 1f)
                        val easedT = 1f - (1f - rawT).pow(3)
                        drawCleanPulse(p0, p1, p2, p3, easedT)
                    }
                }

                // Nodes
                for (node in nodes) {
                    drawCleanNode(
                        node = node,
                        isSelected = node.id == selectedNodeId,
                        textMeasurer = textMeasurer
                    )
                }
            }
        }

        if (hasInitializedCamera) {
            KineticTactileButton(
                label = "Center",
                primary = false,
                onClick = { recenterOnActiveNode() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }
}

private fun DrawScope.drawSubtleDotField(panOffset: Offset, scale: Float) {
    val spacing = 56f * scale
    if (spacing < 18f) return
    val startX = ((panOffset.x % spacing) + spacing) % spacing
    val startY = ((panOffset.y % spacing) + spacing) % spacing

    var x = startX
    while (x <= size.width) {
        var y = startY
        while (y <= size.height) {
            drawCircle(
                color = KineticColors.BlueprintBorder.copy(alpha = 0.45f),
                radius = 1.2f,
                center = Offset(x, y)
            )
            y += spacing
        }
        x += spacing
    }
}

private fun DrawScope.drawCleanPulse(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    headT: Float
) {
    for (i in 0 until 10) {
        val frac = i / 10f
        val t = (headT - frac * 0.20f).coerceIn(0f, 1f)
        if (t <= 0f) continue
        val pt = evalCubicBezier(p0, p1, p2, p3, t)
        val alpha = (1f - frac).pow(1.6f)
        drawCircle(
            color = KineticColors.PrimaryIvory.copy(alpha = alpha * 0.75f),
            radius = (6f * (1f - frac * 0.6f)).coerceAtLeast(2f),
            center = pt
        )
    }
    val headPos = evalCubicBezier(p0, p1, p2, p3, headT)
    drawCircle(color = KineticColors.PrimaryIvory, radius = 7f, center = headPos)
}

private fun DrawScope.drawCleanNode(
    node: MilestoneNode,
    isSelected: Boolean,
    textMeasurer: TextMeasurer
) {
    val center = Offset(node.mapX, node.mapY)
    val isMilestone = node.nodeType == NodeType.MILESTONE
    val radius = if (isMilestone) 28f else 21f

    val strokeColor = when (node.status) {
        NodeStatus.COMPLETED -> KineticColors.CyanCompleted
        NodeStatus.UNLOCKED -> KineticColors.AmberPrimary
        NodeStatus.LOCKED -> KineticColors.SlateLocked
    }

    if (isSelected) {
        drawCircle(
            color = KineticColors.PrimaryIvory.copy(alpha = 0.35f),
            radius = radius + 9f,
            center = center,
            style = Stroke(width = 1.6f)
        )
    }

    if (isMilestone) {
        val diamond = buildPolygon(center, radius, sides = 6, rotationDeg = 30f)
        drawPath(
            path = diamond,
            color = if (node.status == NodeStatus.COMPLETED) {
                KineticColors.CyanCompleted.copy(alpha = 0.16f)
            } else {
                KineticColors.CharcoalSurface
            }
        )
        drawPath(path = diamond, color = strokeColor, style = Stroke(width = 2.4f, join = StrokeJoin.Round))
    } else {
        drawCircle(
            color = if (node.status == NodeStatus.COMPLETED) {
                KineticColors.CyanCompleted.copy(alpha = 0.16f)
            } else {
                KineticColors.CharcoalSurface
            },
            radius = radius,
            center = center
        )
        drawCircle(color = strokeColor, radius = radius, center = center, style = Stroke(width = 2.2f))
    }

    when (node.status) {
        NodeStatus.COMPLETED -> {
            val check = Path().apply {
                moveTo(center.x - 7f, center.y + 1f)
                lineTo(center.x - 1.5f, center.y + 6.5f)
                lineTo(center.x + 8.5f, center.y - 5.5f)
            }
            drawPath(
                path = check,
                color = KineticColors.CyanCompleted,
                style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        NodeStatus.UNLOCKED -> {
            drawCircle(color = KineticColors.AmberPrimary, radius = 6f, center = center)
        }

        NodeStatus.LOCKED -> {
            drawCircle(color = KineticColors.SlateLocked, radius = 4f, center = center)
        }
    }

    val titleLayout = textMeasurer.measure(
        text = node.title,
        style = TextStyle(
            fontFamily = KineticSansFamily,
            fontWeight = if (isMilestone) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 12.5.sp,
            color = if (node.status == NodeStatus.LOCKED) KineticColors.TextMuted else KineticColors.TextPrimary
        )
    )
    drawText(
        textLayoutResult = titleLayout,
        topLeft = Offset(center.x - titleLayout.size.width / 2f, center.y + radius + 10f)
    )

    val subText = if (isMilestone) "Milestone · ${node.estimatedMinutes}m" else "${node.estimatedMinutes}m"
    val subLayout = textMeasurer.measure(
        text = subText,
        style = TextStyle(
            fontFamily = KineticSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 10.5.sp,
            color = KineticColors.TextSecondary
        )
    )
    drawText(
        textLayoutResult = subLayout,
        topLeft = Offset(center.x - subLayout.size.width / 2f, center.y + radius + 12f + titleLayout.size.height)
    )
}

private fun buildPolygon(center: Offset, radius: Float, sides: Int, rotationDeg: Float): Path {
    val path = Path()
    for (i in 0 until sides) {
        val rad = Math.toRadians((rotationDeg + (360f / sides) * i).toDouble())
        val x = center.x + (radius * cos(rad)).toFloat()
        val y = center.y + (radius * sin(rad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun evalCubicBezier(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    return Offset(
        x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x,
        y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y
    )
}
