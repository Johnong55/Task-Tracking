package com.kinetic.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kinetic.app.domain.model.DailyHeatmapCell
import com.kinetic.app.domain.model.HourlyProductivityBucket
import com.kinetic.app.domain.model.VelocityMetrics
import com.kinetic.app.domain.model.VelocityStatus
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTelemetryTag
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 16-week GitHub-style daily intensity heatmap rendered with crisp blueprint cell geometry.
 */
@Composable
fun ActivityHeatmapCanvas(
    cells: List<DailyHeatmapCell>,
    modifier: Modifier = Modifier
) {
    val weeks = 16
    val daysPerWeek = 7

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
        ) {
            val gap = 3.5.dp.toPx()
            val cellWidth = (size.width - gap * (weeks - 1)) / weeks
            val cellHeight = (size.height - gap * (daysPerWeek - 1)) / daysPerWeek
            val cellSize = minOf(cellWidth, cellHeight)
            val xStart = (size.width - (cellSize * weeks + gap * (weeks - 1))) / 2f

            cells.forEachIndexed { idx, cell ->
                val weekCol = idx / daysPerWeek
                val dayRow = idx % daysPerWeek
                if (weekCol < weeks) {
                    val left = xStart + weekCol * (cellSize + gap)
                    val top = dayRow * (cellSize + gap)
                    val fillColor = when (cell.intensityLevel) {
                        0 -> KineticColors.SlateLockedFill
                        1 -> KineticColors.EmeraldCompleted.copy(alpha = 0.32f)
                        2 -> KineticColors.EmeraldCompleted.copy(alpha = 0.62f)
                        3 -> KineticColors.CyanCompleted.copy(alpha = 0.85f)
                        else -> KineticColors.AmberBright
                    }
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(left, top),
                        size = Size(cellSize, cellSize),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = KineticColors.BlueprintBorder.copy(alpha = 0.45f),
                        topLeft = Offset(left, top),
                        size = Size(cellSize, cellSize),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        style = Stroke(width = 0.8f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "16 WEEKS · OFFLINE TELEMETRY",
                style = MaterialTheme.typography.labelSmall,
                color = KineticColors.TextMuted
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LESS", style = MaterialTheme.typography.labelSmall, color = KineticColors.TextMuted)
                listOf(
                    KineticColors.SlateLockedFill,
                    KineticColors.EmeraldCompleted.copy(alpha = 0.35f),
                    KineticColors.EmeraldCompleted.copy(alpha = 0.68f),
                    KineticColors.CyanCompleted,
                    KineticColors.AmberBright
                ).forEach { swatch ->
                    Canvas(modifier = Modifier.size(9.dp)) {
                        drawRoundRect(
                            color = swatch,
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
                Text("MORE", style = MaterialTheme.typography.labelSmall, color = KineticColors.TextMuted)
            }
        }
    }
}

/**
 * 24-hour circadian peak productivity distribution chart calculated solely from local timestamps.
 */
@Composable
fun PeakProductivityChartCanvas(
    buckets: List<HourlyProductivityBucket>,
    peakHour: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val count = buckets.size.coerceAtLeast(24)
            val gap = 3.dp.toPx()
            val barWidth = (size.width - gap * (count - 1)) / count
            val maxBarHeight = size.height - 12.dp.toPx()

            // Horizontal reference hairlines
            for (lineIdx in 0..2) {
                val y = size.height - 6.dp.toPx() - (maxBarHeight * lineIdx / 2f)
                drawLine(
                    color = KineticColors.BlueprintGridLine,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
            }

            buckets.forEachIndexed { idx, bucket ->
                val x = idx * (barWidth + gap)
                val barH = (bucket.normalizedHeight * maxBarHeight).coerceAtLeast(3.dp.toPx())
                val topY = size.height - 6.dp.toPx() - barH
                val isPeak = bucket.hourOfDay == peakHour && bucket.totalMinutes > 0

                val brush = if (isPeak) {
                    Brush.verticalGradient(
                        colors = listOf(KineticColors.AmberBright, KineticColors.AmberPrimary),
                        startY = topY,
                        endY = size.height
                    )
                } else if (bucket.totalMinutes > 0) {
                    Brush.verticalGradient(
                        colors = listOf(
                            KineticColors.CyanCompleted.copy(alpha = 0.85f),
                            KineticColors.EmeraldCompleted.copy(alpha = 0.35f)
                        ),
                        startY = topY,
                        endY = size.height
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(KineticColors.SlateLocked, KineticColors.SlateLockedFill)
                    )
                }

                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(x, topY),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("00H", "06H", "12H", "18H", "23H").forEach { marker ->
                Text(
                    text = marker,
                    style = MaterialTheme.typography.labelSmall,
                    color = KineticColors.TextMuted
                )
            }
        }
    }
}

/**
 * Plan completion velocity vs. target deadline precision tachometer gauge.
 */
@Composable
fun VelocityTachometerCanvas(
    metrics: VelocityMetrics,
    modifier: Modifier = Modifier
) {
    val statusColor = when (metrics.status) {
        VelocityStatus.AHEAD -> KineticColors.CyanCompleted
        VelocityStatus.ON_TRACK -> KineticColors.AmberPrimary
        VelocityStatus.BEHIND -> KineticColors.CrimsonWarn
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(modifier = Modifier.size(width = 230.dp, height = 138.dp)) {
                val center = Offset(size.width / 2f, size.height * 0.84f)
                val radius = size.width * 0.41f
                val startDeg = 180f
                val totalSweep = 180f

                // Track background
                drawArc(
                    color = KineticColors.ElevatedGlass,
                    startAngle = startDeg,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                )

                // Colored pace zones: Behind (0..75deg), On Track (75..112deg), Ahead (112..180deg)
                drawArc(
                    color = KineticColors.CrimsonWarn.copy(alpha = 0.55f),
                    startAngle = 180f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Butt)
                )
                drawArc(
                    color = KineticColors.AmberPrimary.copy(alpha = 0.75f),
                    startAngle = 252f,
                    sweepAngle = 38f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Butt)
                )
                drawArc(
                    color = KineticColors.CyanCompleted.copy(alpha = 0.85f),
                    startAngle = 290f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Butt)
                )

                // Velocity needle mapped from ratio 0.0..2.0 onto 180°..360°
                val clampedRatio = metrics.velocityRatio.coerceIn(0f, 2f)
                val needleDeg = 180f + (clampedRatio / 2f) * 180f
                val needleRad = Math.toRadians(needleDeg.toDouble())
                val needleTip = Offset(
                    center.x + ((radius - 10.dp.toPx()) * cos(needleRad)).toFloat(),
                    center.y + ((radius - 10.dp.toPx()) * sin(needleRad)).toFloat()
                )
                drawLine(
                    color = statusColor,
                    start = center,
                    end = needleTip,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = KineticColors.TextPrimary, radius = 6.dp.toPx(), center = center)
                drawCircle(color = statusColor, radius = 3.dp.toPx(), center = center)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format("%.2fx", metrics.velocityRatio),
                    style = MaterialTheme.typography.titleLarge,
                    color = statusColor
                )
                KineticTelemetryTag(text = metrics.status.label, accentColor = statusColor)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ACTUAL: ${metrics.actualDailyMinutes.roundToInt()}M/DAY",
                style = MaterialTheme.typography.labelSmall,
                color = KineticColors.TextPrimary
            )
            Text(
                text = "REQUIRED: ${metrics.requiredDailyMinutes.roundToInt()}M/DAY · ${metrics.daysUntilDeadline}D LEFT",
                style = MaterialTheme.typography.labelSmall,
                color = KineticColors.TextSecondary
            )
        }
    }
}
