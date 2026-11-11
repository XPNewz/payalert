package com.payalert.app.data.repository

import android.app.Activity
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.messaging.FirebaseMessaging
import com.payalert.app.data.model.NotificationPreferences
import com.payalert.app.data.model.User
import com.payalert.app.data.supabase.SupabaseDatabaseClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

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

    private suspend fun syncUserToSupabase(user: FirebaseUser, fallbackIdentifier: String = "") {
        val fcmToken = runCatching { messaging.token.await() }.getOrNull()
        val resolvedEmail = user.email?.takeIf { it.isNotBlank() }
            ?: user.phoneNumber?.takeIf { it.isNotBlank() }
            ?: fallbackIdentifier
        val resolvedName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: user.phoneNumber?.takeIf { it.isNotBlank() }
            ?: "PayAlert User"

        val userDoc = User(
            uid = user.uid,
            displayName = resolvedName,
            email = resolvedEmail,
            fcmToken = fcmToken
        )
        supabaseClient.upsertUser(userDoc)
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
            syncUserToSupabase(user, email.trim())
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Initiates Firebase Phone Auth SMS OTP verification for direct mobile login.
     * Automatically normalizes 10-digit numbers to +91 (India) unless country code is provided.
     */
    fun startPhoneVerification(
        rawPhone: String,
        activity: Activity,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onCodeSent: (String, PhoneAuthProvider.ForceResendingToken) -> Unit,
        onAutoVerified: (FirebaseUser) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val cleaned = rawPhone.trim().replace(" ", "").replace("-", "")
        val e164Phone = when {
            cleaned.startsWith("+") -> cleaned
            cleaned.length == 10 && cleaned.all { it.isDigit() } -> "+91$cleaned"
            else -> "+$cleaned"
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                auth.signInWithCredential(credential)
                    .addOnSuccessListener { result ->
                        val user = result.user
                        if (user != null) {
                            CoroutineScope(Dispatchers.IO).launch {
                                runCatching { syncUserToSupabase(user, e164Phone) }
                            }
                            onAutoVerified(user)
                        } else {
                            onFailure("Phone verification failed")
                        }
                    }
                    .addOnFailureListener { ex ->
                        onFailure(ex.localizedMessage ?: "Failed to sign in with mobile number")
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                onFailure(e.localizedMessage ?: "Mobile verification failed")
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                onCodeSent(verificationId, token)
            }
        }

        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(e164Phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }

        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    /**
     * Completes mobile number sign-in with the received 6-digit SMS OTP.
     */
    suspend fun verifyPhoneOtp(verificationId: String, otpCode: String): Result<FirebaseUser> {
        return try {
            val credential = PhoneAuthProvider.getCredential(verificationId, otpCode.trim())
            val result = auth.signInWithCredential(credential).await()
            val user = result.user ?: throw IllegalStateException("OTP verification failed")
            syncUserToSupabase(user)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Federated OAuth sign-in supporting Google ("google.com") and Microsoft / Outlook ("microsoft.com").
     */
    suspend fun signInWithOAuthProvider(providerId: String, activity: Activity): Result<FirebaseUser> {
        return try {
            val pendingTask = auth.pendingAuthResult
            val result = if (pendingTask != null) {
                pendingTask.await()
            } else {
                val builder = OAuthProvider.newBuilder(providerId).apply {
                    addCustomParameter("prompt", "select_account")
                    if (providerId == "microsoft.com") {
                        setScopes(listOf("User.Read", "email", "profile"))
                    }
                }
                auth.startActivityForSignInWithProvider(activity, builder.build()).await()
            }
            val user = result.user ?: throw IllegalStateException("Provider sign in failed")
            syncUserToSupabase(user)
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
