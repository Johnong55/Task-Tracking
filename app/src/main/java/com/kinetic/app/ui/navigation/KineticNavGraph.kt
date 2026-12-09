package com.kinetic.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
    val glyph: String
) {
    HOME("home", "HOME", "◉"),
    ROADMAP("roadmap", "MAP", "◈"),
    FOCUS("focus", "FOCUS", "▶"),
    ANALYTICS("analytics", "STATS", "▤"),
    RELICS("relics", "RELICS", "◆")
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
        factory = kineticViewModelFactory { HomeViewModel(container.repository) }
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

    // Handle 1-tap Glance Widget deep links into Focus Mode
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

        // Floating Glassmorphic Blueprint Dock Navigation
        if (currentRoute != ROUTE_BUILDER) {
            KineticFloatingNavDock(
                currentRoute = currentRoute,
                onSelectTab = { tab ->
                    container.haptics.rotaryTick(isMajorDetent = false)
                    navigateToTab(tab.route)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun KineticFloatingNavDock(
    currentRoute: String?,
    onSelectTab: (KineticTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        KineticColors.ElevatedGlass.copy(alpha = 0.96f),
                        KineticColors.Obsidian.copy(alpha = 0.98f)
                    )
                )
            )
            .border(1.dp, KineticColors.BlueprintBorder, shape)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        KineticTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            val accent = if (tab == KineticTab.FOCUS) KineticColors.AmberPrimary else KineticColors.CyanCompleted
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) accent.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tab.glyph,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) accent else KineticColors.TextMuted
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) KineticColors.TextPrimary else KineticColors.TextMuted
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(if (selected) 18.dp else 0.dp)
                        .height(2.dp)
                        .background(if (selected) accent else androidx.compose.ui.graphics.Color.Transparent)
                )
            }
        }
    }
}
