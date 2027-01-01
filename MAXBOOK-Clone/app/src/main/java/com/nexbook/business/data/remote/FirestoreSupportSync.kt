package com.nexbook.business.data.remote

import android.content.Context
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.nexbook.business.data.local.NexbookDatabase
import com.nexbook.business.data.local.toEntity
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.data.tools.SupportLocalNotifier
import com.nexbook.business.domain.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object FirestoreSupportCollections {
    const val SUPPORT_TICKETS = "supportTickets"
    const val MESSAGES = "messages"
    const val HISTORY = "history"
    const val SUPPORT_NOTIFICATIONS = "supportNotifications"
    const val ADMIN_NOTIFICATIONS = "adminNotifications"
}

class FirestoreSupportSync(
    private val appContext: Context,
    private val firestore: FirebaseFirestore,
    private val db: NexbookDatabase,
    private val prefs: AppPreferencesStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var listeningUid: String? = null
    private val tenantListeners = mutableListOf<ListenerRegistration>()
    private var activeTicketId: String? = null
    private val ticketDetailListeners = mutableListOf<ListenerRegistration>()
    private val notifiedIds = mutableSetOf<String>()
    private var listenerStartedAtEpochMs: Long = 0L

    fun startTenantListeners(uid: String) {
        if (DemoConstants.isDemoUid(uid) || uid.isBlank()) return
        if (listeningUid == uid && tenantListeners.isNotEmpty()) return
        stopTenantListeners()
        listeningUid = uid
        listenerStartedAtEpochMs = System.currentTimeMillis()

        val ticketsReg = firestore.collection(FirestoreSupportCollections.SUPPORT_TICKETS)
            .whereEqualTo("tenantUid", uid)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, "${FirestoreSupportCollections.SUPPORT_TICKETS}?tenantUid=$uid")
                    }
                    return@addSnapshotListener
                }
                scope.launch {
                    val tickets = snap.documents.mapNotNull { doc ->
                        val subject = doc.getString("subject") ?: return@mapNotNull null
                        val attachmentsJson = doc.getString("attachmentsJson") ?: "[]"
                        val parsedAttachments = runCatching {
                            json.decodeFromString<List<SupportAttachment>>(attachmentsJson)
                        }.getOrDefault(emptyList())
                        SupportTicket(
                            id = doc.id,
                            ticketNumber = doc.getString("ticketNumber") ?: doc.id,
                            tenantUid = doc.getString("tenantUid") ?: uid,
                            businessName = doc.getString("businessName").orEmpty(),
                            username = doc.getString("username").orEmpty(),
                            submitterName = doc.getString("submitterName").orEmpty(),
                            submitterEmail = doc.getString("submitterEmail").orEmpty(),
                            companyId = doc.getString("companyId").orEmpty(),
                            companyName = doc.getString("companyName").orEmpty(),
                            category = TicketCategory.fromRaw(doc.getString("category")),
                            priority = TicketPriority.fromRaw(doc.getString("priority")),
                            status = TicketStatus.fromRaw(doc.getString("status")),
                            subject = subject,
                            description = doc.getString("description").orEmpty(),
                            assignedAdminUid = doc.getString("assignedAdminUid").orEmpty(),
                            assignedAdminEmail = doc.getString("assignedAdminEmail").orEmpty(),
                            assignedAdminName = doc.getString("assignedAdminName").orEmpty(),
                            createdAtEpochMs = (doc.get("createdAtEpochMs") as? Number)?.toLong() ?: 0L,
                            updatedAtEpochMs = (doc.get("updatedAtEpochMs") as? Number)?.toLong() ?: 0L,
                            lastActivityAtEpochMs = (doc.get("lastActivityAtEpochMs") as? Number)?.toLong() ?: 0L,
                            latestMessagePreview = doc.getString("latestMessagePreview").orEmpty(),
                            latestMessageSenderRole = doc.getString("latestMessageSenderRole").orEmpty(),
                            unreadByBusinessCount = (doc.get("unreadByBusinessCount") as? Number)?.toInt() ?: 0,
                            unreadByAdminCount = (doc.get("unreadByAdminCount") as? Number)?.toInt() ?: 0,
                            attachmentCount = (doc.get("attachmentCount") as? Number)?.toInt() ?: parsedAttachments.size,
                            attachments = parsedAttachments
                        ).toEntity()
                    }
                    if (tickets.isNotEmpty()) {
                        db.supportDao().upsertTickets(tickets)
                    }
                }
            }
        tenantListeners += ticketsReg

        val notifPath = "${FirestoreCollections.USERS}/$uid/${FirestoreSupportCollections.SUPPORT_NOTIFICATIONS}"
        val notifReg = firestore.collection(FirestoreCollections.USERS)
            .document(uid)
            .collection(FirestoreSupportCollections.SUPPORT_NOTIFICATIONS)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    if (error != null) handleFirestoreError(error, OperationType.LIST, notifPath)
                    return@addSnapshotListener
                }
                scope.launch {
                    val existingIds = db.supportDao().getNotifications(uid).map { it.id }.toSet()
                    val items = snap.documents.mapNotNull { doc ->
                        val ticketId = doc.getString("ticketId") ?: return@mapNotNull null
                        SupportNotification(
                            id = doc.id,
                            recipientUid = doc.getString("recipientUid") ?: uid,
                            ticketId = ticketId,
                            ticketNumber = doc.getString("ticketNumber").orEmpty(),
                            subject = doc.getString("subject").orEmpty(),
                            eventType = SupportNotificationType.fromRaw(doc.getString("eventType")),
                            messagePreview = doc.getString("messagePreview").orEmpty(),
                            ticketStatus = TicketStatus.fromRaw(doc.getString("ticketStatus")),
                            createdAtEpochMs = (doc.get("createdAtEpochMs") as? Number)?.toLong() ?: System.currentTimeMillis(),
                            read = doc.getBoolean("read") ?: false,
                            readAtEpochMs = (doc.get("readAtEpochMs") as? Number)?.toLong() ?: 0L
                        )
                    }
                    if (items.isNotEmpty()) {
                        db.supportDao().upsertNotifications(items.map { it.toEntity() })
                        val alertsEnabled = runCatching { prefs.preferencesFlow.first().supportAlertsEnabled }.getOrDefault(true)
                        if (alertsEnabled) {
                            items.filter { !it.read && it.id !in existingIds && it.id !in notifiedIds && it.createdAtEpochMs >= listenerStartedAtEpochMs - 5_000L }
                                .forEach { n ->
                                    notifiedIds += n.id
                                    SupportLocalNotifier.showNotification(appContext, n)
                                }
                        }
                    }
                }
            }
        tenantListeners += notifReg
    }

    fun startTicketConversationListeners(uid: String, ticketId: String) {
        if (DemoConstants.isDemoUid(uid) || uid.isBlank() || ticketId.isBlank()) return
        if (activeTicketId == ticketId && ticketDetailListeners.isNotEmpty()) return
        stopTicketConversationListeners()
        activeTicketId = ticketId

        val ticketRef = firestore.collection(FirestoreSupportCollections.SUPPORT_TICKETS).document(ticketId)

        val msgReg = ticketRef.collection(FirestoreSupportCollections.MESSAGES)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, "${FirestoreSupportCollections.SUPPORT_TICKETS}/$ticketId/${FirestoreSupportCollections.MESSAGES}")
                    }
                    return@addSnapshotListener
                }
                scope.launch {
                    val msgs = snap.documents.mapNotNull { doc ->
                        val senderRole = doc.getString("senderRole") ?: return@mapNotNull null
                        val attachmentsJson = doc.getString("attachmentsJson") ?: "[]"
                        val parsedAttachments = runCatching {
                            json.decodeFromString<List<SupportAttachment>>(attachmentsJson)
                        }.getOrDefault(emptyList())
                        SupportMessage(
                            id = doc.id,
                            ticketId = doc.getString("ticketId") ?: ticketId,
                            senderUid = doc.getString("senderUid").orEmpty(),
                            senderName = doc.getString("senderName").orEmpty(),
                            senderRole = SupportSenderRole.fromRaw(senderRole),
                            body = doc.getString("body").orEmpty(),
                            attachments = parsedAttachments,
                            createdAtEpochMs = (doc.get("createdAtEpochMs") as? Number)?.toLong() ?: System.currentTimeMillis(),
                            deliveryState = MessageDeliveryState.SENT,
                            readByBusinessAtEpochMs = (doc.get("readByBusinessAtEpochMs") as? Number)?.toLong() ?: 0L,
                            readByAdminAtEpochMs = (doc.get("readByAdminAtEpochMs") as? Number)?.toLong() ?: 0L
                        ).toEntity(uid)
                    }
                    if (msgs.isNotEmpty()) {
                        db.supportDao().upsertMessages(msgs)
                    }
                }
            }
        ticketDetailListeners += msgReg

        val historyReg = ticketRef.collection(FirestoreSupportCollections.HISTORY)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, "${FirestoreSupportCollections.SUPPORT_TICKETS}/$ticketId/${FirestoreSupportCollections.HISTORY}")
                    }
                    return@addSnapshotListener
                }
                scope.launch {
                    val items = snap.documents.mapNotNull { doc ->
                        val eventType = doc.getString("eventType") ?: return@mapNotNull null
                        SupportTicketHistory(
                            id = doc.id,
                            ticketId = doc.getString("ticketId") ?: ticketId,
                            actorUid = doc.getString("actorUid").orEmpty(),
                            actorName = doc.getString("actorName").orEmpty(),
                            actorRole = doc.getString("actorRole").orEmpty(),
                            eventType = eventType,
                            fromValue = doc.getString("fromValue").orEmpty(),
                            toValue = doc.getString("toValue").orEmpty(),
                            summary = doc.getString("summary").orEmpty(),
                            createdAtEpochMs = (doc.get("createdAtEpochMs") as? Number)?.toLong() ?: System.currentTimeMillis()
                        ).toEntity(uid)
                    }
                    if (items.isNotEmpty()) {
                        db.supportDao().upsertHistoryList(items)
                    }
                }
            }
        ticketDetailListeners += historyReg
    }

    fun stopTicketConversationListeners() {
        ticketDetailListeners.forEach { runCatching { it.remove() } }
        ticketDetailListeners.clear()
        activeTicketId = null
    }

    fun stopTenantListeners() {
        stopTicketConversationListeners()
        tenantListeners.forEach { runCatching { it.remove() } }
        tenantListeners.clear()
        listeningUid = null
    }

    suspend fun createTicketRemote(
        ticket: SupportTicket,
        initialMessage: SupportMessage,
        history: SupportTicketHistory,
        adminNotification: SupportNotification
    ) {
        val ticketRef = firestore.collection(FirestoreSupportCollections.SUPPORT_TICKETS).document(ticket.id)
        val msgRef = ticketRef.collection(FirestoreSupportCollections.MESSAGES).document(initialMessage.id)
        val histRef = ticketRef.collection(FirestoreSupportCollections.HISTORY).document(history.id)
        val adminNotifRef = firestore.collection(FirestoreSupportCollections.ADMIN_NOTIFICATIONS).document(adminNotification.id)

        try {
            ticketRef.set(ticket.toFirestoreMap(isCreate = true)).await()
            msgRef.set(initialMessage.toFirestoreMap()).await()
            histRef.set(history.toFirestoreMap()).await()
            runCatching { adminNotifRef.set(adminNotification.toAdminNotifFirestoreMap()).await() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "${FirestoreSupportCollections.SUPPORT_TICKETS}/${ticket.id}")
            throw e
        }
    }

    suspend fun sendMessageRemote(
        ticket: SupportTicket,
        message: SupportMessage,
        adminNotification: SupportNotification
    ) {
        val ticketRef = firestore.collection(FirestoreSupportCollections.SUPPORT_TICKETS).document(ticket.id)
        val msgRef = ticketRef.collection(FirestoreSupportCollections.MESSAGES).document(message.id)
        val adminNotifRef = firestore.collection(FirestoreSupportCollections.ADMIN_NOTIFICATIONS).document(adminNotification.id)
        try {
            msgRef.set(message.toFirestoreMap()).await()
            ticketRef.set(ticket.toFirestoreMap(isCreate = false), SetOptions.merge()).await()
            runCatching { adminNotifRef.set(adminNotification.toAdminNotifFirestoreMap()).await() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "${FirestoreSupportCollections.SUPPORT_TICKETS}/${ticket.id}/${FirestoreSupportCollections.MESSAGES}/${message.id}")
            throw e
        }
    }

    suspend fun updateTicketStatusRemote(
        ticket: SupportTicket,
        history: SupportTicketHistory,
        adminNotification: SupportNotification
    ) {
        val ticketRef = firestore.collection(FirestoreSupportCollections.SUPPORT_TICKETS).document(ticket.id)
        val histRef = ticketRef.collection(FirestoreSupportCollections.HISTORY).document(history.id)
        val adminNotifRef = firestore.collection(FirestoreSupportCollections.ADMIN_NOTIFICATIONS).document(adminNotification.id)
        try {
            ticketRef.set(ticket.toFirestoreMap(isCreate = false), SetOptions.merge()).await()
            histRef.set(history.toFirestoreMap()).await()
            runCatching { adminNotifRef.set(adminNotification.toAdminNotifFirestoreMap()).await() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${FirestoreSupportCollections.SUPPORT_TICKETS}/${ticket.id}")
            throw e
        }
    }

    suspend fun markTicketReadByBusinessRemote(ticketId: String) {
        runCatching {
            firestore.collection(FirestoreSupportCollections.SUPPORT_TICKETS)
                .document(ticketId)
                .update(
                    mapOf(
                        "unreadByBusinessCount" to 0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    suspend fun markNotificationReadRemote(uid: String, notifId: String, readAt: Long) {
        runCatching {
            firestore.collection(FirestoreCollections.USERS)
                .document(uid)
                .collection(FirestoreSupportCollections.SUPPORT_NOTIFICATIONS)
                .document(notifId)
                .update(mapOf("read" to true, "readAtEpochMs" to readAt))
                .await()
        }
    }

    suspend fun markAllNotificationsReadRemote(uid: String, notifIds: List<String>, readAt: Long) {
        if (notifIds.isEmpty()) return
        val col = firestore.collection(FirestoreCollections.USERS)
            .document(uid)
            .collection(FirestoreSupportCollections.SUPPORT_NOTIFICATIONS)
        runCatching {
            notifIds.chunked(250).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { id ->
                    batch.update(col.document(id), mapOf("read" to true, "readAtEpochMs" to readAt))
                }
                batch.commit().await()
            }
        }
    }

    private fun SupportTicket.toFirestoreMap(isCreate: Boolean): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "id" to id,
            "ticketNumber" to ticketNumber,
            "tenantUid" to tenantUid,
            "businessName" to businessName,
            "username" to username,
            "submitterName" to submitterName,
            "submitterEmail" to submitterEmail,
            "companyId" to companyId,
            "companyName" to companyName,
            "category" to category.name,
            "priority" to priority.name,
            "status" to status.name,
            "subject" to subject,
            "description" to description,
            "assignedAdminUid" to assignedAdminUid,
            "assignedAdminEmail" to assignedAdminEmail,
            "assignedAdminName" to assignedAdminName,
            "createdAtEpochMs" to createdAtEpochMs,
            "updatedAtEpochMs" to updatedAtEpochMs,
            "lastActivityAtEpochMs" to lastActivityAtEpochMs,
            "latestMessagePreview" to latestMessagePreview,
            "latestMessageSenderRole" to latestMessageSenderRole,
            "unreadByBusinessCount" to unreadByBusinessCount,
            "unreadByAdminCount" to unreadByAdminCount,
            "attachmentCount" to attachmentCount,
            "attachmentsJson" to json.encodeToString(attachments),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) base["createdAt"] = FieldValue.serverTimestamp()
        return base
    }

    private fun SupportMessage.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "ticketId" to ticketId,
        "senderUid" to senderUid,
        "senderName" to senderName,
        "senderRole" to senderRole.name,
        "body" to body,
        "attachmentsJson" to json.encodeToString(attachments),
        "createdAtEpochMs" to createdAtEpochMs,
        "readByBusinessAtEpochMs" to readByBusinessAtEpochMs,
        "readByAdminAtEpochMs" to readByAdminAtEpochMs,
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun SupportTicketHistory.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "ticketId" to ticketId,
        "actorUid" to actorUid,
        "actorName" to actorName,
        "actorRole" to actorRole,
        "eventType" to eventType,
        "fromValue" to fromValue,
        "toValue" to toValue,
        "summary" to summary,
        "createdAtEpochMs" to createdAtEpochMs,
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun SupportNotification.toAdminNotifFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "recipientUid" to "admins",
        "ticketId" to ticketId,
        "ticketNumber" to ticketNumber,
        "subject" to subject,
        "eventType" to eventType.name,
        "messagePreview" to messagePreview,
        "ticketStatus" to ticketStatus.name,
        "createdAtEpochMs" to createdAtEpochMs,
        "read" to false,
        "readAtEpochMs" to 0L,
        "createdAt" to FieldValue.serverTimestamp()
    )
}
