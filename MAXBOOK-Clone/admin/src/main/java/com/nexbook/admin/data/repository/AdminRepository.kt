package com.nexbook.admin.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.nexbook.admin.data.local.*
import com.nexbook.admin.data.prefs.AdminPreferencesStore
import com.nexbook.admin.data.remote.AdminFirestoreCollections
import com.nexbook.admin.data.remote.AdminFirestoreManager
import com.nexbook.admin.data.tools.AdminDocumentGenerator
import com.nexbook.admin.data.tools.AdminSpreadsheetExporter
import com.nexbook.admin.data.work.AdminSyncWorker
import com.nexbook.admin.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AdminRepository(
    private val context: Context,
    private val db: AdminDatabase,
    private val prefs: AdminPreferencesStore,
    private val syncManager: AdminFirestoreManager
) {
    val syncState: StateFlow<AdminSyncBannerState> = syncManager.syncBannerState
    private val docGenerator by lazy { AdminDocumentGenerator(context) }
    private val spreadsheetExporter by lazy { AdminSpreadsheetExporter(context) }

    fun observePlans(): Flow<List<PlanDefinition>> =
        db.planDao().observePlans().map { list -> list.map { it.toDomain() } }

    fun observeBusinessUsers(): Flow<List<BusinessUserAccount>> =
        db.businessUserDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observePlatformAdmins(): Flow<List<PlatformAdminMember>> =
        db.platformAdminDao().observeAdmins().map { list -> list.map { it.toDomain() } }

    fun observePlatformAdminInvites(): Flow<List<PlatformAdminInvite>> =
        db.platformAdminInviteDao().observeInvites().map { list -> list.map { it.toDomain() } }

    fun observeSubscriptionHistory(): Flow<List<SubscriptionHistoryRecord>> =
        db.subscriptionHistoryDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeAdminAccounts(): Flow<List<AdminAccount>> =
        db.adminAccountDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeAdminJournals(): Flow<List<AdminJournalEntry>> =
        db.adminJournalDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeTaxRates(): Flow<List<AdminTaxRate>> =
        db.adminTaxRateDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeCounterparties(): Flow<List<AdminCounterparty>> =
        db.adminCounterpartyDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeInvoices(): Flow<List<AdminInvoice>> =
        db.adminInvoiceDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observePayments(): Flow<List<AdminPayment>> =
        db.adminPaymentDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeAuditLogs(): Flow<List<AdminAuditLog>> =
        db.auditDao().observeLogs().map { list -> list.map { it.toDomain() } }

    suspend fun saveBusinessUser(
        draft: BusinessUserAccount,
        newPlainPassword: String?,
        actorUid: String,
        actorEmail: String
    ): Result<BusinessUserAccount> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedId = PasswordSecurity.normalizeUsernameKey(draft.username)
            require(PasswordSecurity.isValidUsername(draft.username)) {
                "Username must be 3–40 characters using letters, numbers, '-' or '_'."
            }
            require(draft.displayName.isNotBlank()) { "Owner/Contact name is required." }
            require(draft.businessName.isNotBlank()) { "Business name is required." }
            val normalizedPlanId = PlanDefinition.normalizePlanId(draft.planId).ifBlank { SubscriptionPlanTier.LITE.id }
            require(PlanDefinition.isValidPlanId(normalizedPlanId)) { "Select a valid subscription plan." }

            val existing = db.businessUserDao().getById(normalizedId)?.toDomain()
            val isCreate = existing == null

            if (isCreate) {
                require(!newPlainPassword.isNullOrBlank() && newPlainPassword.length >= 6) {
                    "Password must be at least 6 characters for new Business accounts."
                }
            } else if (!newPlainPassword.isNullOrBlank()) {
                require(newPlainPassword.length >= 6) {
                    "New password must be at least 6 characters."
                }
            }

            val salt: String
            val hash: String
            if (!newPlainPassword.isNullOrBlank()) {
                salt = PasswordSecurity.generateSalt()
                hash = PasswordSecurity.hashPassword(newPlainPassword, salt)
            } else {
                salt = existing!!.passwordSalt
                hash = existing.passwordHash
            }

            val now = System.currentTimeMillis()
            val normPhone = if (draft.contactPhone.isNotBlank()) {
                AdminPhoneHelper.normalizeToE164(draft.contactPhone) ?: draft.contactPhone.trim()
            } else ""

            val saved = draft.copy(
                id = normalizedId,
                username = draft.username.trim(),
                displayName = draft.displayName.trim(),
                businessName = draft.businessName.trim(),
                contactPhone = normPhone,
                contactEmail = draft.contactEmail.trim(),
                tenantUid = existing?.tenantUid ?: draft.tenantUid.ifBlank { PasswordSecurity.generateTenantUid() },
                planId = normalizedPlanId,
                passwordSalt = salt,
                passwordHash = hash,
                createdByUid = existing?.createdByUid?.ifBlank { actorUid } ?: actorUid,
                createdByEmail = existing?.createdByEmail?.ifBlank { actorEmail } ?: actorEmail,
                createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                updatedAtEpochMs = now
            )

            val planDef = db.planDao().getById(saved.planId)?.toDomain()
            val historyAction = when {
                isCreate -> "PROVISIONED"
                existing!!.planId != saved.planId -> "PLAN_CHANGED"
                existing.expiresAtEpochMs != saved.expiresAtEpochMs -> "RENEWED"
                else -> "ACCOUNT_UPDATED"
            }
            val historyEntry = if (isCreate || existing?.planId != saved.planId || existing?.expiresAtEpochMs != saved.expiresAtEpochMs) {
                SubscriptionHistoryRecord(
                    id = UUID.randomUUID().toString(),
                    tenantUid = saved.tenantUid,
                    usernameLower = saved.id,
                    businessName = saved.businessName,
                    previousPlanId = existing?.planId.orEmpty(),
                    newPlanId = saved.planId,
                    action = historyAction,
                    amountCharged = AdminMoney.canonical(BigDecimal(planDef?.priceAmount ?: planDef?.monthlyPricePkr ?: 0)),
                    currencyCode = planDef?.currencyCode ?: "PKR",
                    notes = if (isCreate) "Initial tenant provisioning" else "Updated by console operator",
                    actorUid = actorUid,
                    actorEmail = actorEmail,
                    createdAtEpochMs = now
                )
            } else null

            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = if (isCreate) "CREATE_BUSINESS_USER" else "UPDATE_BUSINESS_USER",
                targetId = saved.id,
                summary = "${if (isCreate) "Provisioned" else "Updated"} ${saved.username} (${saved.businessName}) on ${saved.planId} plan.",
                createdAtEpochMs = now
            )

            db.withTransaction {
                db.businessUserDao().upsert(saved.toEntity())
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.BUSINESS_USERS, saved.id, "UPSERT", syncManager.json.encodeToString(saved))
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
                historyEntry?.let { h ->
                    db.subscriptionHistoryDao().upsert(h.toEntity())
                    enqueueOp(AdminFirestoreCollections.SUBSCRIPTION_HISTORY, h.id, "UPSERT", syncManager.json.encodeToString(h))
                }
            }
            triggerSync()
            saved
        }
    }

    suspend fun toggleBusinessUserStatus(
        account: BusinessUserAccount,
        actorUid: String,
        actorEmail: String
    ): Result<BusinessUserAccount> = withContext(Dispatchers.IO) {
        runCatching {
            val nextStatus = if (account.status == BusinessAccountStatus.ACTIVE) {
                BusinessAccountStatus.SUSPENDED
            } else {
                BusinessAccountStatus.ACTIVE
            }
            val now = System.currentTimeMillis()
            val updated = account.copy(status = nextStatus, updatedAtEpochMs = now)
            val history = SubscriptionHistoryRecord(
                id = UUID.randomUUID().toString(),
                tenantUid = updated.tenantUid,
                usernameLower = updated.id,
                businessName = updated.businessName,
                previousPlanId = updated.planId,
                newPlanId = updated.planId,
                action = if (nextStatus == BusinessAccountStatus.ACTIVE) "REACTIVATED" else "SUSPENDED",
                notes = "Status changed to ${nextStatus.label}",
                actorUid = actorUid,
                actorEmail = actorEmail,
                createdAtEpochMs = now
            )
            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = if (nextStatus == BusinessAccountStatus.ACTIVE) "ACTIVATE_USER" else "SUSPEND_USER",
                targetId = updated.id,
                summary = "Changed ${updated.username} status to ${nextStatus.label}.",
                createdAtEpochMs = now
            )
            db.withTransaction {
                db.businessUserDao().upsert(updated.toEntity())
                db.subscriptionHistoryDao().upsert(history.toEntity())
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.BUSINESS_USERS, updated.id, "UPSERT", syncManager.json.encodeToString(updated))
                enqueueOp(AdminFirestoreCollections.SUBSCRIPTION_HISTORY, history.id, "UPSERT", syncManager.json.encodeToString(history))
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
            updated
        }
    }

    suspend fun resetBusinessUserPassword(
        account: BusinessUserAccount,
        newPassword: String,
        actorUid: String,
        actorEmail: String
    ): Result<BusinessUserAccount> = saveBusinessUser(account, newPassword, actorUid, actorEmail)

    suspend fun deleteBusinessUser(
        account: BusinessUserAccount,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "DELETE_BUSINESS_USER",
                targetId = account.id,
                summary = "Removed Business account ${account.username} (${account.businessName}).",
                createdAtEpochMs = now
            )
            db.withTransaction {
                db.businessUserDao().deleteById(account.id)
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.BUSINESS_USERS, account.id, "DELETE", syncManager.json.encodeToString(account))
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
        }
    }

    // --- Unlimited Custom Plans CRUD ---

    suspend fun savePlan(
        plan: PlanDefinition,
        actorUid: String,
        actorEmail: String
    ): Result<PlanDefinition> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanId = PlanDefinition.normalizePlanId(plan.id)
            require(PlanDefinition.isValidPlanId(cleanId)) {
                "Plan ID must be 2–32 characters using A–Z, 0–9, or '_'."
            }
            require(plan.name.isNotBlank()) { "Plan display name is required." }
            require(plan.monthlyPricePkr >= 0 && plan.monthlyPriceUsd >= 0 && plan.priceAmount >= 0) {
                "Prices cannot be negative."
            }
            require(plan.durationDays >= 1) { "Duration must be at least 1 day." }

            val now = System.currentTimeMillis()
            val isSys = cleanId in PlanDefinition.SYSTEM_PLAN_IDS
            val currency = plan.currencyCode.ifBlank { "PKR" }.uppercase(Locale.US)
            val effectivePrice = if (plan.priceAmount >= 0) plan.priceAmount else plan.monthlyPricePkr
            val computedPkr = if (currency == "PKR") effectivePrice else plan.monthlyPricePkr
            val computedUsd = if (currency == "USD") effectivePrice else plan.monthlyPriceUsd

            val saved = plan.copy(
                id = cleanId,
                name = plan.name.trim(),
                tagline = plan.tagline.trim(),
                currencyCode = currency,
                priceAmount = effectivePrice,
                monthlyPricePkr = computedPkr,
                monthlyPriceUsd = computedUsd,
                isSystemPlan = isSys,
                updatedAtEpochMs = now
            )
            val existing = db.planDao().getById(cleanId)
            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = if (existing == null) "CREATE_PLAN" else "UPDATE_PLAN",
                targetId = saved.id,
                summary = "${if (existing == null) "Created" else "Updated"} ${saved.name} (${saved.id}): ${saved.effectivePriceLabel}, POS=${saved.posEnabled}.",
                createdAtEpochMs = now
            )
            db.withTransaction {
                db.planDao().upsert(saved.toEntity())
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.SUBSCRIPTION_PLANS, saved.id, "UPSERT", syncManager.json.encodeToString(saved))
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
            saved
        }
    }

    suspend fun deleteCustomPlan(
        plan: PlanDefinition,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(!plan.isSystemPlan && plan.id !in PlanDefinition.SYSTEM_PLAN_IDS) {
                "System plans (LITE, PRO, MAX) cannot be deleted — deactivate or edit instead."
            }
            val assignedCount = db.businessUserDao().getAll().count { it.planId.equals(plan.id, ignoreCase = true) }
            require(assignedCount == 0) {
                "Reassign $assignedCount tenant(s) off '${plan.name}' before deleting."
            }
            val now = System.currentTimeMillis()
            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "DELETE_PLAN",
                targetId = plan.id,
                summary = "Deleted custom plan ${plan.name} (${plan.id}).",
                createdAtEpochMs = now
            )
            db.withTransaction {
                db.planDao().deleteById(plan.id)
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.SUBSCRIPTION_PLANS, plan.id, "DELETE", syncManager.json.encodeToString(plan))
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
        }
    }

    suspend fun resetPlansToDefaults(actorUid: String, actorEmail: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val defaults = PlanDefaults.defaultPlans(now)
            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "RESET_PLANS",
                targetId = "ALL_PLANS",
                summary = "Restored Lite, Pro, and Max subscription plan definitions to factory defaults.",
                createdAtEpochMs = now
            )
            db.withTransaction {
                db.planDao().upsertAll(defaults.map { it.toEntity() })
                db.auditDao().upsert(audit.toEntity())
                defaults.forEach { plan ->
                    enqueueOp(AdminFirestoreCollections.SUBSCRIPTION_PLANS, plan.id, "UPSERT", syncManager.json.encodeToString(plan))
                }
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
        }
    }

    // --- Co-Admin Authorization via Google Email (No Firebase Auth UID field) ---

    suspend fun invitePlatformAdminByEmail(
        email: String,
        displayName: String,
        roleLabel: String,
        actorUid: String,
        actorEmail: String
    ): Result<PlatformAdminInvite> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = email.trim()
            val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
            require(emailRegex.matches(trimmed)) { "Enter a valid Google email address." }
            val emailLower = trimmed.lowercase(Locale.US)
            val now = System.currentTimeMillis()
            val invite = PlatformAdminInvite(
                emailLower = emailLower,
                email = trimmed,
                displayName = displayName.trim().ifBlank { trimmed.substringBefore("@") },
                roleLabel = roleLabel.trim().ifBlank { "Co-Admin" },
                invitedByUid = actorUid,
                invitedByEmail = actorEmail,
                active = true,
                invitedAtEpochMs = now
            )
            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "INVITE_PLATFORM_ADMIN",
                targetId = emailLower,
                summary = "Authorized Co-Admin Google email $emailLower (${invite.roleLabel}).",
                createdAtEpochMs = now
            )
            db.withTransaction {
                db.platformAdminInviteDao().upsert(invite.toEntity())
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.PLATFORM_ADMIN_INVITES, emailLower, "UPSERT", syncManager.json.encodeToString(invite))
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
            invite
        }
    }

    suspend fun revokePlatformAdminInvite(
        invite: PlatformAdminInvite,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(!invite.email.equals(AdminFirestoreCollections.PRIMARY_ADMIN_EMAIL, ignoreCase = true)) {
                "Primary platform administrator cannot be revoked."
            }
            val now = System.currentTimeMillis()
            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "REVOKE_PLATFORM_ADMIN_INVITE",
                targetId = invite.emailLower,
                summary = "Revoked Co-Admin invitation for ${invite.email}.",
                createdAtEpochMs = now
            )
            db.withTransaction {
                db.platformAdminInviteDao().deleteByEmail(invite.emailLower)
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.PLATFORM_ADMIN_INVITES, invite.emailLower, "DELETE", syncManager.json.encodeToString(invite))
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
        }
    }

    suspend fun removePlatformAdmin(
        member: PlatformAdminMember,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(!member.email.equals(AdminFirestoreCollections.PRIMARY_ADMIN_EMAIL, ignoreCase = true)) {
                "Primary platform administrator cannot be removed."
            }
            require(member.uid != actorUid) { "You cannot remove your own currently signed-in admin profile." }
            val now = System.currentTimeMillis()
            val emailLower = member.email.trim().lowercase(Locale.US)
            val invite = db.platformAdminInviteDao().getByEmail(emailLower)?.toDomain()
            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "REMOVE_PLATFORM_ADMIN",
                targetId = member.uid,
                summary = "Revoked admin access for ${member.email}.",
                createdAtEpochMs = now
            )
            db.withTransaction {
                db.platformAdminDao().deleteByUid(member.uid)
                if (invite != null) {
                    db.platformAdminInviteDao().deleteByEmail(emailLower)
                    enqueueOp(AdminFirestoreCollections.PLATFORM_ADMIN_INVITES, emailLower, "DELETE", syncManager.json.encodeToString(invite))
                }
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.PLATFORM_ADMINS, member.uid, "DELETE", syncManager.json.encodeToString(member))
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
        }
    }

    // --- Admin Accounting, Tax, Counterparties, Invoices & Payments ---

    suspend fun saveAdminAccount(account: AdminAccount, actorUid: String, actorEmail: String): Result<AdminAccount> = withContext(Dispatchers.IO) {
        runCatching {
            require(account.code.isNotBlank() && account.name.isNotBlank()) { "Account code and name are required." }
            val now = System.currentTimeMillis()
            val saved = account.copy(
                id = account.id.ifBlank { "acc_${UUID.randomUUID().toString().take(8)}" },
                code = account.code.trim(),
                name = account.name.trim(),
                openingBalance = AdminMoney.canonical(AdminMoney.parse(account.openingBalance)),
                updatedAtEpochMs = now
            )
            db.withTransaction {
                db.adminAccountDao().upsert(saved.toEntity())
                enqueueOp(AdminFirestoreCollections.ADMIN_ACCOUNTS, saved.id, "UPSERT", syncManager.json.encodeToString(saved))
            }
            triggerSync()
            saved
        }
    }

    suspend fun saveTaxRate(rate: AdminTaxRate): Result<AdminTaxRate> = withContext(Dispatchers.IO) {
        runCatching {
            require(rate.name.isNotBlank() && rate.code.isNotBlank()) { "Tax name and code are required." }
            val saved = rate.copy(
                id = rate.id.ifBlank { "tax_${UUID.randomUUID().toString().take(8)}" },
                name = rate.name.trim(),
                code = rate.code.trim().uppercase(Locale.US),
                ratePercent = AdminMoney.canonical(AdminMoney.parse(rate.ratePercent).max(BigDecimal.ZERO)),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            db.withTransaction {
                db.adminTaxRateDao().upsert(saved.toEntity())
                enqueueOp(AdminFirestoreCollections.ADMIN_TAX_RATES, saved.id, "UPSERT", syncManager.json.encodeToString(saved))
            }
            triggerSync()
            saved
        }
    }

    suspend fun saveCounterparty(cp: AdminCounterparty): Result<AdminCounterparty> = withContext(Dispatchers.IO) {
        runCatching {
            require(cp.name.isNotBlank()) { "Counterparty name is required." }
            val normPhone = if (cp.phoneE164.isNotBlank()) {
                AdminPhoneHelper.normalizeToE164(cp.phoneE164)
                    ?: throw IllegalArgumentException("Enter a valid international phone number.")
            } else ""
            val saved = cp.copy(
                id = cp.id.ifBlank { "cp_${UUID.randomUUID().toString().take(8)}" },
                name = cp.name.trim(),
                phoneE164 = normPhone,
                email = cp.email.trim(),
                address = cp.address.trim(),
                country = cp.country.trim().ifBlank { "Pakistan" },
                openingBalance = AdminMoney.canonical(AdminMoney.parse(cp.openingBalance)),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            db.withTransaction {
                db.adminCounterpartyDao().upsert(saved.toEntity())
                enqueueOp(AdminFirestoreCollections.ADMIN_COUNTERPARTIES, saved.id, "UPSERT", syncManager.json.encodeToString(saved))
            }
            triggerSync()
            saved
        }
    }

    suspend fun createInvoiceWithJournal(
        draft: AdminInvoice,
        actorUid: String,
        actorEmail: String
    ): Result<AdminInvoice> = withContext(Dispatchers.IO) {
        runCatching {
            require(draft.counterpartyName.isNotBlank()) { "Customer/Tenant/Vendor name is required." }
            require(draft.lines.isNotEmpty()) { "Add at least one invoice line item." }

            val computedLines = draft.lines.mapIndexed { idx, line ->
                AdminAccountingEngine.computeInvoiceLine(
                    id = line.id.ifBlank { "ln_${idx + 1}" },
                    description = line.description,
                    qtyRaw = line.qty,
                    unitPriceRaw = line.unitPrice,
                    taxRateRaw = line.taxRatePercent
                )
            }
            val subtotal = computedLines.fold(BigDecimal.ZERO) { acc, l -> acc.add(AdminMoney.parse(l.lineSubtotal)) }
            val tax = computedLines.fold(BigDecimal.ZERO) { acc, l -> acc.add(AdminMoney.parse(l.lineTax)) }
            val discount = AdminMoney.parse(draft.discountAmount).max(BigDecimal.ZERO)
            val total = subtotal.add(tax).subtract(discount).max(BigDecimal.ZERO)
            require(total > BigDecimal.ZERO) { "Total amount must be greater than zero." }

            val now = System.currentTimeMillis()
            val invId = draft.id.ifBlank { "inv_${UUID.randomUUID().toString().take(10)}" }
            val existingInvoices = db.adminInvoiceDao().getAll()
            val docNo = draft.docNumber.ifBlank {
                "${draft.docType.shortCode}-${1001 + existingInvoices.size}"
            }

            var journalEntry: AdminJournalEntry? = null
            if (draft.docType != AdminInvoiceDocType.RENEWAL_NOTICE && draft.status != AdminInvoiceStatus.DRAFT) {
                val journalId = "je_${UUID.randomUUID().toString().take(10)}"
                val existingJournals = db.adminJournalDao().getAll()
                val entryNo = "AJE-${1001 + existingJournals.size}"
                val netBeforeDiscount = subtotal.subtract(discount).max(BigDecimal.ZERO)
                val jLines = mutableListOf<AdminJournalLine>()

                if (draft.docType == AdminInvoiceDocType.VENDOR_BILL) {
                    jLines += AdminJournalLine(
                        id = "jl_1",
                        accountId = "acc_ops_exp",
                        accountCode = "5100",
                        accountName = "Operating & Support Expense",
                        debit = AdminMoney.canonical(netBeforeDiscount),
                        credit = "0.00",
                        description = "$docNo • ${draft.counterpartyName}"
                    )
                    if (tax > BigDecimal.ZERO) {
                        jLines += AdminJournalLine(
                            id = "jl_2",
                            accountId = "acc_tax",
                            accountCode = "2100",
                            accountName = "Tax / VAT Payable",
                            debit = AdminMoney.canonical(tax),
                            credit = "0.00",
                            description = "$docNo input tax"
                        )
                    }
                    jLines += AdminJournalLine(
                        id = "jl_3",
                        accountId = "acc_ap",
                        accountCode = "2010",
                        accountName = "Vendor Accounts Payable",
                        debit = "0.00",
                        credit = AdminMoney.canonical(total),
                        description = "$docNo payable to ${draft.counterpartyName}"
                    )
                } else {
                    val revAccId = if (draft.docType == AdminInvoiceDocType.SUBSCRIPTION_INVOICE) "acc_sub_rev" else "acc_svc_rev"
                    val revAccCode = if (draft.docType == AdminInvoiceDocType.SUBSCRIPTION_INVOICE) "4010" else "4020"
                    val revAccName = if (draft.docType == AdminInvoiceDocType.SUBSCRIPTION_INVOICE) "Subscription Revenue" else "Onboarding & Custom Services"
                    jLines += AdminJournalLine(
                        id = "jl_1",
                        accountId = "acc_ar",
                        accountCode = "1100",
                        accountName = "Subscription & Customer Receivables",
                        debit = AdminMoney.canonical(total),
                        credit = "0.00",
                        description = "$docNo receivable from ${draft.counterpartyName}"
                    )
                    jLines += AdminJournalLine(
                        id = "jl_2",
                        accountId = revAccId,
                        accountCode = revAccCode,
                        accountName = revAccName,
                        debit = "0.00",
                        credit = AdminMoney.canonical(netBeforeDiscount),
                        description = "$docNo revenue"
                    )
                    if (tax > BigDecimal.ZERO) {
                        jLines += AdminJournalLine(
                            id = "jl_3",
                            accountId = "acc_tax",
                            accountCode = "2100",
                            accountName = "Tax / VAT Payable",
                            debit = "0.00",
                            credit = AdminMoney.canonical(tax),
                            description = "$docNo output tax"
                        )
                    }
                }

                journalEntry = AdminJournalEntry(
                    id = journalId,
                    entryNumber = entryNo,
                    entryDateIso = draft.issueDateIso.ifBlank { AdminAccountingEngine.todayIso() },
                    sourceType = "INVOICE",
                    sourceId = invId,
                    memo = "${draft.docType.label} $docNo • ${draft.counterpartyName}",
                    lines = jLines,
                    totalDebit = AdminMoney.canonical(total),
                    totalCredit = AdminMoney.canonical(total),
                    reversed = false,
                    createdByUid = actorUid,
                    createdAtEpochMs = now
                )
            }

            val savedInvoice = draft.copy(
                id = invId,
                docNumber = docNo,
                counterpartyName = draft.counterpartyName.trim(),
                issueDateIso = draft.issueDateIso.ifBlank { AdminAccountingEngine.todayIso() },
                dueDateIso = draft.dueDateIso.ifBlank { draft.issueDateIso.ifBlank { AdminAccountingEngine.todayIso() } },
                lines = computedLines,
                subtotal = AdminMoney.canonical(subtotal),
                taxAmount = AdminMoney.canonical(tax),
                discountAmount = AdminMoney.canonical(discount),
                totalAmount = AdminMoney.canonical(total),
                paidAmount = "0.00",
                status = if (draft.docType == AdminInvoiceDocType.RENEWAL_NOTICE) AdminInvoiceStatus.ISSUED else draft.status,
                journalEntryId = journalEntry?.id.orEmpty(),
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )

            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "CREATE_ADMIN_INVOICE",
                targetId = savedInvoice.id,
                summary = "Created ${savedInvoice.docType.label} ${savedInvoice.docNumber} (${savedInvoice.currencyCode} ${savedInvoice.totalAmount}) for ${savedInvoice.counterpartyName}.",
                createdAtEpochMs = now
            )

            db.withTransaction {
                db.adminInvoiceDao().upsert(savedInvoice.toEntity())
                enqueueOp(AdminFirestoreCollections.ADMIN_INVOICES, savedInvoice.id, "UPSERT", syncManager.json.encodeToString(savedInvoice))
                journalEntry?.let { je ->
                    db.adminJournalDao().upsert(je.toEntity())
                    enqueueOp(AdminFirestoreCollections.ADMIN_JOURNAL_ENTRIES, je.id, "UPSERT", syncManager.json.encodeToString(je))
                }
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
            savedInvoice
        }
    }

    suspend fun recordPaymentWithJournal(
        draft: AdminPayment,
        actorUid: String,
        actorEmail: String
    ): Result<AdminPayment> = withContext(Dispatchers.IO) {
        runCatching {
            require(draft.counterpartyName.isNotBlank()) { "Counterparty name is required." }
            val amt = AdminMoney.parse(draft.amount)
            require(amt > BigDecimal.ZERO) { "Payment amount must be greater than zero." }

            val cashAccount = db.adminAccountDao().getById(draft.methodAccountId)?.toDomain()
                ?: AdminAccount("acc_cash", "1010", "Cash in Hand", AdminAccountType.ASSET, "CASH")
            val now = System.currentTimeMillis()
            val payId = draft.id.ifBlank { "pay_${UUID.randomUUID().toString().take(10)}" }
            val existingPays = db.adminPaymentDao().getAll()
            val prefix = if (draft.direction == AdminPaymentDirection.RECEIPT_IN) "RCP" else "PMT"
            val receiptNo = draft.receiptNumber.ifBlank { "$prefix-${1001 + existingPays.size}" }

            val journalId = "je_${UUID.randomUUID().toString().take(10)}"
            val existingJournals = db.adminJournalDao().getAll()
            val entryNo = "AJE-${1001 + existingJournals.size}"
            val amtStr = AdminMoney.canonical(amt)

            val jLines = if (draft.direction == AdminPaymentDirection.RECEIPT_IN) {
                listOf(
                    AdminJournalLine("jl_1", cashAccount.id, cashAccount.code, cashAccount.name, amtStr, "0.00", "$receiptNo received from ${draft.counterpartyName}"),
                    AdminJournalLine("jl_2", "acc_ar", "1100", "Subscription & Customer Receivables", "0.00", amtStr, "$receiptNo applied")
                )
            } else {
                listOf(
                    AdminJournalLine("jl_1", "acc_ap", "2010", "Vendor Accounts Payable", amtStr, "0.00", "$receiptNo paid to ${draft.counterpartyName}"),
                    AdminJournalLine("jl_2", cashAccount.id, cashAccount.code, cashAccount.name, "0.00", amtStr, "$receiptNo disbursement")
                )
            }

            val journalEntry = AdminJournalEntry(
                id = journalId,
                entryNumber = entryNo,
                entryDateIso = draft.paymentDateIso.ifBlank { AdminAccountingEngine.todayIso() },
                sourceType = "PAYMENT",
                sourceId = payId,
                memo = "${draft.direction.label} $receiptNo • ${draft.counterpartyName}",
                lines = jLines,
                totalDebit = amtStr,
                totalCredit = amtStr,
                reversed = false,
                createdByUid = actorUid,
                createdAtEpochMs = now
            )

            val linkedInvoice = if (draft.invoiceId.isNotBlank()) {
                db.adminInvoiceDao().getById(draft.invoiceId)?.toDomain()
            } else null

            val updatedInvoice = linkedInvoice?.let { inv ->
                val newPaid = AdminMoney.parse(inv.paidAmount).add(amt)
                val total = AdminMoney.parse(inv.totalAmount)
                val clampedPaid = newPaid.min(total)
                val nextStatus = when {
                    clampedPaid >= total -> AdminInvoiceStatus.PAID
                    clampedPaid > BigDecimal.ZERO -> AdminInvoiceStatus.PARTIAL
                    else -> inv.status
                }
                inv.copy(paidAmount = AdminMoney.canonical(clampedPaid), status = nextStatus, updatedAtEpochMs = now)
            }

            val savedPay = draft.copy(
                id = payId,
                receiptNumber = receiptNo,
                counterpartyName = draft.counterpartyName.trim(),
                invoiceNumber = updatedInvoice?.docNumber ?: draft.invoiceNumber,
                paymentDateIso = draft.paymentDateIso.ifBlank { AdminAccountingEngine.todayIso() },
                methodAccountId = cashAccount.id,
                methodName = cashAccount.name,
                amount = amtStr,
                journalEntryId = journalId,
                createdAtEpochMs = now
            )

            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "RECORD_ADMIN_PAYMENT",
                targetId = savedPay.id,
                summary = "Recorded ${savedPay.receiptNumber} (${savedPay.currencyCode} ${savedPay.amount}) for ${savedPay.counterpartyName}.",
                createdAtEpochMs = now
            )

            db.withTransaction {
                db.adminPaymentDao().upsert(savedPay.toEntity())
                enqueueOp(AdminFirestoreCollections.ADMIN_PAYMENTS, savedPay.id, "UPSERT", syncManager.json.encodeToString(savedPay))
                db.adminJournalDao().upsert(journalEntry.toEntity())
                enqueueOp(AdminFirestoreCollections.ADMIN_JOURNAL_ENTRIES, journalEntry.id, "UPSERT", syncManager.json.encodeToString(journalEntry))
                updatedInvoice?.let { inv ->
                    db.adminInvoiceDao().upsert(inv.toEntity())
                    enqueueOp(AdminFirestoreCollections.ADMIN_INVOICES, inv.id, "UPSERT", syncManager.json.encodeToString(inv))
                }
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
            savedPay
        }
    }

    suspend fun postManualJournalEntry(
        entryDateIso: String,
        memo: String,
        lines: List<AdminJournalLine>,
        actorUid: String,
        actorEmail: String
    ): Result<AdminJournalEntry> = withContext(Dispatchers.IO) {
        runCatching {
            require(memo.isNotBlank()) { "Journal memo is required." }
            require(AdminAccountingEngine.isEntryBalanced(lines)) {
                "Double-entry mismatch: Total Debits must equal Total Credits and be greater than zero."
            }
            val totalDr = lines.fold(BigDecimal.ZERO) { acc, l -> acc.add(AdminMoney.parse(l.debit)) }
            val now = System.currentTimeMillis()
            val id = "je_${UUID.randomUUID().toString().take(10)}"
            val existing = db.adminJournalDao().getAll()
            val entry = AdminJournalEntry(
                id = id,
                entryNumber = "AJE-${1001 + existing.size}",
                entryDateIso = entryDateIso.ifBlank { AdminAccountingEngine.todayIso() },
                sourceType = "MANUAL",
                sourceId = "",
                memo = memo.trim(),
                lines = lines,
                totalDebit = AdminMoney.canonical(totalDr),
                totalCredit = AdminMoney.canonical(totalDr),
                reversed = false,
                createdByUid = actorUid,
                createdAtEpochMs = now
            )
            val audit = AdminAuditLog(
                id = UUID.randomUUID().toString(),
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = "POST_ADMIN_JOURNAL",
                targetId = entry.id,
                summary = "Posted journal ${entry.entryNumber}: ${entry.memo} (${entry.totalDebit}).",
                createdAtEpochMs = now
            )
            db.withTransaction {
                db.adminJournalDao().upsert(entry.toEntity())
                db.auditDao().upsert(audit.toEntity())
                enqueueOp(AdminFirestoreCollections.ADMIN_JOURNAL_ENTRIES, entry.id, "UPSERT", syncManager.json.encodeToString(entry))
                enqueueOp(AdminFirestoreCollections.ADMIN_AUDIT_LOGS, audit.id, "UPSERT", syncManager.json.encodeToString(audit))
            }
            triggerSync()
            entry
        }
    }

    // --- Branded PDF, Excel (.xlsx) & CSV Document Generation ---

    suspend fun generateInvoicePdf(invoice: AdminInvoice): Result<File> = withContext(Dispatchers.IO) {
        runCatching { docGenerator.generateInvoicePdf(invoice) }
    }

    suspend fun generateReceiptPdf(payment: AdminPayment): Result<File> = withContext(Dispatchers.IO) {
        runCatching { docGenerator.generateReceiptPdf(payment) }
    }

    suspend fun generateBillingStatementPdf(
        counterpartyName: String,
        counterpartyEmail: String,
        counterpartyPhone: String,
        invoices: List<AdminInvoice>,
        payments: List<AdminPayment>,
        startIso: String,
        endIso: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            docGenerator.generateStatementPdf(counterpartyName, counterpartyEmail, counterpartyPhone, invoices, payments, startIso, endIso)
        }
    }

    suspend fun generateReportPdf(
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        summaryFooter: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching { docGenerator.generateReportPdf(title, subtitle, headers, rows, summaryFooter) }
    }

    suspend fun exportExcelWorkbook(
        filePrefix: String,
        sheets: List<Pair<String, List<List<String>>>>
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = spreadsheetExporter.exportXlsx(filePrefix, sheets)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun exportCsvTable(
        filePrefix: String,
        headers: List<String>,
        rows: List<List<String>>
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = spreadsheetExporter.exportCsv(filePrefix, headers, rows)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    fun getFileProviderUri(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    suspend fun exportBusinessUsersCsv(): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val users = db.businessUserDao().getAll().map { it.toDomain() }
            val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val headers = listOf("Username", "Display Name", "Business Name", "Plan", "Status", "Tenant UID", "Phone", "Email", "Expires On", "Updated On")
            val rows = users.map { u ->
                listOf(
                    u.username,
                    u.displayName,
                    u.businessName,
                    u.planId,
                    u.status.label,
                    u.tenantUid,
                    u.contactPhone,
                    u.contactEmail,
                    if (u.expiresAtEpochMs > 0L) df.format(Date(u.expiresAtEpochMs)) else "No Expiry",
                    df.format(Date(u.updatedAtEpochMs))
                )
            }
            val file = spreadsheetExporter.exportCsv("maxbook_business_accounts", headers, rows)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun syncNow(): Result<Int> {
        val result = syncManager.pushPendingOperations()
        syncManager.refreshPendingCount()
        return result
    }

    private suspend fun enqueueOp(collection: String, documentId: String, operation: String, payloadJson: String) {
        db.syncOutboxDao().upsert(
            AdminSyncOutboxEntity(
                id = "$collection:$documentId",
                collectionName = collection,
                documentId = documentId,
                operation = operation,
                payloadJson = payloadJson,
                status = AdminSyncStatus.PENDING.name,
                retryCount = 0,
                lastError = "",
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    private suspend fun triggerSync() {
        syncManager.refreshPendingCount()
        val res = syncManager.pushPendingOperations()
        if (res.isFailure) {
            runCatching { AdminSyncWorker.enqueueImmediate(context) }
        }
    }
}
