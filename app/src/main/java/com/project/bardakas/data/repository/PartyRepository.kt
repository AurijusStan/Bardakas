package com.project.bardakas.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.project.bardakas.data.model.Party
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class PartyRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
){
    private val currentUserId get() = auth.currentUser!!.uid

    private fun generateCode(): String =
        (1..6).map {('A'..'Z').random()}.joinToString("")

    suspend fun createParty(name: String): Result<Unit> = runCatching {
        val code = generateCode()
        val partyRef = firestore.collection("parties").document()
        val party = hashMapOf(
            "name" to name,
            "dmId" to currentUserId,
            "code" to code,
            "members" to listOf(currentUserId)
        )
        partyRef.set(party).await()
        partyRef.collection("members").document(currentUserId)
            .set(mapOf("role" to "dm")).await()
    }

    suspend fun joinParty(code: String): Result<Unit> = runCatching{
        val query = firestore.collection("parties")
            .whereEqualTo("code", code.uppercase())
            .get().await()
        if (query.isEmpty) error("Invalid code")
        val partyDoc = query.documents.first()
        val members = partyDoc.get("members") as? List<*> ?: emptyList<String>()
        if (currentUserId in members) error("Already in this party")
        firestore.runTransaction {transaction->
            transaction.update(
                partyDoc.reference,
                "members", members + currentUserId
            )
            transaction.set(
                partyDoc.reference.collection("members").document(currentUserId),
                mapOf("role" to "player")
            )
        }.await()
    }

    fun getMyParties(): Flow<List<Party>> = callbackFlow{
        val listener = firestore.collection("parties")
            .whereArrayContains("members", currentUserId)
            .addSnapshotListener {snapshot, error->
                if (error != null) {close(error); return@addSnapshotListener}
                val parties = snapshot?.documents?.map { doc ->
                    Party(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        dmId = doc.getString("dmId") ?: "",
                        code = doc.getString("code") ?: "",
                        members = (doc.get("members") as? List<*>)
                            ?.filterIsInstance<String>() ?: emptyList()
                    )
                } ?: emptyList()
                trySend(parties)
            }
        awaitClose {listener.remove()}
    }
}