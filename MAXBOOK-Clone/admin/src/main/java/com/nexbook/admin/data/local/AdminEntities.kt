package com.nexbook.admin.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nexbook.admin.domain.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val adminEntityJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Entity(tableName = "subscription_plans")
data class PlanDefinitionEntity(
    @PrimaryKey val id: String,
    val tier: String,
    val name: String,
    val tagline: String,
    val monthlyPricePkr: Int,
    val monthlyPriceUsd: Int,
    val maxCompanies: Int,
    val maxStaffUsers: Int,
    val maxItems: Int,
    val maxMonthlyVouchers: Int,
    val maxWarehouses: Int,
    val maxPosRegisters: Int,
    val posEnabled: Boolean,
    val thermalPrintingEnabled: Boolean,
    val customWhatsappTemplates: Boolean,
    val csvImportExport: Boolean,
    val backupRestoreEnabled: Boolean,
    val auditTrailEnabled: Boolean,
    val multiBranchSync: Boolean,
    val active: Boolean,
    val updatedAtEpochMs: Long,
    val billingCycle: String = PlanBillingCycle.MONTHLY.name,
    val durationDays: Int = 30,
    val currencyCode: String = "PKR",
    val priceAmount: Int = monthlyPricePkr,
    val trialDays: Int = 0,
    val isSystemPlan: Boolean = true,
    val sortOrder: Int = 10,
    val maxBranches: Int = -1,
    val crmEnabled: Boolean = true,
    val procurementEnabled: Boolean = true,
    val manufacturingEnabled: Boolean = false,
    val hrPayrollEnabled: Boolean = false,
    val projectsEnabled: Boolean = false,
    val advancedFinanceEnabled: Boolean = true,
    val biAnalyticsEnabled: Boolean = true,
    val automationEnabled: Boolean = false
) {
    fun toDomain() = PlanDefinition(
        id = id,
        tier = SubscriptionPlanTier.fromRaw(tier),
        name = name,
        tagline = tagline,
        monthlyPricePkr = monthlyPricePkr,
        monthlyPriceUsd = monthlyPriceUsd,
        maxCompanies = maxCompanies,
        maxStaffUsers = maxStaffUsers,
        maxItems = maxItems,
        maxMonthlyVouchers = maxMonthlyVouchers,
        maxWarehouses = maxWarehouses,
        maxPosRegisters = maxPosRegisters,
        posEnabled = posEnabled,
        thermalPrintingEnabled = thermalPrintingEnabled,
        customWhatsappTemplates = customWhatsappTemplates,
        csvImportExport = csvImportExport,
        backupRestoreEnabled = backupRestoreEnabled,
        auditTrailEnabled = auditTrailEnabled,
        multiBranchSync = multiBranchSync,
        active = active,
        updatedAtEpochMs = updatedAtEpochMs,
        billingCycle = PlanBillingCycle.fromRaw(billingCycle),
        durationDays = durationDays.coerceAtLeast(1),
        currencyCode = currencyCode.ifBlank { "PKR" },
        priceAmount = priceAmount,
        trialDays = trialDays.coerceAtLeast(0),
        isSystemPlan = isSystemPlan,
        sortOrder = sortOrder,
        maxBranches = maxBranches,
        crmEnabled = crmEnabled,
        procurementEnabled = procurementEnabled,
        manufacturingEnabled = manufacturingEnabled,
        hrPayrollEnabled = hrPayrollEnabled,
        projectsEnabled = projectsEnabled,
        advancedFinanceEnabled = advancedFinanceEnabled,
        biAnalyticsEnabled = biAnalyticsEnabled,
        automationEnabled = automationEnabled
    )
}

