package com.kinetic.app.ui.screens.focus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kinetic.app.domain.model.AmbientSoundscape
import com.kinetic.app.ui.components.HapticRotaryDial
import com.kinetic.app.ui.components.KineticFocusVisualizer
import com.kinetic.app.ui.theme.BlueprintGridBackdrop
import com.kinetic.app.ui.theme.BlueprintPanel
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTactileButton
import com.kinetic.app.ui.theme.KineticTelemetryTag
import kotlin.math.roundToInt

@Composable
fun FocusScreen(
    viewModel: FocusViewModel,
    onOpenRelics: () -> Unit,
    onOpenRoadmap: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        BlueprintGridBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = when (state.phase) {
                            FocusPhase.RITUAL_SETUP -> "TACTILE FOCUS RITUAL // STAGE 01"
                            FocusPhase.LIVE_SESSION -> "LIVE TELEMETRY // SESSION ENGAGED"
                            FocusPhase.SESSION_COMPLETE -> "FLYWHEEL IMPULSE LOGGED"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = KineticColors.AmberPrimary
                    )
                    Text(
                        text = state.targetNode?.title ?: "Deep Focus Block",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KineticColors.TextPrimary
                    )
                }
            }

            when (state.phase) {
                FocusPhase.RITUAL_SETUP -> {
                    item {
                        BlueprintPanel(
                            borderColor = KineticColors.AmberPrimary.copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "ROTATE BEZEL · HOLD CORE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KineticColors.TextSecondary
                                    )
                                    Text(
                                        text = "RPM: ${state.currentFlywheelRpm.roundToInt()} → ${state.projectedFlywheelRpm.roundToInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KineticColors.CyanCompleted
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                HapticRotaryDial(
                                    selectedMinutes = state.selectedMinutes,
                                    onMinutesChanged = { mins, isMajor ->
                                        viewModel.onDialMinutesChanged(mins, isMajor)
                                    },
                                    onIgnitionRampTick = { progress ->
                                        viewModel.onIgnitionRampTick(progress)
                                    },
                                    onIgniteCommitted = { mins ->
                                        viewModel.igniteSession(mins)
                                    }
                                )
                            }
                        }
                    }

                    // Ambient Soundscape Selector
                    item {
                        SoundscapeDeck(
                            selected = state.soundscape,
                            onSelect = { viewModel.selectSoundscape(it) }
                        )
                    }

                    // Node Completion Toggle
                    if (state.targetNode != null) {
                        item {
                            BlueprintPanel(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.toggleMarkNodeCompleted() },
                                borderColor = if (state.markNodeCompletedOnFinish) {
                                    KineticColors.CyanCompleted.copy(alpha = 0.6f)
                                } else {
                                    KineticColors.BlueprintBorder
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "AUTO-ILLUMINATE NODE ON FINISH",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = KineticColors.TextPrimary
                                        )
                                        Text(
                                            text = "Marks '${state.targetNode?.title}' complete and unlocks next path",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = KineticColors.TextSecondary
                                        )
                                    }
                                    KineticTelemetryTag(
                                        text = if (state.markNodeCompletedOnFinish) "ARMED" else "MANUAL",
                                        accentColor = if (state.markNodeCompletedOnFinish) {
                                            KineticColors.CyanCompleted
                                        } else {
                                            KineticColors.TextMuted
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                FocusPhase.LIVE_SESSION -> {
                    item {
                        BlueprintPanel(
                            borderColor = KineticColors.CyanCompleted.copy(alpha = 0.5f)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    KineticTelemetryTag(
                                        text = state.visualizerMode.label,
                                        accentColor = KineticColors.CyanCompleted
                                    )
                                    KineticTactileButton(
                                        label = "SWITCH VISUAL",
                                        accentColor = KineticColors.AmberPrimary,
                                        onClick = { viewModel.toggleVisualizerMode() }
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                KineticFocusVisualizer(
                                    mode = state.visualizerMode,
                                    progressFraction = state.progressFraction,
                                    remainingSeconds = state.remainingSeconds,
                                    isPaused = state.isPaused
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    KineticTactileButton(
                                        label = if (state.isPaused) "RESUME" else "PAUSE",
                                        leadingGlyph = if (state.isPaused) "▶" else "❚❚",
                                        accentColor = KineticColors.AmberPrimary,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.togglePause() }
                                    )
                                    KineticTactileButton(
                                        label = "COMPLETE & LOG",
                                        leadingGlyph = "✓",
                                        accentColor = KineticColors.CyanCompleted,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.finishEarlyAndLog() }
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                KineticTactileButton(
                                    label = "ABORT RITUAL",
                                    accentColor = KineticColors.CrimsonWarn,
                                    onClick = { viewModel.abortSession() }
                                )
                            }
                        }
                    }

                    item {
                        SoundscapeDeck(
                            selected = state.soundscape,
                            onSelect = { viewModel.selectSoundscape(it) }
                        )
                    }
                }

                FocusPhase.SESSION_COMPLETE -> {
                    item {
                        BlueprintPanel(
                            borderColor = KineticColors.CyanCompleted,
                            accentReticleColor = KineticColors.CyanCompleted
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                KineticTelemetryTag(
                                    text = "TORQUE INJECTED · SESSION ARCHIVED",
                                    accentColor = KineticColors.CyanCompleted
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "${state.lastCompletedMinutes} MIN",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = KineticColors.AmberBright
                                )
                                Text(
                                    text = "FLYWHEEL NOW AT ${state.currentFlywheelRpm.roundToInt()} RPM",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KineticColors.CyanCompleted
                                )

                                if (state.forgedRelic != null) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    BlueprintPanel(
                                        borderColor = KineticColors.AmberBright,
                                        accentReticleColor = KineticColors.AmberBright
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "◆ NEW 3D MILESTONE RELIC FORGED ◆",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = KineticColors.AmberBright
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = state.forgedRelic!!.title,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = KineticColors.TextPrimary
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            KineticTactileButton(
                                                label = "INSPECT IN 3D VAULT",
                                                accentColor = KineticColors.AmberPrimary,
                                                onClick = onOpenRelics
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    KineticTactileButton(
                                        label = "NEXT SESSION",
                                        accentColor = KineticColors.AmberPrimary,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.returnToRitualSetup() }
                                    )
                                    KineticTactileButton(
                                        label = "CONSTELLATION",
                                        accentColor = KineticColors.CyanCompleted,
                                        modifier = Modifier.weight(1f),
                                        onClick = onOpenRoadmap
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundscapeDeck(
    selected: AmbientSoundscape,
    onSelect: (AmbientSoundscape) -> Unit
) {
    BlueprintPanel {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "PROCEDURAL AMBIENT SOUNDSCAPE (OFFLINE)",
                style = MaterialTheme.typography.labelLarge,
                color = KineticColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AmbientSoundscape.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { scape ->
                            val isSelected = scape == selected
                            BlueprintPanel(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelect(scape) },
                                borderColor = if (isSelected) {
                                    KineticColors.AmberPrimary
                                } else {
                                    KineticColors.BlueprintBorder
                                },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = scape.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) {
                                            KineticColors.AmberBright
                                        } else {
                                            KineticColors.TextPrimary
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = scape.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KineticColors.TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
