package com.project.bardakas.data.repository

import com.google.firebase.auth.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
){
    val currentUser get() = auth.currentUser

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> =
        runCatching {auth.signInWithEmailAndPassword(email, password).await().user!!}

    suspend fun registerWithEmail(email: String, password: String): Result<FirebaseUser> =
        runCatching {auth.createUserWithEmailAndPassword(email, password).await().user!!}

    suspend fun signInWithGoogle(idToken: String): Result<FirebaseUser> =
        runCatching{
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            auth.signInWithCredential(credential).await().user!!
        }

    suspend fun isUsernameTaken(username: String): Boolean =
        firestore.collection("usernames").document(username).get().await().exists()

    suspend fun saveUsername(userId: String, username: String){
        val batch = firestore.batch()
        batch.set(
            firestore.collection("users").document(userId),
            mapOf("username" to username, "email" to auth.currentUser?.email)
        )
        batch.set(
            firestore.collection("usernames").document(username),
            mapOf("userId" to userId)
        )
        batch.commit().await()
    }

    suspend fun hasUsername(userId: String): Boolean =
        firestore.collection("users").document(userId).get().await()
            .getString("username") != null

    fun signOut() = auth.signOut()
}