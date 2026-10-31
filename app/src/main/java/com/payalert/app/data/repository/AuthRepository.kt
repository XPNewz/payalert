package com.payalert.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.messaging.FirebaseMessaging
import com.payalert.app.data.model.NotificationPreferences
import com.payalert.app.data.model.User
import com.payalert.app.data.supabase.SupabaseDatabaseClient
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val supabaseClient: SupabaseDatabaseClient = SupabaseDatabaseClient(),
    private val messaging: FirebaseMessaging = FirebaseMessaging.getInstance()
) {

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    val authStateFlow: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { currentAuth ->
            trySend(currentAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun register(name: String, email: String, pass: String): Result<FirebaseUser> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), pass).await()
            val user = result.user ?: throw IllegalStateException("User creation failed")

            // Update display name in Auth
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(name.trim())
                .build()
            user.updateProfile(profileUpdates).await()

            // Save user profile in Supabase
            val fcmToken = runCatching { messaging.token.await() }.getOrNull()
            val userDoc = User(
                uid = user.uid,
                displayName = name.trim(),
                email = email.trim(),
                fcmToken = fcmToken,
                notificationPreferences = NotificationPreferences()
            )
            supabaseClient.upsertUser(userDoc)

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signIn(email: String, pass: String): Result<FirebaseUser> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), pass).await()
            val user = result.user ?: throw IllegalStateException("Sign in failed")

            val fcmToken = runCatching { messaging.token.await() }.getOrNull()

            // Sync user to Supabase
            val userDoc = User(
                uid = user.uid,
                displayName = user.displayName ?: "User",
                email = user.email ?: email.trim(),
                fcmToken = fcmToken
            )
            supabaseClient.upsertUser(userDoc)

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signOut() {
        auth.signOut()
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        val user = currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(newName.trim())
                .build()
            user.updateProfile(profileUpdates).await()

            val userDoc = User(
                uid = user.uid,
                displayName = newName.trim(),
                email = user.email ?: ""
            )
            supabaseClient.upsertUser(userDoc)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateFcmToken(uid: String, token: String) {
        if (uid.isBlank() || token.isBlank()) return
        supabaseClient.updateUserFcmToken(uid, token)
    }

    suspend fun getUserProfile(uid: String): Result<User?> {
        return try {
            val users = supabaseClient.getUsersByIds(listOf(uid)).getOrNull()
            Result.success(users?.firstOrNull())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
