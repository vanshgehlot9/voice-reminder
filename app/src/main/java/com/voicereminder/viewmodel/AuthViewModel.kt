package com.voicereminder.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voicereminder.network.AuthManager
import com.voicereminder.network.RhiviiBackendClient
import com.voicereminder.network.SupabaseAuthClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Success : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel : ViewModel() {
    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    fun login(email: String, password: String, context: Context? = null) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Email and password cannot be empty.")
            return
        }

        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = SupabaseAuthClient.signIn(email.trim(), password)
            if (result.success && !result.accessToken.isNullOrBlank()) {
                AuthManager.accessToken = result.accessToken
                context?.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE)?.edit()?.apply {
                    result.email?.let { putString("email", it) }
                    result.fullName?.let { putString("full_name", it) }
                    apply()
                }
                // Sync all RHIVII cloud modules immediately after sign-in
                if (context != null) {
                    runCatching {
                        com.voicereminder.network.RhiviiCloudSync.syncAll(context)
                    }.onFailure { e ->
                        Log.w("AuthViewModel", "Cloud sync skipped: ${e.message}")
                    }
                }
                _authState.value = AuthState.Success
            } else {
                _authState.value = AuthState.Error(result.errorMessage ?: "Incorrect email or password.")
            }
        }
    }

    fun updateServerUrl(url: String) {
        AuthManager.baseUrl = url
        _authState.value = AuthState.Idle
    }

    fun resetState() {
        _authState.value = AuthState.Idle
    }
}
