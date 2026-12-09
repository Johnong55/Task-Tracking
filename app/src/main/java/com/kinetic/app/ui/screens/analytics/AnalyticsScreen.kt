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

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel) {
    val snapshot by viewModel.uiState.collectAsStateWithLifecycle()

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
                        text = "Offline statistics",
                        style = MaterialTheme.typography.labelMedium,
                        color = KineticColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Stats",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KineticColors.TextPrimary
                    )
                }
            }

            // Two Clean Summary Metrics
            item {
                val totalHours = snapshot.totalFocusMinutesAllTime / 60f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BlueprintPanel(modifier = Modifier.weight(1f)) {
                        Column {
                            Text(
                                text = "Total focus",
                                style = MaterialTheme.typography.labelMedium,
                                color = KineticColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = String.format("%.1f h", totalHours),
                                style = MaterialTheme.typography.displayMedium,
                                color = KineticColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${snapshot.totalSessionsCount} sessions · ${snapshot.averageSessionMinutes}m avg",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextMuted
                            )
                        }
                    }

                    BlueprintPanel(modifier = Modifier.weight(1f)) {
                        Column {
                            Text(
                                text = "Peak hour",
                                style = MaterialTheme.typography.labelMedium,
                                color = KineticColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = String.format("%02d:00", snapshot.peakHour),
                                style = MaterialTheme.typography.displayMedium,
                                color = KineticColors.AmberPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Most focused hour",
                                style = MaterialTheme.typography.labelSmall,
                                color = KineticColors.TextMuted
                            )
                        }
                    }
                }
            }

            // Pace vs. Deadline
            snapshot.velocityMetrics?.let { velocity ->
                item {
                    BlueprintPanel {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Pace vs. deadline",
                                style = MaterialTheme.typography.labelMedium,
                                color = KineticColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            VelocityTachometerCanvas(metrics = velocity)
                        }
                    }
                }
            }

            // Activity Heatmap
            item {
                BlueprintPanel {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Daily activity",
                            style = MaterialTheme.typography.titleMedium,
                            color = KineticColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ActivityHeatmapCanvas(cells = snapshot.heatmapCells)
                    }
                }
            }

            // 24-Hour Distribution
            item {
                BlueprintPanel {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Focus by hour of day",
                            style = MaterialTheme.typography.titleMedium,
                            color = KineticColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        PeakProductivityChartCanvas(
                            buckets = snapshot.hourlyBuckets,
                            peakHour = snapshot.peakHour
                        )
                    }
                }
            }
        }
    }
}
