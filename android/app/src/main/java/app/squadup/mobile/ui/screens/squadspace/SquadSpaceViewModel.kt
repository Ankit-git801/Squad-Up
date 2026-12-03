package app.squadup.mobile.ui.screens.squadspace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.models.ChannelDto
import app.squadup.mobile.data.models.ChannelMessageDto
import app.squadup.mobile.data.models.CreateChannelRequest
import app.squadup.mobile.data.models.SendChannelMessageRequest
import app.squadup.mobile.data.models.WorkspaceDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SquadSpaceViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    private val _workspaces = MutableStateFlow<List<WorkspaceDto>>(emptyList())
    val workspaces: StateFlow<List<WorkspaceDto>> = _workspaces.asStateFlow()

    private val _currentWorkspace = MutableStateFlow<WorkspaceDto?>(null)
    val currentWorkspace: StateFlow<WorkspaceDto?> = _currentWorkspace.asStateFlow()

    private val _currentChannel = MutableStateFlow<ChannelDto?>(null)
    val currentChannel: StateFlow<ChannelDto?> = _currentChannel.asStateFlow()

    private val _messages = MutableStateFlow<List<ChannelMessageDto>>(emptyList())
    val messages: StateFlow<List<ChannelMessageDto>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadWorkspaces()
    }

    fun loadWorkspaces() {
        viewModelScope.launch {
            _isLoading.value = true
            runCatching {
                val res = apiService.getWorkspaces()
                if (res.isSuccessful && res.body() != null) {
                    val wsList = res.body()!!
                    _workspaces.value = wsList
                    if (wsList.isNotEmpty() && _currentWorkspace.value == null) {
                        selectWorkspace(wsList.first().id)
                    }
                }
            }
            _isLoading.value = false
        }
    }

    fun selectWorkspace(workspaceId: String) {
        viewModelScope.launch {
            runCatching {
                val res = apiService.getWorkspace(workspaceId)
                if (res.isSuccessful && res.body() != null) {
                    val ws = res.body()!!
                    _currentWorkspace.value = ws
                    if (ws.channels.isNotEmpty()) {
                        selectChannel(ws.channels.first().id)
                    }
                }
            }
        }
    }

    fun selectChannel(channelId: String) {
        val channel = _currentWorkspace.value?.channels?.firstOrNull { it.id == channelId }
        _currentChannel.value = channel
        loadChannelMessages(channelId)
    }

    fun loadChannelMessages(channelId: String) {
        viewModelScope.launch {
            runCatching {
                val res = apiService.getChannelMessages(channelId)
                if (res.isSuccessful && res.body() != null) {
                    _messages.value = res.body()!!
                }
            }
        }
    }

    fun sendMessage(channelId: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val res = apiService.sendChannelMessage(channelId, SendChannelMessageRequest(body = text.trim()))
                if (res.isSuccessful && res.body() != null) {
                    loadChannelMessages(channelId)
                }
            }
        }
    }

    fun createChannel(workspaceId: String, name: String, desc: String) {
        viewModelScope.launch {
            runCatching {
                val res = apiService.createChannel(workspaceId, CreateChannelRequest(name, desc))
                if (res.isSuccessful && res.body() != null) {
                    selectWorkspace(workspaceId)
                }
            }
        }
    }
}
