package com.project.bardakas.ui.auth

import androidx.lifecycle.*
import com.project.bardakas.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel(private val repo: AuthRepository = AuthRepository()) : ViewModel(){

    sealed class AuthState{
        object Idle : AuthState()
        object Loading : AuthState()
        data class Success(val needsUsername: Boolean) : AuthState()
        data class Error(val message: String) : AuthState()
    }

    private val _state = MutableStateFlow<AuthState>(AuthState.Idle)
    val state: StateFlow<AuthState> = _state

    fun signInWithEmail(email: String, password: String) = viewModelScope.launch{
        _state.value = AuthState.Loading
        repo.signInWithEmail(email, password)
            .onSuccess{user->
                val needsUsername = !repo.hasUsername(user.uid)
                _state.value = AuthState.Success(needsUsername)
            }
            .onFailure {_state.value = AuthState.Error(it.message ?: "Sign in failed")}
    }

    fun registerWithEmail(email: String, password: String) = viewModelScope.launch{
        _state.value = AuthState.Loading
        repo.registerWithEmail(email, password)
            .onSuccess {_state.value = AuthState.Success(needsUsername = true)}
            .onFailure {_state.value = AuthState.Error(it.message ?: "Registration failed")}
    }

    fun signInWithGoogle(idToken: String) = viewModelScope.launch{
        _state.value = AuthState.Loading
        repo.signInWithGoogle(idToken)
            .onSuccess{user->
                val needsUsername = !repo.hasUsername(user.uid)
                _state.value = AuthState.Success(needsUsername)
            }
            .onFailure { _state.value = AuthState.Error(it.message ?: "Google sign in failed")}
    }

    fun saveUsername(username: String) = viewModelScope.launch{
        _state.value = AuthState.Loading
        val userId = repo.currentUser?.uid ?: return@launch
        if (repo.isUsernameTaken(username)){
            _state.value = AuthState.Error("Username already taken")
            return@launch
        }
        runCatching{repo.saveUsername(userId, username)}
            .onSuccess{_state.value = AuthState.Success(needsUsername = false)}
            .onFailure{_state.value = AuthState.Error(it.message ?: "Failed to save username")}
    }

    fun resetState(){_state.value = AuthState.Idle}
}