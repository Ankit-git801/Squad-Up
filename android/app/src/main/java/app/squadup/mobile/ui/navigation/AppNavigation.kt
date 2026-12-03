package app.squadup.mobile.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.squadup.mobile.data.security.BiometricAuthManager
import app.squadup.mobile.ui.components.CenterBox
import app.squadup.mobile.ui.screens.ai.AiConciergeScreen
import app.squadup.mobile.ui.screens.auth.LockScreen
import app.squadup.mobile.ui.screens.auth.LoginScreen
import app.squadup.mobile.ui.screens.auth.RegisterScreen
import app.squadup.mobile.ui.screens.dashboard.DashboardScreen
import app.squadup.mobile.ui.screens.inbox.InboxScreen
import app.squadup.mobile.ui.screens.profile.ProfileScreen
import app.squadup.mobile.ui.screens.projects.JoinByCodeScreen
import app.squadup.mobile.ui.screens.projects.NewProjectScreen
import app.squadup.mobile.ui.screens.projects.ProjectDetailScreen
import app.squadup.mobile.ui.screens.projects.ProjectsFeedScreen
import app.squadup.mobile.ui.screens.projects.QrScannerScreen
import app.squadup.mobile.ui.screens.squadspace.SquadSpaceScreen
import app.squadup.mobile.ui.screens.teams.MyTeamsScreen
import app.squadup.mobile.ui.shell.AppTopBar
import app.squadup.mobile.ui.shell.AppViewModel
import app.squadup.mobile.ui.shell.InboxAction
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoYellow

object Routes {
    const val HOME = "home"
    const val PROJECTS = "projects"
    const val PROJECT_DETAIL = "project/{id}"
    const val NEW_PROJECT = "project_new"
    const val QR_SCAN = "scan"
    const val JOIN = "join/{code}"
    const val TEAMS = "squads"
    const val CHAT = "chat?workspaceId={workspaceId}"
    const val AI = "ai?projectId={projectId}"
    const val INBOX = "inbox"
    const val PROFILE = "profile"

    fun project(id: String) = "project/$id"
    fun chat(workspaceId: String? = null) = if (workspaceId == null) "chat" else "chat?workspaceId=$workspaceId"
    fun ai(projectId: String? = null) = if (projectId == null) "ai" else "ai?projectId=$projectId"
    fun join(code: String) = "join/$code"
}

private data class Tab(val route: String, val pattern: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, Routes.HOME, "Home", Icons.Outlined.Home, Icons.Filled.Home),
    Tab(Routes.PROJECTS, Routes.PROJECTS, "Explore", Icons.Outlined.Search, Icons.Filled.Search),
    Tab(Routes.TEAMS, Routes.TEAMS, "Squads", Icons.Outlined.Groups, Icons.Filled.Groups),
    Tab(Routes.chat(), Routes.CHAT, "Chat", Icons.Outlined.Forum, Icons.Filled.Forum),
    Tab(Routes.ai(), Routes.AI, "AI", Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
)

/**
 * Decides between splash, sign-in, the biometric lock and the main app purely from stored state, so signing
 * out (or a 401 clearing the token) always lands back on sign-in without any manual navigation.
 */
@Composable
fun AppRoot(
    biometricAuthManager: BiometricAuthManager,
    pendingJoinCode: String?,
    onJoinCodeConsumed: () -> Unit,
    appViewModel: AppViewModel = hiltViewModel(),
) {
    val prefs by appViewModel.appPrefs.collectAsStateWithLifecycle()
    val unlocked by appViewModel.unlocked.collectAsStateWithLifecycle()

    val stage = when {
        prefs == null -> Stage.SPLASH
        prefs?.token.isNullOrEmpty() -> Stage.AUTH
        prefs?.biometricEnabled == true && !unlocked -> Stage.LOCKED
        else -> Stage.MAIN
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "stage",
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) { s ->
        when (s) {
            Stage.SPLASH -> Splash()
            Stage.AUTH -> AuthFlow(onSignedIn = appViewModel::onSignedIn)
            Stage.LOCKED -> LockScreen(
                biometricAuthManager = biometricAuthManager,
                onUnlocked = appViewModel::unlock,
                onSignOut = appViewModel::signOut,
            )
            Stage.MAIN -> MainShell(appViewModel, pendingJoinCode, onJoinCodeConsumed)
        }
    }
}

private enum class Stage { SPLASH, AUTH, LOCKED, MAIN }

@Composable
private fun Splash() {
    CenterBox {
        Text("SQUAD-UP", style = MaterialTheme.typography.displaySmall, color = Neo.colors.ink)
    }
}

@Composable
private fun AuthFlow(onSignedIn: () -> Unit) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "login") {
        composable("login") {
            LoginScreen(
                onSignedIn = onSignedIn,
                onNavigateToRegister = { nav.navigate("register") { launchSingleTop = true } },
            )
        }
        composable("register") {
            RegisterScreen(
                onSignedIn = onSignedIn,
                onNavigateToLogin = { if (!nav.popBackStack()) nav.navigate("login") },
            )
        }
    }
}

