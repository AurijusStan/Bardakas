package com.project.bardakas.ui.parties

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.bardakas.data.model.Party
import com.project.bardakas.data.repository.PartyRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class PartiesViewModel(private val repo: PartyRepository = PartyRepository()) : ViewModel(){

    sealed class PartiesState{
        object Idle : PartiesState()
        object Loading : PartiesState()
        data class Error(val message: String) : PartiesState()
    }

    private val _state = MutableStateFlow<PartiesState>(PartiesState.Idle)
    val state: StateFlow<PartiesState> = _state

    private val _parties = MutableStateFlow<List<Party>>(emptyList())
    val parties: StateFlow<List<Party>> = _parties

    init {
        loadParties()
    }

    private fun loadParties() = viewModelScope.launch{
        repo.getMyParties()
            .catch { _state.value = PartiesState.Error(it.message ?: "Failed to load parties")}
            .collect {_parties.value = it}
    }

    fun createParty(name: String) = viewModelScope.launch{
        _state.value = PartiesState.Loading
        repo.createParty(name)
            .onSuccess {_state.value = PartiesState.Idle}
            .onFailure {_state.value = PartiesState.Error(it.message ?: "Failed to create party")}
    }

    fun joinParty(code: String) = viewModelScope.launch{
        _state.value = PartiesState.Loading
        repo.joinParty(code)
            .onSuccess {_state.value = PartiesState.Idle }
            .onFailure {_state.value = PartiesState.Error(it.message ?: "Failed to join party")}
    }

    fun resetState(){_state.value = PartiesState.Idle}
}