package com.kinetic.app.ui.screens.builder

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

    LaunchedEffect(state.feedbackMessage) {
        if (state.feedbackMessage != null) {
            delay(2800L)
            viewModel.dismissFeedback()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = KineticColors.PrimaryIvory,
        unfocusedBorderColor = KineticColors.BlueprintBorder,
        focusedTextColor = KineticColors.TextPrimary,
        unfocusedTextColor = KineticColors.TextPrimary,
        focusedLabelColor = KineticColors.TextPrimary,
        unfocusedLabelColor = KineticColors.TextSecondary,
        cursorColor = KineticColors.PrimaryIvory
    )

    Box(modifier = Modifier.fillMaxSize()) {
        BlueprintGridBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 60.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Curriculum",
                            style = MaterialTheme.typography.labelMedium,
                            color = KineticColors.TextSecondary
                        )
                        Text(
                            text = "Plan builder",
                            style = MaterialTheme.typography.headlineMedium,
                            color = KineticColors.TextPrimary
                        )
                    }
                    KineticTactileButton(
                        label = "Back",
                        primary = false,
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

            // Quick Split Scheduler Preview
            if (state.activeBundle != null && state.quickSplitPreview.isNotEmpty()) {
                item {
                    BlueprintPanel {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Quick split schedule",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KineticColors.TextPrimary
                                    )
                                    Text(
                                        text = "Spread remaining tasks evenly before your deadline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KineticColors.TextSecondary
                                    )
                                }
                                KineticTactileButton(
                                    label = "Apply",
                                    primary = false,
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
                                        text = "${item.assignedDate.format(dateFormatter)} · ${item.estimatedMinutes}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KineticColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Create New Plan Form
            item {
                BlueprintPanel {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "New study plan",
                            style = MaterialTheme.typography.titleMedium,
                            color = KineticColors.TextPrimary
                        )

                        OutlinedTextField(
                            value = state.title,
                            onValueChange = viewModel::updateTitle,
                            label = { Text("Plan name") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = state.targetGoal,
                            onValueChange = viewModel::updateTargetGoal,
                            label = { Text("Goal") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StepperCard(
                                label = "Deadline",
                                value = "${state.daysUntilDeadline}d (${
                                    LocalDate.now().plusDays(state.daysUntilDeadline.toLong())
                                        .format(DateTimeFormatter.ofPattern("MMM d"))
                                })",
                                onMinus = { viewModel.adjustDeadlineDays(-7) },
                                onPlus = { viewModel.adjustDeadlineDays(7) },
                                minusLabel = "-7d",
                                plusLabel = "+7d",
                                modifier = Modifier.weight(1f)
                            )
                            StepperCard(
                                label = "Daily budget",
                                value = "${state.dailyBudgetMinutes} min",
                                onMinus = { viewModel.adjustDailyBudget(-15) },
                                onPlus = { viewModel.adjustDailyBudget(15) },
                                minusLabel = "-15m",
                                plusLabel = "+15m",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = state.newNodeTitle,
                            onValueChange = viewModel::updateNewNodeTitle,
                            label = { Text("Add milestone or task") },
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
                                    text = if (state.newNodeType == NodeType.MILESTONE) "Milestone" else "Task",
                                    accentColor = if (state.newNodeType == NodeType.MILESTONE) {
                                        KineticColors.AmberPrimary
                                    } else {
                                        KineticColors.TextPrimary
                                    },
                                    modifier = Modifier.clickable { viewModel.toggleNewNodeType() }
                                )
                                KineticTelemetryTag(
                                    text = "${state.newNodeMinutes} min (+10)",
                                    accentColor = KineticColors.TextSecondary,
                                    modifier = Modifier.clickable { viewModel.adjustNewNodeMinutes(10) }
                                )
                            }
                            KineticTactileButton(
                                label = "Add",
                                primary = false,
                                onClick = { viewModel.addDraftNode() }
                            )
                        }
                    }
                }
            }

            items(state.draftNodes, key = { it.localId }) { draft ->
                BlueprintPanel(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = draft.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = KineticColors.TextPrimary
                            )
                            Text(
                                text = "${if (draft.nodeType == NodeType.MILESTONE) "Milestone" else "Task"} · ${draft.estimatedMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextSecondary
                            )
                        }
                        if (state.draftNodes.size > 1) {
                            Text(
                                text = "Remove",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.CrimsonWarn,
                                modifier = Modifier
                                    .clickable { viewModel.removeDraftNode(draft.localId) }
                                    .padding(6.dp)
                            )
                        }
                    }
                }
            }

            item {
                KineticTactileButton(
                    label = "Create plan & schedule dates",
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { viewModel.commitNewPlan(onPlanCreated) }
                )
            }
        }
    }
}

@Composable
private fun StepperCard(
    label: String,
    value: String,
    minusLabel: String,
    plusLabel: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    BlueprintPanel(
        modifier = modifier,
        backgroundColor = KineticColors.ElevatedGlass,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = KineticColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = KineticColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(KineticColors.CharcoalSurface)
                        .border(1.dp, KineticColors.BlueprintBorder, RoundedCornerShape(6.dp))
                        .clickable(onClick = onMinus)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(minusLabel, style = MaterialTheme.typography.labelSmall, color = KineticColors.TextSecondary)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(KineticColors.CharcoalSurface)
                        .border(1.dp, KineticColors.BlueprintBorder, RoundedCornerShape(6.dp))
                        .clickable(onClick = onPlus)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(plusLabel, style = MaterialTheme.typography.labelSmall, color = KineticColors.TextPrimary)
                }
            }
        }
    }
}
