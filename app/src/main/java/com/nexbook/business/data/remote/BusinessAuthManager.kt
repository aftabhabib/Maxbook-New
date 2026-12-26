package com.nexbook.business.data.remote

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
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.nexbook.business.data.local.CachedBusinessUserEntity
import com.nexbook.business.data.local.CachedPlanEntity
import com.nexbook.business.data.local.DemoDataSeeder
import com.nexbook.business.data.local.NexbookDatabase
import com.nexbook.business.data.local.toEntity
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.domain.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.Locale

sealed interface BusinessSignInOutcome {
    data class Success(val session: BusinessSession) : BusinessSignInOutcome
    data class Error(val message: String) : BusinessSignInOutcome
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class BusinessAuthManager(
    private val firestore: FirebaseFirestore,
    private val db: NexbookDatabase,
    private val prefs: AppPreferencesStore,
    private val syncManager: FirestoreSyncManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var userWatcher: ListenerRegistration? = null
    private var planWatcher: ListenerRegistration? = null

    private fun isFirestoreUnavailable(error: Throwable): Boolean {
        if (error is TimeoutCancellationException) return true
        val root = generateSequence(error) { it.cause }
            .firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
        if (root != null && root.code in setOf(
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                FirebaseFirestoreException.Code.NOT_FOUND,
                FirebaseFirestoreException.Code.FAILED_PRECONDITION
            )
        ) {
            return true
        }
        val msg = error.message.orEmpty().lowercase(Locale.US)
        return msg.contains("offline") ||
            msg.contains("unavailable") ||
            msg.contains("does not exist") ||
            msg.contains("timed out")
    }

    private suspend fun fetchDocumentWithTimeout(
        collection: String,
        docId: String,
        timeoutMs: Long = 10_000L
    ): Result<DocumentSnapshot> {
        return try {
            val snap = withTimeout(timeoutMs) {
                firestore.collection(collection).document(docId).get().await()
            }
            Result.success(snap)
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                handleFirestoreError(e, OperationType.GET, "$collection/$docId")
                Result.failure(e)
            } else {
                throw e
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$collection/$docId")
            Result.failure(e)
        }
    }

    suspend fun signIn(identifierInput: String, password: String): BusinessSignInOutcome {
        val rawTrimmed = identifierInput.trim()
        if (rawTrimmed.isBlank()) {
            return BusinessSignInOutcome.Error("Enter your MAXBOOK username or registered email.")
        }
        if (password.length < 6) {
            return BusinessSignInOutcome.Error("Password must be at least 6 characters.")
        }

        return try {
            val resolvedUsernameLower: String = if (rawTrimmed.contains("@")) {
                val hash = BusinessPasswordVerifier.emailSha256Hex(rawTrimmed)
                if (hash.isBlank()) {
                    return BusinessSignInOutcome.Error("Enter a valid email address.")
                }
                val idxRes = fetchDocumentWithTimeout("businessEmailIndex", hash)
                val idxSnap = idxRes.getOrNull()
                if (idxSnap != null && idxSnap.exists()) {
                    idxSnap.getString("usernameLower").orEmpty()
                } else if (idxSnap != null && !idxSnap.exists()) {
                    return BusinessSignInOutcome.Error("No MAXBOOK Business account is linked to '$rawTrimmed'.")
                } else {
                    db.businessAuthCacheDao().getBusinessUserByEmail(rawTrimmed.lowercase(Locale.US))?.id
                        ?: return BusinessSignInOutcome.Error("Cannot reach server and no cached login exists for '$rawTrimmed'.")
                }
            } else {
                val normalized = BusinessPasswordVerifier.normalizeUsernameKey(rawTrimmed)
                if (normalized.length < 3 || normalized != rawTrimmed.lowercase(Locale.US)) {
                    return BusinessSignInOutcome.Error("Enter a valid username (3–40 letters, numbers, '-' or '_') or email.")
                }
                normalized
            }

            if (resolvedUsernameLower.isBlank()) {
                return BusinessSignInOutcome.Error("No MAXBOOK Business account found for '$rawTrimmed'.")
            }

            val remoteRes = fetchDocumentWithTimeout("businessUsers", resolvedUsernameLower)
            val remoteDoc = remoteRes.getOrNull()

            val cachedUser: CachedBusinessUserEntity = if (remoteDoc != null && remoteDoc.exists()) {
                val entity = remoteDoc.toCachedUserEntity()
                    ?: return BusinessSignInOutcome.Error("Account record is incomplete. Contact MAXBOOK CONSOLE Admin.")
                db.businessAuthCacheDao().upsertBusinessUser(entity)
                entity
            } else if (remoteDoc != null && !remoteDoc.exists()) {
                return BusinessSignInOutcome.Error("No MAXBOOK Business account found for '$rawTrimmed'.")
            } else {
                db.businessAuthCacheDao().getBusinessUser(resolvedUsernameLower)
                    ?: return BusinessSignInOutcome.Error("Cannot reach server and no cached login exists for '$rawTrimmed'. Connect to the internet for your first sign-in.")
            }

            if (!BusinessPasswordVerifier.verifyPassword(password, cachedUser.passwordSalt, cachedUser.passwordHash)) {
                return BusinessSignInOutcome.Error("Incorrect password for '$rawTrimmed'.")
            }

            finalizeSignIn(cachedUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BusinessSignInOutcome.Error(e.localizedMessage ?: "Sign-in failed.")
        }
    }

    suspend fun signInWithGoogle(context: Context): BusinessSignInOutcome {
        val activity = context.findActivity()
            ?: return BusinessSignInOutcome.Error("Unable to open Google Sign-In in this window.")
        val serverClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrDefault("")
        if (serverClientId.isBlank()) {
            return BusinessSignInOutcome.Error("Google Sign-In client configuration is missing.")
        }

        val credentialManager = CredentialManager.create(activity)
        val option = GetSignInWithGoogleOption.Builder(serverClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return try {
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred !is CustomCredential || cred.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                return BusinessSignInOutcome.Error("Unsupported credential type received.")
            }
            val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authRes = withTimeout(12_000L) {
                Firebase.auth.signInWithCredential(firebaseCred).await()
            }
            val firebaseUser = authRes.user
            val email = firebaseUser?.email?.trim().orEmpty()
            if (firebaseUser == null || email.isBlank() || !firebaseUser.isEmailVerified) {
                clearGoogleAuthSession(credentialManager)
                return BusinessSignInOutcome.Error("A verified Google email is required to match your Business tenant.")
            }

            resolveGoogleTenantAndSignIn(
                verifiedEmail = email,
                onClearAuth = { clearGoogleAuthSession(credentialManager) }
            )
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                clearGoogleAuthSession(credentialManager)
                BusinessSignInOutcome.Error("Google Sign-In timed out while contacting Firebase. Please try again.")
            } else {
                throw e
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("BusinessAuth", "Google Sign-In cancelled", e)
            BusinessSignInOutcome.Error("Google Sign-In cancelled.")
        } catch (e: NoCredentialException) {
            Log.w("BusinessAuth", "No Google account available", e)
            BusinessSignInOutcome.Error("No Google account available on this device.")
        } catch (e: GetCredentialException) {
            Log.w("BusinessAuth", "Google Sign-In failed: ${e.type}", e)
            BusinessSignInOutcome.Error(e.localizedMessage ?: "Google Sign-In failed.")
        } catch (e: Exception) {
            Log.w("BusinessAuth", "Unexpected Google Sign-In error", e)
            clearGoogleAuthSession(credentialManager)
            val message = if (isFirestoreUnavailable(e)) {
                "Unable to reach MAXBOOK Cloud Server right now (client offline or database unavailable). Check your internet connection and Firestore setup."
            } else {
                e.localizedMessage ?: "Google Sign-In failed."
            }
            BusinessSignInOutcome.Error(message)
        }
    }

    internal suspend fun resolveGoogleTenantAndSignIn(
        verifiedEmail: String,
        onClearAuth: suspend () -> Unit = {}
    ): BusinessSignInOutcome {
        val emailLower = verifiedEmail.trim().lowercase(Locale.US)
        val emailHash = BusinessPasswordVerifier.emailSha256Hex(verifiedEmail)
        val idxRes = fetchDocumentWithTimeout("businessEmailIndex", emailHash)
        val idxSnap = idxRes.getOrNull()

        if (idxSnap == null) {
            val cachedByEmail = db.businessAuthCacheDao().getBusinessUserByEmail(emailLower)
            if (cachedByEmail != null) {
                return finalizeSignIn(cachedByEmail)
            }
            onClearAuth()
            return BusinessSignInOutcome.Error(
                "Unable to reach MAXBOOK Cloud Server to verify $verifiedEmail (client offline or Firestore database unavailable). Check internet & Firebase setup, or try Interactive Demo."
            )
        }

        val usernameLower = idxSnap.getString("usernameLower").orEmpty()
        if (!idxSnap.exists() || usernameLower.isBlank()) {
            onClearAuth()
            return BusinessSignInOutcome.Error(
                "No MAXBOOK Business account is linked to $verifiedEmail. Ask your MAXBOOK Admin to set your contact email on your tenant account."
            )
        }

        val userRes = fetchDocumentWithTimeout("businessUsers", usernameLower)
        val userSnap = userRes.getOrNull()
        val entity = if (userSnap == null) {
            db.businessAuthCacheDao().getBusinessUser(usernameLower)
                ?: db.businessAuthCacheDao().getBusinessUserByEmail(emailLower)
                ?: run {
                    onClearAuth()
                    return BusinessSignInOutcome.Error(
                        "Unable to reach MAXBOOK Cloud Server to load tenant record for $verifiedEmail. Please retry when online."
                    )
                }
        } else {
            userSnap.takeIf { it.exists() }?.toCachedUserEntity() ?: run {
                onClearAuth()
                return BusinessSignInOutcome.Error("Tenant account record could not be loaded for $verifiedEmail.")
            }
        }

        db.businessAuthCacheDao().upsertBusinessUser(entity)
        return finalizeSignIn(entity)
    }

    private suspend fun clearGoogleAuthSession(credentialManager: CredentialManager) {
        withContext(NonCancellable) {
            runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
            runCatching { Firebase.auth.signOut() }
        }
    }

    suspend fun requestAccountRecovery(identifierInput: String): Result<String> {
        val raw = identifierInput.trim()
        if (raw.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your MAXBOOK username or registered email."))
        }
        return try {
            val usernameLower = if (raw.contains("@")) {
                val hash = BusinessPasswordVerifier.emailSha256Hex(raw)
                val idxRes = fetchDocumentWithTimeout("businessEmailIndex", hash)
                val idx = idxRes.getOrNull()
                    ?: return Result.failure(
                        IllegalStateException("Unable to reach MAXBOOK Cloud Server right now. Check your internet connection and Firestore setup.")
                    )
                if (!idx.exists()) {
                    return Result.failure(IllegalStateException("No Business account found for '$raw'. Contact MAXBOOK CONSOLE Admin."))
                }
                idx.getString("usernameLower").orEmpty()
            } else {
                BusinessPasswordVerifier.normalizeUsernameKey(raw)
            }
            if (usernameLower.length < 3) {
                return Result.failure(IllegalArgumentException("Enter a valid username or email address."))
            }
            val snapRes = fetchDocumentWithTimeout("businessUsers", usernameLower)
            val snap = snapRes.getOrNull()
                ?: return Result.failure(
                    IllegalStateException("Unable to reach MAXBOOK Cloud Server right now. Check your internet connection and Firestore setup.")
                )
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("No Business account found for '$raw'."))
            }
            val businessName = snap.getString("businessName") ?: usernameLower
            val planId = snap.getString("planId") ?: "LITE"
            val hasEmail = !snap.getString("contactEmail").isNullOrBlank()
            val googleHint = if (hasEmail) {
                "You can also sign in right away using 'Continue with Google' with your registered email."
            } else {
                "No Google recovery email is linked yet."
            }
            Result.success(
                "Account '@$usernameLower' ($businessName • $planId Plan) is registered. " +
                    "Because Business credentials are managed by MAXBOOK CONSOLE, please ask your MAXBOOK Administrator to issue a temporary password reset. $googleHint"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to look up account right now."))
        }
    }

    suspend fun enterDemoMode(demoDb: NexbookDatabase): BusinessSession {
        DemoDataSeeder.seedIfEmpty(demoDb, prefs)
        val demoSession = BusinessSession.demoSession()
        prefs.saveBusinessSession(demoSession)
        return demoSession
    }

    private suspend fun finalizeSignIn(cachedUser: CachedBusinessUserEntity): BusinessSignInOutcome {
        val status = BusinessAccountStatus.fromRaw(cachedUser.status)
        if (status == BusinessAccountStatus.SUSPENDED) {
            return BusinessSignInOutcome.Error("This Business account is suspended by MAXBOOK CONSOLE Admin.")
        }
        if (cachedUser.expiresAtEpochMs > 0L && System.currentTimeMillis() > cachedUser.expiresAtEpochMs) {
            return BusinessSignInOutcome.Error("This subscription plan has expired. Contact MAXBOOK CONSOLE Admin to renew.")
        }

        fetchAndCachePlan(cachedUser.planId)

        val session = BusinessSession(
            username = cachedUser.username,
            usernameLower = cachedUser.id,
            displayName = cachedUser.displayName,
            businessName = cachedUser.businessName,
            tenantUid = cachedUser.tenantUid,
            planId = cachedUser.planId,
            status = status,
            expiresAtEpochMs = cachedUser.expiresAtEpochMs,
            contactEmail = cachedUser.contactEmail,
            isDemo = false
        )
        prefs.saveBusinessSession(session)
        return BusinessSignInOutcome.Success(session)
    }

    suspend fun refreshSession(session: BusinessSession): BusinessSession {
        if (session.isDemo || DemoConstants.isDemoUid(session.tenantUid)) return session
        return runCatching {
            val snap = firestore.collection("businessUsers").document(session.usernameLower).get().await()
            val updatedEntity = snap.takeIf { it.exists() }?.toCachedUserEntity() ?: return session
            db.businessAuthCacheDao().upsertBusinessUser(updatedEntity)
            fetchAndCachePlan(updatedEntity.planId)
            val refreshed = BusinessSession(
                username = updatedEntity.username,
                usernameLower = updatedEntity.id,
                displayName = updatedEntity.displayName,
                businessName = updatedEntity.businessName,
                tenantUid = updatedEntity.tenantUid,
                planId = updatedEntity.planId,
                status = BusinessAccountStatus.fromRaw(updatedEntity.status),
                expiresAtEpochMs = updatedEntity.expiresAtEpochMs,
                contactEmail = updatedEntity.contactEmail,
                isDemo = false
            )
            prefs.saveBusinessSession(refreshed)
            refreshed
        }.getOrDefault(session)
    }

    fun startSessionWatchers(session: BusinessSession) {
        if (session.isDemo || DemoConstants.isDemoUid(session.tenantUid)) {
            stopWatchersSync()
            return
        }
        stopWatchersSync()
        userWatcher = firestore.collection("businessUsers").document(session.usernameLower)
            .addSnapshotListener { snap, _ ->
                if (snap == null || !snap.exists()) return@addSnapshotListener
                val entity = snap.toCachedUserEntity() ?: return@addSnapshotListener
                scope.launch {
                    db.businessAuthCacheDao().upsertBusinessUser(entity)
                    val refreshed = BusinessSession(
                        username = entity.username,
                        usernameLower = entity.id,
                        displayName = entity.displayName,
                        businessName = entity.businessName,
                        tenantUid = entity.tenantUid,
                        planId = entity.planId,
                        status = BusinessAccountStatus.fromRaw(entity.status),
                        expiresAtEpochMs = entity.expiresAtEpochMs,
                        contactEmail = entity.contactEmail,
                        isDemo = false
                    )
                    prefs.saveBusinessSession(refreshed)
                    if (refreshed.planId != session.planId) {
                        watchPlanDoc(refreshed.planId)
                    }
                }
            }
        watchPlanDoc(session.planId)
    }

    private fun watchPlanDoc(planId: String) {
        planWatcher?.remove()
        val cleanPlanId = PlanDefaults.normalizePlanId(planId)
        planWatcher = firestore.collection("subscriptionPlans").document(cleanPlanId)
            .addSnapshotListener { snap, _ ->
                if (snap == null || !snap.exists()) return@addSnapshotListener
                val plan = snap.toCachedPlanEntity() ?: return@addSnapshotListener
                scope.launch { db.businessAuthCacheDao().upsertPlan(plan) }
            }
    }

    private suspend fun fetchAndCachePlan(planId: String) {
        val cleanPlanId = PlanDefaults.normalizePlanId(planId)
        val snap = fetchDocumentWithTimeout("subscriptionPlans", cleanPlanId, timeoutMs = 4_000L).getOrNull()
        val entity = snap?.takeIf { it.exists() }?.toCachedPlanEntity()
            ?: db.businessAuthCacheDao().getPlan(cleanPlanId)
            ?: PlanDefaults.forPlanId(cleanPlanId).toEntity()
        db.businessAuthCacheDao().upsertPlan(entity)
    }

    suspend fun signOut(context: Context? = null) {
        withContext(NonCancellable) {
            stopWatchersSync()
            syncManager.stopListeners()
            if (context != null) {
                runCatching {
                    CredentialManager.create(context.applicationContext)
                        .clearCredentialState(ClearCredentialStateRequest())
                }
            }
            runCatching { Firebase.auth.signOut() }
            prefs.clearBusinessSession()
        }
    }

    private fun stopWatchersSync() {
        runCatching { userWatcher?.remove() }
        runCatching { planWatcher?.remove() }
        userWatcher = null
        planWatcher = null
    }

    private fun DocumentSnapshot.toCachedUserEntity(): CachedBusinessUserEntity? {
        val username = getString("username") ?: return null
        val tenantUid = getString("tenantUid") ?: return null
        val salt = getString("passwordSalt") ?: return null
        val hash = getString("passwordHash") ?: return null
        return CachedBusinessUserEntity(
            id = id,
            username = username,
            displayName = getString("displayName") ?: username,
            businessName = getString("businessName") ?: username,
            contactEmail = getString("contactEmail").orEmpty(),
            tenantUid = tenantUid,
            planId = PlanDefaults.normalizePlanId(getString("planId")),
            status = getString("status") ?: BusinessAccountStatus.ACTIVE.name,
            passwordSalt = salt,
            passwordHash = hash,
            expiresAtEpochMs = (get("expiresAtEpochMs") as? Number)?.toLong() ?: 0L,
            updatedAtEpochMs = (get("updatedAtEpochMs") as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun DocumentSnapshot.toCachedPlanEntity(): CachedPlanEntity? {
        val name = getString("name") ?: return null
        val cleanId = PlanDefaults.normalizePlanId(id)
        val tier = SubscriptionPlanTier.fromRaw(getString("tier") ?: cleanId)
        val def = PlanDefaults.forTier(tier)
        fun intVal(k: String, d: Int) = (get(k) as? Number)?.toInt() ?: d
        fun boolVal(k: String, d: Boolean) = getBoolean(k) ?: d
        val pkr = intVal("monthlyPricePkr", def.monthlyPricePkr)
        return CachedPlanEntity(
            id = cleanId,
            tier = tier.id,
            name = name,
            tagline = getString("tagline") ?: def.tagline,
            monthlyPricePkr = pkr,
            monthlyPriceUsd = intVal("monthlyPriceUsd", def.monthlyPriceUsd),
            maxCompanies = intVal("maxCompanies", def.maxCompanies),
            maxStaffUsers = intVal("maxStaffUsers", def.maxStaffUsers),
            maxItems = intVal("maxItems", def.maxItems),
            maxMonthlyVouchers = intVal("maxMonthlyVouchers", def.maxMonthlyVouchers),
            maxWarehouses = intVal("maxWarehouses", def.maxWarehouses),
            maxPosRegisters = intVal("maxPosRegisters", def.maxPosRegisters),
            posEnabled = boolVal("posEnabled", def.posEnabled),
            thermalPrintingEnabled = boolVal("thermalPrintingEnabled", def.thermalPrintingEnabled),
            customWhatsappTemplates = boolVal("customWhatsappTemplates", def.customWhatsappTemplates),
            csvImportExport = boolVal("csvImportExport", def.csvImportExport),
            backupRestoreEnabled = boolVal("backupRestoreEnabled", def.backupRestoreEnabled),
            auditTrailEnabled = boolVal("auditTrailEnabled", def.auditTrailEnabled),
            multiBranchSync = boolVal("multiBranchSync", def.multiBranchSync),
            updatedAtEpochMs = (get("updatedAtEpochMs") as? Number)?.toLong() ?: System.currentTimeMillis(),
            billingCycle = getString("billingCycle") ?: def.billingCycle,
            durationDays = intVal("durationDays", def.durationDays),
            currencyCode = getString("currencyCode") ?: def.currencyCode,
            priceAmount = intVal("priceAmount", pkr),
            trialDays = intVal("trialDays", def.trialDays),
            isSystemPlan = boolVal("isSystemPlan", cleanId in setOf("LITE", "PRO", "MAX")),
            isActive = boolVal("active", true),
            maxBranches = intVal("maxBranches", def.maxBranches),
            crmEnabled = boolVal("crmEnabled", def.crmEnabled),
            procurementEnabled = boolVal("procurementEnabled", def.procurementEnabled),
            manufacturingEnabled = boolVal("manufacturingEnabled", def.manufacturingEnabled),
            hrPayrollEnabled = boolVal("hrPayrollEnabled", def.hrPayrollEnabled),
            projectsEnabled = boolVal("projectsEnabled", def.projectsEnabled),
            advancedFinanceEnabled = boolVal("advancedFinanceEnabled", def.advancedFinanceEnabled),
            biAnalyticsEnabled = boolVal("biAnalyticsEnabled", def.biAnalyticsEnabled),
            automationEnabled = boolVal("automationEnabled", def.automationEnabled)
        )
    }
}
