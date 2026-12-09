package com.kinetic.app.domain.engine

import com.kinetic.app.domain.model.AnalyticsSnapshot
import com.kinetic.app.domain.model.DailyHeatmapCell
import com.kinetic.app.domain.model.FocusSession
import com.kinetic.app.domain.model.HourlyProductivityBucket
import com.kinetic.app.domain.model.LearningPlanBundle
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.VelocityMetrics
import com.kinetic.app.domain.model.VelocityStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.max

/**
 * Pure local analytics engine deriving heatmaps, circadian productivity curves,
 * and plan velocity gauges directly from Room session timestamps.
 */
object AnalyticsCalculator {

    private const val HEATMAP_WEEKS = 16 // 112-day matrix

    fun buildSnapshot(
        sessions: List<FocusSession>,
        activeBundle: LearningPlanBundle?,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): AnalyticsSnapshot {
        val dailyMinutes = mutableMapOf<LocalDate, Int>()
        val hourlyMinutes = IntArray(24)
        val hourlyCounts = IntArray(24)

        for (session in sessions) {
            val zonedStart = Instant.ofEpochMilli(session.startedAtEpochMillis).atZone(zoneId)
            val date = zonedStart.toLocalDate()
            val hour = zonedStart.hour
            dailyMinutes[date] = (dailyMinutes[date] ?: 0) + session.actualDurationMinutes
            hourlyMinutes[hour] += session.actualDurationMinutes
            hourlyCounts[hour] += 1
        }

        val totalCells = HEATMAP_WEEKS * 7
        val startDay = today.minusDays((totalCells - 1).toLong())
        val heatmapCells = (0 until totalCells).map { offset ->
            val date = startDay.plusDays(offset.toLong())
            val mins = dailyMinutes[date] ?: 0
            DailyHeatmapCell(
                date = date,
                totalMinutes = mins,
                intensityLevel = when {
                    mins <= 0 -> 0
                    mins < 25 -> 1
                    mins < 50 -> 2
                    mins < 90 -> 3
                    else -> 4
                }
            )
        }

        val maxHourly = hourlyMinutes.maxOrNull()?.coerceAtLeast(1) ?: 1
        val hourlyBuckets = (0 until 24).map { hour ->
            HourlyProductivityBucket(
                hourOfDay = hour,
                totalMinutes = hourlyMinutes[hour],
                sessionCount = hourlyCounts[hour],
                normalizedHeight = hourlyMinutes[hour].toFloat() / maxHourly.toFloat()
            )
        }
        val peakHour = hourlyBuckets.maxByOrNull { it.totalMinutes }?.takeIf { it.totalMinutes > 0 }?.hourOfDay ?: 9

        val totalMinutes = sessions.sumOf { it.actualDurationMinutes }
        val avgMinutes = if (sessions.isEmpty()) 0 else totalMinutes / sessions.size

        val velocityMetrics = activeBundle?.let { bundle ->
            computeVelocity(bundle, dailyMinutes, today)
        }

        return AnalyticsSnapshot(
            heatmapCells = heatmapCells,
            hourlyBuckets = hourlyBuckets,
            peakHour = peakHour,
            totalFocusMinutesAllTime = totalMinutes,
            totalSessionsCount = sessions.size,
            averageSessionMinutes = avgMinutes,
            velocityMetrics = velocityMetrics
        )
    }

    private fun computeVelocity(
        bundle: LearningPlanBundle,
        allDailyMinutes: Map<LocalDate, Int>,
        today: LocalDate
    ): VelocityMetrics {
        val remainingMinutes = bundle.nodes
            .filter { it.status != NodeStatus.COMPLETED }
            .sumOf { it.estimatedMinutes }

        val daysUntilDeadline = ChronoUnit.DAYS.between(today, bundle.plan.deadline).coerceAtLeast(1L)
        val requiredDailyMinutes = remainingMinutes.toFloat() / daysUntilDeadline.toFloat()

        // Rolling 7-day actual pace for smooth, responsive velocity reading
        val last7DaysMinutes = (0L until 7L).sumOf { offset ->
            allDailyMinutes[today.minusDays(offset)] ?: 0
        }
        val actualDailyMinutes = last7DaysMinutes / 7f

        val ratio = if (requiredDailyMinutes <= 0.01f) {
            2.0f
        } else {
            (actualDailyMinutes / max(1f, requiredDailyMinutes)).coerceIn(0f, 2.2f)
        }

        val status = when {
            remainingMinutes == 0 || ratio >= 1.15f -> VelocityStatus.AHEAD
            ratio >= 0.85f -> VelocityStatus.ON_TRACK
            else -> VelocityStatus.BEHIND
        }

        return VelocityMetrics(
            planTitle = bundle.plan.title,
            remainingMinutes = remainingMinutes,
            daysUntilDeadline = daysUntilDeadline,
            actualDailyMinutes = actualDailyMinutes,
            requiredDailyMinutes = requiredDailyMinutes,
            velocityRatio = ratio,
            status = status
        )
    }
}
