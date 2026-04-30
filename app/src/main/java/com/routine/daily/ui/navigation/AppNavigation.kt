package com.routine.daily.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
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
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.routine.daily.R
import com.routine.daily.ui.editor.EditorScreen
import com.routine.daily.ui.settings.SettingsScreen
import com.routine.daily.ui.stats.StatsScreen
import com.routine.daily.ui.today.TodayScreen

enum class Screen(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
) {
    TODAY("today", R.string.tab_today, Icons.Default.CheckCircle),
    EDITOR("editor", R.string.tab_editor, Icons.Default.Edit),
    STATS("stats", R.string.tab_stats, Icons.Default.BarChart),
    SETTINGS("settings", R.string.tab_settings, Icons.Default.Settings),
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                Screen.entries.forEach { screen ->
                    val label = stringResource(screen.labelRes)
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = label) },
                        label = { Text(label) },
                        selected = currentDestination?.hierarchy?.any {
                            it.route == screen.route
                        } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.TODAY.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Screen.TODAY.route) { TodayScreen() }
            composable(Screen.EDITOR.route) { EditorScreen() }
            composable(Screen.STATS.route) { StatsScreen() }
            composable(Screen.SETTINGS.route) { SettingsScreen() }
        }
    }
}
