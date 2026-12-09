package com.kinetic.app.ui.screens.roadmap

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kinetic.app.domain.model.MilestoneNode
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.NodeType
import com.kinetic.app.ui.components.ConstellationMapCanvas
import com.kinetic.app.ui.theme.BlueprintGridBackdrop
import com.kinetic.app.ui.theme.BlueprintPanel
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticSegmentedToggle
import com.kinetic.app.ui.theme.KineticTactileButton
import com.kinetic.app.ui.theme.KineticTelemetryTag
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter

@Composable
fun RoadmapScreen(
    viewModel: RoadmapViewModel,
    onLaunchFocus: (nodeId: Long, durationMinutes: Int) -> Unit,
    onOpenBuilder: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dateFormatter = DateTimeFormatter.ofPattern("MMM d")

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2800L)
            viewModel.clearBanner()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BlueprintGridBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            // Clean Neutral Plan Header + List / Map Switch
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KineticColors.Obsidian)
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.activeBundle?.plan?.title ?: "No active plan",
                            style = MaterialTheme.typography.headlineMedium,
                            color = KineticColors.TextPrimary,
                            maxLines = 1
                        )
                        state.activeBundle?.let { bundle ->
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${bundle.completedNodesCount} of ${bundle.nodes.size} tasks done · Due ${bundle.plan.deadline.format(dateFormatter)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = KineticColors.TextSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(KineticColors.CharcoalSurface)
                            .border(1.dp, KineticColors.BlueprintBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenBuilder)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                            text = "Plan",
                            style = MaterialTheme.typography.labelMedium,
                            color = KineticColors.TextPrimary
                        )
                    }
                }

                state.activeBundle?.let { bundle ->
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

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KineticSegmentedToggle(
                        options = listOf("Checklist", "Node map"),
                        selectedIndex = if (state.viewMode == PlanViewMode.LIST) 0 else 1,
                        onSelected = { idx ->
                            viewModel.setViewMode(if (idx == 0) PlanViewMode.LIST else PlanViewMode.MAP)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    KineticTactileButton(
                        label = "Auto-split",
                        primary = false,
                        onClick = { viewModel.applyQuickSplit() }
                    )
                }
            }

            // Body: Scannable Checklist (default) OR Zoomable Node Map
            val bundle = state.activeBundle
            if (bundle != null) {
                when (state.viewMode) {
                    PlanViewMode.LIST -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(bundle.nodes, key = { it.id }) { node ->
                                PlanChecklistRow(
                                    node = node,
                                    dateFormatter = dateFormatter,
                                    onComplete = { viewModel.completeNode(node.id) },
                                    onFocus = { onLaunchFocus(node.id, node.estimatedMinutes) }
                                )
                            }
                        }
                    }

                    PlanViewMode.MAP -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(bottom = 72.dp)
                        ) {
                            ConstellationMapCanvas(
                                nodes = bundle.nodes,
                                selectedNodeId = state.selectedNode?.id,
                                activePulses = state.activePulses,
                                onNodeTapped = { viewModel.selectNode(it) },
                                onPulsesExpired = { viewModel.expirePulses(it) }
                            )
                        }
                    }
                }
            }
        }

        // Subtle feedback toast
        AnimatedVisibility(
            visible = state.statusBanner != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 152.dp, start = 20.dp, end = 20.dp)
        ) {
            state.statusBanner?.let { msg ->
                BlueprintPanel(
                    backgroundColor = KineticColors.ElevatedGlass,
                    borderColor = KineticColors.CyanCompleted.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = KineticColors.TextPrimary
                    )
                }
            }
        }

        // Map Node Detail Sheet
        AnimatedVisibility(
            visible = state.viewMode == PlanViewMode.MAP && state.selectedNode != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 88.dp)
        ) {
            state.selectedNode?.let { node ->
                BlueprintPanel(backgroundColor = KineticColors.ElevatedGlass) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KineticTelemetryTag(
                                text = if (node.nodeType == NodeType.MILESTONE) "Milestone" else "Session",
                                accentColor = if (node.status == NodeStatus.COMPLETED) {
                                    KineticColors.CyanCompleted
                                } else {
                                    KineticColors.AmberPrimary
                                }
                            )
                            Text(
                                text = buildString {
                                    append("${node.estimatedMinutes} min")
                                    node.scheduledDate?.let { append(" · ${it.format(dateFormatter)}") }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = node.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = KineticColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = node.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KineticColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (node.status != NodeStatus.LOCKED) {
                                KineticTactileButton(
                                    label = "Start focus",
                                    primary = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onLaunchFocus(node.id, node.estimatedMinutes) }
                                )
                            }
                            if (node.status == NodeStatus.UNLOCKED) {
                                KineticTactileButton(
                                    label = "Mark done",
                                    primary = false,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.completeSelectedNode() }
                                )
                            }
                            KineticTactileButton(
                                label = "Close",
                                primary = false,
                                onClick = { viewModel.selectNode(null) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanChecklistRow(
    node: MilestoneNode,
    dateFormatter: DateTimeFormatter,
    onComplete: () -> Unit,
    onFocus: () -> Unit
) {
    val isMilestone = node.nodeType == NodeType.MILESTONE
    val isCompleted = node.status == NodeStatus.COMPLETED
    val isLocked = node.status == NodeStatus.LOCKED

    BlueprintPanel(
        backgroundColor = if (isMilestone && !isLocked) {
            KineticColors.ElevatedGlass
        } else {
            KineticColors.CharcoalSurface
        },
        borderColor = when {
            node.status == NodeStatus.UNLOCKED && isMilestone -> KineticColors.AmberPrimary.copy(alpha = 0.55f)
            isCompleted -> KineticColors.CyanCompleted.copy(alpha = 0.35f)
            else -> KineticColors.BlueprintBorder
        },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Clear Status Indicator / 1-tap Checkbox
            when (node.status) {
                NodeStatus.COMPLETED -> {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(KineticColors.CyanCompleted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = KineticColors.Obsidian,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                NodeStatus.UNLOCKED -> {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .border(
                                width = 1.8.dp,
                                color = if (isMilestone) KineticColors.AmberPrimary else KineticColors.TextSecondary,
                                shape = CircleShape
                            )
                            .clickable(onClick = onComplete)
                    )
                }

                NodeStatus.LOCKED -> {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(KineticColors.SlateLockedFill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = KineticColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = node.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            isCompleted -> KineticColors.TextSecondary
                            isLocked -> KineticColors.TextMuted
                            else -> KineticColors.TextPrimary
                        },
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isMilestone) {
                        KineticTelemetryTag(
                            text = "Milestone",
                            accentColor = if (isCompleted) KineticColors.CyanCompleted else KineticColors.AmberPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = buildString {
                        append("${node.estimatedMinutes} min")
                        node.scheduledDate?.let { append(" · ${it.format(dateFormatter)}") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = KineticColors.TextMuted
                )
            }

            if (node.status == NodeStatus.UNLOCKED) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(KineticColors.PrimaryIvory)
                        .clickable(onClick = onFocus),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Focus on task",
                        tint = KineticColors.Obsidian,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
