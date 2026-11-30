package com.aturdana.app.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aturdana.app.appContainer
import com.aturdana.app.data.local.User
import com.aturdana.app.data.repository.AuthResult
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    private val container = app.appContainer
    private val userId = container.session.userId

    val user: StateFlow<User?> = container.authRepository.observeUser(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun updateProfile(username: String): AuthResult =
        container.authRepository.updateUsername(userId, username)
}
