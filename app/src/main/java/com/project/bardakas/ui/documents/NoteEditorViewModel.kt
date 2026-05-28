package com.project.bardakas.ui.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.project.bardakas.data.repository.DocumentRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class NoteEditorViewModel(
    private val partyId: String,
    private val documentId: String?,
    private val repo: DocumentRepository = DocumentRepository()
) : ViewModel() {

    sealed class EditorState {
        object Idle : EditorState()
        object Saving : EditorState()
        object Saved : EditorState()
        data class Error(val message: String) : EditorState()
    }

    private val _state = MutableStateFlow<EditorState>(EditorState.Idle)
    val state: StateFlow<EditorState> = _state

    val title = MutableStateFlow("")
    val content = MutableStateFlow("")
    val visibility = MutableStateFlow("private")

    private val _isOwner = MutableStateFlow(true)
    val isOwner: StateFlow<Boolean> = _isOwner

    private val _isPreviewMode = MutableStateFlow(false)
    val isPreviewMode: StateFlow<Boolean> = _isPreviewMode

    val isNewNote get() = documentId == null || documentId == "new"
    private val currentUserId get() = FirebaseAuth.getInstance().currentUser!!.uid

    init {
        if (!isNewNote) {
            viewModelScope.launch {
                repo.getDocument(partyId, documentId!!)
                    .onSuccess { doc ->
                        title.value = doc.title
                        content.value = doc.content
                        visibility.value = doc.visibility
                        _isOwner.value = doc.authorId == currentUserId
                        _isPreviewMode.value = doc.authorId != currentUserId
                    }
                    .onFailure {
                        _state.value = EditorState.Error(it.message ?: "Failed to load note")
                    }
            }
        }
    }

    fun togglePreviewMode() { _isPreviewMode.value = !_isPreviewMode.value }

    fun save() = viewModelScope.launch {
        _state.value = EditorState.Saving
        val result = if (isNewNote) {
            repo.createNote(partyId, title.value, content.value, visibility.value)
        } else {
            repo.updateNote(partyId, documentId!!, title.value, content.value, visibility.value)
        }
        result
            .onSuccess { _state.value = EditorState.Saved }
            .onFailure { _state.value = EditorState.Error(it.message ?: "Failed to save") }
    }
}

class NoteEditorViewModelFactory(
    private val partyId: String,
    private val documentId: String?
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return NoteEditorViewModel(partyId, documentId) as T
    }
}
