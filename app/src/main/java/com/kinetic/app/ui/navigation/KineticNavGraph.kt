package com.kinetic.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kinetic.app.di.KineticAppContainer
import com.kinetic.app.di.kineticViewModelFactory
import com.kinetic.app.ui.screens.analytics.AnalyticsScreen
import com.kinetic.app.ui.screens.analytics.AnalyticsViewModel
import com.kinetic.app.ui.screens.builder.PlanBuilderScreen
import com.kinetic.app.ui.screens.builder.PlanBuilderViewModel
import com.kinetic.app.ui.screens.focus.FocusScreen
import com.kinetic.app.ui.screens.focus.FocusViewModel
import com.kinetic.app.ui.screens.home.HomeScreen
import com.kinetic.app.ui.screens.home.HomeViewModel
import com.kinetic.app.ui.screens.relics.RelicVaultScreen
import com.kinetic.app.ui.screens.relics.RelicVaultViewModel
import com.kinetic.app.ui.screens.roadmap.RoadmapScreen
import com.kinetic.app.ui.screens.roadmap.RoadmapViewModel
import com.kinetic.app.ui.theme.KineticColors

enum class KineticTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Today", Icons.Rounded.CheckCircleOutline),
    ROADMAP("roadmap", "Plan", Icons.AutoMirrored.Rounded.FormatListBulleted),
    FOCUS("focus", "Focus", Icons.Rounded.Timer),
    ANALYTICS("analytics", "Stats", Icons.Rounded.BarChart),
    RELICS("relics", "Badges", Icons.Rounded.WorkspacePremium)
}

private const val ROUTE_BUILDER = "builder"

data class FocusDeepLinkRequest(
    val token: Long,
    val nodeId: Long?,
    val durationMinutes: Int?
)

@Composable
fun KineticAppRoot(
    container: KineticAppContainer,
    deepLinkRequest: FocusDeepLinkRequest?,
    onDeepLinkConsumed: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val homeViewModel: HomeViewModel = viewModel(
        factory = kineticViewModelFactory {
            HomeViewModel(container.repository, container.haptics, container.soundEngine)
        }
    )
    val roadmapViewModel: RoadmapViewModel = viewModel(
        factory = kineticViewModelFactory {
            RoadmapViewModel(container.repository, container.haptics, container.soundEngine)
        }
    )
    val focusViewModel: FocusViewModel = viewModel(
        factory = kineticViewModelFactory {
            FocusViewModel(container.repository, container.haptics, container.soundEngine)
        }
    )
    val builderViewModel: PlanBuilderViewModel = viewModel(
        factory = kineticViewModelFactory {
            PlanBuilderViewModel(container.repository, container.haptics)
        }
    )
    val analyticsViewModel: AnalyticsViewModel = viewModel(
        factory = kineticViewModelFactory { AnalyticsViewModel(container.repository) }
    )
    val relicVaultViewModel: RelicVaultViewModel = viewModel(
        factory = kineticViewModelFactory {
            RelicVaultViewModel(container.repository, container.tiltSensorMonitor)
        }
    )

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun launchFocusForNode(nodeId: Long?, durationMinutes: Int?) {
        focusViewModel.refreshContext(nodeId = nodeId, requestedMinutes = durationMinutes)
        navigateToTab(KineticTab.FOCUS.route)
    }

    LaunchedEffect(deepLinkRequest?.token) {
        if (deepLinkRequest != null) {
            launchFocusForNode(deepLinkRequest.nodeId, deepLinkRequest.durationMinutes)
            onDeepLinkConsumed()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KineticColors.Obsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        NavHost(
            navController = navController,
            startDestination = KineticTab.HOME.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(KineticTab.HOME.route) {
                HomeScreen(
                    viewModel = homeViewModel,
                    onLaunchFocus = { nodeId, mins -> launchFocusForNode(nodeId, mins) },
                    onOpenRoadmap = { navigateToTab(KineticTab.ROADMAP.route) },
                    onOpenBuilder = { navController.navigate(ROUTE_BUILDER) },
                    onOpenRelics = { navigateToTab(KineticTab.RELICS.route) }
                )
            }
            composable(KineticTab.ROADMAP.route) {
                RoadmapScreen(
                    viewModel = roadmapViewModel,
                    onLaunchFocus = { nodeId, mins -> launchFocusForNode(nodeId, mins) },
                    onOpenBuilder = { navController.navigate(ROUTE_BUILDER) }
                )
            }
            composable(KineticTab.FOCUS.route) {
                FocusScreen(
                    viewModel = focusViewModel,
                    onOpenRelics = { navigateToTab(KineticTab.RELICS.route) },
                    onOpenRoadmap = { navigateToTab(KineticTab.ROADMAP.route) }
                )
            }
            composable(KineticTab.ANALYTICS.route) {
                AnalyticsScreen(viewModel = analyticsViewModel)
            }
            composable(KineticTab.RELICS.route) {
                RelicVaultScreen(viewModel = relicVaultViewModel)
            }
            composable(ROUTE_BUILDER) {
                PlanBuilderScreen(
                    viewModel = builderViewModel,
                    onPlanCreated = { navigateToTab(KineticTab.ROADMAP.route) },
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        // Clean Native Neutral Bottom Navigation Bar
        if (currentRoute != ROUTE_BUILDER) {
            KineticBottomNavBar(
                currentRoute = currentRoute,
                onSelectTab = { tab ->
                    container.haptics.rotaryTick(isMajorDetent = false)
                    navigateToTab(tab.route)
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun KineticBottomNavBar(
    currentRoute: String?,
    onSelectTab: (KineticTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(KineticColors.Obsidian)
    ) {
        HorizontalDivider(color = KineticColors.BlueprintBorder, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            KineticTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val tint = if (selected) KineticColors.PrimaryIvory else KineticColors.TextMuted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint
                    )
                }
            }
        }
    }
}
