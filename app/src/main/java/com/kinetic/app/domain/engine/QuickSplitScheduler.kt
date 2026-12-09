package com.kinetic.app.domain.engine

import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.QuickSplitPreviewItem
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max

/**
 * Deterministic rule-based scheduler ("Quick Split").
 *
 * Distributes remaining incomplete nodes across available calendar days between [startDate]
 * and [deadline] while preserving topological [MilestoneNode.orderIndex] and balancing
 * against the plan's [dailyBudgetMinutes].
 */
object QuickSplitScheduler {

    fun distributeRemainingNodes(
        nodes: List<MilestoneNode>,
        startDate: LocalDate,
        deadline: LocalDate,
        dailyBudgetMinutes: Int
    ): List<QuickSplitPreviewItem> {
        val remaining = nodes
            .filter { it.status != NodeStatus.COMPLETED }
            .sortedBy { it.orderIndex }

        if (remaining.isEmpty()) return emptyList()

        val safeBudget = dailyBudgetMinutes.coerceAtLeast(15)
        val rawAvailableDays = ChronoUnit.DAYS.between(startDate, deadline).toInt() + 1
        val availableDays = max(1, rawAvailableDays)

        val totalRemainingMinutes = remaining.sumOf { it.estimatedMinutes.coerceAtLeast(10) }

        // If the total workload fits comfortably before the deadline, spread evenly across the
        // calendar horizon so the user gets steady daily spacing rather than front-loaded burnout.
        val idealDailyTarget = max(
            15,
            ceil(totalRemainingMinutes.toDouble() / availableDays.toDouble()).toInt()
        )
        val effectiveDailyCap = minOf(safeBudget, max(idealDailyTarget, remaining.minOf { it.estimatedMinutes }))

        val results = mutableListOf<QuickSplitPreviewItem>()
        var currentDayOffset = 0
        var minutesUsedToday = 0

        for ((index, node) in remaining.withIndex()) {
            val nodeMinutes = node.estimatedMinutes.coerceAtLeast(10)

            // Advance to next day when adding this node would exceed the balanced daily cap
            // and we still have remaining calendar days before the deadline.
            val remainingNodesCount = remaining.size - index
            val remainingDaysLeft = availableDays - currentDayOffset

            if (minutesUsedToday > 0 &&
                (minutesUsedToday + nodeMinutes > effectiveDailyCap) &&
                currentDayOffset < availableDays - 1
            ) {
                currentDayOffset++
                minutesUsedToday = 0
            } else if (minutesUsedToday > 0 &&
                remainingNodesCount <= remainingDaysLeft - 1 &&
                currentDayOffset < availableDays - 1
            ) {
                // Even-spacing guarantee: if there are at least as many days left as nodes left,
                // spread one node per day rather than clumping them together.
                val stride = max(1, (remainingDaysLeft - 1) / remainingNodesCount)
                currentDayOffset = (currentDayOffset + stride).coerceAtMost(availableDays - 1)
                minutesUsedToday = 0
            }

            results += QuickSplitPreviewItem(
                nodeId = node.id,
                nodeTitle = node.title,
                estimatedMinutes = nodeMinutes,
                assignedDate = startDate.plusDays(currentDayOffset.toLong())
            )
            minutesUsedToday += nodeMinutes
        }

        return results
    }
}
