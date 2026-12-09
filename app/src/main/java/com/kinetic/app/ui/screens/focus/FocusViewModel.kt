package com.kinetic.app.ui.screens.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetic.app.core.audio.AmbientSoundEngine
import com.kinetic.app.core.haptics.KineticHaptics
import com.kinetic.app.domain.engine.MomentumFlywheelEngine
import com.kinetic.app.domain.model.AmbientSoundscape
import com.kinetic.app.domain.model.FocusSession
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.UnlockedRelic
import com.kinetic.app.domain.repository.KineticRepository
import com.kinetic.app.ui.components.FocusVisualizerMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max

enum class FocusPhase {
    RITUAL_SETUP,
    LIVE_SESSION,
    SESSION_COMPLETE
}

data class FocusUiState(
    val phase: FocusPhase = FocusPhase.RITUAL_SETUP,
    val selectedMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val isPaused: Boolean = false,
    val soundscape: AmbientSoundscape = AmbientSoundscape.OFF,
    val visualizerMode: FocusVisualizerMode = FocusVisualizerMode.BREATHING_RING,
    val targetPlanId: Long = 1L,
    val targetNode: MilestoneNode? = null,
    val currentFlywheelRpm: Float = 0f,
    val projectedFlywheelRpm: Float = 0f,
    val markNodeCompletedOnFinish: Boolean = true,
    val lastCompletedMinutes: Int = 0,
    val forgedRelic: UnlockedRelic? = null
) {
    val progressFraction: Float
        get() = if (totalSeconds <= 0) 0f else {
            ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        }
}

