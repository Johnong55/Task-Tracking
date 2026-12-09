package com.kinetic.app.ui.screens.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kinetic.app.domain.model.AmbientSoundscape
import com.kinetic.app.ui.components.FocusVisualizerMode
import com.kinetic.app.ui.components.HapticRotaryDial
import com.kinetic.app.ui.components.KineticFocusVisualizer
import com.kinetic.app.ui.theme.BlueprintGridBackdrop
import com.kinetic.app.ui.theme.BlueprintPanel
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticSegmentedToggle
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column {
                    Text(
                        text = when (state.phase) {
                            FocusPhase.RITUAL_SETUP -> "Focus timer"
                            FocusPhase.LIVE_SESSION -> "In session"
                            FocusPhase.SESSION_COMPLETE -> "Session complete"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = KineticColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = state.targetNode?.title ?: "Open study session",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KineticColors.TextPrimary
                    )
                }
            }

            when (state.phase) {
                FocusPhase.RITUAL_SETUP -> {
                    item {
                        BlueprintPanel {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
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

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "Drag the outer ring to adjust time, then hold the center for 1.5s.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KineticColors.TextMuted
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Momentum: ${state.currentFlywheelRpm.roundToInt()} → ${state.projectedFlywheelRpm.roundToInt()} RPM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KineticColors.TextSecondary
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                // Direct 1-tap start fallback for zero-friction usability
                                KineticTactileButton(
                                    label = "Start ${state.selectedMinutes} min now",
                                    primary = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { viewModel.igniteSession(state.selectedMinutes) }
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

                    if (state.targetNode != null) {
                        item {
                            BlueprintPanel(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Mark task done when finished",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = KineticColors.TextPrimary
                                        )
                                        Text(
                                            text = "Unlocks the next step in your plan automatically",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KineticColors.TextSecondary
                                        )
                                    }
                                    Switch(
                                        checked = state.markNodeCompletedOnFinish,
                                        onCheckedChange = { viewModel.toggleMarkNodeCompleted() },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = KineticColors.Obsidian,
                                            checkedTrackColor = KineticColors.CyanCompleted,
                                            uncheckedThumbColor = KineticColors.TextSecondary,
                                            uncheckedTrackColor = KineticColors.ElevatedGlass
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                FocusPhase.LIVE_SESSION -> {
                    item {
                        BlueprintPanel {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                KineticSegmentedToggle(
                                    options = listOf("Ring", "Hourglass"),
                                    selectedIndex = if (state.visualizerMode == FocusVisualizerMode.BREATHING_RING) 0 else 1,
                                    onSelected = { idx ->
                                        val desired = if (idx == 0) {
                                            FocusVisualizerMode.BREATHING_RING
                                        } else {
                                            FocusVisualizerMode.PARTICLE_HOURGLASS
                                        }
                                        if (desired != state.visualizerMode) {
                                            viewModel.toggleVisualizerMode()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(22.dp))

                                KineticFocusVisualizer(
                                    mode = state.visualizerMode,
                                    progressFraction = state.progressFraction,
                                    remainingSeconds = state.remainingSeconds,
                                    isPaused = state.isPaused
                                )

                                Spacer(modifier = Modifier.height(22.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    KineticTactileButton(
                                        label = if (state.isPaused) "Resume" else "Pause",
                                        primary = false,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.togglePause() }
                                    )
                                    KineticTactileButton(
                                        label = "Finish & save",
                                        primary = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.finishEarlyAndLog() }
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Cancel session",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KineticColors.CrimsonWarn,
                                    modifier = Modifier
                                        .clickable { viewModel.abortSession() }
                                        .padding(vertical = 6.dp, horizontal = 12.dp)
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
                        BlueprintPanel {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                KineticTelemetryTag(
                                    text = "Saved to history",
                                    accentColor = KineticColors.CyanCompleted
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "${state.lastCompletedMinutes} min",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = KineticColors.TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Momentum is now ${state.currentFlywheelRpm.roundToInt()} RPM",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KineticColors.TextSecondary
                                )

                                if (state.forgedRelic != null) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    BlueprintPanel(
                                        backgroundColor = KineticColors.ElevatedGlass,
                                        borderColor = KineticColors.AmberPrimary.copy(alpha = 0.5f)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "Milestone badge unlocked",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = KineticColors.AmberPrimary
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = state.forgedRelic!!.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = KineticColors.TextPrimary
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            KineticTactileButton(
                                                label = "View badge",
                                                primary = false,
                                                onClick = onOpenRelics
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    KineticTactileButton(
                                        label = "Another session",
                                        primary = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.returnToRitualSetup() }
                                    )
                                    KineticTactileButton(
                                        label = "Back to plan",
                                        primary = false,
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
                text = "Ambient sound",
                style = MaterialTheme.typography.labelMedium,
                color = KineticColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AmbientSoundscape.entries.forEach { scape ->
                    val isSelected = scape == selected
                    val shape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(if (isSelected) KineticColors.PrimaryIvory else KineticColors.ElevatedGlass)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) KineticColors.PrimaryIvory else KineticColors.BlueprintBorder,
                                shape = shape
                            )
                            .clickable { onSelect(scape) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = scape.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) KineticColors.Obsidian else KineticColors.TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
