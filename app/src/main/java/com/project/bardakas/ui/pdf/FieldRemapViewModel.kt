package com.project.bardakas.ui.pdf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.bardakas.data.model.PdfField
import com.project.bardakas.data.model.PdfGroup
import com.project.bardakas.data.repository.PdfRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class FieldRemapViewModel(
    private val partyId: String,
    private val documentId: String,
    private val repo: PdfRepository = PdfRepository()
) : ViewModel() {

    sealed class RemapState {
        object Idle : RemapState()
        object Loading : RemapState()
        object Saved : RemapState()
        data class Error(val message: String) : RemapState()
    }

    private val _state = MutableStateFlow<RemapState>(RemapState.Idle)
    val state: StateFlow<RemapState> = _state

    private val _groups = MutableStateFlow<List<PdfGroup>>(emptyList())
    val groups: StateFlow<List<PdfGroup>> = _groups

    private val _movingField = MutableStateFlow<Pair<String, String>?>(null)
    val movingField: StateFlow<Pair<String, String>?> = _movingField

    init {
        viewModelScope.launch {
            repo.getPdfGroups(partyId, documentId)
                .take(1) // only take initial snapshot, user edits locally
                .collect { _groups.value = it }
        }
    }

    fun renameField(groupId: String, fieldId: String, newLabel: String) {
        _groups.value = _groups.value.map { group ->
            if (group.id == groupId) {
                group.copy(fields = group.fields.map { field ->
                    if (field.id == fieldId) field.copy(label = newLabel) else field
                })
            } else group
        }
    }

    fun renameGroup(groupId: String, newName: String) {
        _groups.value = _groups.value.map { group ->
            if (group.id == groupId) group.copy(name = newName) else group
        }
    }

    fun startMovingField(groupId: String, fieldId: String) {
        _movingField.value = groupId to fieldId
    }

    fun moveFieldToGroup(targetGroupId: String) {
        val (sourceGroupId, fieldId) = _movingField.value ?: return
        if (sourceGroupId == targetGroupId) { _movingField.value = null; return }

        val field = _groups.value
            .find { it.id == sourceGroupId }
            ?.fields?.find { it.id == fieldId } ?: return

        _groups.value = _groups.value.map { group ->
            when (group.id) {
                sourceGroupId -> group.copy(
                    fields = group.fields.filter { it.id != fieldId }
                )
                targetGroupId -> group.copy(
                    fields = group.fields + field.copy(group = targetGroupId)
                )
                else -> group
            }
        }
        _movingField.value = null
    }

    fun cancelMove() { _movingField.value = null }

    fun addGroup() {
        val newId = "custom_${System.currentTimeMillis()}"
        _groups.value += PdfGroup(
                    id = newId,
                    name = "New Group",
                    fields = emptyList()
                )
    }

    fun save() = viewModelScope.launch {
        _state.value = RemapState.Loading
        repo.saveRemappedGroups(partyId, documentId, _groups.value)
            .onSuccess { _state.value = RemapState.Saved }
            .onFailure { _state.value = RemapState.Error(it.message ?: "Failed to save") }
    }

    fun deleteField(groupId: String, fieldId: String) {
        _groups.value = _groups.value.map { group ->
            if (group.id == groupId) {
                group.copy(fields = group.fields.filter { it.id != fieldId })
            } else group
        }
    }
}

class FieldRemapViewModelFactory(
    private val partyId: String,
    private val documentId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return FieldRemapViewModel(partyId, documentId) as T
    }
}
