package com.kinetic.app.ui.screens.relics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetic.app.core.sensors.TiltReading
import com.kinetic.app.core.sensors.TiltSensorMonitor
import com.kinetic.app.domain.model.UnlockedRelic
import com.kinetic.app.domain.repository.KineticRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class RelicVaultUiState(
    val relics: List<UnlockedRelic> = emptyList(),
    val tilt: TiltReading = TiltReading()
)

class RelicVaultViewModel(
    repository: KineticRepository,
    tiltSensorMonitor: TiltSensorMonitor
) : ViewModel() {

    val uiState: StateFlow<RelicVaultUiState> = combine(
        repository.observeAllRelics(),
        tiltSensorMonitor.observeTilt()
    ) { relics, tilt ->
        RelicVaultUiState(relics = relics, tilt = tilt)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = RelicVaultUiState()
    )
}
