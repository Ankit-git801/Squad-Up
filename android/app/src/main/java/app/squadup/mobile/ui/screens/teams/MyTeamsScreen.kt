package app.squadup.mobile.ui.screens.teams

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.models.TeamDto
import app.squadup.mobile.ui.components.Avatar
import app.squadup.mobile.ui.components.EmptyState
import app.squadup.mobile.ui.components.ErrorState
import app.squadup.mobile.ui.components.LoadingState
import app.squadup.mobile.ui.components.NeoBadge
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoOutlineButton
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.accentFor
import app.squadup.mobile.ui.util.prettyDomain
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TeamsState(
    val teams: List<TeamDto> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class MyTeamsViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(TeamsState())
    val state = _state.asStateFlow()

    init { load() }

    fun load(refresh: Boolean = false) {
        _state.value = _state.value.copy(loading = !refresh && _state.value.teams.isEmpty(), refreshing = refresh, error = null)
        viewModelScope.launch {
            _state.value = when (val res = apiCall { api.getMyTeams() }) {
                is ApiResult.Ok -> TeamsState(teams = res.value.sortedByDescending { it.createdAt }, loading = false)
                is ApiResult.Err -> _state.value.copy(loading = false, refreshing = false, error = res.message)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyTeamsScreen(
    onOpenChat: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    onBrowseProjects: () -> Unit,
    viewModel: MyTeamsViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsStateWithLifecycle()

    when {
        s.loading -> LoadingState(label = "Loading your squads…")
        s.error != null && s.teams.isEmpty() -> Column(Modifier.padding(16.dp)) { ErrorState(s.error!!, { viewModel.load() }) }
        else -> PullToRefreshBox(isRefreshing = s.refreshing, onRefresh = { viewModel.load(true) }, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (s.teams.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Default.Groups,
                            title = "No squads yet",
                            message = "Join a project or start your own — your squads and their chats live here.",
                            actionLabel = "Explore projects",
                            onAction = onBrowseProjects,
                        )
                    }
                }
                items(s.teams, key = { it.id }) { team -> TeamCard(team, onOpenChat, onOpenProject) }
            }
        }
    }
}

@Composable
private fun TeamCard(team: TeamDto, onOpenChat: (String) -> Unit, onOpenProject: (String) -> Unit) {
    val project = team.project
    val active = team.members.filter { it.status == "active" }
    NeoCard(Modifier.fillMaxWidth(), onClick = { onOpenProject(team.projectId) }) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                project?.domain?.let { NeoBadge(prettyDomain(it), accentFor(it)) }
                Spacer(Modifier.weight(1f))
                Text(
                    "${active.size}/${project?.teamSize ?: active.size} MEMBERS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neo.colors.muted,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                project?.title ?: "Squad",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            // Overlapping avatar stack.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    active.take(5).forEachIndexed { i, m ->
                        Avatar(m.user?.name ?: "?", size = 32.dp, modifier = Modifier.offset(x = (i * 22).dp))
                    }
                }
                Spacer(Modifier.width(((active.take(5).size.coerceAtLeast(1) - 1) * 22 + 10).dp))
                Text(
                    active.mapNotNull { it.user?.name?.substringBefore(' ') }.take(3).joinToString(", ") +
                        if (active.size > 3) " +${active.size - 3}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = Neo.colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                NeoButton(
                    text = "Open chat",
                    icon = Icons.Default.Forum,
                    enabled = team.workspaceId != null,
                    onClick = { team.workspaceId?.let(onOpenChat) },
                    modifier = Modifier.weight(1f),
                )
                NeoOutlineButton("Details", { onOpenProject(team.projectId) }, icon = Icons.Default.Info)
            }
        }
    }
}
