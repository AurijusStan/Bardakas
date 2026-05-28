package com.project.bardakas.ui.members

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.bardakas.data.model.Member
import com.project.bardakas.data.repository.PartyManagementRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MembersViewModel(
    private val partyId: String,
    private val repo: PartyManagementRepository = PartyManagementRepository()
) : ViewModel() {

    sealed class MembersState {
        object Idle : MembersState()
        object Left : MembersState()
        data class Error(val message: String) : MembersState()
    }

    private val _state = MutableStateFlow<MembersState>(MembersState.Idle)
    val state: StateFlow<MembersState> = _state

    private val _members = MutableStateFlow<List<Member>>(emptyList())
    val members: StateFlow<List<Member>> = _members

    private val _dmId = MutableStateFlow("")
    val dmId: StateFlow<String> = _dmId

    private val _partyName = MutableStateFlow("")
    val partyName: StateFlow<String> = _partyName

    val currentUserId = repo.currentUserId

    init {
        viewModelScope.launch {
            _dmId.value = repo.getDmId(partyId)
            _partyName.value = repo.getPartyName(partyId)
            repo.getMembers(partyId)
                .catch { _state.value = MembersState.Error(it.message ?: "Failed to load") }
                .collect { rawMembers ->
                    _members.value = repo.enrichMembersWithUsernames(rawMembers)
                }
        }
    }

    fun kickMember(userId: String) = viewModelScope.launch {
        repo.kickMember(partyId, userId)
            .onFailure { _state.value = MembersState.Error(it.message ?: "Failed to kick") }
    }

    fun leaveParty() = viewModelScope.launch {
        repo.leaveParty(partyId)
            .onSuccess { _state.value = MembersState.Left }
            .onFailure { _state.value = MembersState.Error(it.message ?: "Failed to leave") }
    }

    fun clearError() { _state.value = MembersState.Idle }
}

class MembersViewModelFactory(private val partyId: String) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return MembersViewModel(partyId) as T
    }
}