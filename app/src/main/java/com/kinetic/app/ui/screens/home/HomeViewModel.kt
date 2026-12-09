package com.kinetic.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetic.app.domain.engine.MomentumFlywheelEngine
import com.kinetic.app.domain.model.FlywheelState
import com.kinetic.app.domain.model.LearningPlanBundle
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.repository.KineticRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HomeUiState(
    val activeBundle: LearningPlanBundle? = null,
    val allBundles: List<LearningPlanBundle> = emptyList(),
    val flywheel: FlywheelState = MomentumFlywheelEngine.calculate(emptyList()),
    val todayFocusedMinutes: Int = 0,
    val totalRelicsCount: Int = 0
) {
    val nextNode: MilestoneNode?
        get() = activeBundle?.nextUnlockedNode
}

class HomeViewModel(
    private val repository: KineticRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observePlanBundles(),
        repository.observeAllSessions(),
        repository.observeAllRelics()
    ) { bundles, sessions, relics ->
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val active = bundles.firstOrNull { it.plan.isActive } ?: bundles.firstOrNull()
        val flywheel = MomentumFlywheelEngine.calculate(sessions, today, zone)
        val todayMins = sessions
            .filter {
                Instant.ofEpochMilli(it.startedAtEpochMillis)
                    .atZone(zone)
                    .toLocalDate() == today
            }
            .sumOf { it.actualDurationMinutes }

        HomeUiState(
            activeBundle = active,
            allBundles = bundles,
            flywheel = flywheel,
            todayFocusedMinutes = todayMins,
            totalRelicsCount = relics.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    fun selectActivePlan(planId: Long) {
        viewModelScope.launch {
            repository.setActivePlan(planId)
        }
    }
}
