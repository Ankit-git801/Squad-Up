package app.squadup.mobile.ui.screens.ai

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.models.AgentProposalDto
import app.squadup.mobile.data.models.GenerateProposalRequest
import app.squadup.mobile.data.models.ProjectDto
import app.squadup.mobile.data.models.ProposalDecisionRequest
import app.squadup.mobile.data.models.RedraftProposalRequest
import app.squadup.mobile.data.models.SkillDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConciergeState(
    val goal: String = "",
    val myProjects: List<ProjectDto> = emptyList(),
    val projectId: String? = null,
    val allSkills: List<SkillDto> = emptyList(),
    val targetSkills: Set<String> = emptySet(),
    val skillQuery: String = "",
    val history: List<AgentProposalDto> = emptyList(),
    val current: AgentProposalDto? = null,
    val generating: Boolean = false,
    val deciding: Boolean = false,
    val feedback: String = "",
    val error: String? = null,
    val notice: String? = null,
)

@HiltViewModel
class AiConciergeViewModel @Inject constructor(
    private val api: ApiService,
    savedState: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(ConciergeState(projectId = savedState.get<String>("projectId")))
    val state = _state.asStateFlow()

    init { loadContext() }

    private fun loadContext() = viewModelScope.launch {
        val skills = async { apiCall { api.getSkills() } }
        val dash = async { apiCall { api.getDashboard() } }
        val history = async { apiCall { api.getProposals() } }
        val projects = (dash.await() as? ApiResult.Ok)?.value?.myProjects.orEmpty()
        val selected = projects.firstOrNull { it.id == _state.value.projectId }
        _state.value = _state.value.copy(
            allSkills = (skills.await() as? ApiResult.Ok)?.value.orEmpty(),
            myProjects = projects,
            history = (history.await() as? ApiResult.Ok)?.value.orEmpty().sortedByDescending { it.createdAt },
        )
        selected?.let(::prefillFrom)
    }

    fun onGoal(v: String) { _state.value = _state.value.copy(goal = v.take(500), error = null) }
    fun onSkillQuery(v: String) { _state.value = _state.value.copy(skillQuery = v) }
    fun onFeedback(v: String) { _state.value = _state.value.copy(feedback = v.take(500)) }

    fun toggleSkill(name: String) {
        val s = _state.value.targetSkills
        _state.value = _state.value.copy(targetSkills = if (name in s) s - name else s + name, skillQuery = "")
    }

    fun selectProject(p: ProjectDto?) {
        if (p == null) _state.value = _state.value.copy(projectId = null) else prefillFrom(p)
    }

    /** Picking a project seeds the goal and target skills from its open roles. */
    private fun prefillFrom(p: ProjectDto) {
        val open = p.roles.filter { !it.filled }
        _state.value = _state.value.copy(
            projectId = p.id,
            goal = _state.value.goal.ifBlank {
                "Find ${open.joinToString(", ") { it.role }.ifBlank { "teammates" }} for ${p.title}"
            },
            targetSkills = _state.value.targetSkills + open.flatMap { it.skills },
        )
    }

    fun generate() {
        val s = _state.value
        if (s.goal.isBlank() || s.generating) {
            if (s.goal.isBlank()) _state.value = s.copy(error = "Describe who you're looking for first.")
            return
        }
        _state.value = s.copy(generating = true, error = null, notice = null)
        viewModelScope.launch {
            val res = apiCall { api.generateProposal(GenerateProposalRequest(s.goal.trim(), s.projectId, s.targetSkills.toList())) }
            _state.value = when (res) {
                is ApiResult.Ok -> _state.value.copy(
                    generating = false, current = res.value,
                    history = listOf(res.value) + _state.value.history.filterNot { it.id == res.value.id },
                )
                is ApiResult.Err -> _state.value.copy(generating = false, error = res.message)
            }
        }
    }

    fun decide(approve: Boolean) {
        val p = _state.value.current ?: return
        _state.value = _state.value.copy(deciding = true, error = null)
        viewModelScope.launch {
            val res = apiCall { api.decideProposal(p.id, ProposalDecisionRequest(approve)) }
            _state.value = when (res) {
                is ApiResult.Ok -> _state.value.copy(
                    deciding = false, current = res.value, history = replace(_state.value.history, res.value),
                    notice = when {
                        !approve -> "Proposal dismissed."
                        res.value.projectId != null -> "Approved — invites sent to the top matches. They'll appear in your squad once they accept."
                        else -> "Approved. Pick a project next time to send invites automatically."
                    },
                )
                is ApiResult.Err -> _state.value.copy(deciding = false, error = res.message)
            }
        }
    }

    fun redraft() {
        val p = _state.value.current ?: return
        val fb = _state.value.feedback.trim()
        if (fb.isEmpty()) return
        _state.value = _state.value.copy(generating = true, error = null)
        viewModelScope.launch {
            val res = apiCall { api.redraftProposal(p.id, RedraftProposalRequest(fb)) }
            _state.value = when (res) {
                is ApiResult.Ok -> _state.value.copy(
                    generating = false, feedback = "", current = res.value,
                    history = listOf(res.value) + _state.value.history.filterNot { it.id == res.value.id || it.id == p.id } +
                        listOfNotNull(_state.value.history.firstOrNull { it.id == p.id }),
                )
                is ApiResult.Err -> _state.value.copy(generating = false, error = res.message)
            }
        }
    }

    fun open(p: AgentProposalDto) { _state.value = _state.value.copy(current = p, notice = null, error = null) }
    fun closeProposal() { _state.value = _state.value.copy(current = null, notice = null) }

    private fun replace(list: List<AgentProposalDto>, p: AgentProposalDto) = list.map { if (it.id == p.id) p else it }
}
