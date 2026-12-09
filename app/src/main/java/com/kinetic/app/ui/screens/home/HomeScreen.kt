package com.kinetic.app.ui.screens.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kinetic.app.ui.components.MomentumFlywheelGauge
import com.kinetic.app.ui.theme.BlueprintGridBackdrop
import com.kinetic.app.ui.theme.BlueprintPanel
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTactileButton
import com.kinetic.app.ui.theme.KineticTelemetryTag
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onLaunchFocus: (nodeId: Long?, durationMinutes: Int) -> Unit,
    onOpenRoadmap: () -> Unit,
    onOpenBuilder: () -> Unit,
    onOpenRelics: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dateFormatter = DateTimeFormatter.ofPattern("MMM dd")

    Box(modifier = Modifier.fillMaxSize()) {
        BlueprintGridBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Telemetry Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "KINETIC // COMMAND",
                            style = MaterialTheme.typography.labelMedium,
                            color = KineticColors.AmberPrimary
                        )
                        Text(
                            text = "Momentum Control",
                            style = MaterialTheme.typography.headlineMedium,
                            color = KineticColors.TextPrimary
                        )
                    }
                    KineticTactileButton(
                        label = "+ PLAN",
                        accentColor = KineticColors.CyanCompleted,
                        onClick = onOpenBuilder
                    )
                }
            }

            // Primary Hero: The Momentum Flywheel Panel
            item {
                BlueprintPanel(
                    borderColor = KineticColors.AmberPrimary.copy(alpha = 0.45f),
                    accentReticleColor = KineticColors.AmberPrimary
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MOMENTUM FLYWHEEL",
                                style = MaterialTheme.typography.labelLarge,
                                color = KineticColors.TextSecondary
                            )
                            Text(
                                text = "${state.flywheel.activeDaysLast14}/14D ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.CyanCompleted
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        MomentumFlywheelGauge(flywheelState = state.flywheel)
                    }
                }
            }

            // Today's Next Unlocked Node Launchpad
            item {
                val nextNode = state.nextNode
                val activePlan = state.activeBundle?.plan
                BlueprintPanel(
                    borderColor = KineticColors.CyanCompleted.copy(alpha = 0.45f),
                    accentReticleColor = KineticColors.CyanCompleted
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KineticTelemetryTag(
                                text = if (nextNode != null) "NEXT UNLOCKED NODE" else "CIRCUIT COMPLETE",
                                accentColor = KineticColors.CyanCompleted
                            )
                            if (nextNode != null) {
                                Text(
                                    text = "${nextNode.estimatedMinutes} MIN EST.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KineticColors.AmberPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = nextNode?.title ?: "Every node in this plan is illuminated",
                            style = MaterialTheme.typography.titleLarge,
                            color = KineticColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = nextNode?.description
                                ?: "Create a new learning blueprint or review your analytics dashboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KineticColors.TextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KineticTactileButton(
                                label = "IGNITE FOCUS",
                                leadingGlyph = "▶",
                                accentColor = KineticColors.AmberPrimary,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLaunchFocus(
                                        nextNode?.id,
                                        nextNode?.estimatedMinutes ?: activePlan?.dailyBudgetMinutes ?: 25
                                    )
                                }
                            )
                            KineticTactileButton(
                                label = "NODE MAP",
                                leadingGlyph = "◈",
                                accentColor = KineticColors.CyanCompleted,
                                onClick = onOpenRoadmap
                            )
                        }
                    }
                }
            }

            // Bento Telemetry Strip: Today's Budget + Relic Vault Shortcut
            item {
                val dailyBudget = state.activeBundle?.plan?.dailyBudgetMinutes ?: 60
                val budgetProgress = (state.todayFocusedMinutes.toFloat() / dailyBudget.coerceAtLeast(1))
                    .coerceIn(0f, 1f)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BlueprintPanel(modifier = Modifier.weight(1f)) {
                        Column {
                            Text(
                                text = "DAILY BUDGET",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${state.todayFocusedMinutes} / ${dailyBudget}M",
                                style = MaterialTheme.typography.titleLarge,
                                color = KineticColors.AmberBright
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { budgetProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp),
                                color = KineticColors.AmberPrimary,
                                trackColor = KineticColors.SlateLockedFill,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }

                    BlueprintPanel(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenRelics),
                        accentReticleColor = KineticColors.CyanCompleted
                    ) {
                        Column {
                            Text(
                                text = "3D RELIC VAULT",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${state.totalRelicsCount} FORGED",
                                style = MaterialTheme.typography.titleLarge,
                                color = KineticColors.CyanCompleted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "TILT TO INSPECT →",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Active Blueprint Selector Deck
            if (state.allBundles.isNotEmpty()) {
                item {
                    Text(
                        text = "CURRICULUM BLUEPRINTS",
                        style = MaterialTheme.typography.labelLarge,
                        color = KineticColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.allBundles, key = { it.plan.id }) { bundle ->
                            val isSelected = bundle.plan.id == state.activeBundle?.plan?.id
                            val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), bundle.plan.deadline)
                                .coerceAtLeast(0L)
                            BlueprintPanel(
                                modifier = Modifier
                                    .width(260.dp)
                                    .clickable { viewModel.selectActivePlan(bundle.plan.id) },
                                borderColor = if (isSelected) {
                                    KineticColors.AmberPrimary
                                } else {
                                    KineticColors.BlueprintBorder
                                }
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        KineticTelemetryTag(
                                            text = if (isSelected) "ACTIVE" else "STANDBY",
                                            accentColor = if (isSelected) {
                                                KineticColors.AmberPrimary
                                            } else {
                                                KineticColors.TextMuted
                                            }
                                        )
                                        Text(
                                            text = "DUE ${bundle.plan.deadline.format(dateFormatter).uppercase()} (${daysLeft}D)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KineticColors.TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = bundle.plan.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KineticColors.TextPrimary,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${bundle.completedNodesCount}/${bundle.nodes.size} NODES ILLUMINATED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KineticColors.CyanCompleted
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { bundle.progressFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp),
                                        color = KineticColors.CyanCompleted,
                                        trackColor = KineticColors.SlateLockedFill,
                                        strokeCap = StrokeCap.Round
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
