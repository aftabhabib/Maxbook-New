package com.nexbook.admin.data.repository

import androidx.room.withTransaction
import com.nexbook.admin.data.local.AdminDatabase
import com.nexbook.admin.data.local.toEntity
import com.nexbook.admin.data.remote.AdminSupportRemoteManager
import com.nexbook.admin.data.tools.AdminSupportAttachmentManager
import com.nexbook.admin.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class AdminSupportRepository(
    private val db: AdminDatabase,
    private val supportRemote: AdminSupportRemoteManager,
    private val attachmentManager: AdminSupportAttachmentManager
) {
    fun observeTickets(): Flow<List<SupportTicket>> =
        db.supportDao().observeTickets().map { list -> list.map { it.toDomain() } }

    fun observeMessages(ticketId: String): Flow<List<SupportMessage>> =
        db.supportDao().observeMessages(ticketId).map { list -> list.map { it.toDomain() } }

    fun observeInternalNotes(ticketId: String): Flow<List<SupportInternalNote>> =
        db.supportDao().observeInternalNotes(ticketId).map { list -> list.map { it.toDomain() } }

    fun observeHistory(ticketId: String): Flow<List<SupportTicketHistory>> =
        db.supportDao().observeHistory(ticketId).map { list -> list.map { it.toDomain() } }

    fun observeNotifications(): Flow<List<AdminSupportNotification>> =
        db.supportDao().observeNotifications().map { list -> list.map { it.toDomain() } }

    fun startAdminListeners(adminUid: String) = supportRemote.startAdminListeners(adminUid)
    fun startTicketDetailListeners(ticketId: String) = supportRemote.startTicketDetailListeners(ticketId)
    fun stopTicketDetailListeners() = supportRemote.stopTicketDetailListeners()
    fun stopAllListeners() = supportRemote.stopAdminListeners()

    suspend fun sendCustomerReply(
        ticketId: String,
        body: String,
        stagedAttachments: List<SupportAttachment>,
        actorUid: String,
        actorEmail: String,
        actorName: String,
        existingFailedMessageId: String? = null,
        onUploadProgress: (String, Float) -> Unit = { _, _ -> }
    ): Result<SupportMessage> = runSafely {
        val ticket = db.supportDao().getTicketById(ticketId)?.toDomain()
            ?: throw IllegalStateException("Ticket not found.")
        val cleanBody = body.trim()
        require(cleanBody.isNotBlank() || stagedAttachments.isNotEmpty()) {
            "Enter a reply message or attach a file."
        }

        val now = System.currentTimeMillis()
        val messageId = existingFailedMessageId ?: "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val displaySender = actorName.ifBlank { actorEmail.substringBefore("@").ifBlank { "MAXBOOK Support" } }

        val pending = SupportMessage(
            id = messageId,
            ticketId = ticketId,
            senderUid = actorUid,
            senderName = displaySender,
            senderRole = SupportSenderRole.ADMIN,
            body = cleanBody,
            attachments = stagedAttachments,
            createdAtEpochMs = now,
            deliveryState = MessageDeliveryState.SENDING,
            readByAdminAtEpochMs = now
        )
        db.supportDao().upsertMessage(pending.toEntity())

        val uploaded = try {
            stagedAttachments.map { att ->
                attachmentManager.uploadAttachment(
                    tenantUid = ticket.tenantUid,
                    ticketId = ticketId,
                    messageId = messageId,
                    attachment = att,
                    onProgress = { prog -> onUploadProgress(att.id, prog) }
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            db.supportDao().upsertMessage(
                pending.copy(
                    deliveryState = MessageDeliveryState.FAILED,
                    errorMessage = e.localizedMessage ?: "Attachment upload failed"
                ).toEntity()
            )
            throw e
        }

        val nextStatus = when (ticket.status) {
            TicketStatus.OPEN, TicketStatus.IN_PROGRESS -> TicketStatus.AWAITING_RESPONSE
            else -> ticket.status
        }
        val preview = cleanBody.ifBlank {
            "${uploaded.size} attachment(s): ${uploaded.firstOrNull()?.fileName.orEmpty()}"
        }.take(120)

        val updatedTicket = ticket.copy(
            status = nextStatus,
            assignedAdminUid = ticket.assignedAdminUid.ifBlank { actorUid },
            assignedAdminEmail = ticket.assignedAdminEmail.ifBlank { actorEmail },
            assignedAdminName = ticket.assignedAdminName.ifBlank { displaySender },
            updatedAtEpochMs = now,
            lastActivityAtEpochMs = now,
            latestMessagePreview = preview,
            latestMessageSenderRole = SupportSenderRole.ADMIN.name,
            unreadByBusinessCount = ticket.unreadByBusinessCount + 1,
            unreadByAdminCount = 0,
            attachmentCount = ticket.attachmentCount + uploaded.size
        )
        val sentMsg = pending.copy(attachments = uploaded, deliveryState = MessageDeliveryState.SENDING)
        val history = if (ticket.status != nextStatus) {
            SupportTicketHistory(
                id = "hist_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                ticketId = ticketId,
                actorUid = actorUid,
                actorName = displaySender,
                actorRole = SupportSenderRole.ADMIN.name,
                eventType = "STATUS_CHANGED",
                fromValue = ticket.status.name,
                toValue = nextStatus.name,
                summary = "$displaySender replied and set status to ${nextStatus.label}.",
                createdAtEpochMs = now
            )
        } else null
        val customerNotif = AdminSupportNotification(
            id = "cnotif_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            recipientUid = ticket.tenantUid,
            ticketId = ticketId,
            ticketNumber = ticket.ticketNumber,
            subject = ticket.subject,
            eventType = SupportNotificationType.ADMIN_REPLY,
            messagePreview = preview,
            ticketStatus = nextStatus,
            createdAtEpochMs = now
        )

        db.withTransaction {
            db.supportDao().upsertTicket(updatedTicket.toEntity())
            db.supportDao().upsertMessage(sentMsg.toEntity())
            history?.let { db.supportDao().upsertHistory(it.toEntity()) }
        }

        try {
            supportRemote.sendCustomerReplyRemote(updatedTicket, sentMsg, history, customerNotif)
            val delivered = sentMsg.copy(deliveryState = MessageDeliveryState.SENT, errorMessage = "")
            db.supportDao().upsertMessage(delivered.toEntity())
            delivered
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            db.supportDao().upsertMessage(
                sentMsg.copy(
                    deliveryState = MessageDeliveryState.FAILED,
                    errorMessage = e.localizedMessage ?: "Reply delivery failed"
                ).toEntity()
            )
            throw e
        }
    }

    suspend fun retryMessage(
        ticketId: String,
        message: SupportMessage,
        actorUid: String,
        actorEmail: String,
        actorName: String,
        onUploadProgress: (String, Float) -> Unit = { _, _ -> }
    ): Result<SupportMessage> = sendCustomerReply(
        ticketId = ticketId,
        body = message.body,
        stagedAttachments = message.attachments,
        actorUid = actorUid,
        actorEmail = actorEmail,
        actorName = actorName,
        existingFailedMessageId = message.id,
        onUploadProgress = onUploadProgress
    )

    suspend fun addInternalNote(
        ticketId: String,
        body: String,
        actorUid: String,
        actorEmail: String,
        actorName: String
    ): Result<SupportInternalNote> = runSafely {
        val clean = body.trim()
        require(clean.isNotBlank()) { "Internal note cannot be empty." }
        val note = SupportInternalNote(
            id = "note_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            ticketId = ticketId,
            authorUid = actorUid,
            authorEmail = actorEmail,
            authorName = actorName.ifBlank { actorEmail.substringBefore("@").ifBlank { "Admin" } },
            body = clean,
            createdAtEpochMs = System.currentTimeMillis()
        )
        db.supportDao().upsertInternalNote(note.toEntity())
        supportRemote.addInternalNoteRemote(note)
        note
    }

    suspend fun assignTicket(
        ticketId: String,
        assigneeUid: String,
        assigneeEmail: String,
        assigneeName: String,
        actorUid: String,
        actorName: String
    ): Result<SupportTicket> = runSafely {
        val ticket = db.supportDao().getTicketById(ticketId)?.toDomain()
            ?: throw IllegalStateException("Ticket not found.")
        val now = System.currentTimeMillis()
        val updatedStatus = if (ticket.status == TicketStatus.OPEN && assigneeUid.isNotBlank()) {
            TicketStatus.IN_PROGRESS
        } else ticket.status
        val updated = ticket.copy(
            assignedAdminUid = assigneeUid,
            assignedAdminEmail = assigneeEmail,
            assignedAdminName = assigneeName,
            status = updatedStatus,
            updatedAtEpochMs = now,
            lastActivityAtEpochMs = now
        )
        val label = assigneeName.ifBlank { assigneeEmail.ifBlank { "Unassigned" } }
        val history = SupportTicketHistory(
            id = "hist_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            ticketId = ticketId,
            actorUid = actorUid,
            actorName = actorName,
            actorRole = SupportSenderRole.ADMIN.name,
            eventType = "ASSIGNED",
            fromValue = ticket.assignedAdminName.ifBlank { "Unassigned" },
            toValue = label,
            summary = "Assigned ticket to $label.",
            createdAtEpochMs = now
        )
        val custNotif = if (assigneeUid.isNotBlank()) {
            AdminSupportNotification(
                id = "cnotif_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                recipientUid = ticket.tenantUid,
                ticketId = ticketId,
                ticketNumber = ticket.ticketNumber,
                subject = ticket.subject,
                eventType = SupportNotificationType.ASSIGNED,
                messagePreview = "Support agent $label is reviewing your ticket.",
                ticketStatus = updatedStatus,
                createdAtEpochMs = now
            )
        } else null

        db.withTransaction {
            db.supportDao().upsertTicket(updated.toEntity())
            db.supportDao().upsertHistory(history.toEntity())
        }
        supportRemote.updateTicketMetadataRemote(updated, history, custNotif)
        updated
    }

    suspend fun transitionTicketStatus(
        ticketId: String,
        targetStatus: TicketStatus,
        actorUid: String,
        actorName: String
    ): Result<SupportTicket> = runSafely {
        val ticket = db.supportDao().getTicketById(ticketId)?.toDomain()
            ?: throw IllegalStateException("Ticket not found.")
        require(AdminTicketStatusTransitions.canTransition(ticket.status, targetStatus)) {
            "Invalid status change from ${ticket.status.label} to ${targetStatus.label}."
        }
        if (ticket.status == targetStatus) return@runSafely ticket

        val now = System.currentTimeMillis()
        val updated = ticket.copy(
            status = targetStatus,
            updatedAtEpochMs = now,
            lastActivityAtEpochMs = now
        )
        val history = SupportTicketHistory(
            id = "hist_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            ticketId = ticketId,
            actorUid = actorUid,
            actorName = actorName,
            actorRole = SupportSenderRole.ADMIN.name,
            eventType = "STATUS_CHANGED",
            fromValue = ticket.status.name,
            toValue = targetStatus.name,
            summary = "$actorName changed ticket status from ${ticket.status.label} to ${targetStatus.label}.",
            createdAtEpochMs = now
        )
        val notifType = when (targetStatus) {
            TicketStatus.RESOLVED -> SupportNotificationType.RESOLVED
            TicketStatus.CLOSED -> SupportNotificationType.CLOSED
            else -> SupportNotificationType.STATUS_CHANGED
        }
        val custNotif = AdminSupportNotification(
            id = "cnotif_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            recipientUid = ticket.tenantUid,
            ticketId = ticketId,
            ticketNumber = ticket.ticketNumber,
            subject = ticket.subject,
            eventType = notifType,
            messagePreview = "Ticket status updated to ${targetStatus.label}.",
            ticketStatus = targetStatus,
            createdAtEpochMs = now
        )

        db.withTransaction {
            db.supportDao().upsertTicket(updated.toEntity())
            db.supportDao().upsertHistory(history.toEntity())
        }
        supportRemote.updateTicketMetadataRemote(updated, history, custNotif)
        updated
    }

    suspend fun markTicketOpened(ticketId: String) {
        val ticket = db.supportDao().getTicketById(ticketId)?.toDomain() ?: return
        if (ticket.unreadByAdminCount > 0) {
            db.supportDao().upsertTicket(ticket.copy(unreadByAdminCount = 0).toEntity())
            supportRemote.markTicketReadByAdminRemote(ticketId)
        }
    }

    suspend fun markNotificationRead(notifId: String) {
        val now = System.currentTimeMillis()
        db.supportDao().markNotificationRead(notifId, now)
        supportRemote.markNotificationReadRemote(notifId, now)
    }

    suspend fun markAllNotificationsRead() {
        val now = System.currentTimeMillis()
        val ids = db.supportDao().getNotifications().filter { !it.isRead }.map { it.id }
        db.supportDao().markAllNotificationsRead(now)
        supportRemote.markAllNotificationsReadRemote(ids, now)
    }

    private inline fun <T> runSafely(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
