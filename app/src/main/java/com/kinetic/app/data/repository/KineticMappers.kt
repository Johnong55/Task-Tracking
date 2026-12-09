package com.kinetic.app.data.repository

import com.kinetic.app.data.local.entity.FocusSessionEntity
import com.kinetic.app.data.local.entity.LearningPlanEntity
import com.kinetic.app.data.local.entity.LearningPlanWithDetails
import com.kinetic.app.data.local.entity.MilestoneNodeEntity
import com.kinetic.app.data.local.entity.UnlockedRelicEntity
import com.kinetic.app.domain.model.FocusSession
import com.kinetic.app.domain.model.LearningPlan
import com.kinetic.app.domain.model.LearningPlanBundle
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.UnlockedRelic
import java.time.LocalDate

fun LearningPlanEntity.toDomain(): LearningPlan = LearningPlan(
    id = id,
    title = title,
    targetGoal = targetGoal,
    accentHex = accentHex,
    deadline = LocalDate.ofEpochDay(deadlineEpochDay),
    dailyBudgetMinutes = dailyBudgetMinutes,
    createdAtEpochMillis = createdAtEpochMillis,
    isActive = isActive
)

fun LearningPlan.toEntity(): LearningPlanEntity = LearningPlanEntity(
    id = id,
    title = title,
    targetGoal = targetGoal,
    accentHex = accentHex,
    deadlineEpochDay = deadline.toEpochDay(),
    dailyBudgetMinutes = dailyBudgetMinutes,
    createdAtEpochMillis = createdAtEpochMillis,
    isActive = isActive
)

fun MilestoneNodeEntity.toDomain(): MilestoneNode = MilestoneNode(
    id = id,
    planId = planId,
    parentNodeId = parentNodeId,
    prerequisiteNodeId = prerequisiteNodeId,
    title = title,
    description = description,
    nodeType = nodeType,
    status = status,
    orderIndex = orderIndex,
    estimatedMinutes = estimatedMinutes,
    scheduledDate = scheduledDateEpochDay?.let { LocalDate.ofEpochDay(it) },
    completedAtEpochMillis = completedAtEpochMillis,
    mapX = mapX,
    mapY = mapY
)

fun MilestoneNode.toEntity(): MilestoneNodeEntity = MilestoneNodeEntity(
    id = id,
    planId = planId,
    parentNodeId = parentNodeId,
    prerequisiteNodeId = prerequisiteNodeId,
    title = title,
    description = description,
    nodeType = nodeType,
    status = status,
    orderIndex = orderIndex,
    estimatedMinutes = estimatedMinutes,
    scheduledDateEpochDay = scheduledDate?.toEpochDay(),
    completedAtEpochMillis = completedAtEpochMillis,
    mapX = mapX,
    mapY = mapY
)

fun FocusSessionEntity.toDomain(): FocusSession = FocusSession(
    id = id,
    planId = planId,
    nodeId = nodeId,
    startedAtEpochMillis = startedAtEpochMillis,
    endedAtEpochMillis = endedAtEpochMillis,
    plannedDurationMinutes = plannedDurationMinutes,
    actualDurationMinutes = actualDurationMinutes,
    soundscape = soundscape,
    flywheelRpmAfter = flywheelRpmAfter,
    multiplierApplied = multiplierApplied,
    completedFullSession = completedFullSession
)

fun FocusSession.toEntity(): FocusSessionEntity = FocusSessionEntity(
    id = id,
    planId = planId,
    nodeId = nodeId,
    startedAtEpochMillis = startedAtEpochMillis,
    endedAtEpochMillis = endedAtEpochMillis,
    plannedDurationMinutes = plannedDurationMinutes,
    actualDurationMinutes = actualDurationMinutes,
    soundscape = soundscape,
    flywheelRpmAfter = flywheelRpmAfter,
    multiplierApplied = multiplierApplied,
    completedFullSession = completedFullSession
)

fun UnlockedRelicEntity.toDomain(): UnlockedRelic = UnlockedRelic(
    id = id,
    planId = planId,
    milestoneNodeId = milestoneNodeId,
    title = title,
    inscription = inscription,
    archetype = archetype,
    rarityTier = rarityTier,
    primaryColorHex = primaryColorHex,
    secondaryColorHex = secondaryColorHex,
    unlockedAtEpochMillis = unlockedAtEpochMillis,
    rpmAtUnlock = rpmAtUnlock
)

fun UnlockedRelic.toEntity(): UnlockedRelicEntity = UnlockedRelicEntity(
    id = id,
    planId = planId,
    milestoneNodeId = milestoneNodeId,
    title = title,
    inscription = inscription,
    archetype = archetype,
    rarityTier = rarityTier,
    primaryColorHex = primaryColorHex,
    secondaryColorHex = secondaryColorHex,
    unlockedAtEpochMillis = unlockedAtEpochMillis,
    rpmAtUnlock = rpmAtUnlock
)

fun LearningPlanWithDetails.toDomain(): LearningPlanBundle = LearningPlanBundle(
    plan = plan.toDomain(),
    nodes = nodes.sortedBy { it.orderIndex }.map { it.toDomain() },
    sessions = sessions.sortedByDescending { it.startedAtEpochMillis }.map { it.toDomain() },
    relics = relics.sortedByDescending { it.unlockedAtEpochMillis }.map { it.toDomain() }
)
