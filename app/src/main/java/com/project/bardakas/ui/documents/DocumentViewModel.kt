package com.project.bardakas.ui.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.project.bardakas.data.model.Document
import com.project.bardakas.data.repository.DocumentRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DocumentsViewModel(
    private val partyId: String,
    private val repo: DocumentRepository = DocumentRepository()
) : ViewModel(){

    sealed class SortOrder{object ByDate : SortOrder(); object ByName : SortOrder()}

    private val _documents = MutableStateFlow<List<Document>>(emptyList())
    private val _sortOrder = MutableStateFlow<SortOrder>(SortOrder.ByDate)
    private val _error = MutableStateFlow<String?>(null)

    val sortOrder: StateFlow<SortOrder> = _sortOrder
    val error: StateFlow<String?> = _error

    val documents: StateFlow<List<Document>> = combine(_documents, _sortOrder){docs, order ->
        when (order){
            is SortOrder.ByDate -> docs.sortedByDescending {it.updatedAt}
            is SortOrder.ByName -> docs.sortedBy {it.title.lowercase()}
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentUserId: String get() = FirebaseAuth.getInstance().currentUser!!.uid

    fun toggleVisibility(document: Document) = viewModelScope.launch {
        val newVisibility = if (document.visibility == "private") "party" else "private"
        repo.updateVisibility(partyId, document.id, newVisibility)
            .onFailure { _error.value = it.message }
    }

    init {
        viewModelScope.launch{
            repo.getDocuments(partyId)
                .catch {_error.value = it.message}
                .collect {_documents.value = it}
        }
    }

    fun setSortOrder(order: SortOrder){_sortOrder.value = order}

    fun deleteDocument(documentId: String) = viewModelScope.launch{
        repo.deleteDocument(partyId, documentId)
            .onFailure {_error.value = it.message}
    }

    fun clearError() {_error.value = null}
}

class DocumentsViewModelFactory(private val partyId: String) : ViewModelProvider.Factory{
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return DocumentsViewModel(partyId) as T
    }
}