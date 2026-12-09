package com.kinetic.app.ui.screens.roadmap

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kinetic.app.domain.model.NodeStatus
import com.kinetic.app.domain.model.NodeType
import com.kinetic.app.ui.components.ConstellationMapCanvas
import com.kinetic.app.ui.theme.BlueprintPanel
import com.kinetic.app.ui.theme.KineticColors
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
    val dateFormatter = DateTimeFormatter.ofPattern("MMM dd")

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(3200L)
            viewModel.clearBanner()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val bundle = state.activeBundle
        if (bundle != null) {
            ConstellationMapCanvas(
                nodes = bundle.nodes,
                selectedNodeId = state.selectedNode?.id,
                activePulses = state.activePulses,
                onNodeTapped = { viewModel.selectNode(it) },
                onPulsesExpired = { viewModel.expirePulses(it) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 76.dp)
            )
        }

        // Top Floating Blueprint HUD Header
        BlueprintPanel(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            borderColor = KineticColors.BlueprintBorder
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SPATIAL CONSTELLATION // PINCH & PAN",
                        style = MaterialTheme.typography.labelSmall,
                        color = KineticColors.AmberPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = bundle?.plan?.title ?: "NO ACTIVE PLAN",
                        style = MaterialTheme.typography.titleMedium,
                        color = KineticColors.TextPrimary,
                        maxLines = 1
                    )
                    if (bundle != null) {
                        Text(
                            text = "${bundle.completedNodesCount}/${bundle.nodes.size} NODES · ${(bundle.progressFraction * 100).toInt()}% ILLUMINATED",
                            style = MaterialTheme.typography.labelSmall,
                            color = KineticColors.CyanCompleted
                        )
                    }
                }
                KineticTactileButton(
                    label = "BUILDER",
                    accentColor = KineticColors.CyanCompleted,
                    onClick = onOpenBuilder
                )
            }
        }

        // Illumination toast banner
        AnimatedVisibility(
            visible = state.statusBanner != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 112.dp, start = 20.dp, end = 20.dp)
        ) {
            state.statusBanner?.let { msg ->
                KineticTelemetryTag(
                    text = msg,
                    accentColor = KineticColors.CyanCompleted
                )
            }
        }

        // Selected Node Blueprint Inspector Sheet
        AnimatedVisibility(
            visible = state.selectedNode != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
        ) {
            state.selectedNode?.let { node ->
                val accent = when (node.status) {
                    NodeStatus.COMPLETED -> KineticColors.CyanCompleted
                    NodeStatus.UNLOCKED -> KineticColors.AmberPrimary
                    NodeStatus.LOCKED -> KineticColors.SlateLocked
                }

                BlueprintPanel(
                    borderColor = accent.copy(alpha = 0.85f),
                    accentReticleColor = accent
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KineticTelemetryTag(
                                    text = if (node.nodeType == NodeType.MILESTONE) "◆ MILESTONE" else "○ SESSION",
                                    accentColor = accent
                                )
                                KineticTelemetryTag(
                                    text = node.status.name,
                                    accentColor = accent
                                )
                            }
                            Text(
                                text = buildString {
                                    append("${node.estimatedMinutes}M")
                                    node.scheduledDate?.let {
                                        append(" · ${it.format(dateFormatter).uppercase()}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (node.status != NodeStatus.LOCKED) {
                                KineticTactileButton(
                                    label = "FOCUS",
                                    leadingGlyph = "▶",
                                    accentColor = KineticColors.AmberPrimary,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onLaunchFocus(node.id, node.estimatedMinutes) }
                                )
                            }
                            if (node.status == NodeStatus.UNLOCKED) {
                                KineticTactileButton(
                                    label = "ILLUMINATE",
                                    leadingGlyph = "⚡",
                                    accentColor = KineticColors.CyanCompleted,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.completeSelectedNode() }
                                )
                            }
                            KineticTactileButton(
                                label = "CLOSE",
                                accentColor = KineticColors.TextMuted,
                                onClick = { viewModel.selectNode(null) }
                            )
                        }
                    }
                }
            }
        }
    }
}