fun PlanDefinition.toEntity() = PlanDefinitionEntity(
    id = id,
    tier = tier.id,
    name = name,
    tagline = tagline,
    monthlyPricePkr = monthlyPricePkr,
    monthlyPriceUsd = monthlyPriceUsd,
    maxCompanies = maxCompanies,
    maxStaffUsers = maxStaffUsers,
    maxItems = maxItems,
    maxMonthlyVouchers = maxMonthlyVouchers,
    maxWarehouses = maxWarehouses,
    maxPosRegisters = maxPosRegisters,
    posEnabled = posEnabled,
    thermalPrintingEnabled = thermalPrintingEnabled,
    customWhatsappTemplates = customWhatsappTemplates,
    csvImportExport = csvImportExport,
    backupRestoreEnabled = backupRestoreEnabled,
    auditTrailEnabled = auditTrailEnabled,
    multiBranchSync = multiBranchSync,
    active = active,
    updatedAtEpochMs = updatedAtEpochMs,
    billingCycle = billingCycle.name,
    durationDays = durationDays,
    currencyCode = currencyCode,
    priceAmount = priceAmount,
    trialDays = trialDays,
    isSystemPlan = isSystemPlan,
    sortOrder = sortOrder,
    maxBranches = maxBranches,
    crmEnabled = crmEnabled,
    procurementEnabled = procurementEnabled,
    manufacturingEnabled = manufacturingEnabled,
    hrPayrollEnabled = hrPayrollEnabled,
    projectsEnabled = projectsEnabled,
    advancedFinanceEnabled = advancedFinanceEnabled,
    biAnalyticsEnabled = biAnalyticsEnabled,
    automationEnabled = automationEnabled
)

