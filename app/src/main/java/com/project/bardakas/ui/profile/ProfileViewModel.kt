package com.project.bardakas.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.bardakas.data.repository.ProfileRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repo: ProfileRepository = ProfileRepository()
) : ViewModel() {

    sealed class ProfileState {
        object Idle : ProfileState()
        object Loading : ProfileState()
        object Saved : ProfileState()
        object SignedOut : ProfileState()
        data class Error(val message: String) : ProfileState()
    }

    private val _state = MutableStateFlow<ProfileState>(ProfileState.Idle)
    val state: StateFlow<ProfileState> = _state

    val username = MutableStateFlow("")
    val email = MutableStateFlow("")

    init {
        viewModelScope.launch {
            email.value = repo.currentUser?.email ?: ""
            username.value = repo.getUsername()
        }
    }

    fun saveUsername() = viewModelScope.launch {
        _state.value = ProfileState.Loading
        repo.updateUsername(username.value.trim())
            .onSuccess { _state.value = ProfileState.Saved }
            .onFailure { _state.value = ProfileState.Error(it.message ?: "Failed to update") }
    }

    fun signOut() {
        repo.signOut()
        _state.value = ProfileState.SignedOut
    }

    fun resetState() { _state.value = ProfileState.Idle }
}