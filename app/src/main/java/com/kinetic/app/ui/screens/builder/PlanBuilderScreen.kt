package com.kinetic.app.ui.screens.builder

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kinetic.app.domain.model.NodeType
import com.kinetic.app.ui.theme.BlueprintGridBackdrop
import com.kinetic.app.ui.theme.BlueprintPanel
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTactileButton
import com.kinetic.app.ui.theme.KineticTelemetryTag
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun PlanBuilderScreen(
    viewModel: PlanBuilderViewModel,
    onPlanCreated: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM dd")

    LaunchedEffect(state.feedbackMessage) {
        if (state.feedbackMessage != null) {
            delay(2800L)
            viewModel.dismissFeedback()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = KineticColors.AmberPrimary,
        unfocusedBorderColor = KineticColors.BlueprintBorder,
        focusedTextColor = KineticColors.TextPrimary,
        unfocusedTextColor = KineticColors.TextPrimary,
        focusedLabelColor = KineticColors.AmberPrimary,
        unfocusedLabelColor = KineticColors.TextSecondary,
        cursorColor = KineticColors.AmberPrimary
    )

    Box(modifier = Modifier.fillMaxSize()) {
        BlueprintGridBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CURRICULUM ARCHITECT // RULE-BASED",
                            style = MaterialTheme.typography.labelMedium,
                            color = KineticColors.CyanCompleted
                        )
                        Text(
                            text = "Plan & Quick Split",
                            style = MaterialTheme.typography.headlineMedium,
                            color = KineticColors.TextPrimary
                        )
                    }
                    KineticTactileButton(
                        label = "BACK",
                        accentColor = KineticColors.TextSecondary,
                        onClick = onNavigateBack
                    )
                }
            }

            if (state.feedbackMessage != null) {
                item {
                    KineticTelemetryTag(
                        text = state.feedbackMessage!!,
                        accentColor = KineticColors.CyanCompleted
                    )
                }
            }

            // Section 1: Deterministic Quick Split Scheduler for Active Plan
            if (state.activeBundle != null && state.quickSplitPreview.isNotEmpty()) {
                item {
                    BlueprintPanel(
                        borderColor = KineticColors.CyanCompleted.copy(alpha = 0.55f),
                        accentReticleColor = KineticColors.CyanCompleted
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "QUICK SPLIT CALENDAR DISTRIBUTOR",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = KineticColors.CyanCompleted
                                    )
                                    Text(
                                        text = "Active Plan: ${state.activeBundle!!.plan.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KineticColors.TextSecondary
                                    )
                                }
                                KineticTactileButton(
                                    label = "APPLY SPLIT",
                                    accentColor = KineticColors.CyanCompleted,
                                    onClick = { viewModel.applyQuickSplitToActivePlan() }
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            state.quickSplitPreview.take(5).forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.nodeTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KineticColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${item.assignedDate.format(dateFormatter).uppercase()} · ${item.estimatedMinutes}M",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KineticColors.AmberBright
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Create New Structured Curriculum Blueprint
            item {
                BlueprintPanel(
                    borderColor = KineticColors.AmberPrimary.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "DRAFT NEW LEARNING BLUEPRINT",
                            style = MaterialTheme.typography.labelLarge,
                            color = KineticColors.AmberPrimary
                        )

                        OutlinedTextField(
                            value = state.title,
                            onValueChange = viewModel::updateTitle,
                            label = { Text("PLAN TITLE (E.G. RUST SYSTEMS KERNEL)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = state.targetGoal,
                            onValueChange = viewModel::updateTargetGoal,
                            label = { Text("TARGET GOAL") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Deadline & Daily Budget Precision Steppers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BlueprintPanel(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "DEADLINE HORIZON",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KineticColors.TextMuted
                                    )
                                    Text(
                                        text = "${state.daysUntilDeadline} DAYS (${
                                            LocalDate.now().plusDays(state.daysUntilDeadline.toLong())
                                                .format(DateTimeFormatter.ofPattern("MMM dd"))
                                        })",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = KineticColors.TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        KineticTelemetryTag(
                                            text = "-7D",
                                            accentColor = KineticColors.TextSecondary,
                                            modifier = Modifier.clickable { viewModel.adjustDeadlineDays(-7) }
                                        )
                                        KineticTelemetryTag(
                                            text = "+7D",
                                            accentColor = KineticColors.AmberPrimary,
                                            modifier = Modifier.clickable { viewModel.adjustDeadlineDays(7) }
                                        )
                                    }
                                }
                            }

                            BlueprintPanel(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "DAILY BUDGET",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KineticColors.TextMuted
                                    )
                                    Text(
                                        text = "${state.dailyBudgetMinutes} MIN / DAY",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = KineticColors.CyanCompleted
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        KineticTelemetryTag(
                                            text = "-15M",
                                            accentColor = KineticColors.TextSecondary,
                                            modifier = Modifier.clickable { viewModel.adjustDailyBudget(-15) }
                                        )
                                        KineticTelemetryTag(
                                            text = "+15M",
                                            accentColor = KineticColors.CyanCompleted,
                                            modifier = Modifier.clickable { viewModel.adjustDailyBudget(15) }
                                        )
                                    }
                                }
                            }
                        }

                        // Add Milestone / Session Node Row
                        OutlinedTextField(
                            value = state.newNodeTitle,
                            onValueChange = viewModel::updateNewNodeTitle,
                            label = { Text("ADD NODE TITLE") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KineticTelemetryTag(
                                    text = if (state.newNodeType == NodeType.MILESTONE) "◆ MILESTONE" else "○ SESSION",
                                    accentColor = if (state.newNodeType == NodeType.MILESTONE) {
                                        KineticColors.AmberPrimary
                                    } else {
                                        KineticColors.CyanCompleted
                                    },
                                    modifier = Modifier.clickable { viewModel.toggleNewNodeType() }
                                )
                                KineticTelemetryTag(
                                    text = "${state.newNodeMinutes}M (+10)",
                                    accentColor = KineticColors.TextPrimary,
                                    modifier = Modifier.clickable { viewModel.adjustNewNodeMinutes(10) }
                                )
                            }
                            KineticTactileButton(
                                label = "+ ADD NODE",
                                accentColor = KineticColors.AmberPrimary,
                                onClick = { viewModel.addDraftNode() }
                            )
                        }
                    }
                }
            }

            // Draft Ordered Nodes List
            items(state.draftNodes, key = { it.localId }) { draft ->
                BlueprintPanel(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            KineticTelemetryTag(
                                text = "${if (draft.nodeType == NodeType.MILESTONE) "◆ MILESTONE" else "○ SESSION"} · ${draft.estimatedMinutes}M",
                                accentColor = if (draft.nodeType == NodeType.MILESTONE) {
                                    KineticColors.AmberPrimary
                                } else {
                                    KineticColors.CyanCompleted
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = draft.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = KineticColors.TextPrimary
                            )
                        }
                        if (state.draftNodes.size > 1) {
                            KineticTelemetryTag(
                                text = "REMOVE",
                                accentColor = KineticColors.CrimsonWarn,
                                modifier = Modifier.clickable { viewModel.removeDraftNode(draft.localId) }
                            )
                        }
                    }
                }
            }

            // Commit Plan Button
            item {
                KineticTactileButton(
                    label = "FORGE BLUEPRINT & AUTO-SPLIT SCHEDULE",
                    leadingGlyph = "◈",
                    accentColor = KineticColors.AmberPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { viewModel.commitNewPlan(onPlanCreated) }
                )
            }
        }
    }
}
