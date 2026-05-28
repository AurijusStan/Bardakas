package com.project.bardakas.ui.pdf

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.bardakas.data.repository.PdfRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import android.content.Context
import java.io.File

class PdfUploadViewModel(
    private val partyId: String,
    private val repo: PdfRepository = PdfRepository()
) : ViewModel() {

    sealed class UploadState {
        object Idle : UploadState()
        object Uploading : UploadState()
        object WaitingForExtraction : UploadState()
        data class Done(val documentId: String) : UploadState()
        data class Error(val message: String) : UploadState()
    }

    private val _state = MutableStateFlow<UploadState>(UploadState.Idle)
    val state: StateFlow<UploadState> = _state

    val title = MutableStateFlow("")
    val visibility = MutableStateFlow("private")
    val characterClass = MutableStateFlow("Unknown")

    fun upload(context: Context, fileUri: Uri, fileName: String) = viewModelScope.launch {
        if (title.value.isBlank()) {
            _state.value = UploadState.Error("Please enter a title")
            return@launch
        }
        _state.value = UploadState.Uploading
        repo.uploadPdf(
            context = context,
            partyId = partyId,
            title = title.value,
            visibility = visibility.value,
            characterClass = characterClass.value.takeUnless { it == "Unknown" }.orEmpty(),
            fileUri = fileUri,
            fileName = fileName
        )
            .onSuccess { documentId ->
                _state.value = UploadState.WaitingForExtraction
                repo.watchFieldsReady(partyId, documentId)
                    .collect { ready ->
                        if (ready) _state.value = UploadState.Done(documentId)
                    }
            }
            .onFailure { _state.value = UploadState.Error(it.message ?: "Upload failed") }
    }
}

class PdfUploadViewModelFactory(private val partyId: String) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return PdfUploadViewModel(partyId) as T
    }
}
