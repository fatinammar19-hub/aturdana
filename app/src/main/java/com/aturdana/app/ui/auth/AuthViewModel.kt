package com.aturdana.app.ui.auth

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aturdana.app.appContainer
import com.aturdana.app.data.repository.AuthResult
import com.aturdana.app.util.messageRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface AuthState {
    data object Idle : AuthState
    data object Loading : AuthState
    data object Success : AuthState
    data class Error(@StringRes val messageRes: Int) : AuthState
}

class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val container = app.appContainer

    private val _state = MutableStateFlow<AuthState>(AuthState.Idle)
    val state: StateFlow<AuthState> = _state

    fun login(identifier: String, password: String) {
        if (_state.value is AuthState.Loading) return
        _state.value = AuthState.Loading
        viewModelScope.launch {
            _state.value = handle(container.authRepository.login(identifier, password))
        }
    }

    fun register(username: String, email: String, password: String) {
        if (_state.value is AuthState.Loading) return
        _state.value = AuthState.Loading
        viewModelScope.launch {
            _state.value = handle(container.authRepository.register(username, email, password))
        }
    }

    /** Mengirim email reset password; mengembalikan pesan error (res string) atau null bila berhasil. */
    suspend fun sendPasswordReset(email: String): Int? =
        container.authRepository.sendPasswordReset(email)?.messageRes()

    private fun handle(result: AuthResult): AuthState = when (result) {
        is AuthResult.Success -> {
            container.session.saveLogin(result.userId)
            AuthState.Success
        }
        is AuthResult.Failure -> AuthState.Error(result.error.messageRes())
    }
}
