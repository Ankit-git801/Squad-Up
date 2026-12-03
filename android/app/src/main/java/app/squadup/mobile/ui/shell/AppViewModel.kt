package app.squadup.mobile.ui.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.datastore.AppPrefs
import app.squadup.mobile.data.datastore.UserPreferences
import app.squadup.mobile.data.realtime.StompClient
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val api: ApiService,
    private val prefs: UserPreferences,
    private val stomp: StompClient,
) : ViewModel() {

    /** null until DataStore has been read once — the UI shows a splash meanwhile. */
    val appPrefs: StateFlow<AppPrefs?> = prefs.prefsFlow.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    private var pollJob: Job? = null

    fun unlock() {
        _unlocked.value = true
    }

    fun onSignedIn() {
        _unlocked.value = true // the user just proved who they are
    }

    fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                refreshUnread()
                delay(30_000)
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
    }

    fun refreshUnread() {
        viewModelScope.launch {
            val res = apiCall { api.getUnreadCount() }
            if (res is ApiResult.Ok) _unreadCount.value = res.value.unreadCount
        }
    }

    fun signOut() {
        viewModelScope.launch {
            stomp.stop()
            _unlocked.value = false
            _unreadCount.value = 0
            prefs.signOut()
        }
    }
}
