package com.nexbook.admin.data.remote

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.nexbook.admin.data.local.*
import com.nexbook.admin.data.prefs.AdminPreferencesStore
import com.nexbook.admin.data.tools.AdminConnectivityObserver
import com.nexbook.admin.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.util.Locale

object AdminFirestoreCollections {
    const val SUBSCRIPTION_PLANS = "subscriptionPlans"
    const val BUSINESS_USERS = "businessUsers"
    const val BUSINESS_EMAIL_INDEX = "businessEmailIndex"
    const val TENANT_DIRECTORY = "tenantDirectory"
    const val PLATFORM_ADMINS = "platformAdmins"
    const val PLATFORM_ADMIN_INVITES = "platformAdminInvites"
    const val SUBSCRIPTION_HISTORY = "subscriptionHistory"
    const val ADMIN_ACCOUNTS = "adminAccounts"
    const val ADMIN_JOURNAL_ENTRIES = "adminJournalEntries"
    const val ADMIN_TAX_RATES = "adminTaxRates"
    const val ADMIN_COUNTERPARTIES = "adminCounterparties"
    const val ADMIN_INVOICES = "adminInvoices"
    const val ADMIN_PAYMENTS = "adminPayments"
    const val ADMIN_AUDIT_LOGS = "adminAuditLogs"

    const val PRIMARY_ADMIN_EMAIL = "aftabhabib.pk@gmail.com"
}

