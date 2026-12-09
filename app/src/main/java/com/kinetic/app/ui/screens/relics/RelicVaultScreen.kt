package com.kinetic.app.ui.screens.relics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kinetic.app.ui.components.GyroscopeRelicCard
import com.kinetic.app.ui.theme.BlueprintGridBackdrop
import com.kinetic.app.ui.theme.BlueprintPanel
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTelemetryTag

@Composable
fun RelicVaultScreen(viewModel: RelicVaultViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        BlueprintGridBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "GYROSCOPE 3D ARTIFACT VAULT",
                            style = MaterialTheme.typography.labelMedium,
                            color = KineticColors.AmberPrimary
                        )
                        Text(
                            text = "Forged Relics",
                            style = MaterialTheme.typography.headlineMedium,
                            color = KineticColors.TextPrimary
                        )
                    }
                    KineticTelemetryTag(
                        text = String.format(
                            "P:%+.2f R:%+.2f",
                            state.tilt.pitch,
                            state.tilt.roll
                        ),
                        accentColor = KineticColors.CyanCompleted
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tilt your device (or drag across any card) to inspect specular reflections forged from conquered Milestones.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KineticColors.TextSecondary
                )
            }

            if (state.relics.isEmpty()) {
                item {
                    BlueprintPanel {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "VAULT EMPTY",
                                style = MaterialTheme.typography.labelLarge,
                                color = KineticColors.AmberPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Complete any major Milestone node on your Spatial Constellation map to deterministically forge your first 3D geometric Relic.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KineticColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(state.relics, key = { it.id }) { relic ->
                    GyroscopeRelicCard(
                        relic = relic,
                        tilt = state.tilt
                    )
                }
            }
        }
    }
}
