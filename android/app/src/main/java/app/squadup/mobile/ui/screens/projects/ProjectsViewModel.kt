package app.squadup.mobile.ui.screens.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.db.ProjectDao
import app.squadup.mobile.data.db.ProjectEntity
import app.squadup.mobile.data.models.CreateProjectRequest
import app.squadup.mobile.data.models.ProjectDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val apiService: ApiService,
    private val projectDao: ProjectDao
) : ViewModel() {

    private val _projects = MutableStateFlow<List<ProjectDto>>(emptyList())
    val projects: StateFlow<List<ProjectDto>> = _projects.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedProject = MutableStateFlow<ProjectDto?>(null)
    val selectedProject: StateFlow<ProjectDto?> = _selectedProject.asStateFlow()

    private val _joinStatusMessage = MutableStateFlow<String?>(null)
    val joinStatusMessage: StateFlow<String?> = _joinStatusMessage.asStateFlow()

    init {
        loadProjects()
    }

    fun loadProjects(domain: String? = null, query: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            runCatching {
                val res = apiService.searchProjects(domain = domain, q = query)
                if (res.isSuccessful && res.body() != null) {
                    val fetched = res.body()!!.items
                    _projects.value = fetched
                    // Cache offline
                    projectDao.clearAll()
                    projectDao.insertAll(fetched.map {
                        ProjectEntity(
                            id = it.id,
                            title = it.title,
                            domain = it.domain,
                            description = it.description,
                            status = it.status,
                            teamSize = it.teamSize,
                            ownerName = it.owner?.name ?: "",
                            joinCode = it.joinCode,
                            createdAt = it.createdAt
                        )
                    })
                }
            }
            _isLoading.value = false
        }
    }

    fun loadProjectDetail(id: String) {
        viewModelScope.launch {
            _isLoading.value = true
            runCatching {
                val res = apiService.getProject(id)
                if (res.isSuccessful) {
                    _selectedProject.value = res.body()
                }
            }
            _isLoading.value = false
        }
    }

    fun createProject(request: CreateProjectRequest, onSuccess: (ProjectDto) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            runCatching {
                val res = apiService.createProject(request)
                if (res.isSuccessful && res.body() != null) {
                    onSuccess(res.body()!!)
                    loadProjects()
                }
            }
            _isLoading.value = false
        }
    }

    fun joinProject(id: String) {
        viewModelScope.launch {
            runCatching {
                val res = apiService.joinProject(id)
                if (res.isSuccessful && res.body() != null) {
                    _joinStatusMessage.value = res.body()!!.message
                } else {
                    _joinStatusMessage.value = "Failed to join project"
                }
            }.onFailure { ex ->
                _joinStatusMessage.value = ex.message
            }
        }
    }

    fun joinByCode(code: String, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val res = apiService.joinByCode(code)
                if (res.isSuccessful && res.body() != null) {
                    onComplete(true, res.body()!!.message)
                } else {
                    onComplete(false, "Invalid or expired join code")
                }
            }.onFailure { ex ->
                onComplete(false, ex.message ?: "Network error")
            }
        }
    }

    fun clearJoinStatus() {
        _joinStatusMessage.value = null
    }
}
