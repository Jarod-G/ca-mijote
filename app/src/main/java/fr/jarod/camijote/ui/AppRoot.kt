package fr.jarod.camijote.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import fr.jarod.camijote.R
import fr.jarod.camijote.ui.dishes.DishesRoute
import fr.jarod.camijote.ui.onboarding.OnboardingRoute
import fr.jarod.camijote.ui.planning.PlanningRoute
import fr.jarod.camijote.ui.settings.SettingsRoute
import fr.jarod.camijote.ui.theme.CaMijoteTheme

private enum class Destination(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
) {
    PLANNING("planning", R.string.nav_planning, Icons.Default.CalendarMonth),
    DISHES("dishes", R.string.nav_dishes, Icons.Default.Restaurant),
    SETTINGS("settings", R.string.nav_settings, Icons.Default.Settings),
}

@Composable
fun AppRoot(viewModel: AppViewModel = hiltViewModel()) {
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()
    val dynamicColors by viewModel.dynamicColors.collectAsStateWithLifecycle()
    CaMijoteTheme(dynamicColor = dynamicColors) {
        when (onboardingDone) {
            null -> Unit
            false -> OnboardingRoute()
            true -> MainScaffold()
        }
    }
}

@Composable
private fun MainScaffold() {
    val navController = rememberNavController()
    Scaffold(bottomBar = { BottomBar(navController) }) { padding ->
        NavHost(navController, startDestination = Destination.PLANNING.route, modifier = Modifier.padding(padding)) {
            composable(Destination.PLANNING.route) { PlanningRoute() }
            composable(Destination.DISHES.route) { DishesRoute() }
            composable(Destination.SETTINGS.route) { SettingsRoute() }
        }
    }
}

@Composable
private fun BottomBar(navController: NavHostController) {
    val backStack by navController.currentBackStackEntryAsState()
    NavigationBar {
        Destination.entries.forEach { destination ->
            NavigationBarItem(
                selected = backStack?.destination?.hierarchy?.any { it.route == destination.route } == true,
                onClick = { navController.navigateTo(destination) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
            )
        }
    }
}

private fun NavHostController.navigateTo(destination: Destination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
