package com.project.bardakas.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.project.bardakas.data.model.Document
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await

class DocumentRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val currentUserId get() = auth.currentUser!!.uid

    fun getDocuments(partyId: String): Flow<List<Document>> = callbackFlow {
        val listener = firestore
            .collection("parties").document(partyId)
            .collection("documents")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val docs = snapshot?.documents?.mapNotNull { doc ->
                    val visibility = doc.getString("visibility") ?: "private"
                    val authorId = doc.getString("authorId") ?: ""
                    if (visibility == "party" || authorId == currentUserId) {
                        Document(
                            id = doc.id,
                            authorId = authorId,
                            title = doc.getString("title") ?: "Untitled",
                            type = doc.getString("type") ?: "note",
                            visibility = visibility,
                            folderId = doc.getString("folderId"),
                            content = doc.getString("content") ?: "",
                            createdAt = doc.getLong("createdAt") ?: 0L,
                            updatedAt = doc.getLong("updatedAt") ?: 0L
                        )
                    } else null
                } ?: emptyList()
                trySend(docs)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createNote(partyId: String, title: String, content: String, visibility: String): Result<Unit> =
        runCatching {
            val now = System.currentTimeMillis()
            firestore.collection("parties").document(partyId)
                .collection("documents")
                .add(mapOf(
                    "authorId" to currentUserId,
                    "title" to title,
                    "type" to "note",
                    "visibility" to visibility,
                    "content" to content,
                    "createdAt" to now,
                    "updatedAt" to now
                )).await()
        }

    suspend fun updateNote(partyId: String, documentId: String, title: String, content: String, visibility: String): Result<Unit> =
        runCatching {
            firestore.collection("parties").document(partyId)
                .collection("documents").document(documentId)
                .update(mapOf(
                    "title" to title,
                    "content" to content,
                    "visibility" to visibility,
                    "updatedAt" to System.currentTimeMillis()
                )).await()
        }

    suspend fun deleteDocument(partyId: String, documentId: String): Result<Unit> =
        runCatching {
            firestore.collection("parties").document(partyId)
                .collection("documents").document(documentId)
                .delete().await()
        }

    suspend fun updateVisibility(partyId: String, documentId: String, visibility: String): Result<Unit> =
        runCatching {
            firestore.collection("parties").document(partyId)
                .collection("documents").document(documentId)
                .update("visibility", visibility).await()
        }

    suspend fun getDocument(partyId: String, documentId: String): Result<Document> =
        runCatching {
            val doc = firestore.collection("parties").document(partyId)
                .collection("documents").document(documentId)
                .get().await()
            Document(
                id = doc.id,
                authorId = doc.getString("authorId") ?: "",
                title = doc.getString("title") ?: "Untitled",
                type = doc.getString("type") ?: "note",
                visibility = doc.getString("visibility") ?: "private",
                folderId = doc.getString("folderId"),
                content = doc.getString("content") ?: "",
                createdAt = doc.getLong("createdAt") ?: 0L,
                updatedAt = doc.getLong("updatedAt") ?: 0L
            )
        }
}