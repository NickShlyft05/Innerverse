package com.innerverse.app.data.remote

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.innerverse.app.domain.model.AuthUserSummary
import com.innerverse.app.domain.repository.AuthGateway
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Optional Google Sign-In gateway via Jetpack Credential Manager + Firebase Auth.
 * Local-only mode never requires signing in and stays resilient if `app/google-services.json`
 * is not yet present in a local Android Studio checkout.
 */
class FirebaseAuthManager : AuthGateway {

    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()

    private val _currentUser = MutableStateFlow(auth?.currentUser?.toSummary())
    override val currentUser: StateFlow<AuthUserSummary?> = _currentUser.asStateFlow()

    override val isSignedIn: Boolean
        get() = _currentUser.value != null

    override val statusDescription: String
        get() = _currentUser.value?.let { user ->
            "Signed in as ${user.email ?: user.displayName ?: user.uid.take(8)}"
        } ?: "Local-only mode (optional Google Sign-In available)"

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _currentUser.value = firebaseAuth.currentUser?.toSummary()
    }

    init {
        auth?.addAuthStateListener(authListener)
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUserSummary> {
        if (FirebaseApp.getApps(activityContext.applicationContext).isEmpty()) {
            return Result.failure(
                IllegalStateException(
                    "Firebase is not configured in this build. Place google-services.json for com.innerverse.app inside app/ to enable Google Sign-In; local-only mode remains active."
                )
            )
        }
        val firebaseAuth = auth
            ?: return Result.failure(
                IllegalStateException(
                    "Firebase Auth is not initialized. Verify app/google-services.json is present."
                )
            )

        val webClientId = resolveDefaultWebClientId(activityContext)
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException(
                    "Google Sign-In client ID (default_web_client_id) is missing. Place google-services.json inside app/ and rebuild."
                )
            )
        }

        val credentialManager = CredentialManager.create(activityContext)
        val googleOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()

        return try {
            val response = credentialManager.getCredential(
                context = activityContext,
                request = request
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(
                    googleIdTokenCredential.idToken,
                    null
                )
                val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user?.toSummary()
                    ?: return Result.failure(IllegalStateException("Google Sign-In succeeded but user profile was null."))
                _currentUser.value = user
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type returned by Credential Manager."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "User cancelled Google Sign-In sheet", e)
            Result.failure(IllegalStateException("Google Sign-In was cancelled."))
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available on device", e)
            Result.failure(IllegalStateException("No Google account is configured on this device. Local-only mode remains active."))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error during Google Sign-In", e)
            Result.failure(IllegalStateException(e.errorMessage?.toString() ?: "Google Sign-In failed.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google Sign-In failed", e)
            Result.failure(IllegalStateException(e.message ?: "Google Sign-In failed.", e))
        }
    }

    override suspend fun signOut(context: Context): Result<Unit> {
        return withContext(NonCancellable) {
            try {
                runCatching {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }.onFailure { err ->
                    Log.w(TAG, "Failed to clear credential state (continuing sign-out)", err)
                }
                auth?.signOut()
                _currentUser.value = null
                Result.success(Unit)
            } catch (e: Exception) {
                Log.e(TAG, "Sign-out failed", e)
                Result.failure(e)
            }
        }
    }

    private fun resolveDefaultWebClientId(context: Context): String {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        return if (resId != 0) context.getString(resId) else ""
    }

    private fun com.google.firebase.auth.FirebaseUser.toSummary(): AuthUserSummary {
        return AuthUserSummary(
            uid = uid,
            displayName = displayName,
            email = email
        )
    }

    companion object {
        private const val TAG = "FirebaseAuthManager"
    }
}
