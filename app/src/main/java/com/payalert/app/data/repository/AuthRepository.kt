package com.payalert.app.data.repository

import android.app.Activity
import android.content.ActivityNotFoundException
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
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

    private fun extractProfileString(profile: Map<String, Any>?, vararg keys: String): String? {
        if (profile == null) return null
        for (key in keys) {
            val value = (profile[key] as? String)?.trim()
            if (!value.isNullOrBlank()) return value
        }
        return null
    }

    private suspend fun syncUserToSupabase(
        user: FirebaseUser,
        fallbackIdentifier: String = "",
        fallbackName: String? = null
    ) {
        val fcmToken = runCatching { messaging.token.await() }.getOrNull()
        val providerEmail = user.providerData
            .firstNotNullOfOrNull { info -> info.email?.takeIf { it.isNotBlank() } }
        val providerName = user.providerData
            .firstNotNullOfOrNull { info -> info.displayName?.takeIf { it.isNotBlank() } }

        val resolvedEmail = user.email?.takeIf { it.isNotBlank() }
            ?: providerEmail
            ?: fallbackIdentifier.takeIf { it.isNotBlank() }
            ?: user.phoneNumber?.takeIf { it.isNotBlank() }
            ?: ""

        val resolvedName = user.displayName?.takeIf { it.isNotBlank() }
            ?: fallbackName?.takeIf { it.isNotBlank() }
            ?: providerName
            ?: resolvedEmail.substringBefore("@").takeIf { it.isNotBlank() && resolvedEmail.contains("@") }
            ?: user.phoneNumber?.takeIf { it.isNotBlank() }
            ?: "PayAlert User"

        // Ensure Firebase user profile has displayName populated for UI screens (Home, Profile, Requests)
        if (user.displayName.isNullOrBlank() && resolvedName != "PayAlert User") {
            runCatching {
                val updates = UserProfileChangeRequest.Builder()
                    .setDisplayName(resolvedName)
                    .build()
                user.updateProfile(updates).await()
            }
        }

        val userDoc = User(
            uid = user.uid,
            displayName = resolvedName,
            email = resolvedEmail,
            fcmToken = fcmToken,
            notificationPreferences = NotificationPreferences()
        )
        runCatching { supabaseClient.upsertUser(userDoc) }
    }

    private suspend fun finalizeOAuthResult(result: AuthResult): FirebaseUser {
        val user = result.user ?: throw IllegalStateException("Provider sign-in failed")
        val profile = result.additionalUserInfo?.profile
        val profileEmail = extractProfileString(
            profile,
            "email",
            "mail",
            "userPrincipalName",
            "upn",
            "preferred_username"
        ).orEmpty()
        val profileName = extractProfileString(
            profile,
            "displayName",
            "name",
            "given_name"
        )
        syncUserToSupabase(
            user = user,
            fallbackIdentifier = profileEmail,
            fallbackName = profileName
        )
        return user
    }

    suspend fun register(name: String, email: String, pass: String): Result<FirebaseUser> {
        return try {
            val cleanName = name.trim()
            val cleanEmail = email.trim()
            val result = auth.createUserWithEmailAndPassword(cleanEmail, pass).await()
            val user = result.user ?: throw IllegalStateException("User creation failed")

            // Update display name in Firebase Auth without failing already-created accounts on transient glitches
            runCatching {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                user.updateProfile(profileUpdates).await()
            }

            syncUserToSupabase(
                user = user,
                fallbackIdentifier = cleanEmail,
                fallbackName = cleanName
            )

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signIn(email: String, pass: String): Result<FirebaseUser> {
        return try {
            val cleanEmail = email.trim()
            val result = auth.signInWithEmailAndPassword(cleanEmail, pass).await()
            val user = result.user ?: throw IllegalStateException("Sign in failed")
            syncUserToSupabase(user, fallbackIdentifier = cleanEmail)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Completes Firebase sign-in or account creation using a native Google Sign-In ID token.
     */
    suspend fun signInWithGoogleIdToken(idToken: String): Result<FirebaseUser> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val user = finalizeOAuthResult(result)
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
                                runCatching { syncUserToSupabase(user, fallbackIdentifier = e164Phone) }
                            }
                            onAutoVerified(user)
                        } else {
                            onFailure("Phone verification failed")
                        }
                    }
                    .addOnFailureListener { ex ->
                        onFailure(formatAuthError(ex, "Failed to sign in with mobile number"))
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                onFailure(formatAuthError(e, "Mobile verification failed"))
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
     * Federated OAuth sign-in / account creation supporting Microsoft / Outlook ("microsoft.com")
     * and web OAuth fallback for Google ("google.com").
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
                        addCustomParameter("tenant", "common")
                        setScopes(listOf("openid", "profile", "email", "User.Read"))
                    } else if (providerId == "google.com") {
                        setScopes(listOf("email", "profile"))
                    }
                }
                auth.startActivityForSignInWithProvider(activity, builder.build()).await()
            }
            val user = finalizeOAuthResult(result)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Recovers an in-flight federated OAuth result if Android recreated MainActivity
     * while the browser Custom Tab was open.
     */
    suspend fun checkPendingOAuthResult(): Result<FirebaseUser?> {
        val pendingTask = auth.pendingAuthResult ?: return Result.success(null)
        return try {
            val result = pendingTask.await()
            val user = finalizeOAuthResult(result)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun formatAuthError(throwable: Throwable?, defaultMessage: String): String {
        if (throwable == null) return defaultMessage
        if (throwable is ActivityNotFoundException) {
            return "No compatible browser found. Please enable Chrome or a default browser for sign-in."
        }
        if (throwable is FirebaseNetworkException) {
            return "Network connection error. Please check your internet connection and try again."
        }
        if (throwable is FirebaseAuthUserCollisionException) {
            return when (throwable.errorCode) {
                "ERROR_EMAIL_ALREADY_IN_USE" ->
                    "An account with this email already exists. Try signing in instead."
                "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
                    "An account already exists with this email using a different sign-in method. Sign in with that method first."
                else -> throwable.localizedMessage ?: defaultMessage
            }
        }
        if (throwable is FirebaseAuthException) {
            when (throwable.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    return "This sign-in provider is not enabled yet in Firebase Console → Authentication → Sign-in method."
                "ERROR_INVALID_EMAIL" ->
                    return "Please enter a valid email address."
                "ERROR_WEAK_PASSWORD" ->
                    return "Password is too weak. Please use at least 6 characters."
                "ERROR_USER_DISABLED" ->
                    return "This account has been disabled."
                "ERROR_USER_NOT_FOUND", "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                    return "Invalid credentials. Please check your details and try again."
            }
        }

        val raw = throwable.localizedMessage ?: defaultMessage
        return when {
            raw.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                raw.contains("provider is disabled", ignoreCase = true) ->
                "This sign-in provider is disabled in Firebase Console → Authentication → Sign-in method."
            raw.contains("certificate hash", ignoreCase = true) ->
                "App signing SHA-1 fingerprint is missing in Firebase Console Project Settings for this build."
            raw.contains("canceled", ignoreCase = true) ||
                raw.contains("cancelled", ignoreCase = true) ->
                "Sign-in was canceled."
            raw.contains("redirect_uri", ignoreCase = true) ||
                raw.contains("AADSTS", ignoreCase = true) ->
                "Outlook OAuth configuration mismatch. Verify Firebase callback URL in Microsoft Entra / Azure Portal."
            else -> raw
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
