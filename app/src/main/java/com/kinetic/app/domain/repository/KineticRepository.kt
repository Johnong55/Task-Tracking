package com.kinetic.app.domain.repository

import com.kinetic.app.domain.model.FocusSession
import com.kinetic.app.domain.model.LearningPlan
import com.kinetic.app.domain.model.LearningPlanBundle
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.UnlockedRelic
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface KineticRepository {
    fun observePlanBundles(): Flow<List<LearningPlanBundle>>
    fun observePlanBundle(planId: Long): Flow<LearningPlanBundle?>
    fun observeAllSessions(): Flow<List<FocusSession>>
    fun observeAllRelics(): Flow<List<UnlockedRelic>>
    suspend fun getPlanBundlesSnapshot(): List<LearningPlanBundle>
    suspend fun getAllSessionsSnapshot(): List<FocusSession>
    suspend fun getNodeById(nodeId: Long): MilestoneNode?

    suspend fun createPlanWithNodes(
        plan: LearningPlan,
        nodes: List<MilestoneNode>
    ): Long

    suspend fun completeNodeAndUnlockNext(nodeId: Long): List<Long>
    suspend fun recordFocusSession(session: FocusSession, markNodeCompleted: Boolean): UnlockedRelic?
    suspend fun applyQuickSplitSchedule(planId: Long, schedule: Map<Long, LocalDate>)
    suspend fun setActivePlan(planId: Long)
    suspend fun seedInitialDataIfEmpty()
}
