package app.squadup.mobile.ui.screens.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.db.ProjectDao
import app.squadup.mobile.data.db.toDto
import app.squadup.mobile.data.db.toEntity
import app.squadup.mobile.data.models.ProjectDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FeedState(
    val projects: List<ProjectDto> = emptyList(),
    val query: String = "",
    val domain: String? = null,
    val openOnly: Boolean = false,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val page: Int = 1,
    val error: String? = null,
    /** True when showing cached results because the network failed. */
    val offline: Boolean = false,
    /** Signed-in user id, used to label the viewer's own projects. */
    val viewerId: String? = null,
)

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val api: ApiService,
    private val projectDao: ProjectDao,
) : ViewModel() {

    private val _state = MutableStateFlow(FeedState())
    val state: StateFlow<FeedState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        reload()
        viewModelScope.launch {
            (apiCall { api.getMe() } as? ApiResult.Ok)?.value?.id?.let { id ->
                _state.value = _state.value.copy(viewerId = id)
            }
        }
    }

    fun onQueryChange(q: String) {
        _state.value = _state.value.copy(query = q)
        reload(debounceMs = 350)
    }

    fun onDomainSelected(domain: String?) {
        _state.value = _state.value.copy(domain = domain)
        reload()
    }

    fun onOpenOnlyToggled() {
        _state.value = _state.value.copy(openOnly = !_state.value.openOnly)
        reload()
    }

    fun refresh() = reload(refresh = true)

    /** Cancels any in-flight search so results never arrive out of order. */
    fun reload(debounceMs: Long = 0, refresh: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (debounceMs > 0) delay(debounceMs)
            val s = _state.value
            _state.value = s.copy(loading = !refresh, refreshing = refresh, error = null)
            val res = apiCall {
                api.searchProjects(
                    domain = s.domain,
                    status = if (s.openOnly) "open" else null,
                    q = s.query.trim().ifBlank { null },
                    page = 1,
                    limit = PAGE_SIZE,
                )
            }
            when (res) {
                is ApiResult.Ok -> {
                    _state.value = _state.value.copy(
                        projects = res.value.items, hasMore = res.value.hasMore, page = 1,
                        loading = false, refreshing = false, offline = false,
                    )
                    // Cache the unfiltered first page for offline browsing.
                    if (s.domain == null && s.query.isBlank() && !s.openOnly) {
                        runCatching { projectDao.replaceAll(res.value.items.map { it.toEntity() }) }
                    }
                }
                is ApiResult.Err -> {
                    val cached = if (res.code == null) runCatching { projectDao.getAll() }.getOrDefault(emptyList()) else emptyList()
                    _state.value = _state.value.copy(
                        projects = cached.map { it.toDto() },
                        loading = false, refreshing = false, hasMore = false,
                        offline = cached.isNotEmpty(),
                        error = if (cached.isEmpty()) res.message else null,
                    )
                }
            }
        }
    }

    fun loadMore() {
        val s = _state.value
        if (!s.hasMore || s.loadingMore || s.loading) return
        _state.value = s.copy(loadingMore = true)
        viewModelScope.launch {
            val next = s.page + 1
            val res = apiCall {
                api.searchProjects(
                    domain = s.domain, status = if (s.openOnly) "open" else null,
                    q = s.query.trim().ifBlank { null }, page = next, limit = PAGE_SIZE,
                )
            }
            _state.value = when (res) {
                is ApiResult.Ok -> _state.value.copy(
                    projects = (_state.value.projects + res.value.items).distinctBy { it.id },
                    page = next, hasMore = res.value.hasMore, loadingMore = false,
                )
                is ApiResult.Err -> _state.value.copy(loadingMore = false)
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}
