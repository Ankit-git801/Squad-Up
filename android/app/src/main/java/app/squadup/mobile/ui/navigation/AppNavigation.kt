package app.squadup.mobile.ui.navigation

import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.datastore.UserPreferences
import app.squadup.mobile.data.security.BiometricAuthManager
import app.squadup.mobile.ui.components.NeoTopBar
import app.squadup.mobile.ui.screens.ai.AiConciergeScreen
import app.squadup.mobile.ui.screens.ai.AiConciergeViewModel
import app.squadup.mobile.ui.screens.auth.LockScreen
import app.squadup.mobile.ui.screens.auth.LoginScreen
import app.squadup.mobile.ui.screens.auth.RegisterScreen
import app.squadup.mobile.ui.screens.dashboard.DashboardScreen
import app.squadup.mobile.ui.screens.inbox.InboxScreen
import app.squadup.mobile.ui.screens.profile.ProfileScreen
import app.squadup.mobile.ui.screens.projects.NewProjectScreen
import app.squadup.mobile.ui.screens.projects.ProjectDetailScreen
import app.squadup.mobile.ui.screens.projects.ProjectsFeedScreen
import app.squadup.mobile.ui.screens.projects.ProjectsViewModel
import app.squadup.mobile.ui.screens.projects.QrScannerScreen
import app.squadup.mobile.ui.screens.squadspace.SquadSpaceScreen
import app.squadup.mobile.ui.screens.squadspace.SquadSpaceViewModel
import app.squadup.mobile.ui.screens.teams.MyTeamsScreen

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val LOCK = "lock"
    const val DASHBOARD = "dashboard"
    const val PROJECTS = "projects"
    const val NEW_PROJECT = "new_project"
    const val PROJECT_DETAIL = "project_detail/{id}"
    const val QR_SCAN = "qr_scan"
    const val TEAMS = "teams"
    const val AI = "ai"
    const val SQUADSPACE = "squadspace"
    const val INBOX = "inbox"
    const val PROFILE = "profile"
}

@Composable
fun AppNavigation(
    apiService: ApiService,
    userPreferences: UserPreferences,
    biometricAuthManager: BiometricAuthManager,
    navController: NavHostController = rememberNavController()
) {
    val token by userPreferences.tokenFlow.collectAsState(initial = null)
    val biometricEnabled by userPreferences.biometricEnabledFlow.collectAsState(initial = false)

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val isAuthScreen = currentRoute in listOf(Routes.LOGIN, Routes.REGISTER, Routes.LOCK)

    val startDestination = when {
        token.isNullOrEmpty() -> Routes.LOGIN
        biometricEnabled -> Routes.LOCK
        else -> Routes.DASHBOARD
    }

    Scaffold(
        topBar = {
            if (!isAuthScreen) {
                NeoTopBar(
                    title = currentRoute?.substringBefore("/") ?: "SquadUp",
                    unreadCount = 2,
                    onNavigateDashboard = { navController.navigate(Routes.DASHBOARD) },
                    onNavigateSquadSpace = { navController.navigate(Routes.SQUADSPACE) },
                    onNavigateAi = { navController.navigate(Routes.AI) },
                    onNavigateInbox = { navController.navigate(Routes.INBOX) },
                    onNavigateProfile = { navController.navigate(Routes.PROFILE) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.LOGIN) {
                LoginScreen(
                    onLoginSuccess = { navController.navigate(Routes.DASHBOARD) { popUpTo(0) } },
                    onNavigateToRegister = { navController.navigate(Routes.REGISTER) }
                )
            }

            composable(Routes.REGISTER) {
                RegisterScreen(
                    apiService = apiService,
                    userPreferences = userPreferences,
                    onRegisterSuccess = { navController.navigate(Routes.DASHBOARD) { popUpTo(0) } },
                    onNavigateToLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(Routes.LOCK) {
                LockScreen(
                    biometricAuthManager = biometricAuthManager,
                    onUnlocked = { navController.navigate(Routes.DASHBOARD) { popUpTo(0) } }
                )
            }

            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    apiService = apiService,
                    onNavigateProjects = { navController.navigate(Routes.PROJECTS) },
                    onNavigateTeams = { navController.navigate(Routes.TEAMS) },
                    onNavigateAi = { navController.navigate(Routes.AI) }
                )
            }

            composable(Routes.PROJECTS) {
                val vm: ProjectsViewModel = hiltViewModel()
                ProjectsFeedScreen(
                    viewModel = vm,
                    onProjectClick = { id -> navController.navigate("project_detail/$id") },
                    onNewProjectClick = { navController.navigate(Routes.NEW_PROJECT) },
                    onQrScanClick = { navController.navigate(Routes.QR_SCAN) }
                )
            }

            composable(Routes.NEW_PROJECT) {
                val vm: ProjectsViewModel = hiltViewModel()
                NewProjectScreen(
                    viewModel = vm,
                    onProjectCreated = { id -> navController.navigate("project_detail/$id") { popUpTo(Routes.PROJECTS) } }
                )
            }

            composable(
                route = Routes.PROJECT_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id").orEmpty()
                val vm: ProjectsViewModel = hiltViewModel()
                ProjectDetailScreen(
                    projectId = id,
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "join/{code}",
                deepLinks = listOf(navDeepLink { uriPattern = "squadup://join/{code}" }),
                arguments = listOf(navArgument("code") { type = NavType.StringType })
            ) { backStackEntry ->
                val code = backStackEntry.arguments?.getString("code").orEmpty()
                val vm: ProjectsViewModel = hiltViewModel()
                LaunchedEffect(code) {
                    vm.joinByCode(code) { _, _ ->
                        navController.navigate(Routes.PROJECTS)
                    }
                }
            }

            composable(Routes.QR_SCAN) {
                val vm: ProjectsViewModel = hiltViewModel()
                QrScannerScreen(
                    viewModel = vm,
                    onScannedSuccess = { navController.navigate(Routes.PROJECTS) }
                )
            }

            composable(Routes.TEAMS) {
                MyTeamsScreen(
                    apiService = apiService,
                    onNavigateToWorkspace = { navController.navigate(Routes.SQUADSPACE) }
                )
            }

            composable(Routes.AI) {
                val vm: AiConciergeViewModel = hiltViewModel()
                AiConciergeScreen(viewModel = vm)
            }

            composable(Routes.SQUADSPACE) {
                val vm: SquadSpaceViewModel = hiltViewModel()
                SquadSpaceScreen(viewModel = vm)
            }

            composable(Routes.INBOX) {
                InboxScreen(apiService = apiService)
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    apiService = apiService,
                    userPreferences = userPreferences,
                    onSignOut = { navController.navigate(Routes.LOGIN) { popUpTo(0) } }
                )
            }
        }
    }
}
