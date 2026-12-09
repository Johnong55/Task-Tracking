package com.kinetic.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.kinetic.app.domain.model.DailyHeatmapCell
import com.kinetic.app.domain.model.HourlyProductivityBucket
import com.kinetic.app.domain.model.VelocityMetrics
import com.kinetic.app.domain.model.VelocityStatus
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTelemetryTag
import kotlin.math.roundToInt

/**
 * Clean 16-week daily activity heatmap in neutral graphite-to-sage shades.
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
                .height(106.dp)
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
                        0 -> KineticColors.ElevatedGlass
                        1 -> KineticColors.CyanCompleted.copy(alpha = 0.30f)
                        2 -> KineticColors.CyanCompleted.copy(alpha = 0.55f)
                        3 -> KineticColors.CyanCompleted.copy(alpha = 0.80f)
                        else -> KineticColors.AmberPrimary
                    }
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(left, top),
                        size = Size(cellSize, cellSize),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Last 16 weeks",
                style = MaterialTheme.typography.labelSmall,
                color = KineticColors.TextMuted
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Less", style = MaterialTheme.typography.labelSmall, color = KineticColors.TextMuted)
                listOf(
                    KineticColors.ElevatedGlass,
                    KineticColors.CyanCompleted.copy(alpha = 0.30f),
                    KineticColors.CyanCompleted.copy(alpha = 0.55f),
                    KineticColors.CyanCompleted.copy(alpha = 0.80f),
                    KineticColors.AmberPrimary
                ).forEach { swatch ->
                    Canvas(modifier = Modifier.size(9.dp)) {
                        drawRoundRect(
                            color = swatch,
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
                Text("More", style = MaterialTheme.typography.labelSmall, color = KineticColors.TextMuted)
            }
        }
    }
}

/**
 * Clean 24-hour productivity bar chart (neutral bars, warm sand highlight for peak hour).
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
                .height(98.dp)
        ) {
            val count = buckets.size.coerceAtLeast(24)
            val gap = 3.dp.toPx()
            val barWidth = (size.width - gap * (count - 1)) / count
            val maxBarHeight = size.height - 8.dp.toPx()

            drawLine(
                color = KineticColors.BlueprintBorder,
                start = Offset(0f, size.height - 2.dp.toPx()),
                end = Offset(size.width, size.height - 2.dp.toPx()),
                strokeWidth = 1f
            )

            buckets.forEachIndexed { idx, bucket ->
                val x = idx * (barWidth + gap)
                val barH = (bucket.normalizedHeight * maxBarHeight).coerceAtLeast(3.dp.toPx())
                val topY = size.height - 2.dp.toPx() - barH
                val isPeak = bucket.hourOfDay == peakHour && bucket.totalMinutes > 0

                val barColor = when {
                    isPeak -> KineticColors.AmberPrimary
                    bucket.totalMinutes > 0 -> KineticColors.TextSecondary.copy(alpha = 0.55f)
                    else -> KineticColors.ElevatedGlass
                }

                drawRoundRect(
                    color = barColor,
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
            listOf("00:00", "06:00", "12:00", "18:00", "23:00").forEach { marker ->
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
 * Instantly scannable horizontal pace comparison bar vs. target deadline.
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

    val barFill = (metrics.velocityRatio / 1.5f).coerceIn(0.05f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format("%.2fx pace", metrics.velocityRatio),
                style = MaterialTheme.typography.titleLarge,
                color = KineticColors.TextPrimary
            )
            KineticTelemetryTag(text = metrics.status.label, accentColor = statusColor)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Clean horizontal progress track with 1.0x target tick
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(KineticColors.ElevatedGlass)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRoundRect(
                    color = statusColor,
                    size = Size(size.width * barFill, size.height),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                // 1.0x required target line at 66.7% of the bar
                val targetX = size.width * (1f / 1.5f)
                drawLine(
                    color = KineticColors.PrimaryIvory,
                    start = Offset(targetX, 0f),
                    end = Offset(targetX, size.height),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Your pace: ${metrics.actualDailyMinutes.roundToInt()} min/day",
                style = MaterialTheme.typography.bodyMedium,
                color = KineticColors.TextPrimary
            )
            Text(
                text = "Needed: ${metrics.requiredDailyMinutes.roundToInt()} min/day (${metrics.daysUntilDeadline}d left)",
                style = MaterialTheme.typography.bodyMedium,
                color = KineticColors.TextSecondary
            )
        }
    }
}
