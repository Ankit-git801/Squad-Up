package app.squadup.mobile.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.datastore.UserPreferences
import app.squadup.mobile.data.models.LoginRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data object Success : AuthUiState
    data class Error(val message: String) : AuthUiState
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val apiService: ApiService,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun login(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _uiState.value = AuthUiState.Error("Please enter email and password")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            runCatching {
                val res = apiService.login(LoginRequest(email.trim(), pass))
                if (res.isSuccessful && res.body() != null) {
                    val token = res.body()!!.token
                    userPreferences.saveToken(token)
                    _uiState.value = AuthUiState.Success
                } else {
                    _uiState.value = AuthUiState.Error(res.errorBody()?.string() ?: "Login failed")
                }
            }.onFailure { ex ->
                _uiState.value = AuthUiState.Error(ex.message ?: "Network error")
            }
        }
    }
}
