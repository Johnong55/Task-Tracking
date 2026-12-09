package com.kinetic.app.domain.engine

import com.kinetic.app.domain.model.AmbientSoundscape
import com.kinetic.app.domain.model.FocusSession
import com.kinetic.app.domain.model.LearningPlan
import com.kinetic.app.domain.model.LearningPlanBundle
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.NodeType
import com.kinetic.app.domain.model.RelicTier
import com.kinetic.app.domain.model.VelocityStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class KineticEnginesTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 9)

    private fun sessionOn(
        date: LocalDate,
        hour: Int = 9,
        minutes: Int = 45,
        completedFull: Boolean = true
    ): FocusSession {
        val start = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
        return FocusSession(
            planId = 1L,
            nodeId = 1L,
            startedAtEpochMillis = start,
            endedAtEpochMillis = start + minutes * 60_000L,
            plannedDurationMinutes = minutes,
            actualDurationMinutes = minutes,
            soundscape = AmbientSoundscape.CLOCKWORK,
            flywheelRpmAfter = 0f,
            multiplierApplied = 1f,
            completedFullSession = completedFull
        )
    }

    @Test
    fun flywheel_acceleratesWithConsistency_andDeceleratesGraduallyOnMissedDay() {
        val consecutiveSessions = (5L downTo 1L).map { daysAgo ->
            sessionOn(today.minusDays(daysAgo), minutes = 60)
        }
        val activeState = MomentumFlywheelEngine.calculate(
            sessions = consecutiveSessions,
            today = today.minusDays(1),
            zoneId = zone
        )
        assertTrue("Expected significant RPM buildup", activeState.currentRpm > 900f)
        assertTrue("Expected multiplier > 1.25x", activeState.multiplier > 1.25f)

        // Skip 'today' — flywheel must coast down gently (~85% retention), NEVER reset to 0!
        val restedState = MomentumFlywheelEngine.calculate(
            sessions = consecutiveSessions,
            today = today,
            zoneId = zone
        )
        assertTrue("Skipped day must not reset RPM to zero", restedState.currentRpm > activeState.currentRpm * 0.75f)
        assertTrue("Skipped day must gently decelerate", restedState.currentRpm < activeState.currentRpm)
        assertEquals(1, restedState.inactiveDays)
    }

    @Test
    fun quickSplit_distributesOnlyIncompleteNodesAcrossHorizon() {
        val nodes = listOf(
            MilestoneNode(1, 1, null, null, "Done", "", NodeType.MILESTONE, NodeStatus.COMPLETED, 0, 45, null, null, 0f, 0f),
            MilestoneNode(2, 1, null, 1, "Task A", "", NodeType.TASK_SESSION, NodeStatus.UNLOCKED, 1, 40, null, null, 100f, 0f),
            MilestoneNode(3, 1, null, 2, "Task B", "", NodeType.TASK_SESSION, NodeStatus.LOCKED, 2, 40, null, null, 200f, 0f),
            MilestoneNode(4, 1, null, 3, "Milestone C", "", NodeType.MILESTONE, NodeStatus.LOCKED, 3, 50, null, null, 300f, 0f)
        )

        val deadline = today.plusDays(8)
        val distributed = QuickSplitScheduler.distributeRemainingNodes(
            nodes = nodes,
            startDate = today,
            deadline = deadline,
            dailyBudgetMinutes = 60
        )

        assertEquals(3, distributed.size)
        assertEquals(2L, distributed[0].nodeId)
        assertEquals(3L, distributed[1].nodeId)
        assertEquals(4L, distributed[2].nodeId)
        assertTrue(distributed.all { !it.assignedDate.isBefore(today) && !it.assignedDate.isAfter(deadline) })
        assertTrue("Dates should be monotonically non-decreasing", !distributed[1].assignedDate.isBefore(distributed[0].assignedDate))
        assertTrue("Nodes should spread across distinct days when horizon allows", distributed[2].assignedDate.isAfter(distributed[0].assignedDate))
    }

    @Test
    fun analyticsCalculator_computesHeatmapPeakHourAndVelocity() {
        val sessions = listOf(
            sessionOn(today.minusDays(2), hour = 21, minutes = 60),
            sessionOn(today.minusDays(1), hour = 21, minutes = 90),
            sessionOn(today, hour = 8, minutes = 30)
        )
        val plan = LearningPlan(
            id = 1L,
            title = "TEST PLAN",
            targetGoal = "Goal",
            deadline = today.plusDays(10),
            dailyBudgetMinutes = 45,
            createdAtEpochMillis = 0L
        )
        val remainingNode = MilestoneNode(
            id = 2L,
            planId = 1L,
            title = "Remaining",
            description = "",
            nodeType = NodeType.TASK_SESSION,
            status = NodeStatus.UNLOCKED,
            orderIndex = 0,
            estimatedMinutes = 120,
            mapX = 0f,
            mapY = 0f
        )
        val bundle = LearningPlanBundle(plan, listOf(remainingNode), sessions, emptyList())

        val snapshot = AnalyticsCalculator.buildSnapshot(sessions, bundle, today, zone)

        assertEquals(112, snapshot.heatmapCells.size)
        assertEquals(24, snapshot.hourlyBuckets.size)
        assertEquals(21, snapshot.peakHour)
        assertEquals(180, snapshot.totalFocusMinutesAllTime)
        assertNotNull(snapshot.velocityMetrics)
        assertEquals(VelocityStatus.AHEAD, snapshot.velocityMetrics!!.status)
    }

    @Test
    fun relicUnlockEngine_onlyForgesUniqueRelicsForMilestones() {
        val taskNode = MilestoneNode(
            id = 5L, planId = 1L, title = "Task", description = "",
            nodeType = NodeType.TASK_SESSION, status = NodeStatus.COMPLETED,
            orderIndex = 1, estimatedMinutes = 30, mapX = 0f, mapY = 0f
        )
        assertNull(RelicUnlockEngine.evaluateMilestoneUnlock(taskNode, "PLAN", 1500f, emptySet()))

        val milestoneNode = taskNode.copy(id = 6L, title = "Core Milestone", nodeType = NodeType.MILESTONE)
        val forged = RelicUnlockEngine.evaluateMilestoneUnlock(milestoneNode, "PLAN", 2100f, emptySet())
        assertNotNull(forged)
        assertEquals(RelicTier.APEX, forged!!.rarityTier)

        // Prevent duplicate forging for same milestone
        val duplicate = RelicUnlockEngine.evaluateMilestoneUnlock(milestoneNode, "PLAN", 2100f, setOf(6L))
        assertNull(duplicate)
    }
}
