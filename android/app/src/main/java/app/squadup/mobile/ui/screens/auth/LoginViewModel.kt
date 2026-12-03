package app.squadup.mobile.ui.screens.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.datastore.UserPreferences
import app.squadup.mobile.data.models.LoginRequest
import app.squadup.mobile.data.models.RegisterRequest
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

data class RegisterErrors(
    val name: String? = null,
    val email: String? = null,
    val password: String? = null,
    val github: String? = null,
    val linkedin: String? = null,
) {
    val any get() = listOfNotNull(name, email, password, github, linkedin).isNotEmpty()
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val apiService: ApiService,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _registerErrors = MutableStateFlow(RegisterErrors())
    val registerErrors: StateFlow<RegisterErrors> = _registerErrors.asStateFlow()

    fun login(email: String, pass: String) {
        if (_uiState.value is AuthUiState.Loading) return
        if (email.isBlank() || pass.isBlank()) {
            _uiState.value = AuthUiState.Error("Enter your email and password")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            when (val res = apiCall { apiService.login(LoginRequest(email.trim(), pass)) }) {
                is ApiResult.Ok -> {
                    userPreferences.saveToken(res.value.token)
                    _uiState.value = AuthUiState.Success
                }
                is ApiResult.Err -> _uiState.value = AuthUiState.Error(res.message)
            }
        }
    }

    fun register(name: String, email: String, password: String, github: String, linkedin: String) {
        if (_uiState.value is AuthUiState.Loading) return
        val errors = RegisterErrors(
            name = if (name.trim().length < 2) "Enter your name" else null,
            email = if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) "Enter a valid email" else null,
            password = if (password.length < 6) "Use at least 6 characters" else null,
            github = github.trim().takeIf { it.isNotEmpty() && !GITHUB.matches(it) }
                ?.let { "Use https://github.com/<username>" },
            linkedin = linkedin.trim().takeIf { it.isNotEmpty() && !LINKEDIN.matches(it) }
                ?.let { "Use https://www.linkedin.com/in/<username>" },
        )
        _registerErrors.value = errors
        if (errors.any) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val req = RegisterRequest(name.trim(), email.trim(), password, github.trim(), linkedin.trim())
            when (val res = apiCall { apiService.register(req) }) {
                is ApiResult.Ok -> {
                    userPreferences.saveToken(res.value.token)
                    _uiState.value = AuthUiState.Success
                }
                is ApiResult.Err -> _uiState.value = AuthUiState.Error(res.message)
            }
        }
    }

    fun clearError() {
        if (_uiState.value is AuthUiState.Error) _uiState.value = AuthUiState.Idle
    }

    private companion object {
        // Mirrors the backend's validation so users get feedback before a round-trip.
        val GITHUB = Regex("^https://(www\\.)?github\\.com/[A-Za-z0-9](?:[A-Za-z0-9-]{0,38})/?$")
        val LINKEDIN = Regex("^https://(www\\.)?linkedin\\.com/in/[A-Za-z0-9._%-]{1,100}/?$")
    }
}
