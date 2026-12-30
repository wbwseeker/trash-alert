package app.trashalert.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.trashalert.R

private object Routes {
    const val UPCOMING = "upcoming"
    const val TYPES = "types"
    const val SETTINGS = "settings"
    const val ADD_DATE = "addDate"
    const val EDIT_DATE = "editDate/{dateId}"
    const val ADD_TYPE = "addType"
    const val EDIT_TYPE = "editType/{typeId}"

    fun editDate(dateId: String) = "editDate/$dateId"
    fun editType(typeId: String) = "editType/$typeId"
}

private data class TopLevelDestination(val route: String, val labelRes: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.UPCOMING, R.string.nav_upcoming, Icons.Filled.CalendarMonth),
    TopLevelDestination(Routes.TYPES, R.string.nav_types, Icons.Filled.Category),
    TopLevelDestination(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings),
)

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val viewModel: PickupViewModel = viewModel()

    Scaffold(
        bottomBar = {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = backStackEntry?.destination
            NavigationBar {
                topLevelDestinations.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(stringResourceCompat(destination.labelRes)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.UPCOMING,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.UPCOMING) {
                UpcomingListScreen(
                    viewModel = viewModel,
                    onAddDate = { navController.navigate(Routes.ADD_DATE) },
                    onEditDate = { dateId -> navController.navigate(Routes.editDate(dateId)) },
                )
            }
            composable(Routes.ADD_DATE) {
                AddEditDateScreen(
                    viewModel = viewModel,
                    dateId = null,
                    onDone = { navController.popBackStack() },
                )
            }
            composable(Routes.EDIT_DATE) { backStackEntry ->
                val dateId = backStackEntry.arguments?.getString("dateId")
                AddEditDateScreen(
                    viewModel = viewModel,
                    dateId = dateId,
                    onDone = { navController.popBackStack() },
                )
            }
            composable(Routes.TYPES) {
                ManageTypesScreen(
                    viewModel = viewModel,
                    onAddType = { navController.navigate(Routes.ADD_TYPE) },
                    onEditType = { typeId -> navController.navigate(Routes.editType(typeId)) },
                )
            }
            composable(Routes.ADD_TYPE) {
                AddEditTypeScreen(
                    viewModel = viewModel,
                    typeId = null,
                    onDone = { navController.popBackStack() },
                )
            }
            composable(Routes.EDIT_TYPE) { backStackEntry ->
                val typeId = backStackEntry.arguments?.getString("typeId")
                AddEditTypeScreen(
                    viewModel = viewModel,
                    typeId = typeId,
                    onDone = { navController.popBackStack() },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun stringResourceCompat(id: Int): String = androidx.compose.ui.res.stringResource(id)