class FocusViewModel(
    private val repository: KineticRepository,
    private val haptics: KineticHaptics,
    private val soundEngine: AmbientSoundEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(FocusUiState())
    val uiState: StateFlow<FocusUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var sessionStartedAtMillis: Long = 0L

    init {
        refreshContext(nodeId = null, requestedMinutes = null)
    }

    fun refreshContext(nodeId: Long?, requestedMinutes: Int?) {
        viewModelScope.launch {
            val bundles = repository.getPlanBundlesSnapshot()
            val sessions = repository.getAllSessionsSnapshot()
            val flywheel = MomentumFlywheelEngine.calculate(sessions)
            val activeBundle = bundles.firstOrNull { it.plan.isActive } ?: bundles.firstOrNull()
            val resolvedNode = if (nodeId != null && nodeId > 0L) {
                repository.getNodeById(nodeId)
            } else {
                activeBundle?.nextUnlockedNode
            }

            val mins = ((requestedMinutes ?: resolvedNode?.estimatedMinutes ?: 25) / 5 * 5)
                .coerceIn(5, 120)

            _uiState.update { state ->
                if (state.phase == FocusPhase.LIVE_SESSION) {
                    state
                } else {
                    state.copy(
                        phase = FocusPhase.RITUAL_SETUP,
                        selectedMinutes = mins,
                        remainingSeconds = mins * 60,
                        totalSeconds = mins * 60,
                        targetPlanId = resolvedNode?.planId ?: activeBundle?.plan?.id ?: 1L,
                        targetNode = resolvedNode,
                        currentFlywheelRpm = flywheel.currentRpm,
                        projectedFlywheelRpm = MomentumFlywheelEngine.projectSessionBoost(
                            flywheel.currentRpm,
                            mins
                        ),
                        forgedRelic = null
                    )
                }
            }
        }
    }

    fun onDialMinutesChanged(newMinutes: Int, isMajorDetent: Boolean) {
        haptics.rotaryTick(isMajorDetent)
        soundEngine.playRotaryTick(isMajorDetent)
        _uiState.update { state ->
            state.copy(
                selectedMinutes = newMinutes,
                remainingSeconds = newMinutes * 60,
                totalSeconds = newMinutes * 60,
                projectedFlywheelRpm = MomentumFlywheelEngine.projectSessionBoost(
                    state.currentFlywheelRpm,
                    newMinutes
                )
            )
        }
    }

    fun onIgnitionRampTick(progress: Float) {
        haptics.ignitionRampTick(progress)
    }

    fun igniteSession(minutes: Int) {
        haptics.ignitionCommit()
        soundEngine.playIgnitionCommit()

        val totalSec = minutes * 60
        sessionStartedAtMillis = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                phase = FocusPhase.LIVE_SESSION,
                selectedMinutes = minutes,
                totalSeconds = totalSec,
                remainingSeconds = totalSec,
                isPaused = false
            )
        }

        val chosenSoundscape = _uiState.value.soundscape
        if (chosenSoundscape != AmbientSoundscape.OFF) {
            soundEngine.setAmbientSoundscape(chosenSoundscape)
        }
        startCountdownLoop()
    }

    fun selectSoundscape(soundscape: AmbientSoundscape) {
        haptics.rotaryTick(isMajorDetent = false)
        _uiState.update { it.copy(soundscape = soundscape) }
        if (_uiState.value.phase == FocusPhase.LIVE_SESSION) {
            soundEngine.setAmbientSoundscape(soundscape)
        }
    }

    fun toggleVisualizerMode() {
        haptics.rotaryTick(isMajorDetent = false)
        _uiState.update { state ->
            val next = if (state.visualizerMode == FocusVisualizerMode.BREATHING_RING) {
                FocusVisualizerMode.PARTICLE_HOURGLASS
            } else {
                FocusVisualizerMode.BREATHING_RING
            }
            state.copy(visualizerMode = next)
        }
    }

    fun toggleMarkNodeCompleted() {
        _uiState.update { it.copy(markNodeCompletedOnFinish = !it.markNodeCompletedOnFinish) }
    }

    fun togglePause() {
        haptics.rotaryTick(isMajorDetent = true)
        val nowPaused = !_uiState.value.isPaused
        _uiState.update { it.copy(isPaused = nowPaused) }
        if (nowPaused) {
            soundEngine.stopAmbient()
        } else if (_uiState.value.soundscape != AmbientSoundscape.OFF) {
            soundEngine.setAmbientSoundscape(_uiState.value.soundscape)
        }
    }

    fun finishEarlyAndLog() {
        completeSessionInternal(completedFull = false)
    }

    fun abortSession() {
        timerJob?.cancel()
        soundEngine.stopAmbient()
        _uiState.update {
            it.copy(
                phase = FocusPhase.RITUAL_SETUP,
                remainingSeconds = it.selectedMinutes * 60,
                totalSeconds = it.selectedMinutes * 60,
                isPaused = false
            )
        }
    }

    fun returnToRitualSetup() {
        refreshContext(nodeId = null, requestedMinutes = null)
    }

    private fun startCountdownLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.phase == FocusPhase.LIVE_SESSION && _uiState.value.remainingSeconds > 0) {
                delay(1000L)
                if (!_uiState.value.isPaused) {
                    _uiState.update { state ->
                        val nextSec = (state.remainingSeconds - 1).coerceAtLeast(0)
                        state.copy(remainingSeconds = nextSec)
                    }
                    if (_uiState.value.remainingSeconds == 0) {
                        completeSessionInternal(completedFull = true)
                        break
                    }
                }
            }
        }
    }

    private fun completeSessionInternal(completedFull: Boolean) {
        timerJob?.cancel()
        soundEngine.stopAmbient()
        haptics.milestoneComplete()
        soundEngine.playMilestoneComplete()

        val state = _uiState.value
        val elapsedSec = state.totalSeconds - state.remainingSeconds
        val recordedMinutes = if (completedFull) {
            state.selectedMinutes
        } else {
            max(1, (elapsedSec + 30) / 60)
        }

        val now = System.currentTimeMillis()
        val session = FocusSession(
            planId = state.targetPlanId,
            nodeId = state.targetNode?.id,
            startedAtEpochMillis = if (sessionStartedAtMillis > 0L) sessionStartedAtMillis else now - recordedMinutes * 60_000L,
            endedAtEpochMillis = now,
            plannedDurationMinutes = state.selectedMinutes,
            actualDurationMinutes = recordedMinutes,
            soundscape = state.soundscape,
            flywheelRpmAfter = state.projectedFlywheelRpm,
            multiplierApplied = MomentumFlywheelEngine.resolveMultiplier(state.projectedFlywheelRpm),
            completedFullSession = completedFull
        )

        viewModelScope.launch {
            val forgedRelic = repository.recordFocusSession(
                session = session,
                markNodeCompleted = state.markNodeCompletedOnFinish && state.targetNode != null
            )
            val updatedSessions = repository.getAllSessionsSnapshot()
            val updatedFlywheel = MomentumFlywheelEngine.calculate(updatedSessions)

            _uiState.update {
                it.copy(
                    phase = FocusPhase.SESSION_COMPLETE,
                    lastCompletedMinutes = recordedMinutes,
                    currentFlywheelRpm = updatedFlywheel.currentRpm,
                    forgedRelic = forgedRelic
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        soundEngine.stopAmbient()
    }
}
