package com.isaacthevibecoder.focusdiscipline.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.isaacthevibecoder.focusdiscipline.ui.planner.PlannerRoute
import com.isaacthevibecoder.focusdiscipline.ui.review.ReviewRoute
import com.isaacthevibecoder.focusdiscipline.ui.screens.FocusScreen
import com.isaacthevibecoder.focusdiscipline.ui.screens.HomeScreen
import com.isaacthevibecoder.focusdiscipline.ui.screens.ProfileScreen
import com.isaacthevibecoder.focusdiscipline.ui.screens.ProgressScreen
import com.isaacthevibecoder.focusdiscipline.ui.theme.Dimens

/** The daily review opens on top of Home, so the five tabs stay as they are. */
private const val REVIEW_ROUTE = "review"

@Composable
fun FdxApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Destination.HOME.route

    fun closeReview() {
        // Checked first, so a double tap cannot close Home as well.
        if (navController.currentDestination?.route == REVIEW_ROUTE) navController.popBackStack()
    }

    fun open(destination: Destination) {
        // Leave the review before changing tabs, so no tab comes back to it by surprise.
        if (navController.currentDestination?.route == REVIEW_ROUTE) {
            closeReview()
            if (destination == Destination.HOME) return
        }
        navController.navigate(destination.route) {
            // Keep Back predictable: it always returns to Home first.
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val tabRoute = if (currentRoute == REVIEW_ROUTE) Destination.HOME.route else currentRoute

    Scaffold(bottomBar = { BottomBar(tabRoute, ::open) }) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destination.HOME.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            Destination.entries.forEach { destination ->
                composable(destination.route) {
                    when (destination) {
                        Destination.HOME -> HomeScreen(
                            onOpenPlanner = { open(Destination.PLANNER) },
                            onOpenReview = {
                                navController.navigate(REVIEW_ROUTE) { launchSingleTop = true }
                            },
                        )
                        Destination.PLANNER -> PlannerRoute()
                        Destination.FOCUS -> FocusScreen()
                        Destination.PROGRESS -> ProgressScreen()
                        Destination.PROFILE -> ProfileScreen()
                    }
                }
            }
            composable(REVIEW_ROUTE) { ReviewRoute(onClose = ::closeReview) }
        }
    }
}

/** Flat bar with a crimson line over the current tab. */
@Composable
private fun BottomBar(currentRoute: String, onOpen: (Destination) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainer) {
        Column {
            HorizontalDivider(color = colors.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(Dimens.bottomBar)
                    .selectableGroup(),
            ) {
                Destination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    val tint = if (selected) colors.primary else colors.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = selected,
                                role = Role.Tab,
                                onClick = { onOpen(destination) },
                            )
                            .testTag("tab_${destination.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top,
                    ) {
                        Box(
                            Modifier
                                .width(32.dp)
                                .height(3.dp)
                                .background(if (selected) colors.tertiary else Color.Transparent),
                        )
                        Spacer(Modifier.height(9.dp))
                        Icon(
                            painter = painterResource(destination.icon),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(Dimens.icon),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(destination.label),
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
