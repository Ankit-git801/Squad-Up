package app.squadup.mobile.ui.screens.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.models.CreateProjectRequest
import app.squadup.mobile.data.models.RoleInput
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoChip
import app.squadup.mobile.ui.components.NeoOutlineButton
import app.squadup.mobile.ui.components.NeoTextField
import app.squadup.mobile.ui.components.SectionHeader
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.util.DOMAINS
import app.squadup.mobile.ui.util.prettyDomain
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RoleDraft(val role: String = "", val skills: String = "")

data class NewProjectState(
    val title: String = "",
    val domain: String = "general",
    val description: String = "",
    val teamSize: Int = 4,
    val roles: List<RoleDraft> = listOf(RoleDraft()),
    val submitting: Boolean = false,
    val showErrors: Boolean = false,
    val error: String? = null,
) {
    val titleError get() = if (title.isBlank()) "Give your project a name" else null
    val rolesError get() = if (roles.none { it.role.isNotBlank() }) "Add at least one role you're looking for" else null
    val valid get() = titleError == null && rolesError == null
}

@HiltViewModel
class NewProjectViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(NewProjectState())
    val state = _state.asStateFlow()

    fun update(transform: NewProjectState.() -> NewProjectState) {
        _state.value = _state.value.transform().copy(error = null)
    }

    fun submit(onCreated: (String) -> Unit) {
        val s = _state.value
        if (!s.valid) {
            _state.value = s.copy(showErrors = true)
            return
        }
        _state.value = s.copy(submitting = true, error = null)
        viewModelScope.launch {
            val req = CreateProjectRequest(
                title = s.title.trim(),
                domain = s.domain,
                description = s.description.trim(),
                teamSize = s.teamSize,
                roles = s.roles.filter { it.role.isNotBlank() }.map { r ->
                    RoleInput(r.role.trim(), r.skills.split(',').map { it.trim() }.filter { it.isNotEmpty() })
                },
            )
            when (val res = apiCall { api.createProject(req) }) {
                is ApiResult.Ok -> {
                    _state.value = _state.value.copy(submitting = false)
                    onCreated(res.value.id)
                }
                is ApiResult.Err -> _state.value = _state.value.copy(submitting = false, error = res.message)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewProjectScreen(
    onProjectCreated: (String) -> Unit,
    viewModel: NewProjectViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NeoTextField(
            value = s.title,
            onValueChange = { v -> viewModel.update { copy(title = v.take(80)) } },
            label = "Project name",
            placeholder = "e.g. Campus carpool matcher",
            error = if (s.showErrors) s.titleError else null,
            keyboardOptions = sentences,
        )
        NeoTextField(
            value = s.description,
            onValueChange = { v -> viewModel.update { copy(description = v.take(1000)) } },
            label = "What are you building?",
            placeholder = "The problem, the idea, and what's already done",
            singleLine = false,
            minLines = 3,
            helper = "${s.description.length}/1000",
            keyboardOptions = sentences,
        )

        SectionHeader("Domain")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DOMAINS.forEach { d -> NeoChip(prettyDomain(d), s.domain == d, { viewModel.update { copy(domain = d) } }) }
        }

        SectionHeader("Team size")
        NeoCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.update { copy(teamSize = (teamSize - 1).coerceAtLeast(2)) } },
                    enabled = s.teamSize > 2,
                ) { Icon(Icons.Default.Remove, "Fewer people") }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${s.teamSize}", style = MaterialTheme.typography.headlineMedium)
                    Text("PEOPLE INCLUDING YOU", style = MaterialTheme.typography.labelSmall, color = Neo.colors.muted)
                }
                IconButton(
                    onClick = { viewModel.update { copy(teamSize = (teamSize + 1).coerceAtMost(12)) } },
                    enabled = s.teamSize < 12,
                ) { Icon(Icons.Default.Add, "More people") }
            }
        }

        SectionHeader("Roles you need")
        s.roles.forEachIndexed { i, r ->
            NeoCard(Modifier.fillMaxWidth(), shadowOffset = 3.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ROLE ${i + 1}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        if (s.roles.size > 1) {
                            IconButton(onClick = { viewModel.update { copy(roles = roles.filterIndexed { j, _ -> j != i }) } }) {
                                Icon(Icons.Default.Close, "Remove role ${i + 1}")
                            }
                        }
                    }
                    NeoTextField(
                        value = r.role,
                        onValueChange = { v -> viewModel.update { copy(roles = roles.mapIndexed { j, x -> if (j == i) x.copy(role = v.take(40)) else x }) } },
                        placeholder = "e.g. Android developer",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    )
                    NeoTextField(
                        value = r.skills,
                        onValueChange = { v -> viewModel.update { copy(roles = roles.mapIndexed { j, x -> if (j == i) x.copy(skills = v) else x }) } },
                        placeholder = "Skills, comma separated: Kotlin, Compose",
                        helper = "Used by the AI Concierge to match people",
                    )
                }
            }
        }
        if (s.showErrors && s.rolesError != null) {
            Text(s.rolesError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        if (s.roles.size < 6) {
            NeoOutlineButton(
                text = "Add another role",
                icon = Icons.Default.Add,
                onClick = { viewModel.update { copy(roles = roles + RoleDraft()) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        s.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

        NeoButton(
            text = "Post project",
            icon = Icons.Default.RocketLaunch,
            loading = s.submitting,
            onClick = { viewModel.submit(onProjectCreated) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp).width(1.dp))
    }
}
