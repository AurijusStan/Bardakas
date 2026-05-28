package com.project.bardakas.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.project.bardakas.data.model.Member
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class PartyManagementRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    val currentUserId get() = auth.currentUser!!.uid

    fun getMembers(partyId: String): Flow<List<Member>> = callbackFlow {
        val listener = firestore.collection("parties").document(partyId)
            .collection("members")
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val userIds = snapshot?.documents?.map { it.id } ?: emptyList()
                trySend(userIds.map { userId ->
                    Member(
                        userId = userId,
                        role = snapshot?.documents
                            ?.find { it.id == userId }
                            ?.getString("role") ?: "player"
                    )
                })
            }
        awaitClose { listener.remove() }
    }

    suspend fun enrichMembersWithUsernames(members: List<Member>): List<Member> {
        return members.map { member ->
            val username = firestore.collection("users").document(member.userId)
                .get().await().getString("username") ?: "Unknown"
            member.copy(username = username)
        }
    }

    suspend fun kickMember(partyId: String, userId: String): Result<Unit> = runCatching {
        val partyRef = firestore.collection("parties").document(partyId)
        val party = partyRef.get().await()
        val members = (party.get("members") as? List<*>)
            ?.filterIsInstance<String>() ?: emptyList()
        firestore.runTransaction { transaction ->
            transaction.update(partyRef, "members", members - userId)
            transaction.delete(
                partyRef.collection("members").document(userId)
            )
        }.await()
    }

    suspend fun leaveParty(partyId: String): Result<Unit> =
        kickMember(partyId, currentUserId)

    suspend fun getDmId(partyId: String): String =
        firestore.collection("parties").document(partyId)
            .get().await().getString("dmId") ?: ""

    suspend fun getPartyName(partyId: String): String =
        firestore.collection("parties").document(partyId)
            .get().await().getString("name") ?: ""
}