@Entity(
    tableName = "business_users",
    indices = [Index("planId"), Index("status"), Index("tenantUid", unique = true)]
)
data class BusinessUserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val businessName: String,
    val contactPhone: String,
    val contactEmail: String,
    val tenantUid: String,
    val planId: String,
    val status: String,
    val passwordSalt: String,
    val passwordHash: String,
    val expiresAtEpochMs: Long,
    val notes: String,
    val createdByUid: String,
    val createdByEmail: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
) {
    fun toDomain() = BusinessUserAccount(
        id = id,
        username = username,
        displayName = displayName,
        businessName = businessName,
        contactPhone = contactPhone,
        contactEmail = contactEmail,
        tenantUid = tenantUid,
        planId = planId,
        status = BusinessAccountStatus.fromRaw(status),
        passwordSalt = passwordSalt,
        passwordHash = passwordHash,
        expiresAtEpochMs = expiresAtEpochMs,
        notes = notes,
        createdByUid = createdByUid,
        createdByEmail = createdByEmail,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

fun BusinessUserAccount.toEntity() = BusinessUserEntity(
    id = id,
    username = username,
    displayName = displayName,
    businessName = businessName,
    contactPhone = contactPhone,
    contactEmail = contactEmail,
    tenantUid = tenantUid,
    planId = planId,
    status = status.name,
    passwordSalt = passwordSalt,
    passwordHash = passwordHash,
    expiresAtEpochMs = expiresAtEpochMs,
    notes = notes,
    createdByUid = createdByUid,
    createdByEmail = createdByEmail,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

@Entity(tableName = "platform_admins")
data class PlatformAdminEntity(
    @PrimaryKey val uid: String,
    val email: String,
    val displayName: String,
    val roleLabel: String,
    val active: Boolean,
    val addedAtEpochMs: Long
) {
    fun toDomain() = PlatformAdminMember(uid, email, displayName, roleLabel, active, addedAtEpochMs)
}

fun PlatformAdminMember.toEntity() = PlatformAdminEntity(uid, email, displayName, roleLabel, active, addedAtEpochMs)

@Entity(tableName = "platform_admin_invites")
data class PlatformAdminInviteEntity(
    @PrimaryKey val emailLower: String,
    val email: String,
    val displayName: String,
    val roleLabel: String,
    val invitedByUid: String,
    val invitedByEmail: String,
    val active: Boolean,
    val invitedAtEpochMs: Long
) {
    fun toDomain() = PlatformAdminInvite(
        emailLower = emailLower,
        email = email,
        displayName = displayName,
        roleLabel = roleLabel,
        invitedByUid = invitedByUid,
        invitedByEmail = invitedByEmail,
        active = active,
        invitedAtEpochMs = invitedAtEpochMs
    )
}

fun PlatformAdminInvite.toEntity() = PlatformAdminInviteEntity(
    emailLower = emailLower,
    email = email,
    displayName = displayName,
    roleLabel = roleLabel,
    invitedByUid = invitedByUid,
    invitedByEmail = invitedByEmail,
    active = active,
    invitedAtEpochMs = invitedAtEpochMs
)

@Entity(tableName = "subscription_history", indices = [Index("tenantUid"), Index("createdAtEpochMs")])
data class SubscriptionHistoryEntity(
    @PrimaryKey val id: String,
    val tenantUid: String,
    val usernameLower: String,
    val businessName: String,
    val previousPlanId: String,
    val newPlanId: String,
    val action: String,
    val amountCharged: String,
    val currencyCode: String,
    val notes: String,
    val actorUid: String,
    val actorEmail: String,
    val createdAtEpochMs: Long
) {
    fun toDomain() = SubscriptionHistoryRecord(
        id = id,
        tenantUid = tenantUid,
        usernameLower = usernameLower,
        businessName = businessName,
        previousPlanId = previousPlanId,
        newPlanId = newPlanId,
        action = action,
        amountCharged = amountCharged,
        currencyCode = currencyCode,
        notes = notes,
        actorUid = actorUid,
        actorEmail = actorEmail,
        createdAtEpochMs = createdAtEpochMs
    )
}

fun SubscriptionHistoryRecord.toEntity() = SubscriptionHistoryEntity(
    id = id,
    tenantUid = tenantUid,
    usernameLower = usernameLower,
    businessName = businessName,
    previousPlanId = previousPlanId,
    newPlanId = newPlanId,
    action = action,
    amountCharged = amountCharged,
    currencyCode = currencyCode,
    notes = notes,
    actorUid = actorUid,
    actorEmail = actorEmail,
    createdAtEpochMs = createdAtEpochMs
)

@Entity(tableName = "admin_accounts", indices = [Index("code")])
data class AdminAccountEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val type: String,
    val subType: String,
    val openingBalance: String,
    val systemAccount: Boolean,
    val active: Boolean,
    val updatedAtEpochMs: Long
) {
    fun toDomain() = AdminAccount(
        id = id,
        code = code,
        name = name,
        type = AdminAccountType.fromRaw(type),
        subType = subType,
        openingBalance = openingBalance,
        systemAccount = systemAccount,
        active = active,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

fun AdminAccount.toEntity() = AdminAccountEntity(
    id = id,
    code = code,
    name = name,
    type = type.name,
    subType = subType,
    openingBalance = openingBalance,
    systemAccount = systemAccount,
    active = active,
    updatedAtEpochMs = updatedAtEpochMs
)

@Entity(tableName = "admin_journal_entries", indices = [Index("entryDateIso"), Index("createdAtEpochMs")])
data class AdminJournalEntryEntity(
    @PrimaryKey val id: String,
    val entryNumber: String,
    val entryDateIso: String,
    val sourceType: String,
    val sourceId: String,
    val memo: String,
    val linesJson: String,
    val totalDebit: String,
    val totalCredit: String,
    val reversed: Boolean,
    val createdByUid: String,
    val createdAtEpochMs: Long
) {
    fun toDomain(): AdminJournalEntry {
        val parsedLines = runCatching {
            adminEntityJson.decodeFromString<List<AdminJournalLine>>(linesJson)
        }.getOrDefault(emptyList())
        return AdminJournalEntry(
            id = id,
            entryNumber = entryNumber,
            entryDateIso = entryDateIso,
            sourceType = sourceType,
            sourceId = sourceId,
            memo = memo,
            lines = parsedLines,
            totalDebit = totalDebit,
            totalCredit = totalCredit,
            reversed = reversed,
            createdByUid = createdByUid,
            createdAtEpochMs = createdAtEpochMs
        )
    }
}

fun AdminJournalEntry.toEntity() = AdminJournalEntryEntity(
    id = id,
    entryNumber = entryNumber,
    entryDateIso = entryDateIso,
    sourceType = sourceType,
    sourceId = sourceId,
    memo = memo,
    linesJson = adminEntityJson.encodeToString(lines),
    totalDebit = totalDebit,
    totalCredit = totalCredit,
    reversed = reversed,
    createdByUid = createdByUid,
    createdAtEpochMs = createdAtEpochMs
)

@Entity(tableName = "admin_tax_rates")
data class AdminTaxRateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val code: String,
    val ratePercent: String,
    val isDefault: Boolean,
    val active: Boolean,
    val updatedAtEpochMs: Long
) {
    fun toDomain() = AdminTaxRate(id, name, code, ratePercent, isDefault, active, updatedAtEpochMs)
}

fun AdminTaxRate.toEntity() = AdminTaxRateEntity(id, name, code, ratePercent, isDefault, active, updatedAtEpochMs)

@Entity(tableName = "admin_counterparties", indices = [Index("tenantUid")])
data class AdminCounterpartyEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val tenantUid: String,
    val phoneE164: String,
    val email: String,
    val address: String,
    val country: String,
    val taxId: String,
    val openingBalance: String,
    val notes: String,
    val active: Boolean,
    val updatedAtEpochMs: Long
) {
    fun toDomain() = AdminCounterparty(
        id = id,
        name = name,
        type = AdminCounterpartyType.fromRaw(type),
        tenantUid = tenantUid,
        phoneE164 = phoneE164,
        email = email,
        address = address,
        country = country,
        taxId = taxId,
        openingBalance = openingBalance,
        notes = notes,
        active = active,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

fun AdminCounterparty.toEntity() = AdminCounterpartyEntity(
    id = id,
    name = name,
    type = type.name,
    tenantUid = tenantUid,
    phoneE164 = phoneE164,
    email = email,
    address = address,
    country = country,
    taxId = taxId,
    openingBalance = openingBalance,
    notes = notes,
    active = active,
    updatedAtEpochMs = updatedAtEpochMs
)

@Entity(tableName = "admin_invoices", indices = [Index("issueDateIso"), Index("counterpartyId"), Index("tenantUid")])
data class AdminInvoiceEntity(
    @PrimaryKey val id: String,
    val docType: String,
    val docNumber: String,
    val counterpartyId: String,
    val counterpartyName: String,
    val counterpartyPhone: String,
    val counterpartyEmail: String,
    val tenantUid: String,
    val planId: String,
    val issueDateIso: String,
    val dueDateIso: String,
    val currencyCode: String,
    val linesJson: String,
    val subtotal: String,
    val taxAmount: String,
    val discountAmount: String,
    val totalAmount: String,
    val paidAmount: String,
    val status: String,
    val notes: String,
    val journalEntryId: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
) {
    fun toDomain(): AdminInvoice {
        val parsedLines = runCatching {
            adminEntityJson.decodeFromString<List<AdminInvoiceLine>>(linesJson)
        }.getOrDefault(emptyList())
        return AdminInvoice(
            id = id,
            docType = AdminInvoiceDocType.fromRaw(docType),
            docNumber = docNumber,
            counterpartyId = counterpartyId,
            counterpartyName = counterpartyName,
            counterpartyPhone = counterpartyPhone,
            counterpartyEmail = counterpartyEmail,
            tenantUid = tenantUid,
            planId = planId,
            issueDateIso = issueDateIso,
            dueDateIso = dueDateIso,
            currencyCode = currencyCode,
            lines = parsedLines,
            subtotal = subtotal,
            taxAmount = taxAmount,
            discountAmount = discountAmount,
            totalAmount = totalAmount,
            paidAmount = paidAmount,
            status = AdminInvoiceStatus.fromRaw(status),
            notes = notes,
            journalEntryId = journalEntryId,
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs
        )
    }
}

fun AdminInvoice.toEntity() = AdminInvoiceEntity(
    id = id,
    docType = docType.name,
    docNumber = docNumber,
    counterpartyId = counterpartyId,
    counterpartyName = counterpartyName,
    counterpartyPhone = counterpartyPhone,
    counterpartyEmail = counterpartyEmail,
    tenantUid = tenantUid,
    planId = planId,
    issueDateIso = issueDateIso,
    dueDateIso = dueDateIso,
    currencyCode = currencyCode,
    linesJson = adminEntityJson.encodeToString(lines),
    subtotal = subtotal,
    taxAmount = taxAmount,
    discountAmount = discountAmount,
    totalAmount = totalAmount,
    paidAmount = paidAmount,
    status = status.name,
    notes = notes,
    journalEntryId = journalEntryId,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

@Entity(tableName = "admin_payments", indices = [Index("paymentDateIso"), Index("invoiceId")])
data class AdminPaymentEntity(
    @PrimaryKey val id: String,
    val receiptNumber: String,
    val direction: String,
    val counterpartyId: String,
    val counterpartyName: String,
    val invoiceId: String,
    val invoiceNumber: String,
    val paymentDateIso: String,
    val methodAccountId: String,
    val methodName: String,
    val currencyCode: String,
    val amount: String,
    val referenceNo: String,
    val notes: String,
    val journalEntryId: String,
    val createdAtEpochMs: Long
) {
    fun toDomain() = AdminPayment(
        id = id,
        receiptNumber = receiptNumber,
        direction = AdminPaymentDirection.fromRaw(direction),
        counterpartyId = counterpartyId,
        counterpartyName = counterpartyName,
        invoiceId = invoiceId,
        invoiceNumber = invoiceNumber,
        paymentDateIso = paymentDateIso,
        methodAccountId = methodAccountId,
        methodName = methodName,
        currencyCode = currencyCode,
        amount = amount,
        referenceNo = referenceNo,
        notes = notes,
        journalEntryId = journalEntryId,
        createdAtEpochMs = createdAtEpochMs
    )
}

fun AdminPayment.toEntity() = AdminPaymentEntity(
    id = id,
    receiptNumber = receiptNumber,
    direction = direction.name,
    counterpartyId = counterpartyId,
    counterpartyName = counterpartyName,
    invoiceId = invoiceId,
    invoiceNumber = invoiceNumber,
    paymentDateIso = paymentDateIso,
    methodAccountId = methodAccountId,
    methodName = methodName,
    currencyCode = currencyCode,
    amount = amount,
    referenceNo = referenceNo,
    notes = notes,
    journalEntryId = journalEntryId,
    createdAtEpochMs = createdAtEpochMs
)

@Entity(tableName = "admin_audit_logs", indices = [Index("createdAtEpochMs")])
data class AdminAuditLogEntity(
    @PrimaryKey val id: String,
    val actorUid: String,
    val actorEmail: String,
    val action: String,
    val targetId: String,
    val summary: String,
    val createdAtEpochMs: Long
) {
    fun toDomain() = AdminAuditLog(id, actorUid, actorEmail, action, targetId, summary, createdAtEpochMs)
}

fun AdminAuditLog.toEntity() = AdminAuditLogEntity(id, actorUid, actorEmail, action, targetId, summary, createdAtEpochMs)

@Entity(tableName = "admin_sync_outbox", indices = [Index("status")])
data class AdminSyncOutboxEntity(
    @PrimaryKey val id: String,
    val collectionName: String,
    val documentId: String,
    val operation: String, // UPSERT | DELETE
    val payloadJson: String,
    val status: String,
    val retryCount: Int,
    val lastError: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "admin_support_tickets",
    indices = [Index("tenantUid"), Index("status"), Index("lastActivityAtEpochMs")]
)
data class AdminSupportTicketEntity(
    @PrimaryKey val id: String,
    val ticketNumber: String,
    val tenantUid: String,
    val businessName: String,
    val username: String,
    val submitterName: String,
    val submitterEmail: String,
    val companyId: String,
    val companyName: String,
    val category: String,
    val priority: String,
    val status: String,
    val subject: String,
    val description: String,
    val assignedAdminUid: String,
    val assignedAdminEmail: String,
    val assignedAdminName: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val lastActivityAtEpochMs: Long,
    val latestMessagePreview: String,
    val latestMessageSenderRole: String,
    val unreadByBusinessCount: Int,
    val unreadByAdminCount: Int,
    val attachmentCount: Int,
    val attachmentsJson: String
) {
    fun toDomain(): SupportTicket {
        val parsedAttachments = runCatching {
            adminEntityJson.decodeFromString<List<SupportAttachment>>(attachmentsJson)
        }.getOrDefault(emptyList())
        return SupportTicket(
            id = id,
            ticketNumber = ticketNumber,
            tenantUid = tenantUid,
            businessName = businessName,
            username = username,
            submitterName = submitterName,
            submitterEmail = submitterEmail,
            companyId = companyId,
            companyName = companyName,
            category = TicketCategory.fromRaw(category),
            priority = TicketPriority.fromRaw(priority),
            status = TicketStatus.fromRaw(status),
            subject = subject,
            description = description,
            assignedAdminUid = assignedAdminUid,
            assignedAdminEmail = assignedAdminEmail,
            assignedAdminName = assignedAdminName,
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs,
            lastActivityAtEpochMs = lastActivityAtEpochMs,
            latestMessagePreview = latestMessagePreview,
            latestMessageSenderRole = latestMessageSenderRole,
            unreadByBusinessCount = unreadByBusinessCount,
            unreadByAdminCount = unreadByAdminCount,
            attachmentCount = attachmentCount,
            attachments = parsedAttachments
        )
    }
}

fun SupportTicket.toEntity() = AdminSupportTicketEntity(
    id = id,
    ticketNumber = ticketNumber,
    tenantUid = tenantUid,
    businessName = businessName,
    username = username,
    submitterName = submitterName,
    submitterEmail = submitterEmail,
    companyId = companyId,
    companyName = companyName,
    category = category.name,
    priority = priority.name,
    status = status.name,
    subject = subject,
    description = description,
    assignedAdminUid = assignedAdminUid,
    assignedAdminEmail = assignedAdminEmail,
    assignedAdminName = assignedAdminName,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    lastActivityAtEpochMs = lastActivityAtEpochMs,
    latestMessagePreview = latestMessagePreview,
    latestMessageSenderRole = latestMessageSenderRole,
    unreadByBusinessCount = unreadByBusinessCount,
    unreadByAdminCount = unreadByAdminCount,
    attachmentCount = attachmentCount,
    attachmentsJson = adminEntityJson.encodeToString(attachments)
)

@Entity(
    tableName = "admin_support_messages",
    indices = [Index(value = ["ticketId", "createdAtEpochMs"])]
)
data class AdminSupportMessageEntity(
    @PrimaryKey val id: String,
    val ticketId: String,
    val senderUid: String,
    val senderName: String,
    val senderRole: String,
    val body: String,
    val attachmentsJson: String,
    val createdAtEpochMs: Long,
    val deliveryState: String,
    val readByBusinessAtEpochMs: Long,
    val readByAdminAtEpochMs: Long,
    val errorMessage: String
) {
    fun toDomain(): SupportMessage {
        val parsedAttachments = runCatching {
            adminEntityJson.decodeFromString<List<SupportAttachment>>(attachmentsJson)
        }.getOrDefault(emptyList())
        return SupportMessage(
            id = id,
            ticketId = ticketId,
            senderUid = senderUid,
            senderName = senderName,
            senderRole = SupportSenderRole.fromRaw(senderRole),
            body = body,
            attachments = parsedAttachments,
            createdAtEpochMs = createdAtEpochMs,
            deliveryState = MessageDeliveryState.fromRaw(deliveryState),
            readByBusinessAtEpochMs = readByBusinessAtEpochMs,
            readByAdminAtEpochMs = readByAdminAtEpochMs,
            errorMessage = errorMessage
        )
    }
}

fun SupportMessage.toEntity() = AdminSupportMessageEntity(
    id = id,
    ticketId = ticketId,
    senderUid = senderUid,
    senderName = senderName,
    senderRole = senderRole.name,
    body = body,
    attachmentsJson = adminEntityJson.encodeToString(attachments),
    createdAtEpochMs = createdAtEpochMs,
    deliveryState = deliveryState.name,
    readByBusinessAtEpochMs = readByBusinessAtEpochMs,
    readByAdminAtEpochMs = readByAdminAtEpochMs,
    errorMessage = errorMessage
)

@Entity(
    tableName = "admin_support_internal_notes",
    indices = [Index(value = ["ticketId", "createdAtEpochMs"])]
)
data class AdminSupportInternalNoteEntity(
    @PrimaryKey val id: String,
    val ticketId: String,
    val authorUid: String,
    val authorEmail: String,
    val authorName: String,
    val body: String,
    val createdAtEpochMs: Long
) {
    fun toDomain() = SupportInternalNote(
        id = id,
        ticketId = ticketId,
        authorUid = authorUid,
        authorEmail = authorEmail,
        authorName = authorName,
        body = body,
        createdAtEpochMs = createdAtEpochMs
    )
}

fun SupportInternalNote.toEntity() = AdminSupportInternalNoteEntity(
    id = id,
    ticketId = ticketId,
    authorUid = authorUid,
    authorEmail = authorEmail,
    authorName = authorName,
    body = body,
    createdAtEpochMs = createdAtEpochMs
)

@Entity(
    tableName = "admin_support_history",
    indices = [Index(value = ["ticketId", "createdAtEpochMs"])]
)
data class AdminSupportHistoryEntity(
    @PrimaryKey val id: String,
    val ticketId: String,
    val actorUid: String,
    val actorName: String,
    val actorRole: String,
    val eventType: String,
    val fromValue: String,
    val toValue: String,
    val summary: String,
    val createdAtEpochMs: Long
) {
    fun toDomain() = SupportTicketHistory(
        id = id,
        ticketId = ticketId,
        actorUid = actorUid,
        actorName = actorName,
        actorRole = actorRole,
        eventType = eventType,
        fromValue = fromValue,
        toValue = toValue,
        summary = summary,
        createdAtEpochMs = createdAtEpochMs
    )
}

fun SupportTicketHistory.toEntity() = AdminSupportHistoryEntity(
    id = id,
    ticketId = ticketId,
    actorUid = actorUid,
    actorName = actorName,
    actorRole = actorRole,
    eventType = eventType,
    fromValue = fromValue,
    toValue = toValue,
    summary = summary,
    createdAtEpochMs = createdAtEpochMs
)

@Entity(
    tableName = "admin_support_notifications",
    indices = [Index("createdAtEpochMs"), Index("ticketId")]
)
data class AdminSupportNotificationEntity(
    @PrimaryKey val id: String,
    val recipientUid: String,
    val ticketId: String,
    val ticketNumber: String,
    val subject: String,
    val eventType: String,
    val messagePreview: String,
    val ticketStatus: String,
    val createdAtEpochMs: Long,
    val isRead: Boolean,
    val readAtEpochMs: Long
) {
    fun toDomain() = AdminSupportNotification(
        id = id,
        recipientUid = recipientUid,
        ticketId = ticketId,
        ticketNumber = ticketNumber,
        subject = subject,
        eventType = SupportNotificationType.fromRaw(eventType),
        messagePreview = messagePreview,
        ticketStatus = TicketStatus.fromRaw(ticketStatus),
        createdAtEpochMs = createdAtEpochMs,
        read = isRead,
        readAtEpochMs = readAtEpochMs
    )
}

fun AdminSupportNotification.toEntity() = AdminSupportNotificationEntity(
    id = id,
    recipientUid = recipientUid,
    ticketId = ticketId,
    ticketNumber = ticketNumber,
    subject = subject,
    eventType = eventType.name,
    messagePreview = messagePreview,
    ticketStatus = ticketStatus.name,
    createdAtEpochMs = createdAtEpochMs,
    isRead = read,
    readAtEpochMs = readAtEpochMs
)

