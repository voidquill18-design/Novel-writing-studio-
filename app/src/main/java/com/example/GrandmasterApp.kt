package com.example

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.PrimaryDestinations
import com.example.ui.navigation.StudioRoutes
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthorScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IntelligenceScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProductivityScreen
import com.example.ui.screens.ReferenceScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.screens.StoryVaultScreen
import com.example.ui.screens.WritingScreen
import com.example.ui.theme.GrandmasterTheme
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.AuthorViewModel
import com.example.ui.viewmodel.BackupViewModel
import com.example.ui.viewmodel.EditorViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.IntelligenceViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.StoryVaultViewModel

@Composable
fun GrandmasterApp(container: AppContainer) {
    val context = LocalContext.current
    val settings by container.preferences.settings.collectAsStateWithLifecycle(
        initialValue = com.example.data.prefs.StudioSettings()
    )

    val homeVm = remember { HomeViewModel(container) }
    val libraryVm = remember { LibraryViewModel(container, context.applicationContext) }
    val editorVm = remember { EditorViewModel(container) }
    val vaultVm = remember { StoryVaultViewModel(container) }
    val intelVm = remember { IntelligenceViewModel(container) }
    val authorVm = remember { AuthorViewModel(container) }
    val backupVm = remember { BackupViewModel(container) }
    val aiVm = remember { AiViewModel(container) }

    GrandmasterTheme(darkTheme = settings.darkTheme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: StudioRoutes.HOME
        val primaryRoutes = remember { PrimaryDestinations.map { it.route }.toSet() }
        val showChrome = currentRoute in primaryRoutes

        fun navigatePrimary(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            PrimaryDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigatePrimary(dest.route) },
                                    icon = {
                                        Icon(
                                            if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showChrome && useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            PrimaryDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigatePrimary(dest.route) },
                                    icon = {
                                        Icon(
                                            if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) }
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = StudioRoutes.HOME,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(StudioRoutes.HOME) {
                            HomeScreen(
                                viewModel = homeVm,
                                onNavigateLibrary = { navigatePrimary(StudioRoutes.LIBRARY) },
                                onNavigateWriting = { navigatePrimary(StudioRoutes.WRITING) },
                                onNavigateVault = { navigatePrimary(StudioRoutes.VAULT) },
                                onNavigateIntelligence = { navController.navigate(StudioRoutes.INTELLIGENCE) },
                                onNavigateProductivity = { navController.navigate(StudioRoutes.PRODUCTIVITY) },
                                onNavigateBackup = { navController.navigate(StudioRoutes.BACKUP) },
                                onNavigateAi = { navController.navigate(StudioRoutes.AI_STUDIO) }
                            )
                        }
                        composable(StudioRoutes.LIBRARY) {
                            LibraryScreen(
                                viewModel = libraryVm,
                                onOpenEditor = { navigatePrimary(StudioRoutes.WRITING) }
                            )
                        }
                        composable(StudioRoutes.WRITING) {
                            WritingScreen(
                                viewModel = editorVm,
                                onNavigateLibrary = { navigatePrimary(StudioRoutes.LIBRARY) }
                            )
                        }
                        composable(StudioRoutes.VAULT) {
                            StoryVaultScreen(
                                viewModel = vaultVm,
                                onNavigateLibrary = { navigatePrimary(StudioRoutes.LIBRARY) }
                            )
                        }
                        composable(StudioRoutes.AUTHOR) {
                            AuthorScreen(
                                viewModel = authorVm,
                                onNavigateIntelligence = { navController.navigate(StudioRoutes.INTELLIGENCE) },
                                onNavigateProductivity = { navController.navigate(StudioRoutes.PRODUCTIVITY) },
                                onNavigateReference = { navController.navigate(StudioRoutes.REFERENCE) },
                                onNavigateResearch = { navController.navigate(StudioRoutes.RESEARCH) },
                                onNavigateAi = { navController.navigate(StudioRoutes.AI_STUDIO) },
                                onNavigateBackup = { navController.navigate(StudioRoutes.BACKUP) }
                            )
                        }
                        composable(StudioRoutes.INTELLIGENCE) {
                            IntelligenceScreen(viewModel = intelVm, onBack = { navController.popBackStack() })
                        }
                        composable(StudioRoutes.PRODUCTIVITY) {
                            ProductivityScreen(viewModel = authorVm, onBack = { navController.popBackStack() })
                        }
                        composable(StudioRoutes.REFERENCE) {
                            ReferenceScreen(viewModel = authorVm, onBack = { navController.popBackStack() })
                        }
                        composable(StudioRoutes.RESEARCH) {
                            ResearchScreen(viewModel = authorVm, onBack = { navController.popBackStack() })
                        }
                        composable(StudioRoutes.AI_STUDIO) {
                            AiStudioScreen(viewModel = aiVm, onBack = { navController.popBackStack() })
                        }
                        composable(StudioRoutes.BACKUP) {
                            BackupScreen(viewModel = backupVm, onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
