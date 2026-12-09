package com.kinetic.app.ui.screens.relics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kinetic.app.ui.components.GyroscopeRelicCard
import com.kinetic.app.ui.theme.BlueprintGridBackdrop
import com.kinetic.app.ui.theme.BlueprintPanel
import com.kinetic.app.ui.theme.KineticColors

@Composable
fun RelicVaultScreen(viewModel: RelicVaultViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        BlueprintGridBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "${state.relics.size} unlocked",
                        style = MaterialTheme.typography.labelMedium,
                        color = KineticColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Badges",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KineticColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tilt your phone or drag across a card to inspect each milestone badge.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KineticColors.TextSecondary
                    )
                }
            }

            if (state.relics.isEmpty()) {
                item {
                    BlueprintPanel {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No badges yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = KineticColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Complete a milestone in your plan to earn your first 3D badge.",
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
