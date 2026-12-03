package app.squadup.mobile.ui.screens.projects

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.models.ProjectDto
import app.squadup.mobile.data.models.TeamMemberDto
import app.squadup.mobile.data.models.UpdateProjectRequest
import app.squadup.mobile.ui.components.Avatar
import app.squadup.mobile.ui.components.ErrorState
import app.squadup.mobile.ui.components.LoadingState
import app.squadup.mobile.ui.components.NeoBadge
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoChip
import app.squadup.mobile.ui.components.NeoMeter
import app.squadup.mobile.ui.components.NeoOutlineButton
import app.squadup.mobile.ui.components.QRGeneratorView
import app.squadup.mobile.ui.components.SectionHeader
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoCyan
import app.squadup.mobile.ui.theme.NeoCyanLight
import app.squadup.mobile.ui.theme.NeoGreenLight
import app.squadup.mobile.ui.theme.NeoOrange
import app.squadup.mobile.ui.theme.NeoPurpleLight
import app.squadup.mobile.ui.theme.NeoRed
import app.squadup.mobile.ui.theme.accentFor
import app.squadup.mobile.ui.util.prettyDomain
import app.squadup.mobile.ui.util.relativeTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProjectDetailState(
    val project: ProjectDto? = null,
    val members: List<TeamMemberDto> = emptyList(),
    val workspaceId: String? = null,
    val isOwner: Boolean = false,
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class ProjectDetailViewModel @Inject constructor(
    private val api: ApiService,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val projectId: String = checkNotNull(savedState["id"])
    private val _state = MutableStateFlow(ProjectDetailState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = _state.value.copy(loading = _state.value.project == null, error = null)
        viewModelScope.launch {
            val me = async { apiCall { api.getMe() } }
            val teams = async { apiCall { api.getMyTeams() } }
            when (val res = apiCall { api.getProject(projectId) }) {
                is ApiResult.Ok -> {
                    val myId = (me.await() as? ApiResult.Ok)?.value?.id
                    val team = (teams.await() as? ApiResult.Ok)?.value?.firstOrNull { it.projectId == projectId }
                    _state.value = _state.value.copy(
                        project = res.value,
                        isOwner = myId != null && myId == res.value.ownerId,
                        members = team?.members?.filter { it.status == "active" }.orEmpty(),
                        workspaceId = team?.workspaceId,
                        loading = false,
                    )
                }
                is ApiResult.Err -> _state.value = _state.value.copy(loading = false, error = res.message)
            }
        }
    }

    fun join() = runBusy {
        when (val res = apiCall { api.joinProject(projectId) }) {
            is ApiResult.Ok -> { _state.value = _state.value.copy(message = res.value.message); load() }
            is ApiResult.Err -> _state.value = _state.value.copy(message = res.message)
        }
    }

    fun setStatus(status: String) = runBusy {
        when (val res = apiCall { api.updateProject(projectId, UpdateProjectRequest(status = status)) }) {
            is ApiResult.Ok -> _state.value = _state.value.copy(project = res.value)
            is ApiResult.Err -> _state.value = _state.value.copy(message = res.message)
        }
    }

    fun delete(onDeleted: () -> Unit) = runBusy {
        when (val res = apiCall { api.deleteProject(projectId) }) {
            is ApiResult.Ok -> onDeleted()
            is ApiResult.Err -> _state.value = _state.value.copy(message = res.message)
        }
    }

    fun dismissMessage() { _state.value = _state.value.copy(message = null) }

    private fun runBusy(block: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true, message = null)
        viewModelScope.launch {
            try { block() } finally { _state.value = _state.value.copy(busy = false) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectDetailScreen(
    onOpenChat: (String) -> Unit,
    onRunConcierge: (String) -> Unit,
    onDeleted: () -> Unit,
    viewModel: ProjectDetailViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    val p = s.project

    when {
        s.loading -> { LoadingState(label = "Loading project…"); return }
        p == null -> { Column(Modifier.padding(16.dp)) { ErrorState(s.error ?: "Not found", onRetry = viewModel::load) }; return }
    }
    p!!

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NeoCard(Modifier.fillMaxWidth(), backgroundColor = accentFor(p.domain)) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeoBadge(prettyDomain(p.domain), androidx.compose.ui.graphics.Color.White)
                    Spacer(Modifier.width(6.dp))
                    StatusBadge(p, if (s.isOwner) p.ownerId else null)
                }
                Spacer(Modifier.height(10.dp))
                Text(p.title, style = MaterialTheme.typography.headlineMedium)
                p.owner?.let {
                    Spacer(Modifier.height(4.dp))
                    Text("Started by ${it.name} · ${relativeTime(p.createdAt)}", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeoMeter(
                        p.memberCount.toFloat() / p.teamSize.coerceAtLeast(1),
                        color = if (p.status == "full") NeoOrange else NeoCyan,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("${p.memberCount}/${p.teamSize} MEMBERS", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        s.message?.let { msg ->
            NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoGreenLight, shadowOffset = 3.dp, onClick = viewModel::dismissMessage) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(msg, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
        }

        // Primary action depends on who's looking.
        when {
            p.viewerIsMember || s.isOwner -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeoButton(
                    text = "Squad chat",
                    icon = Icons.Default.Forum,
                    enabled = s.workspaceId != null,
                    onClick = { s.workspaceId?.let(onOpenChat) },
                    modifier = Modifier.weight(1f),
                )
                if (s.isOwner) {
                    NeoButton(
                        text = "Find people",
                        icon = Icons.Default.AutoAwesome,
                        backgroundColor = NeoPurpleLight,
                        onClick = { onRunConcierge(p.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            p.status == "open" -> NeoButton(
                text = "Join this squad",
                icon = Icons.AutoMirrored.Filled.Login,
                loading = s.busy,
                onClick = viewModel::join,
                modifier = Modifier.fillMaxWidth(),
            )
            else -> Text(
                if (p.status == "full") "This squad is full." else "This project isn't taking new members.",
                style = MaterialTheme.typography.titleSmall,
                color = Neo.colors.muted,
            )
        }

        if (p.description.isNotBlank()) {
            SectionHeader("About")
            Text(p.description, style = MaterialTheme.typography.bodyLarge)
        }

        if (p.roles.isNotEmpty()) {
            SectionHeader("Roles")
            p.roles.forEach { r ->
                NeoCard(Modifier.fillMaxWidth(), shadowOffset = 3.dp, contentPadding = PaddingValues(12.dp)) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(r.role, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (r.filled) NeoBadge("Filled", NeoGreenLight)
                        }
                        if (r.skills.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                r.skills.forEach { NeoChip(it, selected = false, onClick = null) }
                            }
                        }
                    }
                }
            }
        }

        if (s.members.isNotEmpty()) {
            SectionHeader("Squad")
            NeoCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    s.members.forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(m.user?.name ?: "?", size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(m.user?.name ?: "Member", style = MaterialTheme.typography.titleSmall)
                                m.user?.headline?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = Neo.colors.muted, maxLines = 1)
                                }
                            }
                            Text(m.role.uppercase(), style = MaterialTheme.typography.labelSmall, color = Neo.colors.muted)
                        }
                    }
                }
            }
        }

        // Join code is only returned to members, so this doubles as an invite card.
        p.joinCode?.let { code ->
            SectionHeader("Invite to squad")
            NeoCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    QRGeneratorView("squadup://join/$code", size = 190.dp)
                    Spacer(Modifier.height(10.dp))
                    SelectionContainer { Text(code, style = MaterialTheme.typography.headlineSmall) }
                    Text("Scan in SquadUp or enter this code", style = MaterialTheme.typography.bodySmall, color = Neo.colors.muted)
                    Spacer(Modifier.height(12.dp))
                    NeoOutlineButton(
                        text = "Share invite",
                        icon = Icons.Default.Share,
                        onClick = {
                            val text = "Join my squad \"${p.title}\" on SquadUp — code $code (squadup://join/$code)"
                            context.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                                    "Share invite",
                                ),
                            )
                        },
                    )
                }
            }
        }

        if (s.isOwner) {
            SectionHeader("Manage")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (p.status == "closed") {
                    NeoOutlineButton("Reopen", { viewModel.setStatus("open") }, Modifier.weight(1f), Icons.Default.LockOpen, enabled = !s.busy)
                } else {
                    NeoOutlineButton("Close", { viewModel.setStatus("closed") }, Modifier.weight(1f), Icons.Default.Lock, enabled = !s.busy)
                }
                NeoOutlineButton("Delete", { confirmDelete = true }, Modifier.weight(1f), Icons.Default.DeleteOutline, enabled = !s.busy)
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete project?") },
            text = { Text("This removes \"${p.title}\", its squad and chat for everyone. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.delete(onDeleted) }) { Text("Delete", color = NeoRed) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = Neo.colors.ink) } },
            containerColor = Neo.colors.surface,
        )
    }
}
