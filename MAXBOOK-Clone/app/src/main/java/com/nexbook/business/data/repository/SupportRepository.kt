package com.nexbook.business.data.repository

import androidx.room.withTransaction
import com.nexbook.business.data.local.NexbookDatabase
import com.nexbook.business.data.local.toEntity
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.data.remote.FirestoreSupportSync
import com.nexbook.business.data.tools.SupportAttachmentManager
import com.nexbook.business.domain.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class SupportRepository(
    private val db: NexbookDatabase,
    private val prefs: AppPreferencesStore,
    private val supportSync: FirestoreSupportSync,
    private val attachmentManager: SupportAttachmentManager
) {
    fun observeTickets(tenantUid: String): Flow<List<SupportTicket>> =
        db.supportDao().observeTickets(tenantUid).map { list -> list.map { it.toDomain() } }

    fun observeMessages(ticketId: String): Flow<List<SupportMessage>> =
        db.supportDao().observeMessages(ticketId).map { list -> list.map { it.toDomain() } }

    fun observeHistory(ticketId: String): Flow<List<SupportTicketHistory>> =
        db.supportDao().observeHistory(ticketId).map { list -> list.map { it.toDomain() } }

    fun observeNotifications(recipientUid: String): Flow<List<SupportNotification>> =
        db.supportDao().observeNotifications(recipientUid).map { list -> list.map { it.toDomain() } }

    fun startListeners(tenantUid: String) {
        supportSync.startTenantListeners(tenantUid)
    }

    fun startTicketDetailListeners(tenantUid: String, ticketId: String) {
        supportSync.startTicketConversationListeners(tenantUid, ticketId)
    }

    fun stopTicketDetailListeners() {
        supportSync.stopTicketConversationListeners()
    }

    fun stopAllListeners() {
        supportSync.stopTenantListeners()
    }

    suspend fun createTicket(
        category: TicketCategory,
        priority: TicketPriority,
        subject: String,
        description: String,
        companyId: String,
        companyName: String,
        stagedAttachments: List<SupportAttachment>,
        onUploadProgress: (String, Float) -> Unit = { _, _ -> }
    ): Result<SupportTicket> = runSafely {
        val session = prefs.currentSession()
            ?: throw IllegalStateException("Active MAXBOOK Business session is required.")
        val cleanSubject = subject.trim()
        val cleanDescription = description.trim()
        require(cleanSubject.length >= 3) { "Enter a subject of at least 3 characters." }
        require(cleanDescription.length >= 5) { "Describe your issue in at least 5 characters." }
        require(stagedAttachments.size <= SupportAttachmentValidator.MAX_FILES_PER_MESSAGE) {
            "Maximum ${SupportAttachmentValidator.MAX_FILES_PER_MESSAGE} attachments allowed."
        }
        require(stagedAttachments.sumOf { it.sizeBytes } <= SupportAttachmentValidator.MAX_TOTAL_SIZE_BYTES) {
            "Total attachments cannot exceed 10 MB."
        }

        val now = System.currentTimeMillis()
        val ticketId = "tkt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val ticketNumber = SupportTicketIdGenerator.generateTicketId()
        val initialMessageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val isDemo = session.isDemo || DemoConstants.isDemoUid(session.tenantUid)

        val uploadedAttachments = stagedAttachments.map { att ->
            attachmentManager.uploadAttachment(
                tenantUid = session.tenantUid,
                ticketId = ticketId,
                messageId = initialMessageId,
                attachment = att,
                isDemo = isDemo,
                onProgress = { prog -> onUploadProgress(att.id, prog) }
            )
        }

        val preview = cleanDescription.take(120)
        val submitterName = session.displayName.ifBlank { session.username }
        val ticket = SupportTicket(
            id = ticketId,
            ticketNumber = ticketNumber,
            tenantUid = session.tenantUid,
            businessName = session.businessName.ifBlank { companyName },
            username = session.username,
            submitterName = submitterName,
            submitterEmail = session.contactEmail,
            companyId = companyId,
            companyName = companyName,
            category = category,
            priority = priority,
            status = TicketStatus.OPEN,
            subject = cleanSubject,
            description = cleanDescription,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            lastActivityAtEpochMs = now,
            latestMessagePreview = preview,
            latestMessageSenderRole = SupportSenderRole.BUSINESS.name,
            unreadByBusinessCount = 0,
            unreadByAdminCount = 1,
            attachmentCount = uploadedAttachments.size,
            attachments = uploadedAttachments
        )
        val initialMessage = SupportMessage(
            id = initialMessageId,
            ticketId = ticketId,
            senderUid = session.tenantUid,
            senderName = submitterName,
            senderRole = SupportSenderRole.BUSINESS,
            body = cleanDescription,
            attachments = uploadedAttachments,
            createdAtEpochMs = now,
            deliveryState = if (isDemo) MessageDeliveryState.SENT else MessageDeliveryState.SENDING,
            readByBusinessAtEpochMs = now
        )
        val history = SupportTicketHistory(
            id = "hist_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            ticketId = ticketId,
            actorUid = session.tenantUid,
            actorName = submitterName,
            actorRole = SupportSenderRole.BUSINESS.name,
            eventType = "CREATED",
            toValue = TicketStatus.OPEN.name,
            summary = "Ticket $ticketNumber opened under ${category.label} (${priority.label} priority).",
            createdAtEpochMs = now
        )
        val adminNotification = SupportNotification(
            id = "anotif_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            recipientUid = "admins",
            ticketId = ticketId,
            ticketNumber = ticketNumber,
            subject = cleanSubject,
            eventType = SupportNotificationType.TICKET_CREATED,
            messagePreview = "${session.businessName.ifBlank { session.username }}: $preview",
            ticketStatus = TicketStatus.OPEN,
            createdAtEpochMs = now
        )

        db.withTransaction {
            db.supportDao().upsertTicket(ticket.toEntity())
            db.supportDao().upsertMessage(initialMessage.toEntity(session.tenantUid))
            db.supportDao().upsertHistory(history.toEntity(session.tenantUid))
        }

        if (!isDemo) {
            try {
                supportSync.createTicketRemote(ticket, initialMessage, history, adminNotification)
                db.supportDao().upsertMessage(
                    initialMessage.copy(deliveryState = MessageDeliveryState.SENT).toEntity(session.tenantUid)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                db.supportDao().upsertMessage(
                    initialMessage.copy(
                        deliveryState = MessageDeliveryState.FAILED,
                        errorMessage = e.localizedMessage ?: "Failed to sync ticket"
                    ).toEntity(session.tenantUid)
                )
                throw e
            }
        }
        ticket
    }

    suspend fun sendMessage(
        ticketId: String,
        body: String,
        stagedAttachments: List<SupportAttachment>,
        existingFailedMessageId: String? = null,
        onUploadProgress: (String, Float) -> Unit = { _, _ -> }
    ): Result<SupportMessage> = runSafely {
        val session = prefs.currentSession()
            ?: throw IllegalStateException("Active session is required.")
        val ticket = db.supportDao().getTicketById(ticketId, session.tenantUid)?.toDomain()
            ?: throw IllegalStateException("Ticket not found.")
        val cleanBody = body.trim()
        require(cleanBody.isNotBlank() || stagedAttachments.isNotEmpty()) {
            "Enter a message or attach a file."
        }
        require(stagedAttachments.size <= SupportAttachmentValidator.MAX_FILES_PER_MESSAGE) {
            "Maximum ${SupportAttachmentValidator.MAX_FILES_PER_MESSAGE} attachments allowed per message."
        }

        val now = System.currentTimeMillis()
        val messageId = existingFailedMessageId ?: "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val isDemo = session.isDemo || DemoConstants.isDemoUid(session.tenantUid)
        val senderName = session.displayName.ifBlank { session.username }

        val pendingMessage = SupportMessage(
            id = messageId,
            ticketId = ticketId,
            senderUid = session.tenantUid,
            senderName = senderName,
            senderRole = SupportSenderRole.BUSINESS,
            body = cleanBody,
            attachments = stagedAttachments,
            createdAtEpochMs = now,
            deliveryState = if (isDemo) MessageDeliveryState.SENT else MessageDeliveryState.SENDING,
            readByBusinessAtEpochMs = now
        )
        db.supportDao().upsertMessage(pendingMessage.toEntity(session.tenantUid))

        val uploadedAttachments = try {
            stagedAttachments.map { att ->
                attachmentManager.uploadAttachment(
                    tenantUid = session.tenantUid,
                    ticketId = ticketId,
                    messageId = messageId,
                    attachment = att,
                    isDemo = isDemo,
                    onProgress = { prog -> onUploadProgress(att.id, prog) }
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            db.supportDao().upsertMessage(
                pendingMessage.copy(
                    deliveryState = MessageDeliveryState.FAILED,
                    errorMessage = e.localizedMessage ?: "Attachment upload failed"
                ).toEntity(session.tenantUid)
            )
            throw e
        }

        val preview = cleanBody.ifBlank {
            "${uploadedAttachments.size} attachment(s): ${uploadedAttachments.firstOrNull()?.fileName.orEmpty()}"
        }.take(120)

        val nextStatus = if (ticket.status == TicketStatus.AWAITING_RESPONSE) TicketStatus.OPEN else ticket.status
        val updatedTicket = ticket.copy(
            status = nextStatus,
            updatedAtEpochMs = now,
            lastActivityAtEpochMs = now,
            latestMessagePreview = preview,
            latestMessageSenderRole = SupportSenderRole.BUSINESS.name,
            unreadByAdminCount = ticket.unreadByAdminCount + 1,
            unreadByBusinessCount = 0,
            attachmentCount = ticket.attachmentCount + uploadedAttachments.size
        )
        val sentLocal = pendingMessage.copy(
            attachments = uploadedAttachments,
            deliveryState = if (isDemo) MessageDeliveryState.SENT else MessageDeliveryState.SENDING
        )
        val adminNotif = SupportNotification(
            id = "anotif_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            recipientUid = "admins",
            ticketId = ticketId,
            ticketNumber = ticket.ticketNumber,
            subject = ticket.subject,
            eventType = SupportNotificationType.CUSTOMER_REPLY,
            messagePreview = "${session.businessName.ifBlank { senderName }}: $preview",
            ticketStatus = nextStatus,
            createdAtEpochMs = now
        )

        db.withTransaction {
            db.supportDao().upsertTicket(updatedTicket.toEntity())
            db.supportDao().upsertMessage(sentLocal.toEntity(session.tenantUid))
        }

        if (!isDemo) {
            try {
                supportSync.sendMessageRemote(updatedTicket, sentLocal, adminNotif)
                val delivered = sentLocal.copy(deliveryState = MessageDeliveryState.SENT, errorMessage = "")
                db.supportDao().upsertMessage(delivered.toEntity(session.tenantUid))
                return@runSafely delivered
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                db.supportDao().upsertMessage(
                    sentLocal.copy(
                        deliveryState = MessageDeliveryState.FAILED,
                        errorMessage = e.localizedMessage ?: "Failed to send"
                    ).toEntity(session.tenantUid)
                )
                throw e
            }
        }
        sentLocal
    }

    suspend fun retryMessage(ticketId: String, message: SupportMessage, onUploadProgress: (String, Float) -> Unit = { _, _ -> }): Result<SupportMessage> =
        sendMessage(
            ticketId = ticketId,
            body = message.body,
            stagedAttachments = message.attachments,
            existingFailedMessageId = message.id,
            onUploadProgress = onUploadProgress
        )

    suspend fun updateTicketStatus(ticketId: String, targetStatus: TicketStatus): Result<SupportTicket> = runSafely {
        val session = prefs.currentSession()
            ?: throw IllegalStateException("Active session required.")
        val ticket = db.supportDao().getTicketById(ticketId, session.tenantUid)?.toDomain()
            ?: throw IllegalStateException("Ticket not found.")
        require(TicketStatusTransitions.canTransition(ticket.status, targetStatus, isAdmin = false)) {
            "Cannot transition ticket from ${ticket.status.label} to ${targetStatus.label}."
        }
        if (ticket.status == targetStatus) return@runSafely ticket

        val now = System.currentTimeMillis()
        val actorName = session.displayName.ifBlank { session.username }
        val isDemo = session.isDemo || DemoConstants.isDemoUid(session.tenantUid)
        val updated = ticket.copy(
            status = targetStatus,
            updatedAtEpochMs = now,
            lastActivityAtEpochMs = now
        )
        val history = SupportTicketHistory(
            id = "hist_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            ticketId = ticketId,
            actorUid = session.tenantUid,
            actorName = actorName,
            actorRole = SupportSenderRole.BUSINESS.name,
            eventType = "STATUS_CHANGED",
            fromValue = ticket.status.name,
            toValue = targetStatus.name,
            summary = "$actorName changed ticket status from ${ticket.status.label} to ${targetStatus.label}.",
            createdAtEpochMs = now
        )
        val adminNotif = SupportNotification(
            id = "anotif_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            recipientUid = "admins",
            ticketId = ticketId,
            ticketNumber = ticket.ticketNumber,
            subject = ticket.subject,
            eventType = if (targetStatus == TicketStatus.CLOSED) SupportNotificationType.CLOSED else SupportNotificationType.STATUS_CHANGED,
            messagePreview = history.summary,
            ticketStatus = targetStatus,
            createdAtEpochMs = now
        )
        db.withTransaction {
            db.supportDao().upsertTicket(updated.toEntity())
            db.supportDao().upsertHistory(history.toEntity(session.tenantUid))
        }
        if (!isDemo) {
            supportSync.updateTicketStatusRemote(updated, history, adminNotif)
        }
        updated
    }

    suspend fun markTicketOpened(ticketId: String) {
        val session = prefs.currentSession() ?: return
        val existing = db.supportDao().getTicketById(ticketId, session.tenantUid)?.toDomain() ?: return
        val now = System.currentTimeMillis()
        if (existing.unreadByBusinessCount > 0) {
            db.supportDao().upsertTicket(existing.copy(unreadByBusinessCount = 0).toEntity())
            if (!session.isDemo && !DemoConstants.isDemoUid(session.tenantUid)) {
                supportSync.markTicketReadByBusinessRemote(ticketId)
            }
        }
        val unreadMsgs = db.supportDao().getMessages(ticketId)
            .filter { it.senderRole == SupportSenderRole.ADMIN.name && it.readByBusinessAtEpochMs == 0L }
            .map { it.copy(readByBusinessAtEpochMs = now) }
        if (unreadMsgs.isNotEmpty()) {
            db.supportDao().upsertMessages(unreadMsgs)
        }
    }

    suspend fun markNotificationRead(notifId: String) {
        val session = prefs.currentSession() ?: return
        val now = System.currentTimeMillis()
        db.supportDao().markNotificationRead(notifId, session.tenantUid, now)
        if (!session.isDemo && !DemoConstants.isDemoUid(session.tenantUid)) {
            supportSync.markNotificationReadRemote(session.tenantUid, notifId, now)
        }
    }

    suspend fun markAllNotificationsRead() {
        val session = prefs.currentSession() ?: return
        val now = System.currentTimeMillis()
        val unreadIds = db.supportDao().getNotifications(session.tenantUid).filter { !it.isRead }.map { it.id }
        db.supportDao().markAllNotificationsRead(session.tenantUid, now)
        if (!session.isDemo && !DemoConstants.isDemoUid(session.tenantUid)) {
            supportSync.markAllNotificationsReadRemote(session.tenantUid, unreadIds, now)
        }
    }

    private inline fun <T> runSafely(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
