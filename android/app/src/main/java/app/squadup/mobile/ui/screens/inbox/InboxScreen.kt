package app.squadup.mobile.ui.screens.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.models.NotificationDto
import app.squadup.mobile.data.models.RespondInviteRequest
import app.squadup.mobile.ui.components.EmptyState
import app.squadup.mobile.ui.components.ErrorState
import app.squadup.mobile.ui.components.LoadingState
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoOutlineButton
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoCyanLight
import app.squadup.mobile.ui.theme.NeoGreenLight
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoPink
import app.squadup.mobile.ui.theme.NeoPurpleLight
import app.squadup.mobile.ui.theme.NeoYellowLight
import app.squadup.mobile.ui.util.relativeTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InboxState(
    val items: List<NotificationDto> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    /** Notification ids with an invite response in flight. */
    val responding: Set<String> = emptySet(),
    /** Invite outcome label per notification id once answered (ACCEPTED / DECLINED / ALREADY ANSWERED). */
    val responded: Map<String, String> = emptyMap(),
    val toast: String? = null,
)

@HiltViewModel
class InboxViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(InboxState())
    val state = _state.asStateFlow()

    init { load() }

    fun load(refresh: Boolean = false) {
        _state.value = _state.value.copy(loading = !refresh && _state.value.items.isEmpty(), refreshing = refresh, error = null)
        viewModelScope.launch {
            _state.value = when (val res = apiCall { api.getNotifications(limit = 50) }) {
                is ApiResult.Ok -> _state.value.copy(items = res.value, loading = false, refreshing = false)
                is ApiResult.Err -> _state.value.copy(loading = false, refreshing = false, error = res.message)
            }
        }
    }

    fun markRead(n: NotificationDto, onChanged: () -> Unit) {
        if (n.read) return
        _state.value = _state.value.copy(items = _state.value.items.map { if (it.id == n.id) it.copy(read = true) else it })
        viewModelScope.launch {
            apiCall { api.markNotificationRead(n.id) }
            onChanged()
        }
    }

    fun markAllRead(onChanged: () -> Unit) {
        _state.value = _state.value.copy(items = _state.value.items.map { it.copy(read = true) })
        viewModelScope.launch {
            apiCall { api.markAllNotificationsRead() }
            onChanged()
        }
    }

    fun respond(n: NotificationDto, accept: Boolean, onChanged: () -> Unit) {
        val teamId = n.data["teamId"]?.toString() ?: return
        _state.value = _state.value.copy(responding = _state.value.responding + n.id)
        viewModelScope.launch {
            val res = apiCall { api.respondInvite(teamId, RespondInviteRequest(accept)) }
            val s = _state.value
            _state.value = when (res) {
                is ApiResult.Ok -> s.copy(
                    responding = s.responding - n.id,
                    responded = s.responded + (n.id to if (accept) "✓ ACCEPTED" else "DECLINED"),
                    toast = if (accept) "Welcome aboard! Find the squad under Squads." else "Invite declined.",
                )
                is ApiResult.Err -> s.copy(
                    responding = s.responding - n.id,
                    // A 400 usually means it was already answered elsewhere; stop offering the buttons.
                    responded = if (res.code == 400) s.responded + (n.id to "ALREADY ANSWERED") else s.responded,
                    toast = res.message,
                )
            }
            markRead(n, onChanged)
        }
    }

    fun clearToast() { _state.value = _state.value.copy(toast = null) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    onUnreadChanged: () -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenSquads: () -> Unit,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    val unread = s.items.count { !it.read }

    when {
        s.loading -> LoadingState(label = "Loading inbox…")
        s.error != null && s.items.isEmpty() -> Column(Modifier.padding(16.dp)) { ErrorState(s.error!!, { viewModel.load() }) }
        else -> PullToRefreshBox(s.refreshing, { viewModel.load(true) }, Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (unread > 0) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("$unread UNREAD", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            NeoOutlineButton("Mark all read", { viewModel.markAllRead(onUnreadChanged) }, icon = Icons.Default.DoneAll)
                        }
                    }
                }
                s.toast?.let { msg ->
                    item {
                        NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoGreenLight, shadowOffset = 3.dp, onClick = viewModel::clearToast) {
                            Text(msg, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (s.items.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Default.NotificationsNone,
                            title = "All caught up",
                            message = "Invites, new members and messages will show up here.",
                        )
                    }
                }
                items(s.items, key = { it.id }) { n ->
                    NotificationCard(
                        n = n,
                        responding = n.id in s.responding,
                        responded = s.responded[n.id],
                        onClick = {
                            viewModel.markRead(n, onUnreadChanged)
                            val projectId = n.data["projectId"]?.toString()
                            when {
                                n.type == "team_invite" -> Unit // answered with the buttons
                                projectId != null -> onOpenProject(projectId)
                                n.type == "direct_message" -> onOpenSquads()
                            }
                        },
                        onRespond = { accept -> viewModel.respond(n, accept, onUnreadChanged) },
                        onOpenProject = { n.data["projectId"]?.toString()?.let(onOpenProject) },
                    )
                }
            }
        }
    }
}

private fun styleFor(type: String): Pair<ImageVector, Color> = when (type) {
    "team_invite" -> Icons.Default.AutoAwesome to NeoPurpleLight
    "member_joined" -> Icons.Default.GroupAdd to NeoGreenLight
    "direct_message" -> Icons.Default.Forum to NeoCyanLight
    else -> Icons.Default.Notifications to NeoYellowLight
}

@Composable
private fun NotificationCard(
    n: NotificationDto,
    responding: Boolean,
    responded: String?,
    onClick: () -> Unit,
    onRespond: (Boolean) -> Unit,
    onOpenProject: () -> Unit,
) {
    val (icon, tint) = styleFor(n.type)
    NeoCard(Modifier.fillMaxWidth(), shadowOffset = if (n.read) 2.dp else 4.dp, onClick = onClick) {
        Column {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(38.dp)
                        .background(tint, RoundedCornerShape(10.dp))
                        .border(2.dp, Neo.colors.border, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, tint = NeoInkBlack, modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(n.title, style = MaterialTheme.typography.titleSmall, color = if (n.read) Neo.colors.muted else Neo.colors.ink)
                    if (n.body.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = Neo.colors.muted)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(relativeTime(n.createdAt).uppercase(), style = MaterialTheme.typography.labelSmall, color = Neo.colors.muted)
                }
                if (!n.read) Box(Modifier.padding(top = 4.dp).size(10.dp).background(NeoPink, CircleShape))
            }
            if (n.type == "team_invite" && n.data["teamId"] != null) {
                Spacer(Modifier.height(12.dp))
                when (responded) {
                    null -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        NeoButton(text = "Accept", icon = Icons.Default.Check, loading = responding, onClick = { onRespond(true) }, modifier = Modifier.weight(1f))
                        NeoOutlineButton("Decline", { onRespond(false) }, icon = Icons.Default.Close, enabled = !responding)
                        NeoOutlineButton("View", onOpenProject)
                    }
                    else -> Text(responded, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
