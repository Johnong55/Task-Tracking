package com.kinetic.app.ui.screens.home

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.NodeType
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
    val todayLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d"))
    val shortDate = DateTimeFormatter.ofPattern("MMM d")

    Box(modifier = Modifier.fillMaxSize()) {
        BlueprintGridBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Calm Editorial Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = todayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = KineticColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.headlineMedium,
                            color = KineticColors.TextPrimary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(KineticColors.CharcoalSurface)
                            .border(1.dp, KineticColors.BlueprintBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenBuilder)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "New plan",
                            tint = KineticColors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "New plan",
                            style = MaterialTheme.typography.labelMedium,
                            color = KineticColors.TextPrimary
                        )
                    }
                }
            }

            // Daily Goal + Compact Momentum Summary
            item {
                val dailyBudget = state.activeBundle?.plan?.dailyBudgetMinutes ?: 60
                val budgetProgress = (state.todayFocusedMinutes.toFloat() / dailyBudget.coerceAtLeast(1))
                    .coerceIn(0f, 1f)

                BlueprintPanel {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daily study goal",
                                style = MaterialTheme.typography.labelMedium,
                                color = KineticColors.TextSecondary
                            )
                            Text(
                                text = "${state.todayFocusedMinutes} / $dailyBudget min",
                                style = MaterialTheme.typography.labelLarge,
                                color = KineticColors.TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { budgetProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = KineticColors.AmberPrimary,
                            trackColor = KineticColors.ElevatedGlass,
                            strokeCap = StrokeCap.Round
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = KineticColors.BlueprintBorder, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(16.dp))

                        MomentumFlywheelGauge(flywheelState = state.flywheel)
                    }
                }
            }

            // Directly Trackable Task Queue (1-tap Complete + 1-tap Focus)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ready to study",
                        style = MaterialTheme.typography.titleMedium,
                        color = KineticColors.TextPrimary
                    )
                    Text(
                        text = "Full plan →",
                        style = MaterialTheme.typography.labelMedium,
                        color = KineticColors.TextSecondary,
                        modifier = Modifier.clickable(onClick = onOpenRoadmap)
                    )
                }
            }

            if (state.unlockedTasks.isEmpty()) {
                item {
                    BlueprintPanel {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "All tasks completed",
                                style = MaterialTheme.typography.titleMedium,
                                color = KineticColors.CyanCompleted
                            )
                            Text(
                                text = "You have finished every step in this plan. Start a new curriculum or run an open focus session.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KineticColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            KineticTactileButton(
                                label = "Start open focus session",
                                onClick = { onLaunchFocus(null, 25) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                items(state.unlockedTasks, key = { it.id }) { task ->
                    TodayTaskRow(
                        task = task,
                        shortDate = shortDate,
                        onComplete = { viewModel.completeTask(task.id) },
                        onFocus = { onLaunchFocus(task.id, task.estimatedMinutes) }
                    )
                }
            }

            // Active Plans Overview
            if (state.allBundles.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your plans",
                            style = MaterialTheme.typography.titleMedium,
                            color = KineticColors.TextPrimary
                        )
                        Text(
                            text = "${state.totalRelicsCount} badges",
                            style = MaterialTheme.typography.labelMedium,
                            color = KineticColors.TextSecondary,
                            modifier = Modifier.clickable(onClick = onOpenRelics)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.allBundles, key = { it.plan.id }) { bundle ->
                            val isSelected = bundle.plan.id == state.activeBundle?.plan?.id
                            val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), bundle.plan.deadline)
                                .coerceAtLeast(0L)
                            BlueprintPanel(
                                modifier = Modifier
                                    .width(256.dp)
                                    .clickable { viewModel.selectActivePlan(bundle.plan.id) },
                                borderColor = if (isSelected) {
                                    KineticColors.AmberPrimary.copy(alpha = 0.7f)
                                } else {
                                    KineticColors.BlueprintBorder
                                }
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        KineticTelemetryTag(
                                            text = if (isSelected) "Active" else "Saved",
                                            accentColor = if (isSelected) {
                                                KineticColors.AmberPrimary
                                            } else {
                                                KineticColors.TextMuted
                                            }
                                        )
                                        Text(
                                            text = "${daysLeft}d left",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KineticColors.TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = bundle.plan.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KineticColors.TextPrimary,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${bundle.completedNodesCount} of ${bundle.nodes.size} tasks done",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KineticColors.TextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { bundle.progressFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp),
                                        color = KineticColors.CyanCompleted,
                                        trackColor = KineticColors.ElevatedGlass,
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

@Composable
private fun TodayTaskRow(
    task: MilestoneNode,
    shortDate: DateTimeFormatter,
    onComplete: () -> Unit,
    onFocus: () -> Unit
) {
    BlueprintPanel(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1-tap tactile check circle
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .border(1.8.dp, KineticColors.TextSecondary, CircleShape)
                    .clickable(onClick = onComplete),
                contentAlignment = Alignment.Center
            ) {
                if (task.nodeType == NodeType.MILESTONE) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(KineticColors.AmberPrimary)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = KineticColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildString {
                        if (task.nodeType == NodeType.MILESTONE) append("Milestone · ")
                        append("${task.estimatedMinutes} min")
                        task.scheduledDate?.let { append(" · ${it.format(shortDate)}") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = KineticColors.TextSecondary
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // 1-tap Start Focus icon button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(KineticColors.PrimaryIvory)
                    .clickable(onClick = onFocus)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Focus",
                    tint = KineticColors.Obsidian,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Focus",
                    style = MaterialTheme.typography.labelMedium,
                    color = KineticColors.Obsidian
                )
            }
        }
    }
}