class AdminFirestoreManager(
    private val firestore: FirebaseFirestore,
    private val db: AdminDatabase,
    private val prefs: AdminPreferencesStore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val verifyMutex = Mutex()
    private val listeners = mutableListOf<ListenerRegistration>()
    private var listeningUid: String? = null
    private var connectivityJob: Job? = null

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _syncBannerState = MutableStateFlow(AdminSyncBannerState())
    val syncBannerState: StateFlow<AdminSyncBannerState> = _syncBannerState.asStateFlow()

    fun attachConnectivity(observer: AdminConnectivityObserver) {
        connectivityJob?.cancel()
        connectivityJob = scope.launch {
            observer.isOnline.collectLatest { online ->
                val cur = _syncBannerState.value
                val nextStatus = when {
                    !online -> AdminSyncStatus.OFFLINE
                    cur.status == AdminSyncStatus.OFFLINE -> if (cur.pendingCount > 0) AdminSyncStatus.PENDING else AdminSyncStatus.SYNCED
                    else -> cur.status
                }
                _syncBannerState.value = cur.copy(isOnline = online, status = nextStatus)
                if (online && listeningUid != null) {
                    pushPendingOperations()
                }
            }
        }
    }

    init {
        runCatching {
            firestore.firestoreSettings = firestoreSettings {
                setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            }
        }
    }

    private fun isFirestoreUnreachable(error: Throwable): Boolean {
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

    suspend fun verifyAndRegisterAdmin(user: FirebaseUser): Result<PlatformAdminMember> = verifyMutex.withLock {
        val email = user.email.orEmpty().trim()
        val emailLower = email.lowercase(Locale.US)
        val isPrimary = email.equals(AdminFirestoreCollections.PRIMARY_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
        val adminRef = firestore.collection(AdminFirestoreCollections.PLATFORM_ADMINS).document(user.uid)

        return try {
            val member = if (isPrimary) {
                val now = System.currentTimeMillis()
                val existingRemote = runCatching {
                    withTimeoutOrNull(4_000L) { adminRef.get().await() }
                }.getOrNull()
                val existingLocal = db.platformAdminDao().getByUid(user.uid)
                val record = PlatformAdminMember(
                    uid = user.uid,
                    email = email,
                    displayName = user.displayName.orEmpty().ifBlank { "Primary Platform Admin" },
                    roleLabel = "Super Admin",
                    active = true,
                    addedAtEpochMs = existingRemote?.lng("addedAtEpochMs", now)
                        ?: existingLocal?.addedAtEpochMs
                        ?: now
                )
                db.platformAdminDao().upsert(record.toEntity())
                try {
                    withTimeout(6_000L) { adminRef.set(record.toFirestoreMap()).await() }
                } catch (e: CancellationException) {
                    if (e is TimeoutCancellationException) {
                        handleAdminFirestoreError(e, AdminOperationType.WRITE, "platformAdmins/${user.uid}")
                        enqueueAdminSync(record)
                    } else {
                        throw e
                    }
                } catch (e: Exception) {
                    handleAdminFirestoreError(e, AdminOperationType.WRITE, "platformAdmins/${user.uid}")
                    enqueueAdminSync(record)
                }
                record
            } else {
                var snap: DocumentSnapshot? = null
                var remoteError: Throwable? = null
                try {
                    snap = withTimeout(8_000L) { adminRef.get().await() }
                } catch (e: CancellationException) {
                    if (e is TimeoutCancellationException) {
                        remoteError = e
                    } else {
                        throw e
                    }
                } catch (e: Exception) {
                    remoteError = e
                }

                if (snap != null && snap.exists() && snap.getBoolean("active") == true) {
                    val record = PlatformAdminMember(
                        uid = snap.id,
                        email = snap.str("email", email),
                        displayName = snap.str("displayName", user.displayName.orEmpty()),
                        roleLabel = snap.str("roleLabel", "Platform Admin"),
                        active = true,
                        addedAtEpochMs = snap.lng("addedAtEpochMs", System.currentTimeMillis())
                    )
                    db.platformAdminDao().upsert(record.toEntity())
                    record
                } else {
                    if (remoteError != null) {
                        handleAdminFirestoreError(remoteError, AdminOperationType.GET, "platformAdmins/${user.uid}")
                        val cachedAdmin = db.platformAdminDao().getByUid(user.uid)?.toDomain()
                        if (cachedAdmin != null && cachedAdmin.active) {
                            return Result.success(cachedAdmin)
                        }
                        if (isFirestoreUnreachable(remoteError)) {
                            return Result.failure(
                                IllegalStateException(
                                    "Cannot reach Cloud Firestore to verify administrator privileges (client offline or database unavailable). Check your connection and Firestore configuration."
                                )
                            )
                        }
                    }

                    if (!user.isEmailVerified || emailLower.isBlank()) {
                        return Result.failure(
                            SecurityException("Access denied: verified Google email required for MAXBOOK CONSOLE.")
                        )
                    }

                    var inviteSnap: DocumentSnapshot? = null
                    var inviteError: Throwable? = null
                    try {
                        inviteSnap = withTimeout(8_000L) {
                            firestore.collection(AdminFirestoreCollections.PLATFORM_ADMIN_INVITES)
                                .document(emailLower)
                                .get()
                                .await()
                        }
                    } catch (e: CancellationException) {
                        if (e is TimeoutCancellationException) {
                            inviteError = e
                        } else {
                            throw e
                        }
                    } catch (e: Exception) {
                        inviteError = e
                    }

                    if (inviteError != null) {
                        handleAdminFirestoreError(inviteError, AdminOperationType.GET, "platformAdminInvites/$emailLower")
                        val cachedInvite = db.platformAdminInviteDao().getByEmail(emailLower)?.toDomain()
                        if (cachedInvite != null && cachedInvite.active) {
                            val now = System.currentTimeMillis()
                            val record = PlatformAdminMember(
                                uid = user.uid,
                                email = email,
                                displayName = cachedInvite.displayName.ifBlank { user.displayName.orEmpty().ifBlank { email.substringBefore("@") } },
                                roleLabel = cachedInvite.roleLabel.ifBlank { "Co-Admin" },
                                active = true,
                                addedAtEpochMs = now
                            )
                            db.platformAdminDao().upsert(record.toEntity())
                            enqueueAdminSync(record)
                            return Result.success(record)
                        }
                        return Result.failure(
                            IllegalStateException(
                                "Cannot reach Cloud Firestore to verify Co-Admin invite for $email (client offline or database unavailable)."
                            )
                        )
                    }

                    if (inviteSnap == null || !inviteSnap.exists() || inviteSnap.getBoolean("active") != true) {
                        return Result.failure(
                            SecurityException("Access denied: $email is not an authorized MAXBOOK CONSOLE administrator.")
                        )
                    }
                    val now = System.currentTimeMillis()
                    val record = PlatformAdminMember(
                        uid = user.uid,
                        email = email,
                        displayName = inviteSnap.str("displayName", user.displayName.orEmpty().ifBlank { email.substringBefore("@") }),
                        roleLabel = inviteSnap.str("roleLabel", "Co-Admin"),
                        active = true,
                        addedAtEpochMs = now
                    )
                    db.platformAdminDao().upsert(record.toEntity())
                    try {
                        withTimeout(8_000L) { adminRef.set(record.toFirestoreMap()).await() }
                    } catch (e: CancellationException) {
                        if (e is TimeoutCancellationException) {
                            handleAdminFirestoreError(e, AdminOperationType.WRITE, "platformAdmins/${user.uid}")
                            enqueueAdminSync(record)
                        } else {
                            throw e
                        }
                    } catch (e: Exception) {
                        handleAdminFirestoreError(e, AdminOperationType.WRITE, "platformAdmins/${user.uid}")
                        enqueueAdminSync(record)
                    }
                    record
                }
            }
            Result.success(member)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = handleAdminFirestoreError(e, AdminOperationType.GET, "platformAdmins/${user.uid}")
            Result.failure(IllegalStateException(msg, e))
        }
    }

    private suspend fun enqueueAdminSync(member: PlatformAdminMember) {
        db.syncOutboxDao().upsert(
            AdminSyncOutboxEntity(
                id = "${AdminFirestoreCollections.PLATFORM_ADMINS}_${member.uid}",
                collectionName = AdminFirestoreCollections.PLATFORM_ADMINS,
                documentId = member.uid,
                operation = "UPSERT",
                payloadJson = json.encodeToString(member),
                status = AdminSyncStatus.PENDING.name,
                retryCount = 0,
                lastError = "",
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        refreshPendingCount()
    }

    suspend fun ensureDefaultPlansSeeded() {
        val localPlans = db.planDao().getPlans()
        val defaults = PlanDefaults.defaultPlans()
        if (localPlans.isEmpty()) {
            db.planDao().upsertAll(defaults.map { it.toEntity() })
        }

        val defaultAccounts = AdminAccountingDefaults.defaultAccounts()
        if (db.adminAccountDao().getAll().isEmpty()) {
            db.adminAccountDao().upsertAll(defaultAccounts.map { it.toEntity() })
        }
        val defaultTaxRates = AdminAccountingDefaults.defaultTaxRates()
        if (db.adminTaxRateDao().getAll().isEmpty()) {
            db.adminTaxRateDao().upsertAll(defaultTaxRates.map { it.toEntity() })
        }

        val uid = auth.currentUser?.uid ?: return
        runCatching {
            withTimeoutOrNull(6_000L) {
                val col = firestore.collection(AdminFirestoreCollections.SUBSCRIPTION_PLANS)
                val snap = col.get().await()
                val existingIds = snap.documents.map { it.id }.toSet()
                defaults.filter { it.id !in existingIds }.forEach { plan ->
                    col.document(plan.id).set(plan.toFirestoreMap()).await()
                }
            }
        }
        runCatching {
            withTimeoutOrNull(6_000L) {
                val accCol = firestore.collection(AdminFirestoreCollections.ADMIN_ACCOUNTS)
                val snap = accCol.get().await()
                val existingIds = snap.documents.map { it.id }.toSet()
                defaultAccounts.filter { it.id !in existingIds }.forEach { acc ->
                    accCol.document(acc.id).set(acc.toFirestoreMap()).await()
                }
            }
        }
        runCatching {
            withTimeoutOrNull(6_000L) {
                val taxCol = firestore.collection(AdminFirestoreCollections.ADMIN_TAX_RATES)
                val snap = taxCol.get().await()
                val existingIds = snap.documents.map { it.id }.toSet()
                defaultTaxRates.filter { it.id !in existingIds }.forEach { rate ->
                    taxCol.document(rate.id).set(rate.toFirestoreMap()).await()
                }
            }
        }
        if (uid.isNotBlank()) refreshPendingCount()
    }

    fun startListeners(uid: String) {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return
        if (listeningUid == uid && listeners.isNotEmpty()) return
        stopListenersSync()
        listeningUid = uid

        fun attach(collection: String, onSnapshot: suspend (List<DocumentSnapshot>, List<String>) -> Unit) {
            val reg = firestore.collection(collection).addSnapshotListener { snap, error ->
                if (error != null) {
                    if (auth.currentUser?.uid == uid) {
                        handleAdminFirestoreError(error, AdminOperationType.LIST, collection)
                    }
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                val removedIds = snap.documentChanges
                    .filter { it.type == DocumentChange.Type.REMOVED }
                    .map { it.document.id }
                scope.launch { onSnapshot(snap.documents, removedIds) }
            }
            listeners += reg
        }

        attach(AdminFirestoreCollections.SUBSCRIPTION_PLANS) { docs, removed ->
            val entities = docs.mapNotNull { it.toPlanEntity() }
            if (entities.isNotEmpty()) db.planDao().upsertAll(entities)
            removed.filter { it !in PlanDefinition.SYSTEM_PLAN_IDS }.forEach { db.planDao().deleteById(it) }
        }

        attach(AdminFirestoreCollections.BUSINESS_USERS) { docs, removed ->
            val entities = docs.mapNotNull { it.toBusinessUserEntity() }
            if (entities.isNotEmpty()) db.businessUserDao().upsertAll(entities)
            removed.forEach { db.businessUserDao().deleteById(it) }
        }

        attach(AdminFirestoreCollections.PLATFORM_ADMINS) { docs, removed ->
            val entities = docs.mapNotNull { it.toPlatformAdminEntity() }
            if (entities.isNotEmpty()) db.platformAdminDao().upsertAll(entities)
            removed.forEach { db.platformAdminDao().deleteByUid(it) }
        }

        attach(AdminFirestoreCollections.PLATFORM_ADMIN_INVITES) { docs, removed ->
            val entities = docs.mapNotNull { it.toPlatformAdminInviteEntity() }
            if (entities.isNotEmpty()) db.platformAdminInviteDao().upsertAll(entities)
            removed.forEach { db.platformAdminInviteDao().deleteByEmail(it) }
        }

        attach(AdminFirestoreCollections.SUBSCRIPTION_HISTORY) { docs, _ ->
            val entities = docs.mapNotNull { it.toSubscriptionHistoryEntity() }
            if (entities.isNotEmpty()) db.subscriptionHistoryDao().upsertAll(entities)
        }

        attach(AdminFirestoreCollections.ADMIN_ACCOUNTS) { docs, _ ->
            val entities = docs.mapNotNull { it.toAdminAccountEntity() }
            if (entities.isNotEmpty()) db.adminAccountDao().upsertAll(entities)
        }

        attach(AdminFirestoreCollections.ADMIN_JOURNAL_ENTRIES) { docs, _ ->
            val entities = docs.mapNotNull { it.toAdminJournalEntity() }
            if (entities.isNotEmpty()) db.adminJournalDao().upsertAll(entities)
        }

        attach(AdminFirestoreCollections.ADMIN_TAX_RATES) { docs, removed ->
            val entities = docs.mapNotNull { it.toAdminTaxRateEntity() }
            if (entities.isNotEmpty()) db.adminTaxRateDao().upsertAll(entities)
            removed.forEach { db.adminTaxRateDao().deleteById(it) }
        }

        attach(AdminFirestoreCollections.ADMIN_COUNTERPARTIES) { docs, removed ->
            val entities = docs.mapNotNull { it.toAdminCounterpartyEntity() }
            if (entities.isNotEmpty()) db.adminCounterpartyDao().upsertAll(entities)
            removed.forEach { db.adminCounterpartyDao().deleteById(it) }
        }

        attach(AdminFirestoreCollections.ADMIN_INVOICES) { docs, removed ->
            val entities = docs.mapNotNull { it.toAdminInvoiceEntity() }
            if (entities.isNotEmpty()) db.adminInvoiceDao().upsertAll(entities)
            removed.forEach { db.adminInvoiceDao().deleteById(it) }
        }

        attach(AdminFirestoreCollections.ADMIN_PAYMENTS) { docs, removed ->
            val entities = docs.mapNotNull { it.toAdminPaymentEntity() }
            if (entities.isNotEmpty()) db.adminPaymentDao().upsertAll(entities)
            removed.forEach { db.adminPaymentDao().deleteById(it) }
        }

        attach(AdminFirestoreCollections.ADMIN_AUDIT_LOGS) { docs, _ ->
            val entities = docs.mapNotNull { it.toAuditLogEntity() }
            if (entities.isNotEmpty()) db.auditDao().upsertAll(entities)
        }
    }

    suspend fun stopListeners() {
        withContext(NonCancellable) {
            stopListenersSync()
        }
    }

    private fun stopListenersSync() {
        listeners.forEach { runCatching { it.remove() } }
        listeners.clear()
        listeningUid = null
    }

    suspend fun pushPendingOperations(): Result<Int> = syncMutex.withLock {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) return Result.success(0)

        val isOnlineNow = _syncBannerState.value.isOnline
        val pending = db.syncOutboxDao().getPending()
        if (!isOnlineNow) {
            _syncBannerState.value = _syncBannerState.value.copy(
                status = AdminSyncStatus.OFFLINE,
                pendingCount = pending.size,
                isOnline = false
            )
            return Result.failure(IllegalStateException("Device is offline"))
        }
        if (pending.isEmpty()) {
            _syncBannerState.value = _syncBannerState.value.copy(
                status = AdminSyncStatus.SYNCED,
                pendingCount = 0,
                lastError = "",
                isOnline = true
            )
            return Result.success(0)
        }

        _syncBannerState.value = _syncBannerState.value.copy(
            status = AdminSyncStatus.SYNCING,
            pendingCount = pending.size
        )

        var pushed = 0
        var lastError = ""

        for (op in pending) {
            val path = "${op.collectionName}/${op.documentId}"
            try {
                when (op.collectionName) {
                    AdminFirestoreCollections.BUSINESS_USERS -> {
                        val user = json.decodeFromString<BusinessUserAccount>(op.payloadJson)
                        val userRef = firestore.collection(AdminFirestoreCollections.BUSINESS_USERS).document(user.id)
                        val tenantRef = firestore.collection(AdminFirestoreCollections.TENANT_DIRECTORY).document(user.tenantUid)
                        val emailHash = emailSha256(user.contactEmail)
                        val emailIdxRef = if (emailHash.isNotBlank()) {
                            firestore.collection(AdminFirestoreCollections.BUSINESS_EMAIL_INDEX).document(emailHash)
                        } else null

                        if (op.operation == "DELETE") {
                            if (userRef.get().await().exists()) userRef.delete().await()
                            if (tenantRef.get().await().exists()) tenantRef.delete().await()
                            if (emailIdxRef != null && emailIdxRef.get().await().exists()) emailIdxRef.delete().await()
                        } else {
                            userRef.set(user.toFirestoreMap()).await()
                            tenantRef.set(user.toTenantDirectoryMap()).await()
                            if (emailIdxRef != null) {
                                emailIdxRef.set(
                                    mapOf(
                                        "emailHash" to emailHash,
                                        "usernameLower" to user.id,
                                        "tenantUid" to user.tenantUid,
                                        "updatedAtEpochMs" to user.updatedAtEpochMs,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }
                    }
                    AdminFirestoreCollections.SUBSCRIPTION_PLANS -> {
                        val plan = json.decodeFromString<PlanDefinition>(op.payloadJson)
                        val ref = firestore.collection(AdminFirestoreCollections.SUBSCRIPTION_PLANS).document(plan.id)
                        if (op.operation == "DELETE" && !plan.isSystemPlan) {
                            if (ref.get().await().exists()) ref.delete().await()
                        } else {
                            ref.set(plan.toFirestoreMap()).await()
                        }
                    }
                    AdminFirestoreCollections.PLATFORM_ADMINS -> {
                        val member = json.decodeFromString<PlatformAdminMember>(op.payloadJson)
                        val ref = firestore.collection(AdminFirestoreCollections.PLATFORM_ADMINS).document(member.uid)
                        if (op.operation == "DELETE") {
                            if (ref.get().await().exists()) ref.delete().await()
                        } else {
                            ref.set(member.toFirestoreMap()).await()
                        }
                    }
                    AdminFirestoreCollections.PLATFORM_ADMIN_INVITES -> {
                        val invite = json.decodeFromString<PlatformAdminInvite>(op.payloadJson)
                        val ref = firestore.collection(AdminFirestoreCollections.PLATFORM_ADMIN_INVITES).document(invite.emailLower)
                        if (op.operation == "DELETE") {
                            if (ref.get().await().exists()) ref.delete().await()
                        } else {
                            ref.set(invite.toFirestoreMap()).await()
                        }
                    }
                    AdminFirestoreCollections.SUBSCRIPTION_HISTORY -> {
                        val item = json.decodeFromString<SubscriptionHistoryRecord>(op.payloadJson)
                        val ref = firestore.collection(AdminFirestoreCollections.SUBSCRIPTION_HISTORY).document(item.id)
                        if (!ref.get().await().exists()) ref.set(item.toFirestoreMap()).await()
                    }
                    AdminFirestoreCollections.ADMIN_ACCOUNTS -> {
                        val acc = json.decodeFromString<AdminAccount>(op.payloadJson)
                        firestore.collection(AdminFirestoreCollections.ADMIN_ACCOUNTS).document(acc.id).set(acc.toFirestoreMap()).await()
                    }
                    AdminFirestoreCollections.ADMIN_JOURNAL_ENTRIES -> {
                        val entry = json.decodeFromString<AdminJournalEntry>(op.payloadJson)
                        firestore.collection(AdminFirestoreCollections.ADMIN_JOURNAL_ENTRIES).document(entry.id).set(entry.toFirestoreMap()).await()
                    }
                    AdminFirestoreCollections.ADMIN_TAX_RATES -> {
                        val rate = json.decodeFromString<AdminTaxRate>(op.payloadJson)
                        val ref = firestore.collection(AdminFirestoreCollections.ADMIN_TAX_RATES).document(rate.id)
                        if (op.operation == "DELETE") {
                            if (ref.get().await().exists()) ref.delete().await()
                        } else ref.set(rate.toFirestoreMap()).await()
                    }
                    AdminFirestoreCollections.ADMIN_COUNTERPARTIES -> {
                        val cp = json.decodeFromString<AdminCounterparty>(op.payloadJson)
                        val ref = firestore.collection(AdminFirestoreCollections.ADMIN_COUNTERPARTIES).document(cp.id)
                        if (op.operation == "DELETE") {
                            if (ref.get().await().exists()) ref.delete().await()
                        } else ref.set(cp.toFirestoreMap()).await()
                    }
                    AdminFirestoreCollections.ADMIN_INVOICES -> {
                        val inv = json.decodeFromString<AdminInvoice>(op.payloadJson)
                        val ref = firestore.collection(AdminFirestoreCollections.ADMIN_INVOICES).document(inv.id)
                        if (op.operation == "DELETE") {
                            if (ref.get().await().exists()) ref.delete().await()
                        } else ref.set(inv.toFirestoreMap()).await()
                    }
                    AdminFirestoreCollections.ADMIN_PAYMENTS -> {
                        val pay = json.decodeFromString<AdminPayment>(op.payloadJson)
                        val ref = firestore.collection(AdminFirestoreCollections.ADMIN_PAYMENTS).document(pay.id)
                        if (op.operation == "DELETE") {
                            if (ref.get().await().exists()) ref.delete().await()
                        } else ref.set(pay.toFirestoreMap()).await()
                    }
                    AdminFirestoreCollections.ADMIN_AUDIT_LOGS -> {
                        val log = json.decodeFromString<AdminAuditLog>(op.payloadJson)
                        val ref = firestore.collection(AdminFirestoreCollections.ADMIN_AUDIT_LOGS).document(log.id)
                        if (!ref.get().await().exists()) {
                            ref.set(log.toFirestoreMap()).await()
                        }
                    }
                }
                db.syncOutboxDao().deleteById(op.id)
                pushed++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = handleAdminFirestoreError(e, AdminOperationType.WRITE, path)
                db.syncOutboxDao().upsert(
                    op.copy(
                        status = AdminSyncStatus.ERROR.name,
                        retryCount = op.retryCount + 1,
                        lastError = lastError
                    )
                )
            }
        }

        val remaining = db.syncOutboxDao().getPending()
        val now = System.currentTimeMillis()
        if (remaining.isEmpty()) {
            prefs.setLastSyncEpochMs(now)
        }
        val online = _syncBannerState.value.isOnline
        _syncBannerState.value = AdminSyncBannerState(
            status = when {
                !online -> AdminSyncStatus.OFFLINE
                remaining.isEmpty() -> AdminSyncStatus.SYNCED
                else -> AdminSyncStatus.ERROR
            },
            pendingCount = remaining.size,
            lastSyncedEpochMs = if (remaining.isEmpty()) now else _syncBannerState.value.lastSyncedEpochMs,
            lastError = lastError,
            isOnline = online
        )
        return if (remaining.isEmpty()) Result.success(pushed) else Result.failure(IllegalStateException(lastError))
    }

    suspend fun refreshPendingCount() {
        val pending = db.syncOutboxDao().getPending()
        val online = _syncBannerState.value.isOnline
        _syncBannerState.value = _syncBannerState.value.copy(
            pendingCount = pending.size,
            status = when {
                !online -> AdminSyncStatus.OFFLINE
                pending.isEmpty() -> AdminSyncStatus.SYNCED
                else -> AdminSyncStatus.PENDING
            }
        )
    }

    private fun emailSha256(rawEmail: String): String {
        val norm = rawEmail.trim().lowercase(Locale.US)
        if (!norm.contains("@")) return ""
        val digest = MessageDigest.getInstance("SHA-256").digest(norm.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    // --- Serialization Helpers ---

    private fun PlanDefinition.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "tier" to tier.id,
        "name" to name,
        "tagline" to tagline,
        "monthlyPricePkr" to monthlyPricePkr,
        "monthlyPriceUsd" to monthlyPriceUsd,
        "maxCompanies" to maxCompanies,
        "maxStaffUsers" to maxStaffUsers,
        "maxItems" to maxItems,
        "maxMonthlyVouchers" to maxMonthlyVouchers,
        "maxWarehouses" to maxWarehouses,
        "maxPosRegisters" to maxPosRegisters,
        "posEnabled" to posEnabled,
        "thermalPrintingEnabled" to thermalPrintingEnabled,
        "customWhatsappTemplates" to customWhatsappTemplates,
        "csvImportExport" to csvImportExport,
        "backupRestoreEnabled" to backupRestoreEnabled,
        "auditTrailEnabled" to auditTrailEnabled,
        "multiBranchSync" to multiBranchSync,
        "active" to active,
        "updatedAtEpochMs" to updatedAtEpochMs,
        "billingCycle" to billingCycle.name,
        "durationDays" to durationDays,
        "currencyCode" to currencyCode,
        "priceAmount" to priceAmount,
        "trialDays" to trialDays,
        "isSystemPlan" to isSystemPlan,
        "sortOrder" to sortOrder,
        "maxBranches" to maxBranches,
        "crmEnabled" to crmEnabled,
        "procurementEnabled" to procurementEnabled,
        "manufacturingEnabled" to manufacturingEnabled,
        "hrPayrollEnabled" to hrPayrollEnabled,
        "projectsEnabled" to projectsEnabled,
        "advancedFinanceEnabled" to advancedFinanceEnabled,
        "biAnalyticsEnabled" to biAnalyticsEnabled,
        "automationEnabled" to automationEnabled,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun BusinessUserAccount.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "username" to username,
        "displayName" to displayName,
        "businessName" to businessName,
        "contactPhone" to contactPhone,
        "contactEmail" to contactEmail,
        "tenantUid" to tenantUid,
        "planId" to planId,
        "status" to status.name,
        "passwordSalt" to passwordSalt,
        "passwordHash" to passwordHash,
        "expiresAtEpochMs" to expiresAtEpochMs,
        "notes" to notes,
        "createdByUid" to createdByUid,
        "createdByEmail" to createdByEmail,
        "createdAtEpochMs" to createdAtEpochMs,
        "updatedAtEpochMs" to updatedAtEpochMs,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun BusinessUserAccount.toTenantDirectoryMap(): Map<String, Any> = mapOf(
        "tenantUid" to tenantUid,
        "usernameLower" to id,
        "planId" to planId,
        "status" to status.name,
        "expiresAtEpochMs" to expiresAtEpochMs,
        "updatedAtEpochMs" to updatedAtEpochMs,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun PlatformAdminMember.toFirestoreMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "email" to email,
        "displayName" to displayName,
        "roleLabel" to roleLabel,
        "active" to active,
        "addedAtEpochMs" to addedAtEpochMs,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun PlatformAdminInvite.toFirestoreMap(): Map<String, Any> = mapOf(
        "emailLower" to emailLower,
        "email" to email,
        "displayName" to displayName,
        "roleLabel" to roleLabel,
        "invitedByUid" to invitedByUid,
        "invitedByEmail" to invitedByEmail,
        "active" to active,
        "invitedAtEpochMs" to invitedAtEpochMs,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun SubscriptionHistoryRecord.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "tenantUid" to tenantUid,
        "usernameLower" to usernameLower,
        "businessName" to businessName,
        "previousPlanId" to previousPlanId,
        "newPlanId" to newPlanId,
        "action" to action,
        "amountCharged" to amountCharged,
        "currencyCode" to currencyCode,
        "notes" to notes,
        "actorUid" to actorUid,
        "actorEmail" to actorEmail,
        "createdAtEpochMs" to createdAtEpochMs
    )

    private fun AdminAccount.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "code" to code,
        "name" to name,
        "type" to type.name,
        "subType" to subType,
        "openingBalance" to openingBalance,
        "systemAccount" to systemAccount,
        "active" to active,
        "updatedAtEpochMs" to updatedAtEpochMs
    )

    private fun AdminJournalEntry.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "entryNumber" to entryNumber,
        "entryDateIso" to entryDateIso,
        "sourceType" to sourceType,
        "sourceId" to sourceId,
        "memo" to memo,
        "linesJson" to json.encodeToString(lines),
        "totalDebit" to totalDebit,
        "totalCredit" to totalCredit,
        "reversed" to reversed,
        "createdByUid" to createdByUid,
        "createdAtEpochMs" to createdAtEpochMs
    )

    private fun AdminTaxRate.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "code" to code,
        "ratePercent" to ratePercent,
        "isDefault" to isDefault,
        "active" to active,
        "updatedAtEpochMs" to updatedAtEpochMs
    )

    private fun AdminCounterparty.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "type" to type.name,
        "tenantUid" to tenantUid,
        "phoneE164" to phoneE164,
        "email" to email,
        "address" to address,
        "country" to country,
        "taxId" to taxId,
        "openingBalance" to openingBalance,
        "notes" to notes,
        "active" to active,
        "updatedAtEpochMs" to updatedAtEpochMs
    )

    private fun AdminInvoice.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "docType" to docType.name,
        "docNumber" to docNumber,
        "counterpartyId" to counterpartyId,
        "counterpartyName" to counterpartyName,
        "counterpartyPhone" to counterpartyPhone,
        "counterpartyEmail" to counterpartyEmail,
        "tenantUid" to tenantUid,
        "planId" to planId,
        "issueDateIso" to issueDateIso,
        "dueDateIso" to dueDateIso,
        "currencyCode" to currencyCode,
        "linesJson" to json.encodeToString(lines),
        "subtotal" to subtotal,
        "taxAmount" to taxAmount,
        "discountAmount" to discountAmount,
        "totalAmount" to totalAmount,
        "paidAmount" to paidAmount,
        "status" to status.name,
        "notes" to notes,
        "journalEntryId" to journalEntryId,
        "createdAtEpochMs" to createdAtEpochMs,
        "updatedAtEpochMs" to updatedAtEpochMs
    )

    private fun AdminPayment.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "receiptNumber" to receiptNumber,
        "direction" to direction.name,
        "counterpartyId" to counterpartyId,
        "counterpartyName" to counterpartyName,
        "invoiceId" to invoiceId,
        "invoiceNumber" to invoiceNumber,
        "paymentDateIso" to paymentDateIso,
        "methodAccountId" to methodAccountId,
        "methodName" to methodName,
        "currencyCode" to currencyCode,
        "amount" to amount,
        "referenceNo" to referenceNo,
        "notes" to notes,
        "journalEntryId" to journalEntryId,
        "createdAtEpochMs" to createdAtEpochMs
    )

    private fun AdminAuditLog.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "actorUid" to actorUid,
        "actorEmail" to actorEmail,
        "action" to action,
        "targetId" to targetId,
        "summary" to summary,
        "createdAtEpochMs" to createdAtEpochMs
    )

    private fun DocumentSnapshot.str(key: String, def: String = ""): String = getString(key) ?: def
    private fun DocumentSnapshot.bool(key: String, def: Boolean = false): Boolean = getBoolean(key) ?: def
    private fun DocumentSnapshot.lng(key: String, def: Long = 0L): Long = (get(key) as? Number)?.toLong() ?: def
    private fun DocumentSnapshot.intVal(key: String, def: Int = 0): Int = (get(key) as? Number)?.toInt() ?: def

    private fun DocumentSnapshot.toPlanEntity(): PlanDefinitionEntity? {
        val name = getString("name") ?: return null
        val pkr = intVal("monthlyPricePkr", 0)
        return PlanDefinitionEntity(
            id = id,
            tier = str("tier", id),
            name = name,
            tagline = str("tagline"),
            monthlyPricePkr = pkr,
            monthlyPriceUsd = intVal("monthlyPriceUsd", 0),
            maxCompanies = intVal("maxCompanies", 1),
            maxStaffUsers = intVal("maxStaffUsers", 1),
            maxItems = intVal("maxItems", 100),
            maxMonthlyVouchers = intVal("maxMonthlyVouchers", 200),
            maxWarehouses = intVal("maxWarehouses", 1),
            maxPosRegisters = intVal("maxPosRegisters", 0),
            posEnabled = bool("posEnabled", false),
            thermalPrintingEnabled = bool("thermalPrintingEnabled", false),
            customWhatsappTemplates = bool("customWhatsappTemplates", false),
            csvImportExport = bool("csvImportExport", false),
            backupRestoreEnabled = bool("backupRestoreEnabled", false),
            auditTrailEnabled = bool("auditTrailEnabled", false),
            multiBranchSync = bool("multiBranchSync", false),
            active = bool("active", true),
            updatedAtEpochMs = lng("updatedAtEpochMs", System.currentTimeMillis()),
            billingCycle = str("billingCycle", PlanBillingCycle.MONTHLY.name),
            durationDays = intVal("durationDays", 30).coerceAtLeast(1),
            currencyCode = str("currencyCode", "PKR"),
            priceAmount = intVal("priceAmount", pkr),
            trialDays = intVal("trialDays", 0),
            isSystemPlan = bool("isSystemPlan", id in PlanDefinition.SYSTEM_PLAN_IDS),
            sortOrder = intVal("sortOrder", if (id in PlanDefinition.SYSTEM_PLAN_IDS) 1 else 10),
            maxBranches = intVal("maxBranches", -1),
            crmEnabled = bool("crmEnabled", id != "LITE"),
            procurementEnabled = bool("procurementEnabled", id != "LITE"),
            manufacturingEnabled = bool("manufacturingEnabled", id == "MAX"),
            hrPayrollEnabled = bool("hrPayrollEnabled", id == "MAX"),
            projectsEnabled = bool("projectsEnabled", id != "LITE"),
            advancedFinanceEnabled = bool("advancedFinanceEnabled", id != "LITE"),
            biAnalyticsEnabled = bool("biAnalyticsEnabled", true),
            automationEnabled = bool("automationEnabled", id == "MAX")
        )
    }

    private fun DocumentSnapshot.toBusinessUserEntity(): BusinessUserEntity? {
        val username = getString("username") ?: return null
        val tenantUid = getString("tenantUid") ?: return null
        return BusinessUserEntity(
            id = id,
            username = username,
            displayName = str("displayName", username),
            businessName = str("businessName", username),
            contactPhone = str("contactPhone"),
            contactEmail = str("contactEmail"),
            tenantUid = tenantUid,
            planId = str("planId", SubscriptionPlanTier.LITE.id),
            status = str("status", BusinessAccountStatus.ACTIVE.name),
            passwordSalt = str("passwordSalt"),
            passwordHash = str("passwordHash"),
            expiresAtEpochMs = lng("expiresAtEpochMs", 0L),
            notes = str("notes"),
            createdByUid = str("createdByUid"),
            createdByEmail = str("createdByEmail"),
            createdAtEpochMs = lng("createdAtEpochMs", System.currentTimeMillis()),
            updatedAtEpochMs = lng("updatedAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toPlatformAdminEntity(): PlatformAdminEntity? {
        val email = getString("email") ?: return null
        return PlatformAdminEntity(
            uid = id,
            email = email,
            displayName = str("displayName"),
            roleLabel = str("roleLabel", "Platform Admin"),
            active = bool("active", true),
            addedAtEpochMs = lng("addedAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toPlatformAdminInviteEntity(): PlatformAdminInviteEntity? {
        val email = getString("email") ?: return null
        return PlatformAdminInviteEntity(
            emailLower = str("emailLower", id),
            email = email,
            displayName = str("displayName"),
            roleLabel = str("roleLabel", "Co-Admin"),
            invitedByUid = str("invitedByUid"),
            invitedByEmail = str("invitedByEmail"),
            active = bool("active", true),
            invitedAtEpochMs = lng("invitedAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toSubscriptionHistoryEntity(): SubscriptionHistoryEntity? {
        val newPlanId = getString("newPlanId") ?: return null
        return SubscriptionHistoryEntity(
            id = id,
            tenantUid = str("tenantUid"),
            usernameLower = str("usernameLower"),
            businessName = str("businessName"),
            previousPlanId = str("previousPlanId"),
            newPlanId = newPlanId,
            action = str("action"),
            amountCharged = str("amountCharged", "0.00"),
            currencyCode = str("currencyCode", "PKR"),
            notes = str("notes"),
            actorUid = str("actorUid"),
            actorEmail = str("actorEmail"),
            createdAtEpochMs = lng("createdAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toAdminAccountEntity(): AdminAccountEntity? {
        val name = getString("name") ?: return null
        return AdminAccountEntity(
            id = id,
            code = str("code"),
            name = name,
            type = str("type", AdminAccountType.EXPENSE.name),
            subType = str("subType", "GENERAL"),
            openingBalance = str("openingBalance", "0.00"),
            systemAccount = bool("systemAccount", false),
            active = bool("active", true),
            updatedAtEpochMs = lng("updatedAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toAdminJournalEntity(): AdminJournalEntryEntity? {
        val entryNumber = getString("entryNumber") ?: return null
        return AdminJournalEntryEntity(
            id = id,
            entryNumber = entryNumber,
            entryDateIso = str("entryDateIso"),
            sourceType = str("sourceType"),
            sourceId = str("sourceId"),
            memo = str("memo"),
            linesJson = str("linesJson", "[]"),
            totalDebit = str("totalDebit", "0.00"),
            totalCredit = str("totalCredit", "0.00"),
            reversed = bool("reversed", false),
            createdByUid = str("createdByUid"),
            createdAtEpochMs = lng("createdAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toAdminTaxRateEntity(): AdminTaxRateEntity? {
        val name = getString("name") ?: return null
        return AdminTaxRateEntity(
            id = id,
            name = name,
            code = str("code"),
            ratePercent = str("ratePercent", "0.00"),
            isDefault = bool("isDefault", false),
            active = bool("active", true),
            updatedAtEpochMs = lng("updatedAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toAdminCounterpartyEntity(): AdminCounterpartyEntity? {
        val name = getString("name") ?: return null
        return AdminCounterpartyEntity(
            id = id,
            name = name,
            type = str("type", AdminCounterpartyType.TENANT_CUSTOMER.name),
            tenantUid = str("tenantUid"),
            phoneE164 = str("phoneE164"),
            email = str("email"),
            address = str("address"),
            country = str("country", "Pakistan"),
            taxId = str("taxId"),
            openingBalance = str("openingBalance", "0.00"),
            notes = str("notes"),
            active = bool("active", true),
            updatedAtEpochMs = lng("updatedAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toAdminInvoiceEntity(): AdminInvoiceEntity? {
        val docNumber = getString("docNumber") ?: return null
        return AdminInvoiceEntity(
            id = id,
            docType = str("docType", AdminInvoiceDocType.SUBSCRIPTION_INVOICE.name),
            docNumber = docNumber,
            counterpartyId = str("counterpartyId"),
            counterpartyName = str("counterpartyName"),
            counterpartyPhone = str("counterpartyPhone"),
            counterpartyEmail = str("counterpartyEmail"),
            tenantUid = str("tenantUid"),
            planId = str("planId"),
            issueDateIso = str("issueDateIso"),
            dueDateIso = str("dueDateIso"),
            currencyCode = str("currencyCode", "PKR"),
            linesJson = str("linesJson", "[]"),
            subtotal = str("subtotal", "0.00"),
            taxAmount = str("taxAmount", "0.00"),
            discountAmount = str("discountAmount", "0.00"),
            totalAmount = str("totalAmount", "0.00"),
            paidAmount = str("paidAmount", "0.00"),
            status = str("status", AdminInvoiceStatus.ISSUED.name),
            notes = str("notes"),
            journalEntryId = str("journalEntryId"),
            createdAtEpochMs = lng("createdAtEpochMs", System.currentTimeMillis()),
            updatedAtEpochMs = lng("updatedAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toAdminPaymentEntity(): AdminPaymentEntity? {
        val receiptNumber = getString("receiptNumber") ?: return null
        return AdminPaymentEntity(
            id = id,
            receiptNumber = receiptNumber,
            direction = str("direction", AdminPaymentDirection.RECEIPT_IN.name),
            counterpartyId = str("counterpartyId"),
            counterpartyName = str("counterpartyName"),
            invoiceId = str("invoiceId"),
            invoiceNumber = str("invoiceNumber"),
            paymentDateIso = str("paymentDateIso"),
            methodAccountId = str("methodAccountId"),
            methodName = str("methodName"),
            currencyCode = str("currencyCode", "PKR"),
            amount = str("amount", "0.00"),
            referenceNo = str("referenceNo"),
            notes = str("notes"),
            journalEntryId = str("journalEntryId"),
            createdAtEpochMs = lng("createdAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toAuditLogEntity(): AdminAuditLogEntity? {
        val action = getString("action") ?: return null
        return AdminAuditLogEntity(
            id = id,
            actorUid = str("actorUid"),
            actorEmail = str("actorEmail"),
            action = action,
            targetId = str("targetId"),
            summary = str("summary"),
            createdAtEpochMs = lng("createdAtEpochMs", System.currentTimeMillis())
        )
    }
}
