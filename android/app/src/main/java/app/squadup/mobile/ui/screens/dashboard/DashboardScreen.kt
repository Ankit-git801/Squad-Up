package app.squadup.mobile.ui.screens.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.models.DashboardSummaryDto
import app.squadup.mobile.ui.components.Avatar
import app.squadup.mobile.ui.components.ErrorState
import app.squadup.mobile.ui.components.LoadingState
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.SectionHeader
import app.squadup.mobile.ui.screens.projects.ProjectItemCard
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoCyanLight
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoPinkLight
import app.squadup.mobile.ui.theme.NeoPurpleLight
import app.squadup.mobile.ui.theme.NeoYellow
import app.squadup.mobile.ui.util.relativeTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardState(
    val data: DashboardSummaryDto? = null,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(DashboardState())
    val state = _state.asStateFlow()

    init { load() }

    fun load(refresh: Boolean = false) {
        _state.value = _state.value.copy(loading = _state.value.data == null, refreshing = refresh, error = null)
        viewModelScope.launch {
            when (val res = apiCall { api.getDashboard() }) {
                is ApiResult.Ok -> _state.value = DashboardState(data = res.value, loading = false)
                is ApiResult.Err -> _state.value = _state.value.copy(loading = false, refreshing = false, error = res.message)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onOpenProject: (String) -> Unit,
    onBrowseProjects: () -> Unit,
    onNewProject: () -> Unit,
    onOpenSquads: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenInbox: () -> Unit,
    onScan: () -> Unit,
    onEditProfile: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val data = state.data

    when {
        state.loading -> LoadingState(label = "Loading your squads…")
        data == null -> Column(Modifier.padding(16.dp)) {
            ErrorState(state.error ?: "Unknown error", onRetry = { viewModel.load() })
        }
        else -> PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { viewModel.load(refresh = true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item {
                    NeoCard(Modifier.fillMaxWidth(), onClick = onEditProfile) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(data.profile.name, size = 52.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Hey, ${data.profile.name.substringBefore(' ')}!",
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                    Text(
                                        data.profile.headline.ifBlank { "Add a headline so squads know what you do" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Neo.colors.muted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(Icons.Default.Edit, contentDescription = "Edit profile", modifier = Modifier.size(20.dp))
                            }
                            if (data.profile.skills.isEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Add your skills so the AI Concierge can match you →",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("Projects", data.myProjects.size, NeoPurpleLight, Modifier.weight(1f), onBrowseProjects)
                        StatTile("Squads", data.myTeams.size, NeoCyanLight, Modifier.weight(1f), onOpenSquads)
                        StatTile("Unread", data.unreadNotificationsCount, NeoPinkLight, Modifier.weight(1f), onOpenInbox)
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickAction("Explore", Icons.Default.Search, Modifier.weight(1f), onBrowseProjects)
                        QuickAction("Create", Icons.Default.Add, Modifier.weight(1f), onNewProject)
                        QuickAction("Scan QR", Icons.Default.QrCodeScanner, Modifier.weight(1f), onScan)
                    }
                }

                item {
                    NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoYellow, onClick = onOpenAi) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("AI Concierge", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Describe what you're building and get ranked teammates with reasons.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }

                item { SectionHeader("Your projects") }
                if (data.myProjects.isEmpty()) {
                    item {
                        NeoCard(Modifier.fillMaxWidth()) {
                            Column {
                                Text("You haven't started a project yet.", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Post an idea with the roles you need and let people join.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Neo.colors.muted,
                                )
                                Spacer(Modifier.height(14.dp))
                                NeoButton(text = "Start a project", icon = Icons.Default.Add, onClick = onNewProject)
                            }
                        }
                    }
                } else {
                    items(data.myProjects, key = { it.id }) { p ->
                        ProjectItemCard(project = p, onClick = { onOpenProject(p.id) }, viewerId = data.profile.id)
                    }
                }

                if (data.recentNotifications.isNotEmpty()) {
                    item {
                        SectionHeader("Recent activity") {
                            TextButton(onClick = onOpenInbox) { Text("See all", color = Neo.colors.ink) }
                        }
                    }
                    items(data.recentNotifications.take(3), key = { "n" + it.id }) { n ->
                        NeoCard(Modifier.fillMaxWidth(), shadowOffset = 3.dp, onClick = onOpenInbox) {
                            Column {
                                Text(n.title, style = MaterialTheme.typography.titleSmall)
                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = Neo.colors.muted, maxLines = 2)
                                Spacer(Modifier.height(2.dp))
                                Text(relativeTime(n.createdAt), style = MaterialTheme.typography.labelSmall, color = Neo.colors.muted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: Int, color: Color, modifier: Modifier, onClick: () -> Unit) {
    NeoCard(modifier, backgroundColor = color, contentPadding = PaddingValues(12.dp), onClick = onClick) {
        Column {
            Text("$value", style = MaterialTheme.typography.headlineLarge, color = NeoInkBlack)
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = NeoInkBlack)
        }
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    NeoCard(modifier, contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp), shadowOffset = 3.dp, onClick = onClick) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
