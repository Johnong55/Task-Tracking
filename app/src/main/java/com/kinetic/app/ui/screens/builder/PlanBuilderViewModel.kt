package com.kinetic.app.ui.screens.builder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetic.app.core.haptics.KineticHaptics
import com.kinetic.app.domain.engine.QuickSplitScheduler
import com.kinetic.app.domain.model.LearningPlan
import com.kinetic.app.domain.model.LearningPlanBundle
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.NodeType
import com.kinetic.app.domain.model.QuickSplitPreviewItem
import com.kinetic.app.domain.repository.KineticRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DraftNodeItem(
    val localId: Int,
    val title: String,
    val description: String,
    val nodeType: NodeType,
    val estimatedMinutes: Int
)

data class PlanBuilderUiState(
    val title: String = "",
    val targetGoal: String = "",
    val daysUntilDeadline: Int = 21,
    val dailyBudgetMinutes: Int = 60,
    val draftNodes: List<DraftNodeItem> = defaultDraftNodes(),
    val newNodeTitle: String = "",
    val newNodeMinutes: Int = 40,
    val newNodeType: NodeType = NodeType.TASK_SESSION,
    val activeBundle: LearningPlanBundle? = null,
    val quickSplitPreview: List<QuickSplitPreviewItem> = emptyList(),
    val feedbackMessage: String? = null
)

private fun defaultDraftNodes(): List<DraftNodeItem> = listOf(
    DraftNodeItem(1, "Foundations & Architecture", "Core mental models and baseline drills.", NodeType.MILESTONE, 45),
    DraftNodeItem(2, "Hands-on Implementation", "Build primary deterministic module.", NodeType.TASK_SESSION, 40),
    DraftNodeItem(3, "Edge Cases & Verification", "Unit test suite and performance tuning.", NodeType.TASK_SESSION, 35),
    DraftNodeItem(4, "Capstone Mastery Check", "Full end-to-end synthesis milestone.", NodeType.MILESTONE, 60)
)

