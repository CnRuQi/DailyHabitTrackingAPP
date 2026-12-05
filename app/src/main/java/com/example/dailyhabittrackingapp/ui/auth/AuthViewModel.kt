package com.example.dailyhabittrackingapp.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyhabittrackingapp.data.repository.AuthGateway
import com.example.dailyhabittrackingapp.data.repository.AuthResult
import com.example.dailyhabittrackingapp.domain.model.SessionState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val username: String = "",
    val password: String = "",
    val confirmation: String = "",
    val remember: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

sealed interface AuthEvent {
    data class Registered(val username: String) : AuthEvent
}

class AuthViewModel(private val repository: AuthGateway) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()
    val sessionState: StateFlow<SessionState> = repository.sessionState

    private val _events = MutableSharedFlow<AuthEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<AuthEvent> = _events.asSharedFlow()

    fun restoreSession() {
        viewModelScope.launch { repository.restoreSession() }
    }

    fun onUsernameChanged(value: String) {
        _uiState.value = _uiState.value.copy(username = value, errorMessage = null)
    }

    fun onPasswordChanged(value: String) {
        _uiState.value = _uiState.value.copy(password = value, errorMessage = null)
    }

    fun onConfirmationChanged(value: String) {
        _uiState.value = _uiState.value.copy(confirmation = value, errorMessage = null)
    }

    fun onRememberChanged(value: Boolean) {
        _uiState.value = _uiState.value.copy(remember = value)
    }

    fun prepareRegister() {
        _uiState.update { it.copy(password = "", confirmation = "", errorMessage = null) }
    }

    fun prepareLogin() {
        _uiState.update { it.copy(password = "", confirmation = "", errorMessage = null) }
    }

    fun login() {
        val current = _uiState.value
        if (current.isSubmitting) return
        if (current.username.trim().isEmpty()) {
            showError("请输入用户名")
            return
        }
        if (current.password.isEmpty()) {
            showError("请输入密码")
            return
        }
        submit {
            repository.login(
                username = current.username,
                password = current.password.toCharArray(),
                remember = current.remember
            )
        }
    }

    fun register() {
        val current = _uiState.value
        if (current.isSubmitting) return
        when {
            current.username.trim().isEmpty() -> showError("请输入用户名")
            current.password.isEmpty() -> showError("请输入密码")
            current.password != current.confirmation -> showError("两次密码不一致")
            else -> submit {
                when (val result = repository.register(current.username, current.password.toCharArray())) {
                    is AuthResult.Success -> {
                        _uiState.update { it.copy(password = "", confirmation = "") }
                        _events.tryEmit(AuthEvent.Registered(result.session.username))
                        result
                    }
                    else -> result
                }
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun logout() {
        _uiState.value = AuthUiState()
        viewModelScope.launch { repository.logout() }
    }

    private fun submit(action: suspend () -> AuthResult) {
        _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = action()) {
                is AuthResult.Success -> Unit
                AuthResult.InvalidInput -> showError("请完整填写信息")
                AuthResult.UsernameTaken -> showError("用户名已存在")
                AuthResult.InvalidCredentials -> showError("用户名或密码错误")
                is AuthResult.Failure -> showError("操作失败，请稍后重试")
            }
            _uiState.value = _uiState.value.copy(isSubmitting = false)
        }
    }

    private fun showError(message: String) {
        _uiState.value = _uiState.value.copy(errorMessage = message, isSubmitting = false)
    }
}