@Composable
private fun MainShell(appViewModel: AppViewModel, pendingJoinCode: String?, onJoinCodeConsumed: () -> Unit) {
    val nav = rememberNavController()
    val unread by appViewModel.unreadCount.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    DisposableEffect(Unit) {
        appViewModel.startPolling()
        onDispose { appViewModel.stopPolling() }
    }
    LaunchedEffect(route) { if (route == Routes.HOME || route == Routes.INBOX) appViewModel.refreshUnread() }

    LaunchedEffect(pendingJoinCode) {
        if (pendingJoinCode != null) {
            nav.navigate(Routes.join(pendingJoinCode))
            onJoinCodeConsumed()
        }
    }

    val tab = TABS.firstOrNull { it.pattern == route }
    val title = when (route) {
        Routes.HOME -> "Squad-Up"
        Routes.PROJECTS -> "Explore projects"
        Routes.TEAMS -> "My squads"
        Routes.CHAT -> "SquadSpace"
        Routes.AI -> "AI Concierge"
        Routes.INBOX -> "Inbox"
        Routes.PROFILE -> "Profile"
        Routes.NEW_PROJECT -> "New project"
        Routes.QR_SCAN -> "Scan to join"
        Routes.PROJECT_DETAIL -> "Project"
        Routes.JOIN -> "Joining squad"
        else -> "Squad-Up"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // AppTopBar / BottomBar pad the system bars themselves; SquadSpace draws its own header under the status bar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            // SquadSpace draws its own channel header.
            if (route != Routes.CHAT) {
                AppTopBar(
                    title = title,
                    onBack = if (tab == null && route != null) ({ nav.popBackStack() }) else null,
                    actions = {
                        if (tab != null) {
                            InboxAction(unread) { nav.navigate(Routes.INBOX) { launchSingleTop = true } }
                            IconButton(onClick = { nav.navigate(Routes.PROFILE) { launchSingleTop = true } }) {
                                Icon(Icons.Default.AccountCircle, contentDescription = "Profile", tint = NeoInkBlack)
                            }
                        }
                    },
                )
            }
        },
        bottomBar = { if (tab != null) BottomBar(nav, route) },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.HOME) {
                DashboardScreen(
                    onOpenProject = { nav.navigate(Routes.project(it)) },
                    onBrowseProjects = { nav.switchTab(Routes.PROJECTS) },
                    onNewProject = { nav.navigate(Routes.NEW_PROJECT) },
                    onOpenSquads = { nav.switchTab(Routes.TEAMS) },
                    onOpenAi = { nav.switchTab(Routes.ai()) },
                    onOpenInbox = { nav.navigate(Routes.INBOX) },
                    onScan = { nav.navigate(Routes.QR_SCAN) },
                    onEditProfile = { nav.navigate(Routes.PROFILE) },
                )
            }
            composable(Routes.PROJECTS) {
                ProjectsFeedScreen(
                    onProjectClick = { nav.navigate(Routes.project(it)) },
                    onNewProjectClick = { nav.navigate(Routes.NEW_PROJECT) },
                    onQrScanClick = { nav.navigate(Routes.QR_SCAN) },
                )
            }
            composable(Routes.NEW_PROJECT) {
                NewProjectScreen(
                    onProjectCreated = { id ->
                        nav.navigate(Routes.project(id)) { popUpTo(Routes.NEW_PROJECT) { inclusive = true } }
                    },
                )
            }
            composable(Routes.PROJECT_DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                ProjectDetailScreen(
                    onOpenChat = { ws -> nav.navigate(Routes.chat(ws)) },
                    onRunConcierge = { pid -> nav.navigate(Routes.ai(pid)) },
                    onDeleted = { nav.popBackStack() },
                )
            }
            composable(Routes.JOIN, arguments = listOf(navArgument("code") { type = NavType.StringType })) {
                JoinByCodeScreen(
                    onOpenProject = { id -> nav.navigate(Routes.project(id)) { popUpTo(Routes.JOIN) { inclusive = true } } },
                    onDone = { nav.popBackStack() },
                )
            }
            composable(Routes.QR_SCAN) {
                QrScannerScreen(
                    onJoined = { id -> nav.navigate(Routes.project(id)) { popUpTo(Routes.QR_SCAN) { inclusive = true } } },
                )
            }
            composable(Routes.TEAMS) {
                MyTeamsScreen(
                    onOpenChat = { ws -> nav.navigate(Routes.chat(ws)) },
                    onOpenProject = { nav.navigate(Routes.project(it)) },
                    onBrowseProjects = { nav.switchTab(Routes.PROJECTS) },
                )
            }
            composable(
                Routes.CHAT,
                arguments = listOf(navArgument("workspaceId") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                SquadSpaceScreen(onBrowseProjects = { nav.switchTab(Routes.PROJECTS) })
            }
            composable(
                Routes.AI,
                arguments = listOf(navArgument("projectId") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                AiConciergeScreen()
            }
            composable(Routes.INBOX) {
                InboxScreen(
                    onUnreadChanged = appViewModel::refreshUnread,
                    onOpenProject = { nav.navigate(Routes.project(it)) },
                    onOpenSquads = { nav.switchTab(Routes.TEAMS) },
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(onSignOut = appViewModel::signOut)
            }
        }
    }
}

/** Standard bottom-tab navigation: one copy of each tab, state saved when switching. */
private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomBar(nav: NavHostController, currentRoute: String?) {
    val border = Neo.colors.border
    Row(
        Modifier
            .fillMaxWidth()
            .background(Neo.colors.surface)
            .drawBehind { drawLine(border, Offset(0f, 0f), Offset(size.width, 0f), 2.5.dp.toPx()) }
            .navigationBarsPadding()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        TABS.forEach { tab ->
            val selected = tab.pattern == currentRoute
            Column(
                Modifier
                    .weight(1f)
                    .clickable(role = Role.Tab) { if (!selected) nav.switchTab(tab.route) }
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .then(
                            if (selected) {
                                Modifier
                                    .background(NeoYellow, RoundedCornerShape(50))
                                    .border(2.dp, Neo.colors.border, RoundedCornerShape(50))
                            } else Modifier
                        )
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Icon(
                        if (selected) tab.selectedIcon else tab.icon,
                        contentDescription = null,
                        tint = if (selected) NeoInkBlack else Neo.colors.muted,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Neo.colors.ink else Neo.colors.muted,
                )
            }
        }
    }
}
