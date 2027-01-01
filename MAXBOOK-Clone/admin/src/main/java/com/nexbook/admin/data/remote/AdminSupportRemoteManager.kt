package com.nexbook.admin.data.remote

import android.content.Context
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.nexbook.admin.data.local.AdminDatabase
import com.nexbook.admin.data.local.toEntity
import com.nexbook.admin.data.prefs.AdminPreferencesStore
import com.nexbook.admin.data.tools.AdminLocalNotifier
import com.nexbook.admin.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object AdminSupportCollections {
    const val SUPPORT_TICKETS = "supportTickets"
    const val MESSAGES = "messages"
    const val INTERNAL_NOTES = "internalNotes"
    const val HISTORY = "history"
    const val USERS = "users"
    const val SUPPORT_NOTIFICATIONS = "supportNotifications"
    const val ADMIN_NOTIFICATIONS = "adminNotifications"
}

class AdminSupportRemoteManager(
    private val appContext: Context,
    private val firestore: FirebaseFirestore,
    private val db: AdminDatabase,
    private val prefs: AdminPreferencesStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var listeningAdminUid: String? = null
    private val rootListeners = mutableListOf<ListenerRegistration>()
    private var activeTicketId: String? = null
    private val ticketListeners = mutableListOf<ListenerRegistration>()
    private val notifiedIds = mutableSetOf<String>()
    private var listenerStartedAtEpochMs: Long = 0L

    fun startAdminListeners(adminUid: String) {
        if (adminUid.isBlank()) return
        if (listeningAdminUid == adminUid && rootListeners.isNotEmpty()) return
        stopAdminListeners()
        listeningAdminUid = adminUid
        listenerStartedAtEpochMs = System.currentTimeMillis()

        val ticketsReg = firestore.collection(AdminSupportCollections.SUPPORT_TICKETS)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    if (error != null) handleAdminFirestoreError(error, AdminOperationType.LIST, AdminSupportCollections.SUPPORT_TICKETS)
                    return@addSnapshotListener
                }
                scope.launch {
                    val items = snap.documents.mapNotNull { doc ->
                        val subject = doc.getString("subject") ?: return@mapNotNull null
                        val attachmentsJson = doc.getString("attachmentsJson") ?: "[]"
                        val parsedAttachments = runCatching {
                            json.decodeFromString<List<SupportAttachment>>(attachmentsJson)
                        }.getOrDefault(emptyList())
                        SupportTicket(
                            id = doc.id,
                            ticketNumber = doc.getString("ticketNumber") ?: doc.id,
                            tenantUid = doc.getString("tenantUid").orEmpty(),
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
                    if (items.isNotEmpty()) db.supportDao().upsertTickets(items)
                }
            }
        rootListeners += ticketsReg

        val notifReg = firestore.collection(AdminSupportCollections.ADMIN_NOTIFICATIONS)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    if (error != null) handleAdminFirestoreError(error, AdminOperationType.LIST, AdminSupportCollections.ADMIN_NOTIFICATIONS)
                    return@addSnapshotListener
                }
                scope.launch {
                    val existingIds = db.supportDao().getNotifications().map { it.id }.toSet()
                    val items = snap.documents.mapNotNull { doc ->
                        val ticketId = doc.getString("ticketId") ?: return@mapNotNull null
                        AdminSupportNotification(
                            id = doc.id,
                            recipientUid = doc.getString("recipientUid") ?: "admins",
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
                                    AdminLocalNotifier.showNotification(appContext, n)
                                }
                        }
                    }
                }
            }
        rootListeners += notifReg
    }

    fun startTicketDetailListeners(ticketId: String) {
        if (ticketId.isBlank()) return
        if (activeTicketId == ticketId && ticketListeners.isNotEmpty()) return
        stopTicketDetailListeners()
        activeTicketId = ticketId

        val ticketRef = firestore.collection(AdminSupportCollections.SUPPORT_TICKETS).document(ticketId)

        ticketListeners += ticketRef.collection(AdminSupportCollections.MESSAGES)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    if (error != null) handleAdminFirestoreError(error, AdminOperationType.LIST, "${AdminSupportCollections.SUPPORT_TICKETS}/$ticketId/${AdminSupportCollections.MESSAGES}")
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
                        ).toEntity()
                    }
                    if (msgs.isNotEmpty()) db.supportDao().upsertMessages(msgs)
                }
            }

        ticketListeners += ticketRef.collection(AdminSupportCollections.INTERNAL_NOTES)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    if (error != null) handleAdminFirestoreError(error, AdminOperationType.LIST, "${AdminSupportCollections.SUPPORT_TICKETS}/$ticketId/${AdminSupportCollections.INTERNAL_NOTES}")
                    return@addSnapshotListener
                }
                scope.launch {
                    val notes = snap.documents.mapNotNull { doc ->
                        val body = doc.getString("body") ?: return@mapNotNull null
                        SupportInternalNote(
                            id = doc.id,
                            ticketId = doc.getString("ticketId") ?: ticketId,
                            authorUid = doc.getString("authorUid").orEmpty(),
                            authorEmail = doc.getString("authorEmail").orEmpty(),
                            authorName = doc.getString("authorName").orEmpty(),
                            body = body,
                            createdAtEpochMs = (doc.get("createdAtEpochMs") as? Number)?.toLong() ?: System.currentTimeMillis()
                        ).toEntity()
                    }
                    if (notes.isNotEmpty()) db.supportDao().upsertInternalNotes(notes)
                }
            }

        ticketListeners += ticketRef.collection(AdminSupportCollections.HISTORY)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    if (error != null) handleAdminFirestoreError(error, AdminOperationType.LIST, "${AdminSupportCollections.SUPPORT_TICKETS}/$ticketId/${AdminSupportCollections.HISTORY}")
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
                        ).toEntity()
                    }
                    if (items.isNotEmpty()) db.supportDao().upsertHistoryList(items)
                }
            }
    }

    fun stopTicketDetailListeners() {
        ticketListeners.forEach { runCatching { it.remove() } }
        ticketListeners.clear()
        activeTicketId = null
    }

    fun stopAdminListeners() {
        stopTicketDetailListeners()
        rootListeners.forEach { runCatching { it.remove() } }
        rootListeners.clear()
        listeningAdminUid = null
    }

    suspend fun sendCustomerReplyRemote(
        ticket: SupportTicket,
        message: SupportMessage,
        history: SupportTicketHistory?,
        customerNotification: AdminSupportNotification
    ) {
        val ticketRef = firestore.collection(AdminSupportCollections.SUPPORT_TICKETS).document(ticket.id)
        val msgRef = ticketRef.collection(AdminSupportCollections.MESSAGES).document(message.id)
        val custNotifRef = firestore.collection(AdminSupportCollections.USERS)
            .document(ticket.tenantUid)
            .collection(AdminSupportCollections.SUPPORT_NOTIFICATIONS)
            .document(customerNotification.id)
        try {
            msgRef.set(message.toFirestoreMap()).await()
            ticketRef.set(ticket.toFirestoreMap(), SetOptions.merge()).await()
            history?.let { h ->
                ticketRef.collection(AdminSupportCollections.HISTORY).document(h.id).set(h.toFirestoreMap()).await()
            }
            if (ticket.tenantUid.isNotBlank()) {
                runCatching { custNotifRef.set(customerNotification.toCustomerNotifMap(ticket.tenantUid)).await() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, AdminOperationType.WRITE, "${AdminSupportCollections.SUPPORT_TICKETS}/${ticket.id}/${AdminSupportCollections.MESSAGES}/${message.id}")
            throw e
        }
    }

    suspend fun addInternalNoteRemote(note: SupportInternalNote) {
        val ref = firestore.collection(AdminSupportCollections.SUPPORT_TICKETS)
            .document(note.ticketId)
            .collection(AdminSupportCollections.INTERNAL_NOTES)
            .document(note.id)
        try {
            ref.set(
                mapOf(
                    "id" to note.id,
                    "ticketId" to note.ticketId,
                    "authorUid" to note.authorUid,
                    "authorEmail" to note.authorEmail,
                    "authorName" to note.authorName,
                    "body" to note.body,
                    "createdAtEpochMs" to note.createdAtEpochMs,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, AdminOperationType.CREATE, "${AdminSupportCollections.SUPPORT_TICKETS}/${note.ticketId}/${AdminSupportCollections.INTERNAL_NOTES}/${note.id}")
            throw e
        }
    }

    suspend fun updateTicketMetadataRemote(
        ticket: SupportTicket,
        history: SupportTicketHistory,
        customerNotification: AdminSupportNotification?
    ) {
        val ticketRef = firestore.collection(AdminSupportCollections.SUPPORT_TICKETS).document(ticket.id)
        try {
            ticketRef.set(ticket.toFirestoreMap(), SetOptions.merge()).await()
            ticketRef.collection(AdminSupportCollections.HISTORY).document(history.id).set(history.toFirestoreMap()).await()
            if (customerNotification != null && ticket.tenantUid.isNotBlank()) {
                val custNotifRef = firestore.collection(AdminSupportCollections.USERS)
                    .document(ticket.tenantUid)
                    .collection(AdminSupportCollections.SUPPORT_NOTIFICATIONS)
                    .document(customerNotification.id)
                runCatching { custNotifRef.set(customerNotification.toCustomerNotifMap(ticket.tenantUid)).await() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, AdminOperationType.UPDATE, "${AdminSupportCollections.SUPPORT_TICKETS}/${ticket.id}")
            throw e
        }
    }

    suspend fun markTicketReadByAdminRemote(ticketId: String) {
        runCatching {
            firestore.collection(AdminSupportCollections.SUPPORT_TICKETS)
                .document(ticketId)
                .update(mapOf("unreadByAdminCount" to 0, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }
    }

    suspend fun markNotificationReadRemote(notifId: String, readAt: Long) {
        runCatching {
            firestore.collection(AdminSupportCollections.ADMIN_NOTIFICATIONS)
                .document(notifId)
                .update(mapOf("read" to true, "readAtEpochMs" to readAt))
                .await()
        }
    }

    suspend fun markAllNotificationsReadRemote(notifIds: List<String>, readAt: Long) {
        if (notifIds.isEmpty()) return
        val col = firestore.collection(AdminSupportCollections.ADMIN_NOTIFICATIONS)
        runCatching {
            notifIds.chunked(250).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { id -> batch.update(col.document(id), mapOf("read" to true, "readAtEpochMs" to readAt)) }
                batch.commit().await()
            }
        }
    }

    private fun SupportTicket.toFirestoreMap(): Map<String, Any> = mapOf(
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

    private fun AdminSupportNotification.toCustomerNotifMap(tenantUid: String): Map<String, Any> = mapOf(
        "id" to id,
        "recipientUid" to tenantUid,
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
