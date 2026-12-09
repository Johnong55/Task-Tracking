package com.kinetic.app.ui.screens.roadmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetic.app.core.audio.AmbientSoundEngine
import com.kinetic.app.core.haptics.KineticHaptics
import com.kinetic.app.domain.engine.QuickSplitScheduler
import com.kinetic.app.domain.model.LearningPlanBundle
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.repository.KineticRepository
import com.kinetic.app.ui.components.CircuitPulse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicLong

enum class PlanViewMode {
    LIST,
    MAP
}

data class RoadmapUiState(
    val viewMode: PlanViewMode = PlanViewMode.LIST,
    val activeBundle: LearningPlanBundle? = null,
    val selectedNode: MilestoneNode? = null,
    val activePulses: List<CircuitPulse> = emptyList(),
    val statusBanner: String? = null
)

class RoadmapViewModel(
    private val repository: KineticRepository,
    private val haptics: KineticHaptics,
    private val soundEngine: AmbientSoundEngine
) : ViewModel() {

    private val viewMode = MutableStateFlow(PlanViewMode.LIST)
    private val selectedNodeId = MutableStateFlow<Long?>(null)
    private val pulses = MutableStateFlow<List<CircuitPulse>>(emptyList())
    private val banner = MutableStateFlow<String?>(null)
    private val pulseIdCounter = AtomicLong(1L)

    val uiState: StateFlow<RoadmapUiState> = combine(
        viewMode,
        repository.observePlanBundles(),
        selectedNodeId,
        pulses,
        banner
    ) { mode, bundles, selectedId, currentPulses, statusBanner ->
        val active = bundles.firstOrNull { it.plan.isActive } ?: bundles.firstOrNull()
        val resolvedSelected = active?.nodes?.firstOrNull { it.id == selectedId }
        RoadmapUiState(
            viewMode = mode,
            activeBundle = active,
            selectedNode = resolvedSelected,
            activePulses = currentPulses,
            statusBanner = statusBanner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = RoadmapUiState()
    )

    fun setViewMode(mode: PlanViewMode) {
        haptics.rotaryTick(false)
        viewMode.value = mode
        if (mode == PlanViewMode.LIST) {
            selectedNodeId.value = null
        }
    }

    fun selectNode(node: MilestoneNode?) {
        selectedNodeId.value = node?.id
        if (node != null) haptics.rotaryTick(false)
    }

    fun completeNode(nodeId: Long) {
        viewModelScope.launch {
            val newlyUnlockedIds = repository.completeNodeAndUnlockNext(nodeId)
            haptics.milestoneComplete()
            soundEngine.playMilestoneComplete()

            val triggerNanos = System.nanoTime()
            val newPulses = newlyUnlockedIds.map { targetId ->
                CircuitPulse(
                    id = pulseIdCounter.getAndIncrement(),
                    fromNodeId = nodeId,
                    toNodeId = targetId,
                    startNanos = triggerNanos
                )
            }
            if (newPulses.isNotEmpty()) {
                pulses.update { it + newPulses }
            }
            banner.value = if (newlyUnlockedIds.isNotEmpty()) {
                "Completed · ${newlyUnlockedIds.size} next task(s) unlocked"
            } else {
                "Task marked complete"
            }
            selectedNodeId.value = null
        }
    }

    fun completeSelectedNode() {
        val node = uiState.value.selectedNode ?: return
        completeNode(node.id)
    }

    fun applyQuickSplit() {
        val bundle = uiState.value.activeBundle ?: return
        viewModelScope.launch {
            val schedule = QuickSplitScheduler.distributeRemainingNodes(
                nodes = bundle.nodes,
                startDate = LocalDate.now(),
                deadline = bundle.plan.deadline,
                dailyBudgetMinutes = bundle.plan.dailyBudgetMinutes
            ).associate { it.nodeId to it.assignedDate }
            if (schedule.isNotEmpty()) {
                repository.applyQuickSplitSchedule(bundle.plan.id, schedule)
                haptics.rotaryTick(true)
                banner.value = "Balanced ${schedule.size} remaining tasks across your calendar"
            }
        }
    }

    fun expirePulses(expiredIds: List<Long>) {
        if (expiredIds.isEmpty()) return
        val idSet = expiredIds.toSet()
        pulses.update { list -> list.filterNot { it.id in idSet } }
    }

    fun clearBanner() {
        banner.value = null
    }
}