class PlanBuilderViewModel(
    private val repository: KineticRepository,
    private val haptics: KineticHaptics
) : ViewModel() {

    private val formState = MutableStateFlow(PlanBuilderUiState())
    private var nextLocalId = 10

    val uiState: StateFlow<PlanBuilderUiState> = combine(
        formState,
        repository.observePlanBundles()
    ) { form, bundles ->
        val active = bundles.firstOrNull { it.plan.isActive } ?: bundles.firstOrNull()
        val preview = if (active != null) {
            QuickSplitScheduler.distributeRemainingNodes(
                nodes = active.nodes,
                startDate = LocalDate.now(),
                deadline = active.plan.deadline,
                dailyBudgetMinutes = active.plan.dailyBudgetMinutes
            )
        } else {
            emptyList()
        }
        form.copy(
            activeBundle = active,
            quickSplitPreview = preview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PlanBuilderUiState()
    )

    fun updateTitle(value: String) = formState.update { it.copy(title = value) }
    fun updateTargetGoal(value: String) = formState.update { it.copy(targetGoal = value) }
    fun adjustDeadlineDays(delta: Int) {
        haptics.rotaryTick(false)
        formState.update { it.copy(daysUntilDeadline = (it.daysUntilDeadline + delta).coerceIn(3, 180)) }
    }

    fun adjustDailyBudget(delta: Int) {
        haptics.rotaryTick(false)
        formState.update { it.copy(dailyBudgetMinutes = (it.dailyBudgetMinutes + delta).coerceIn(15, 240)) }
    }

    fun updateNewNodeTitle(value: String) = formState.update { it.copy(newNodeTitle = value) }
    fun adjustNewNodeMinutes(delta: Int) {
        haptics.rotaryTick(false)
        formState.update { it.copy(newNodeMinutes = (it.newNodeMinutes + delta).coerceIn(15, 120)) }
    }

    fun toggleNewNodeType() {
        haptics.rotaryTick(false)
        formState.update {
            it.copy(
                newNodeType = if (it.newNodeType == NodeType.MILESTONE) {
                    NodeType.TASK_SESSION
                } else {
                    NodeType.MILESTONE
                }
            )
        }
    }

    fun addDraftNode() {
        val current = formState.value
        val trimmed = current.newNodeTitle.trim()
        if (trimmed.isEmpty()) return
        haptics.rotaryTick(true)
        val item = DraftNodeItem(
            localId = nextLocalId++,
            title = trimmed,
            description = if (current.newNodeType == NodeType.MILESTONE) {
                "Key blueprint milestone unlocking a collectible 3D Relic."
            } else {
                "Focused daily execution session."
            },
            nodeType = current.newNodeType,
            estimatedMinutes = current.newNodeMinutes
        )
        formState.update {
            it.copy(
                draftNodes = it.draftNodes + item,
                newNodeTitle = ""
            )
        }
    }

    fun removeDraftNode(localId: Int) {
        formState.update { state ->
            if (state.draftNodes.size <= 1) state
            else state.copy(draftNodes = state.draftNodes.filterNot { it.localId == localId })
        }
    }

    fun applyQuickSplitToActivePlan() {
        val active = uiState.value.activeBundle ?: return
        val preview = uiState.value.quickSplitPreview
        if (preview.isEmpty()) return
        viewModelScope.launch {
            val map = preview.associate { it.nodeId to it.assignedDate }
            repository.applyQuickSplitSchedule(active.plan.id, map)
            haptics.milestoneComplete()
            formState.update {
                it.copy(feedbackMessage = "QUICK SPLIT APPLIED · ${map.size} NODES DISTRIBUTED")
            }
        }
    }

    fun commitNewPlan(onCreated: () -> Unit) {
        val current = formState.value
        val cleanTitle = current.title.trim().ifEmpty { "NEW KINETIC CURRICULUM" }.uppercase()
        val cleanGoal = current.targetGoal.trim().ifEmpty { "Complete structured offline roadmap" }
        val today = LocalDate.now()
        val deadline = today.plusDays(current.daysUntilDeadline.toLong())

        // Pre-compute deterministic 2D Spatial Constellation coordinates (alternating circuit wave)
        val tempNodes = current.draftNodes.mapIndexed { idx, draft ->
            val mapX = 160f + idx * 255f
            val mapY = when {
                draft.nodeType == NodeType.MILESTONE -> 260f
                idx % 2 == 1 -> 140f
                else -> 385f
            }
            MilestoneNode(
                id = idx.toLong(),
                planId = 0L,
                prerequisiteNodeId = if (idx == 0) null else (idx - 1).toLong(),
                title = draft.title,
                description = draft.description,
                nodeType = draft.nodeType,
                status = if (idx == 0) NodeStatus.UNLOCKED else NodeStatus.LOCKED,
                orderIndex = idx,
                estimatedMinutes = draft.estimatedMinutes,
                mapX = mapX,
                mapY = mapY
            )
        }

        // Automatically run deterministic Quick Split on newly created plan nodes
        val scheduledDates = QuickSplitScheduler.distributeRemainingNodes(
            nodes = tempNodes,
            startDate = today,
            deadline = deadline,
            dailyBudgetMinutes = current.dailyBudgetMinutes
        ).associate { it.nodeId to it.assignedDate }

        val scheduledNodes = tempNodes.map { node ->
            node.copy(scheduledDate = scheduledDates[node.id])
        }

        val plan = LearningPlan(
            title = cleanTitle,
            targetGoal = cleanGoal,
            accentHex = 0xFFF5A623L,
            deadline = deadline,
            dailyBudgetMinutes = current.dailyBudgetMinutes,
            createdAtEpochMillis = System.currentTimeMillis(),
            isActive = true
        )

        viewModelScope.launch {
            repository.createPlanWithNodes(plan, scheduledNodes)
            haptics.milestoneComplete()
            formState.update {
                it.copy(
                    title = "",
                    targetGoal = "",
                    feedbackMessage = "BLUEPRINT FORGED & ACTIVATED"
                )
            }
            onCreated()
        }
    }

    fun dismissFeedback() = formState.update { it.copy(feedbackMessage = null) }
}
