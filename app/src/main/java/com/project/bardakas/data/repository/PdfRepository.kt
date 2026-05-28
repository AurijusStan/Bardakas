package com.project.bardakas.data.repository

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.project.bardakas.data.model.PdfField
import com.project.bardakas.data.model.PdfGroup
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import android.content.Context

class PdfRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val currentUserId get() = auth.currentUser!!.uid

    private fun groupsData(groups: List<PdfGroup>): List<Map<String, Any>> =
        groups.map { group ->
            mapOf(
                "id" to group.id,
                "name" to group.name,
                "fields" to group.fields.map { field ->
                    mapOf(
                        "id" to field.id,
                        "pdfFieldName" to field.pdfFieldName,
                        "label" to field.label,
                        "type" to field.type,
                        "value" to field.value,
                        "group" to field.group
                    )
                }
            )
        }

    suspend fun uploadPdf(
        context: Context,
        partyId: String,
        title: String,
        visibility: String,
        characterClass: String,
        fileUri: Uri,
        fileName: String
    ): Result<String> = runCatching {
        val now = System.currentTimeMillis()
        val docRef = firestore.collection("parties").document(partyId)
            .collection("documents")
            .add(mapOf(
                "authorId" to currentUserId,
                "title" to title,
                "type" to "pdf",
                "visibility" to visibility,
                "characterClass" to characterClass,
                "fieldsReady" to false,
                "createdAt" to now,
                "updatedAt" to now
            )).await()

        val documentId = docRef.id
        val storagePath = "pdfs/$partyId/$documentId/$fileName"

        val bytes = context.contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
            ?: error("Could not read file")

        storage.reference.child(storagePath).putBytes(bytes).await()

        docRef.update("storageRef", storagePath).await()

        documentId
    }

    fun watchFieldsReady(partyId: String, documentId: String): Flow<Boolean> = callbackFlow {
        val listener = firestore.collection("parties").document(partyId)
            .collection("documents").document(documentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val ready = snapshot?.getBoolean("fieldsReady") ?: false
                trySend(ready)
            }
        awaitClose { listener.remove() }
    }

    fun getPdfGroups(partyId: String, documentId: String): Flow<List<PdfGroup>> = callbackFlow {
        val listener = firestore.collection("parties").document(partyId)
            .collection("documents").document(documentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val rawGroups = snapshot?.get("groups") as? List<*> ?: emptyList<Any>()
                val groups = rawGroups.mapNotNull { rawGroup ->
                    val group = rawGroup as? Map<*, *> ?: return@mapNotNull null
                    val rawFields = group["fields"] as? List<*> ?: emptyList<Any>()
                    PdfGroup(
                        id = group["id"] as? String ?: "",
                        name = group["name"] as? String ?: "",
                        fields = rawFields.mapNotNull { rawField ->
                            val field = rawField as? Map<*, *> ?: return@mapNotNull null
                            PdfField(
                                id = field["id"] as? String ?: "",
                                pdfFieldName = field["pdfFieldName"] as? String ?: "",
                                label = field["label"] as? String ?: "",
                                type = field["type"] as? String ?: "text",
                                value = field["value"] as? String ?: "",
                                group = field["group"] as? String ?: "other"
                            )
                        }
                    )
                }
                trySend(groups)
            }
        awaitClose { listener.remove() }
    }

    fun watchSpellSlotMaxByLevel(partyId: String, documentId: String): Flow<Map<Int, Int>> =
        callbackFlow {
            val listener = firestore.collection("parties").document(partyId)
                .collection("documents").document(documentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) { close(error); return@addSnapshotListener }
                    val rawMax = snapshot?.get("spellSlotMaxByLevel") as? Map<*, *> ?: emptyMap<Any, Any>()
                    val maxByLevel = rawMax.mapNotNull { (rawLevel, rawMaxSlots) ->
                        val level = rawLevel.toString().toIntOrNull() ?: return@mapNotNull null
                        val maxSlots = when (rawMaxSlots) {
                            is Number -> rawMaxSlots.toInt()
                            is String -> rawMaxSlots.toIntOrNull()
                            else -> null
                        } ?: return@mapNotNull null

                        level to maxSlots
                    }.toMap()

                    trySend(maxByLevel)
                }

            awaitClose { listener.remove() }
        }

    fun watchCharacterClass(partyId: String, documentId: String): Flow<String> =
        callbackFlow {
            val listener = firestore.collection("parties").document(partyId)
                .collection("documents").document(documentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) { close(error); return@addSnapshotListener }
                    trySend(snapshot?.getString("characterClass").orEmpty())
                }

            awaitClose { listener.remove() }
        }

    fun watchSpellSlotSpentByLevel(partyId: String, documentId: String): Flow<Map<Int, Int>> =
        callbackFlow {
            val listener = firestore.collection("parties").document(partyId)
                .collection("documents").document(documentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) { close(error); return@addSnapshotListener }
                    val rawSpent = snapshot?.get("spellSlotSpentByLevel") as? Map<*, *> ?: emptyMap<Any, Any>()
                    val spentByLevel = rawSpent.mapNotNull { (rawLevel, rawSpentSlots) ->
                        val level = rawLevel.toString().toIntOrNull() ?: return@mapNotNull null
                        val spentSlots = when (rawSpentSlots) {
                            is Number -> rawSpentSlots.toInt()
                            is String -> rawSpentSlots.toIntOrNull()
                            else -> null
                        } ?: return@mapNotNull null

                        level to spentSlots
                    }.toMap()

                    trySend(spentByLevel)
                }

            awaitClose { listener.remove() }
        }

    fun watchSpellSlotHighestLevel(partyId: String, documentId: String): Flow<Int?> =
        callbackFlow {
            val listener = firestore.collection("parties").document(partyId)
                .collection("documents").document(documentId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) { close(error); return@addSnapshotListener }
                    val highestLevel = when (val rawLevel = snapshot?.get("spellSlotHighestLevel")) {
                        is Number -> rawLevel.toInt()
                        is String -> rawLevel.toIntOrNull()
                        else -> null
                    }

                    trySend(highestLevel)
                }

            awaitClose { listener.remove() }
        }

    suspend fun updateFieldValue(
        partyId: String,
        documentId: String,
        groupId: String,
        fieldId: String,
        value: String,
        currentGroups: List<PdfGroup>
    ): Result<Unit> = runCatching {
        val updatedGroups = currentGroups.map { group ->
            if (group.id == groupId) {
                group.copy(fields = group.fields.map { field ->
                    if (field.id == fieldId) field.copy(value = value) else field
                })
            } else group
        }
        firestore.collection("parties").document(partyId)
            .collection("documents").document(documentId)
            .update("groups", groupsData(updatedGroups)).await()
    }

    suspend fun updateSpellSlotLevel(
        partyId: String,
        documentId: String,
        level: Int,
        maxSlots: Int,
        spentSlots: Int,
        groups: List<PdfGroup>
    ): Result<Unit> = runCatching {
        firestore.collection("parties").document(partyId)
            .collection("documents").document(documentId)
            .update(
                mapOf(
                    "groups" to groupsData(groups),
                    "spellSlotMaxByLevel.$level" to maxSlots,
                    "spellSlotSpentByLevel.$level" to spentSlots
                )
            ).await()
    }

    suspend fun updateSpellSlotHighestLevel(
        partyId: String,
        documentId: String,
        highestLevel: Int
    ): Result<Unit> = runCatching {
        firestore.collection("parties").document(partyId)
            .collection("documents").document(documentId)
            .update("spellSlotHighestLevel", highestLevel).await()
    }

    suspend fun updateRestState(
        partyId: String,
        documentId: String,
        groups: List<PdfGroup>,
        spellSlotSpentByLevel: Map<Int, Int>
    ): Result<Unit> = runCatching {
        firestore.collection("parties").document(partyId)
            .collection("documents").document(documentId)
            .update(
                mapOf(
                    "groups" to groupsData(groups),
                    "spellSlotSpentByLevel" to spellSlotSpentByLevel
                )
            ).await()
    }

    suspend fun saveRemappedGroups(
        partyId: String,
        documentId: String,
        groups: List<PdfGroup>
    ): Result<Unit> = runCatching {
        firestore.collection("parties").document(partyId)
            .collection("documents").document(documentId)
            .update(mapOf(
                "groups" to groupsData(groups),
                "remapped" to true
            )).await()
    }
}
