package app.squadup.mobile.ui.screens.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.models.AgentProposalDto
import app.squadup.mobile.data.models.GenerateProposalRequest
import app.squadup.mobile.data.models.ProposalDecisionRequest
import app.squadup.mobile.data.models.RedraftProposalRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AiConciergeViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    private val _proposals = MutableStateFlow<List<AgentProposalDto>>(emptyList())
    val proposals: StateFlow<List<AgentProposalDto>> = _proposals.asStateFlow()

    private val _currentProposal = MutableStateFlow<AgentProposalDto?>(null)
    val currentProposal: StateFlow<AgentProposalDto?> = _currentProposal.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadProposals()
    }

    fun loadProposals() {
        viewModelScope.launch {
            _isLoading.value = true
            runCatching {
                val res = apiService.getProposals()
                if (res.isSuccessful && res.body() != null) {
                    _proposals.value = res.body()!!
                    if (_proposals.value.isNotEmpty() && _currentProposal.value == null) {
                        _currentProposal.value = _proposals.value.first()
                    }
                }
            }
            _isLoading.value = false
        }
    }

    fun generateProposal(goal: String, targetSkills: List<String>) {
        viewModelScope.launch {
            _isLoading.value = true
            runCatching {
                val res = apiService.generateProposal(
                    GenerateProposalRequest(goal = goal, targetSkills = targetSkills)
                )
                if (res.isSuccessful && res.body() != null) {
                    _currentProposal.value = res.body()!!
                    loadProposals()
                }
            }
            _isLoading.value = false
        }
    }

    fun decideProposal(id: String, approve: Boolean) {
        viewModelScope.launch {
            runCatching {
                val res = apiService.decideProposal(id, ProposalDecisionRequest(approve))
                if (res.isSuccessful && res.body() != null) {
                    _currentProposal.value = res.body()!!
                    loadProposals()
                }
            }
        }
    }

    fun redraftProposal(id: String, feedback: String) {
        viewModelScope.launch {
            _isLoading.value = true
            runCatching {
                val res = apiService.redraftProposal(id, RedraftProposalRequest(feedback))
                if (res.isSuccessful && res.body() != null) {
                    _currentProposal.value = res.body()!!
                    loadProposals()
                }
            }
            _isLoading.value = false
        }
    }

    fun selectProposal(proposal: AgentProposalDto) {
        _currentProposal.value = proposal
    }
}
