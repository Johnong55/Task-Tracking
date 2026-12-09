package com.kinetic.app.data.repository

import androidx.room.withTransaction
import com.kinetic.app.data.local.KineticDatabase
import com.kinetic.app.data.local.KineticSeedData
import com.kinetic.app.domain.engine.MomentumFlywheelEngine
import com.kinetic.app.domain.engine.RelicUnlockEngine
import com.kinetic.app.domain.model.FocusSession
import com.kinetic.app.domain.model.LearningPlan
import com.kinetic.app.domain.model.LearningPlanBundle
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.UnlockedRelic
import com.kinetic.app.domain.repository.KineticRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class KineticRepositoryImpl(
    private val database: KineticDatabase,
    private val onWidgetStateChanged: suspend () -> Unit = {}
) : KineticRepository {

    private val planDao = database.learningPlanDao()
    private val nodeDao = database.milestoneNodeDao()
    private val sessionDao = database.focusSessionDao()
    private val relicDao = database.unlockedRelicDao()

    override fun observePlanBundles(): Flow<List<LearningPlanBundle>> =
        planDao.observeAllPlansWithDetails().map { list -> list.map { it.toDomain() } }

    override fun observePlanBundle(planId: Long): Flow<LearningPlanBundle?> =
        planDao.observePlanWithDetails(planId).map { it?.toDomain() }

    override fun observeAllSessions(): Flow<List<FocusSession>> =
        sessionDao.observeAllSessions().map { list -> list.map { it.toDomain() } }

    override fun observeAllRelics(): Flow<List<UnlockedRelic>> =
        relicDao.observeAllRelics().map { list -> list.map { it.toDomain() } }

    override suspend fun getPlanBundlesSnapshot(): List<LearningPlanBundle> =
        planDao.getAllPlansWithDetails().map { it.toDomain() }

    override suspend fun getAllSessionsSnapshot(): List<FocusSession> =
        sessionDao.getAllSessions().map { it.toDomain() }

    override suspend fun getNodeById(nodeId: Long): MilestoneNode? =
        nodeDao.getNodeById(nodeId)?.toDomain()

    override suspend fun createPlanWithNodes(
        plan: LearningPlan,
        nodes: List<MilestoneNode>
    ): Long {
        val createdPlanId = database.withTransaction {
            val newPlanId = planDao.insertPlan(plan.toEntity())
            if (plan.isActive) {
                planDao.setActivePlan(newPlanId)
            }

            // Insert nodes sequentially so prerequisite references resolve to real row IDs
            val insertedIds = mutableListOf<Long>()
            nodes.sortedBy { it.orderIndex }.forEachIndexed { idx, draft ->
                val resolvedPrereq = draft.prerequisiteNodeId?.toInt()?.let { prereqIdx ->
                    insertedIds.getOrNull(prereqIdx)
                } ?: insertedIds.lastOrNull()

                val resolvedStatus = if (idx == 0) NodeStatus.UNLOCKED else NodeStatus.LOCKED
                val entity = draft.copy(
                    id = 0L,
                    planId = newPlanId,
                    prerequisiteNodeId = if (idx == 0) null else resolvedPrereq,
                    status = resolvedStatus
                ).toEntity()
                insertedIds += nodeDao.insertNode(entity)
            }
            newPlanId
        }
        onWidgetStateChanged()
        return createdPlanId
    }

    override suspend fun completeNodeAndUnlockNext(nodeId: Long): List<Long> {
        val unlockedIds = database.withTransaction {
            val target = nodeDao.getNodeById(nodeId) ?: return@withTransaction emptyList()
            val now = System.currentTimeMillis()
            nodeDao.updateNodeStatus(nodeId, NodeStatus.COMPLETED, now)

            val dependents = nodeDao.getDependentNodes(nodeId)
            val newlyUnlocked = mutableListOf<Long>()
            for (dep in dependents) {
                if (dep.status == NodeStatus.LOCKED) {
                    nodeDao.updateNodeStatus(dep.id, NodeStatus.UNLOCKED, null)
                    newlyUnlocked += dep.id
                }
            }

            // If no explicit dependent was unlocked, unlock next locked node by orderIndex in the plan
            if (newlyUnlocked.isEmpty()) {
                val nextLocked = nodeDao.getNodesForPlan(target.planId)
                    .firstOrNull { it.status == NodeStatus.LOCKED && it.orderIndex > target.orderIndex }
                if (nextLocked != null) {
                    nodeDao.updateNodeStatus(nextLocked.id, NodeStatus.UNLOCKED, null)
                    newlyUnlocked += nextLocked.id
                }
            }

            // Deterministically forge a 3D Relic if a major Milestone was completed
            val allSessions = sessionDao.getAllSessions().map { it.toDomain() }
            val flywheel = MomentumFlywheelEngine.calculate(allSessions)
            val plans = planDao.getAllPlansWithDetails()
            val planTitle = plans.firstOrNull { it.plan.id == target.planId }?.plan?.title ?: "KINETIC PLAN"
            val unlockedMilestoneIds = relicDao.getUnlockedMilestoneIds().toSet()

            RelicUnlockEngine.evaluateMilestoneUnlock(
                completedNode = target.toDomain().copy(status = NodeStatus.COMPLETED),
                planTitle = planTitle,
                currentRpm = flywheel.currentRpm,
                alreadyUnlockedNodeIds = unlockedMilestoneIds,
                nowMillis = now
            )?.let { relic ->
                relicDao.insertRelic(relic.toEntity())
            }

            newlyUnlocked
        }
        onWidgetStateChanged()
        return unlockedIds
    }

    override suspend fun recordFocusSession(
        session: FocusSession,
        markNodeCompleted: Boolean
    ): UnlockedRelic? {
        val forgedRelic = database.withTransaction {
            val existingSessions = sessionDao.getAllSessions().map { it.toDomain() }
            val projectedFlywheel = MomentumFlywheelEngine.calculate(existingSessions + session)

            val enrichedSession = session.copy(
                flywheelRpmAfter = projectedFlywheel.currentRpm,
                multiplierApplied = projectedFlywheel.multiplier
            )
            sessionDao.insertSession(enrichedSession.toEntity())

            var newlyForged: UnlockedRelic? = null
            if (markNodeCompleted && session.nodeId != null) {
                val target = nodeDao.getNodeById(session.nodeId)
                if (target != null && target.status != NodeStatus.COMPLETED) {
                    val now = System.currentTimeMillis()
                    nodeDao.updateNodeStatus(target.id, NodeStatus.COMPLETED, now)

                    val dependents = nodeDao.getDependentNodes(target.id)
                    var unlockedAny = false
                    for (dep in dependents) {
                        if (dep.status == NodeStatus.LOCKED) {
                            nodeDao.updateNodeStatus(dep.id, NodeStatus.UNLOCKED, null)
                            unlockedAny = true
                        }
                    }
                    if (!unlockedAny) {
                        val nextLocked = nodeDao.getNodesForPlan(target.planId)
                            .firstOrNull { it.status == NodeStatus.LOCKED && it.orderIndex > target.orderIndex }
                        if (nextLocked != null) {
                            nodeDao.updateNodeStatus(nextLocked.id, NodeStatus.UNLOCKED, null)
                        }
                    }

                    val planTitle = planDao.getAllPlansWithDetails()
                        .firstOrNull { it.plan.id == target.planId }?.plan?.title ?: "KINETIC PLAN"
                    val existingIds = relicDao.getUnlockedMilestoneIds().toSet()
                    newlyForged = RelicUnlockEngine.evaluateMilestoneUnlock(
                        completedNode = target.toDomain().copy(status = NodeStatus.COMPLETED),
                        planTitle = planTitle,
                        currentRpm = projectedFlywheel.currentRpm,
                        alreadyUnlockedNodeIds = existingIds,
                        nowMillis = now
                    )
                    if (newlyForged != null) {
                        relicDao.insertRelic(newlyForged.toEntity())
                    }
                }
            }
            newlyForged
        }
        onWidgetStateChanged()
        return forgedRelic
    }

    override suspend fun applyQuickSplitSchedule(planId: Long, schedule: Map<Long, LocalDate>) {
        database.withTransaction {
            schedule.forEach { (nodeId, date) ->
                nodeDao.updateScheduledDate(nodeId, date.toEpochDay())
            }
        }
        onWidgetStateChanged()
    }

    override suspend fun setActivePlan(planId: Long) {
        planDao.setActivePlan(planId)
        onWidgetStateChanged()
    }

    override suspend fun seedInitialDataIfEmpty() {
        KineticSeedData.populate(database)
        onWidgetStateChanged()
    }
}
