package com.kinetic.app.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetic.app.domain.engine.AnalyticsCalculator
import com.kinetic.app.domain.model.AnalyticsSnapshot
import com.kinetic.app.domain.repository.KineticRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class AnalyticsViewModel(
    repository: KineticRepository
) : ViewModel() {

    val uiState: StateFlow<AnalyticsSnapshot> = combine(
        repository.observeAllSessions(),
        repository.observePlanBundles()
    ) { sessions, bundles ->
        val active = bundles.firstOrNull { it.plan.isActive } ?: bundles.firstOrNull()
        AnalyticsCalculator.buildSnapshot(
            sessions = sessions,
            activeBundle = active
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AnalyticsCalculator.buildSnapshot(emptyList(), null)
    )
}
