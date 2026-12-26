package com.nexbook.admin.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.nexbook.admin.R
import com.nexbook.admin.data.remote.AdminFirestoreManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun adminAuthStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    trySend(auth.currentUser)
    awaitClose { auth.removeAuthStateListener(listener) }
}

sealed interface AdminSignInOutcome {
    data class Success(val user: FirebaseUser) : AdminSignInOutcome
    data object Cancelled : AdminSignInOutcome
    data object NoAuthorizedAccount : AdminSignInOutcome
    data class Error(val message: String) : AdminSignInOutcome
}

object AdminAuthHelper {

    suspend fun attemptAutoSignIn(
        context: Context,
        syncManager: AdminFirestoreManager
    ): AdminSignInOutcome {
        val activity = context.findActivity() ?: return AdminSignInOutcome.NoAuthorizedAccount
        val serverClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrDefault("")
        if (serverClientId.isBlank()) return AdminSignInOutcome.NoAuthorizedAccount

        val credentialManager = CredentialManager.create(activity)
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(serverClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return executeCredentialRequest(activity, credentialManager, request, syncManager, isAuto = true)
    }

    suspend fun signInWithGoogle(
        context: Context,
        syncManager: AdminFirestoreManager
    ): AdminSignInOutcome {
        val activity = context.findActivity()
            ?: return AdminSignInOutcome.Error("Unable to resolve active window for Google Sign-In.")
        val serverClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrDefault("")
        if (serverClientId.isBlank()) {
            return AdminSignInOutcome.Error("Missing default_web_client_id in Firebase configuration.")
        }

        val credentialManager = CredentialManager.create(activity)
        val option = GetSignInWithGoogleOption.Builder(serverClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return executeCredentialRequest(activity, credentialManager, request, syncManager, isAuto = false)
    }

    private suspend fun executeCredentialRequest(
        activity: Activity,
        credentialManager: CredentialManager,
        request: GetCredentialRequest,
        syncManager: AdminFirestoreManager,
        isAuto: Boolean
    ): AdminSignInOutcome {
        return try {
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authRes = Firebase.auth.signInWithCredential(firebaseCred).await()
                val user = authRes.user
                    ?: return AdminSignInOutcome.Error("Firebase authentication returned no user profile.")
                AdminSignInOutcome.Success(user)
            } else {
                AdminSignInOutcome.Error("Unsupported credential type received.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w("AdminAuth", "Credential flow cancelled (isAuto=$isAuto)", e)
            AdminSignInOutcome.Cancelled
        } catch (e: NoCredentialException) {
            Log.w("AdminAuth", "No Google credential available (isAuto=$isAuto)", e)
            if (isAuto) AdminSignInOutcome.NoAuthorizedAccount
            else AdminSignInOutcome.Error("No Google account available on this device.")
        } catch (e: GetCredentialException) {
            Log.w("AdminAuth", "Google Sign-In failed: ${e.type}", e)
            AdminSignInOutcome.Error(e.localizedMessage ?: "Google Sign-In failed.")
        } catch (e: Exception) {
            Log.w("AdminAuth", "Unexpected auth failure", e)
            AdminSignInOutcome.Error(e.localizedMessage ?: "Authentication failed.")
        }
    }

    suspend fun signOut(context: Context, syncManager: AdminFirestoreManager) {
        withContext(NonCancellable) {
            syncManager.stopListeners()
            runCatching {
                CredentialManager.create(context.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
            Firebase.auth.signOut()
        }
    }
}
