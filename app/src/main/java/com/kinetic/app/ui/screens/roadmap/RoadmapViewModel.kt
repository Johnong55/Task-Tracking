package com.kinetic.app.ui.screens.roadmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetic.app.core.audio.AmbientSoundEngine
import com.kinetic.app.core.haptics.KineticHaptics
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
import java.util.concurrent.atomic.AtomicLong

data class RoadmapUiState(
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

    private val selectedNodeId = MutableStateFlow<Long?>(null)
    private val pulses = MutableStateFlow<List<CircuitPulse>>(emptyList())
    private val banner = MutableStateFlow<String?>(null)
    private val pulseIdCounter = AtomicLong(1L)

    val uiState: StateFlow<RoadmapUiState> = combine(
        repository.observePlanBundles(),
        selectedNodeId,
        pulses,
        banner
    ) { bundles, selectedId, currentPulses, statusBanner ->
        val active = bundles.firstOrNull { it.plan.isActive } ?: bundles.firstOrNull()
        val resolvedSelected = active?.nodes?.firstOrNull { it.id == selectedId }
        RoadmapUiState(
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

    fun selectNode(node: MilestoneNode?) {
        selectedNodeId.value = node?.id
        if (node != null) {
            haptics.rotaryTick(isMajorDetent = false)
        }
    }

    fun completeSelectedNode() {
        val node = uiState.value.selectedNode ?: return
        viewModelScope.launch {
            val newlyUnlockedIds = repository.completeNodeAndUnlockNext(node.id)
            haptics.milestoneComplete()
            soundEngine.playMilestoneComplete()

            val triggerNanos = System.nanoTime()
            val newPulses = newlyUnlockedIds.map { targetId ->
                CircuitPulse(
                    id = pulseIdCounter.getAndIncrement(),
                    fromNodeId = node.id,
                    toNodeId = targetId,
                    startNanos = triggerNanos
                )
            }
            if (newPulses.isNotEmpty()) {
                pulses.update { it + newPulses }
            }
            banner.value = if (newlyUnlockedIds.isNotEmpty()) {
                "CIRCUIT ILLUMINATED · ${newlyUnlockedIds.size} NEXT NODE(S) UNLOCKED"
            } else {
                "NODE COMPLETED · CONSTELLATION UPDATED"
            }
            selectedNodeId.value = null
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
