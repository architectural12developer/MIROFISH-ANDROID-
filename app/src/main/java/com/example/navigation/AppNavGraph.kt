package com.example.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.MiroFishRepository
import com.example.presentation.dashboard.DashboardScreen
import com.example.presentation.projects.ProjectsScreen
import com.example.presentation.projects.ImportDocumentScreen
import com.example.presentation.graph.GraphScreen
import com.example.presentation.agents.AgentsScreen
import com.example.presentation.simulation.SimulationScreen
import com.example.presentation.reports.ReportsScreen
import com.example.presentation.settings.SettingsScreen

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Inicio", Icons.Default.Home)
    object Projects : Screen("projects", "Proyectos", Icons.Default.Folder)
    object Graph : Screen("graph", "Grafo", Icons.Default.Hub)
    object Agents : Screen("agents", "Agentes", Icons.Default.People)
    object Simulation : Screen("simulation", "Simulación", Icons.Default.PlayArrow)
    object Reports : Screen("reports", "Informes", Icons.Default.Assessment)
    object Settings : Screen("settings", "Servidor", Icons.Default.Settings)
    object ImportDoc : Screen("import_doc", "Importar", Icons.Default.UploadFile)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavGraph(
    database: AppDatabase,
    preferencesManager: PreferencesManager,
    repository: MiroFishRepository
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavItems = listOf(
        Screen.Dashboard,
        Screen.Projects,
        Screen.Graph,
        Screen.Agents,
        Screen.Simulation,
        Screen.Reports,
        Screen.Settings
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "MIROFISH AI") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.primary
                ),
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Configuración")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ) {
                bottomNavItems.forEach { screen ->
                    val selected = currentRoute == screen.route
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = selected,
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    repository = repository,
                    onNavigateToProjects = { navController.navigate(Screen.Projects.route) },
                    onNavigateToSimulation = { navController.navigate(Screen.Simulation.route) },
                    onNavigateToGraph = { navController.navigate(Screen.Graph.route) },
                    onNavigateToReports = { navController.navigate(Screen.Reports.route) }
                )
            }
            composable(Screen.Projects.route) {
                ProjectsScreen(
                    repository = repository,
                    onNavigateToImport = { navController.navigate(Screen.ImportDoc.route) },
                    onNavigateToSimulation = { navController.navigate(Screen.Simulation.route) }
                )
            }
            composable(Screen.ImportDoc.route) {
                ImportDocumentScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Graph.route) {
                GraphScreen(repository = repository)
            }
            composable(Screen.Agents.route) {
                AgentsScreen(repository = repository)
            }
            composable(Screen.Simulation.route) {
                SimulationScreen(repository = repository)
            }
            composable(Screen.Reports.route) {
                ReportsScreen(repository = repository)
            }
            composable(Screen.Settings.route) {
                SettingsScreen(preferencesManager = preferencesManager, repository = repository)
            }
        }
    }
}
