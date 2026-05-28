package com.project.bardakas.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class ProfileRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    val currentUser get() = auth.currentUser

    suspend fun getUsername(): String {
        val uid = auth.currentUser?.uid ?: return ""
        return firestore.collection("users").document(uid)
            .get().await().getString("username") ?: ""
    }

    suspend fun updateUsername(newUsername: String): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not logged in")
        val oldUsername = getUsername()

        if (newUsername == oldUsername) return@runCatching

        val taken = firestore.collection("usernames").document(newUsername).get().await().exists()
        if (taken) error("Username already taken")

        val batch = firestore.batch()
        batch.update(
            firestore.collection("users").document(uid),
            "username", newUsername
        )
        batch.set(
            firestore.collection("usernames").document(newUsername),
            mapOf("userId" to uid)
        )
        batch.delete(firestore.collection("usernames").document(oldUsername))
        batch.commit().await()
    }

    fun signOut() = auth.signOut()
}
