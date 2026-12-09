package com.kinetic.app.ui.screens.analytics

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kinetic.app.ui.components.ActivityHeatmapCanvas
import com.kinetic.app.ui.components.PeakProductivityChartCanvas
import com.kinetic.app.ui.components.VelocityTachometerCanvas
import com.kinetic.app.ui.theme.BlueprintGridBackdrop
import com.kinetic.app.ui.theme.BlueprintPanel
import com.kinetic.app.ui.theme.KineticColors
import com.kinetic.app.ui.theme.KineticTelemetryTag

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel) {
    val snapshot by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        BlueprintGridBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "LOCAL TELEMETRY // 100% DETERMINISTIC",
                        style = MaterialTheme.typography.labelMedium,
                        color = KineticColors.CyanCompleted
                    )
                    Text(
                        text = "Analytics Bento",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KineticColors.TextPrimary
                    )
                }
            }

            // Bento Row 1: Two high-contrast KPI tiles
            item {
                val totalHours = snapshot.totalFocusMinutesAllTime / 60f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BlueprintPanel(modifier = Modifier.weight(1f)) {
                        Column {
                            Text(
                                text = "TOTAL DEEP FOCUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = String.format("%.1f HRS", totalHours),
                                style = MaterialTheme.typography.displayMedium,
                                color = KineticColors.AmberBright
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${snapshot.totalSessionsCount} SESSIONS · AVG ${snapshot.averageSessionMinutes}M",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextSecondary
                            )
                        }
                    }

                    BlueprintPanel(
                        modifier = Modifier.weight(1f),
                        accentReticleColor = KineticColors.CyanCompleted
                    ) {
                        Column {
                            Text(
                                text = "PEAK CIRCADIAN HOUR",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = String.format("%02d:00", snapshot.peakHour),
                                style = MaterialTheme.typography.displayMedium,
                                color = KineticColors.CyanCompleted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "LOCAL TIMESTAMP MODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Bento Tile 2: GitHub-style Activity Heatmap
            item {
                BlueprintPanel(
                    borderColor = KineticColors.EmeraldCompleted.copy(alpha = 0.45f),
                    accentReticleColor = KineticColors.CyanCompleted
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "DAILY INTENSITY HEATMAP",
                                style = MaterialTheme.typography.labelLarge,
                                color = KineticColors.TextPrimary
                            )
                            KineticTelemetryTag(
                                text = "112 DAYS",
                                accentColor = KineticColors.CyanCompleted
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        ActivityHeatmapCanvas(cells = snapshot.heatmapCells)
                    }
                }
            }

            // Bento Tile 3: Peak Productivity Hour Distribution Chart
            item {
                BlueprintPanel(
                    borderColor = KineticColors.AmberPrimary.copy(alpha = 0.45f)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "24H PRODUCTIVITY SPECTRUM",
                                style = MaterialTheme.typography.labelLarge,
                                color = KineticColors.TextPrimary
                            )
                            KineticTelemetryTag(
                                text = "PEAK ${String.format("%02d:00", snapshot.peakHour)}",
                                accentColor = KineticColors.AmberPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        PeakProductivityChartCanvas(
                            buckets = snapshot.hourlyBuckets,
                            peakHour = snapshot.peakHour
                        )
                    }
                }
            }

            // Bento Tile 4: Plan Completion Velocity vs. Target Deadline Gauge
            snapshot.velocityMetrics?.let { velocity ->
                item {
                    BlueprintPanel(
                        borderColor = KineticColors.BlueprintBorder
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "VELOCITY VS. DEADLINE GAUGE",
                                style = MaterialTheme.typography.labelLarge,
                                color = KineticColors.TextPrimary
                            )
                            Text(
                                text = "${velocity.planTitle} · ${velocity.remainingMinutes}M REMAINING",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            VelocityTachometerCanvas(metrics = velocity)
                        }
                    }
                }
            }
        }
    }
}
