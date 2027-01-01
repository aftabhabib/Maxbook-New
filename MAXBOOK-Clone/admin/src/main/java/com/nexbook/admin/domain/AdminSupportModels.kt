package com.nexbook.admin.domain

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class TicketCategory(val label: String) {
    GENERAL_COMPLAINTS("General complaints"),
    TECHNICAL_ISSUES("Technical issues"),
    ACCOUNT_ACCESS("Account or access problems"),
    BILLING_PLAN("Billing or plan questions"),
    FEATURE_REQUESTS("Feature requests"),
    OTHER_SUPPORT("Other support requests");

    companion object {
        fun fromRaw(raw: String?): TicketCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GENERAL_COMPLAINTS
    }
}

@Serializable
enum class TicketPriority(val label: String, val sortWeight: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    URGENT("Urgent", 4);

    companion object {
        fun fromRaw(raw: String?): TicketPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

@Serializable
enum class TicketStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    AWAITING_RESPONSE("Awaiting Response"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String?): TicketStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

object AdminTicketStatusTransitions {
    private val adminTransitions: Map<TicketStatus, Set<TicketStatus>> = mapOf(
        TicketStatus.OPEN to setOf(
            TicketStatus.IN_PROGRESS,
            TicketStatus.AWAITING_RESPONSE,
            TicketStatus.RESOLVED,
            TicketStatus.CLOSED
        ),
        TicketStatus.IN_PROGRESS to setOf(
            TicketStatus.OPEN,
            TicketStatus.AWAITING_RESPONSE,
            TicketStatus.RESOLVED,
            TicketStatus.CLOSED
        ),
        TicketStatus.AWAITING_RESPONSE to setOf(
            TicketStatus.OPEN,
            TicketStatus.IN_PROGRESS,
            TicketStatus.RESOLVED,
            TicketStatus.CLOSED
        ),
        TicketStatus.RESOLVED to setOf(
            TicketStatus.OPEN,
            TicketStatus.IN_PROGRESS,
            TicketStatus.CLOSED
        ),
        TicketStatus.CLOSED to setOf(TicketStatus.OPEN)
    )

    fun allowedTransitions(current: TicketStatus): Set<TicketStatus> =
        adminTransitions[current].orEmpty()

    fun canTransition(from: TicketStatus, to: TicketStatus): Boolean {
        if (from == to) return true
        return allowedTransitions(from).contains(to)
    }
}

@Serializable
enum class AttachmentScanStatus(val label: String) {
    PENDING_SERVER_SCAN("Client Verified • Pending Server Scan"),
    CLEAN("Verified"),
    QUARANTINED("Blocked");

    companion object {
        fun fromRaw(raw: String?): AttachmentScanStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING_SERVER_SCAN
    }
}

@Serializable
enum class MessageDeliveryState(val label: String) {
    SENDING("Sending..."),
    SENT("Sent"),
    FAILED("Failed • Tap Retry");

    companion object {
        fun fromRaw(raw: String?): MessageDeliveryState =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SENT
    }
}

@Serializable
enum class SupportSenderRole(val label: String) {
    BUSINESS("Business"),
    ADMIN("MAXBOOK Support");

    companion object {
        fun fromRaw(raw: String?): SupportSenderRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BUSINESS
    }
}

@Serializable
enum class SupportNotificationType(val label: String) {
    TICKET_CREATED("New Ticket"),
    ADMIN_REPLY("Support Reply"),
    CUSTOMER_REPLY("Customer Reply"),
    CHAT_MESSAGE("New Message"),
    ASSIGNED("Assigned"),
    STATUS_CHANGED("Status Updated"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String?): SupportNotificationType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CHAT_MESSAGE
    }
}

@Serializable
data class SupportAttachment(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val mimeType: String,
    val extension: String,
    val sizeBytes: Long,
    val storagePath: String = "",
    val downloadUrl: String = "",
    val localCachePath: String = "",
    val sha256: String = "",
    val scanStatus: AttachmentScanStatus = AttachmentScanStatus.PENDING_SERVER_SCAN,
    val uploadProgress: Float = 1f,
    val uploadError: String = "",
    val uploadedAtEpochMs: Long = System.currentTimeMillis()
) {
    val isImage: Boolean
        get() = mimeType.startsWith("image/") || extension.lowercase() in setOf("jpg", "jpeg", "png", "webp")

    val isPdf: Boolean
        get() = mimeType.equals("application/pdf", ignoreCase = true) || extension.equals("pdf", ignoreCase = true)

    val formattedSize: String
        get() = when {
            sizeBytes < 1024 -> "$sizeBytes B"
            sizeBytes < 1024 * 1024 -> String.format("%.1f KB", sizeBytes / 1024.0)
            else -> String.format("%.2f MB", sizeBytes / (1024.0 * 1024.0))
        }
}

@Serializable
data class SupportTicket(
    val id: String,
    val ticketNumber: String,
    val tenantUid: String,
    val businessName: String,
    val username: String = "",
    val submitterName: String = "",
    val submitterEmail: String = "",
    val companyId: String = "",
    val companyName: String = "",
    val category: TicketCategory = TicketCategory.GENERAL_COMPLAINTS,
    val priority: TicketPriority = TicketPriority.MEDIUM,
    val status: TicketStatus = TicketStatus.OPEN,
    val subject: String,
    val description: String,
    val assignedAdminUid: String = "",
    val assignedAdminEmail: String = "",
    val assignedAdminName: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val lastActivityAtEpochMs: Long = System.currentTimeMillis(),
    val latestMessagePreview: String = "",
    val latestMessageSenderRole: String = "",
    val unreadByBusinessCount: Int = 0,
    val unreadByAdminCount: Int = 0,
    val attachmentCount: Int = 0,
    val attachments: List<SupportAttachment> = emptyList()
)

@Serializable
data class SupportMessage(
    val id: String = UUID.randomUUID().toString(),
    val ticketId: String,
    val senderUid: String,
    val senderName: String,
    val senderRole: SupportSenderRole,
    val body: String,
    val attachments: List<SupportAttachment> = emptyList(),
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val deliveryState: MessageDeliveryState = MessageDeliveryState.SENT,
    val readByBusinessAtEpochMs: Long = 0L,
    val readByAdminAtEpochMs: Long = 0L,
    val errorMessage: String = ""
)

@Serializable
data class SupportInternalNote(
    val id: String = UUID.randomUUID().toString(),
    val ticketId: String,
    val authorUid: String,
    val authorEmail: String,
    val authorName: String,
    val body: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class SupportTicketHistory(
    val id: String = UUID.randomUUID().toString(),
    val ticketId: String,
    val actorUid: String,
    val actorName: String,
    val actorRole: String,
    val eventType: String,
    val fromValue: String = "",
    val toValue: String = "",
    val summary: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class AdminSupportNotification(
    val id: String,
    val recipientUid: String,
    val ticketId: String,
    val ticketNumber: String,
    val subject: String,
    val eventType: SupportNotificationType,
    val messagePreview: String,
    val ticketStatus: TicketStatus = TicketStatus.OPEN,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val read: Boolean = false,
    val readAtEpochMs: Long = 0L
)
