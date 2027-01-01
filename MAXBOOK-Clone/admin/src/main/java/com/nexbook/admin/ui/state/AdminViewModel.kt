package com.nexbook.admin.ui.state

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexbook.admin.data.prefs.AdminPreferences
import com.nexbook.admin.data.prefs.AdminPreferencesStore
import com.nexbook.admin.data.remote.AdminFirestoreManager
import com.nexbook.admin.data.repository.AdminRepository
import com.nexbook.admin.data.repository.AdminSupportRepository
import com.nexbook.admin.data.tools.AdminSupportAttachmentManager
import com.nexbook.admin.domain.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.math.BigDecimal

data class AdminUiState(
    val isLoading: Boolean = true,
    val adminUid: String = "",
    val adminEmail: String = "",
    val adminDisplayName: String = "",
    val plans: List<PlanDefinition> = emptyList(),
    val businessUsers: List<BusinessUserAccount> = emptyList(),
    val platformAdmins: List<PlatformAdminMember> = emptyList(),
    val platformAdminInvites: List<PlatformAdminInvite> = emptyList(),
    val subscriptionHistory: List<SubscriptionHistoryRecord> = emptyList(),
    val accounts: List<AdminAccount> = emptyList(),
    val journals: List<AdminJournalEntry> = emptyList(),
    val taxRates: List<AdminTaxRate> = emptyList(),
    val counterparties: List<AdminCounterparty> = emptyList(),
    val invoices: List<AdminInvoice> = emptyList(),
    val payments: List<AdminPayment> = emptyList(),
    val auditLogs: List<AdminAuditLog> = emptyList(),
    val preferences: AdminPreferences = AdminPreferences(),
    val syncState: AdminSyncBannerState = AdminSyncBannerState(),
    val statusBanner: String? = null,
    val supportTickets: List<SupportTicket> = emptyList(),
    val activeSupportTicketId: String? = null,
    val activeSupportMessages: List<SupportMessage> = emptyList(),
    val activeSupportInternalNotes: List<SupportInternalNote> = emptyList(),
    val activeSupportHistory: List<SupportTicketHistory> = emptyList(),
    val supportNotifications: List<AdminSupportNotification> = emptyList(),
    val stagedSupportAttachments: List<SupportAttachment> = emptyList(),
    val supportAttachmentError: String? = null,
    val isSupportSubmitting: Boolean = false
) {
    val unreadSupportNotificationsCount: Int
        get() = supportNotifications.count { !it.read }
    val openSupportTicketsCount: Int
        get() = supportTickets.count { it.status != TicketStatus.CLOSED && it.status != TicketStatus.RESOLVED }
    val activeUsersCount: Int get() = businessUsers.count { it.status == BusinessAccountStatus.ACTIVE }
    val suspendedUsersCount: Int get() = businessUsers.count { it.status == BusinessAccountStatus.SUSPENDED }
    val estimatedMonthlyPkr: Long
        get() {
            val planMap = plans.associateBy { it.id }
            return businessUsers
                .filter { it.status == BusinessAccountStatus.ACTIVE }
                .sumOf { (planMap[it.planId]?.monthlyPricePkr ?: planMap[it.planId]?.priceAmount ?: 0).toLong() }
        }
    val totalInvoiced: BigDecimal
        get() = invoices
            .filter { it.status != AdminInvoiceStatus.CANCELLED && it.docType != AdminInvoiceDocType.VENDOR_BILL && it.docType != AdminInvoiceDocType.RENEWAL_NOTICE }
            .fold(BigDecimal.ZERO) { acc, i -> acc.add(AdminMoney.parse(i.totalAmount)) }
    val totalCollected: BigDecimal
        get() = payments
            .filter { it.direction == AdminPaymentDirection.RECEIPT_IN }
            .fold(BigDecimal.ZERO) { acc, p -> acc.add(AdminMoney.parse(p.amount)) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val adminUid: String,
    private val adminEmail: String,
    private val adminDisplayName: String,
    private val repository: AdminRepository,
    private val preferencesStore: AdminPreferencesStore,
    private val syncManager: AdminFirestoreManager,
    private val supportRepository: AdminSupportRepository? = null,
    private val attachmentManager: AdminSupportAttachmentManager? = null
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _activeSupportTicketId = MutableStateFlow<String?>(null)
    private val _stagedSupportAttachments = MutableStateFlow<List<SupportAttachment>>(emptyList())
    private val _supportAttachmentError = MutableStateFlow<String?>(null)
    private val _isSupportSubmitting = MutableStateFlow(false)

    private val supportTicketsFlow: Flow<List<SupportTicket>> =
        supportRepository?.observeTickets() ?: flowOf(emptyList())

    private val supportNotificationsFlow: Flow<List<AdminSupportNotification>> =
        supportRepository?.observeNotifications() ?: flowOf(emptyList())

    private val activeSupportMessagesFlow: Flow<List<SupportMessage>> =
        _activeSupportTicketId.flatMapLatest { ticketId ->
            if (ticketId.isNullOrBlank() || supportRepository == null) flowOf(emptyList())
            else supportRepository.observeMessages(ticketId)
        }

    private val activeSupportNotesFlow: Flow<List<SupportInternalNote>> =
        _activeSupportTicketId.flatMapLatest { ticketId ->
            if (ticketId.isNullOrBlank() || supportRepository == null) flowOf(emptyList())
            else supportRepository.observeInternalNotes(ticketId)
        }

    private val activeSupportHistoryFlow: Flow<List<SupportTicketHistory>> =
        _activeSupportTicketId.flatMapLatest { ticketId ->
            if (ticketId.isNullOrBlank() || supportRepository == null) flowOf(emptyList())
            else supportRepository.observeHistory(ticketId)
        }

    private val supportBundleFlow = combine(
        supportTicketsFlow,
        supportNotificationsFlow,
        activeSupportMessagesFlow,
        activeSupportNotesFlow,
        combine(
            activeSupportHistoryFlow,
            _activeSupportTicketId,
            _stagedSupportAttachments,
            _supportAttachmentError,
            _isSupportSubmitting
        ) { hist, id, staged, err, sub -> AdminSupportMetaBundle(hist, id, staged, err, sub) }
    ) { tickets, notifs, msgs, notes, meta ->
        AdminSupportUiBundle(
            tickets = tickets,
            notifications = notifs,
            messages = msgs,
            internalNotes = notes,
            history = meta.history,
            activeTicketId = meta.activeTicketId,
            stagedAttachments = meta.stagedAttachments,
            attachmentError = meta.attachmentError,
            isSubmitting = meta.isSubmitting
        )
    }

    private val platformFlow = combine(
        repository.observePlans(),
        repository.observeBusinessUsers(),
        repository.observePlatformAdmins(),
        repository.observePlatformAdminInvites(),
        repository.observeSubscriptionHistory()
    ) { plans, users, admins, invites, history ->
        PlatformBundle(plans, users, admins, invites, history)
    }

    private val accountingFlow = combine(
        repository.observeAdminAccounts(),
        repository.observeAdminJournals(),
        repository.observeTaxRates(),
        repository.observeCounterparties()
    ) { accounts, journals, taxes, counterparties ->
        AccountingBundle(accounts, journals, taxes, counterparties)
    }

    private val billingFlow = combine(
        repository.observeInvoices(),
        repository.observePayments(),
        repository.observeAuditLogs()
    ) { invoices, payments, logs ->
        Triple(invoices, payments, logs)
    }

    private val metaFlow = combine(
        preferencesStore.preferencesFlow,
        repository.syncState,
        _statusBanner
    ) { prefs, sync, banner ->
        Triple(prefs, sync, banner)
    }

    val uiState: StateFlow<AdminUiState> = combine(
        platformFlow,
        accountingFlow,
        billingFlow,
        metaFlow,
        supportBundleFlow
    ) { plat, acct, bill, meta, sup ->
        AdminUiState(
            isLoading = false,
            adminUid = adminUid,
            adminEmail = adminEmail,
            adminDisplayName = adminDisplayName,
            plans = plat.plans,
            businessUsers = plat.users,
            platformAdmins = plat.admins,
            platformAdminInvites = plat.invites,
            subscriptionHistory = plat.history,
            accounts = acct.accounts,
            journals = acct.journals,
            taxRates = acct.taxes,
            counterparties = acct.counterparties,
            invoices = bill.first,
            payments = bill.second,
            auditLogs = bill.third,
            preferences = meta.first,
            syncState = meta.second,
            statusBanner = meta.third,
            supportTickets = sup.tickets,
            activeSupportTicketId = sup.activeTicketId,
            activeSupportMessages = sup.messages,
            activeSupportInternalNotes = sup.internalNotes,
            activeSupportHistory = sup.history,
            supportNotifications = sup.notifications,
            stagedSupportAttachments = sup.stagedAttachments,
            supportAttachmentError = sup.attachmentError,
            isSupportSubmitting = sup.isSubmitting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AdminUiState(
            adminUid = adminUid,
            adminEmail = adminEmail,
            adminDisplayName = adminDisplayName
        )
    )

    init {
        viewModelScope.launch {
            syncManager.ensureDefaultPlansSeeded()
            syncManager.startListeners(adminUid)
            supportRepository?.startAdminListeners(adminUid)
            syncManager.pushPendingOperations()
        }
    }

    fun clearBanner() { _statusBanner.value = null }
    fun postBanner(message: String) { _statusBanner.value = message }
    fun setThemeMode(mode: AdminThemeMode) {
        viewModelScope.launch { preferencesStore.setThemeMode(mode) }
    }
    fun setSupportAlerts(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setSupportAlerts(enabled) }
    }
    fun setLanguageCode(code: String) {
        viewModelScope.launch { preferencesStore.setLanguageCode(code) }
    }
    fun setDashboardLayout(order: List<AdminDashboardWidgetId>, hidden: Set<AdminDashboardWidgetId>) {
        viewModelScope.launch {
            preferencesStore.setDashboardLayout(
                orderCsv = AdminDashboardWidgetId.serializeOrder(order),
                hiddenCsv = AdminDashboardWidgetId.serializeHidden(hidden)
            )
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            repository.syncNow()
                .onSuccess { count ->
                    postBanner(if (count > 0) "Synced $count change(s) to cloud." else "All console data is up to date.")
                }
                .onFailure {
                    postBanner("Sync pending: ${it.localizedMessage ?: "Retry later"}")
                }
        }
    }

    fun saveBusinessUser(
        draft: BusinessUserAccount,
        plainPassword: String?,
        onSuccess: (BusinessUserAccount) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveBusinessUser(draft, plainPassword, adminUid, adminEmail)
                .onSuccess { saved ->
                    postBanner("Saved Business account '${saved.username}' (${saved.planId}).")
                    onSuccess(saved)
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to save Business account.") }
        }
    }

    fun toggleUserStatus(user: BusinessUserAccount) {
        viewModelScope.launch {
            repository.toggleBusinessUserStatus(user, adminUid, adminEmail)
                .onSuccess { updated -> postBanner("${updated.username} is now ${updated.status.label}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to update account status.") }
        }
    }

    fun resetPassword(user: BusinessUserAccount, newPassword: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.resetBusinessUserPassword(user, newPassword, adminUid, adminEmail)
                .onSuccess {
                    postBanner("Password updated for '${user.username}'.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Password reset failed.") }
        }
    }

    fun deleteUser(user: BusinessUserAccount) {
        viewModelScope.launch {
            repository.deleteBusinessUser(user, adminUid, adminEmail)
                .onSuccess { postBanner("Deleted Business account '${user.username}'.") }
                .onFailure { postBanner(it.localizedMessage ?: "Delete failed.") }
        }
    }

    fun savePlan(plan: PlanDefinition, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePlan(plan, adminUid, adminEmail)
                .onSuccess {
                    postBanner("Saved plan ${it.name} (${it.id}).")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to save plan.") }
        }
    }

    fun deleteCustomPlan(plan: PlanDefinition, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCustomPlan(plan, adminUid, adminEmail)
                .onSuccess {
                    postBanner("Deleted custom plan ${plan.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Cannot delete plan.") }
        }
    }

    fun resetPlansToDefaults() {
        viewModelScope.launch {
            repository.resetPlansToDefaults(adminUid, adminEmail)
                .onSuccess { postBanner("Restored Lite, Pro, and Max defaults.") }
                .onFailure { postBanner(it.localizedMessage ?: "Reset failed.") }
        }
    }

    fun invitePlatformAdminByEmail(
        email: String,
        displayName: String,
        roleLabel: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.invitePlatformAdminByEmail(email, displayName, roleLabel, adminUid, adminEmail)
                .onSuccess {
                    postBanner("Authorized Co-Admin email ${it.email}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to authorize email.") }
        }
    }

    fun revokePlatformAdminInvite(invite: PlatformAdminInvite) {
        viewModelScope.launch {
            repository.revokePlatformAdminInvite(invite, adminUid, adminEmail)
                .onSuccess { postBanner("Revoked Co-Admin invite for ${invite.email}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to revoke invite.") }
        }
    }

    fun removePlatformAdmin(member: PlatformAdminMember) {
        viewModelScope.launch {
            repository.removePlatformAdmin(member, adminUid, adminEmail)
                .onSuccess { postBanner("Removed admin ${member.email}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to remove admin.") }
        }
    }

    fun saveAccount(account: AdminAccount, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAdminAccount(account, adminUid, adminEmail)
                .onSuccess {
                    postBanner("Saved account ${it.code} ${it.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to save account.") }
        }
    }

    fun saveTaxRate(rate: AdminTaxRate, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTaxRate(rate)
                .onSuccess {
                    postBanner("Saved tax rate ${it.name} (${it.ratePercent}%).")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to save tax rate.") }
        }
    }

    fun saveCounterparty(cp: AdminCounterparty, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveCounterparty(cp)
                .onSuccess {
                    postBanner("Saved ${it.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to save counterparty.") }
        }
    }

    fun createInvoice(draft: AdminInvoice, onSuccess: (AdminInvoice) -> Unit = {}) {
        viewModelScope.launch {
            repository.createInvoiceWithJournal(draft, adminUid, adminEmail)
                .onSuccess {
                    postBanner("Issued ${it.docType.label} ${it.docNumber}.")
                    onSuccess(it)
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to create invoice.") }
        }
    }

    fun recordPayment(draft: AdminPayment, onSuccess: (AdminPayment) -> Unit = {}) {
        viewModelScope.launch {
            repository.recordPaymentWithJournal(draft, adminUid, adminEmail)
                .onSuccess {
                    postBanner("Recorded ${it.receiptNumber} (${it.currencyCode} ${it.amount}).")
                    onSuccess(it)
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to record payment.") }
        }
    }

    fun postManualJournal(
        entryDateIso: String,
        memo: String,
        lines: List<AdminJournalLine>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.postManualJournalEntry(entryDateIso, memo, lines, adminUid, adminEmail)
                .onSuccess {
                    postBanner("Posted journal ${it.entryNumber}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Journal posting failed.") }
        }
    }

    suspend fun generateInvoicePdf(invoice: AdminInvoice): Result<File> = repository.generateInvoicePdf(invoice)
    suspend fun generateReceiptPdf(payment: AdminPayment): Result<File> = repository.generateReceiptPdf(payment)
    suspend fun generateStatementPdf(
        counterpartyName: String,
        counterpartyEmail: String,
        counterpartyPhone: String,
        invoices: List<AdminInvoice>,
        payments: List<AdminPayment>,
        startIso: String,
        endIso: String
    ): Result<File> = repository.generateBillingStatementPdf(
        counterpartyName, counterpartyEmail, counterpartyPhone, invoices, payments, startIso, endIso
    )
    suspend fun generateReportPdf(
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        summaryFooter: String
    ): Result<File> = repository.generateReportPdf(title, subtitle, headers, rows, summaryFooter)

    suspend fun exportExcelWorkbook(
        filePrefix: String,
        sheets: List<Pair<String, List<List<String>>>>
    ): Result<Uri> = repository.exportExcelWorkbook(filePrefix, sheets)

    suspend fun exportCsvTable(
        filePrefix: String,
        headers: List<String>,
        rows: List<List<String>>
    ): Result<Uri> = repository.exportCsvTable(filePrefix, headers, rows)

    fun fileUri(file: File): Uri = repository.getFileProviderUri(file)

    suspend fun exportBusinessUsersCsv(): Result<Uri> = repository.exportBusinessUsersCsv()

    // --- Support Tickets, Live Chat, Admin-Only Internal Notes & Notifications ---

    fun openSupportTicket(ticketId: String?) {
        _activeSupportTicketId.value = ticketId
        if (ticketId.isNullOrBlank()) {
            supportRepository?.stopTicketDetailListeners()
        } else {
            supportRepository?.startTicketDetailListeners(ticketId)
            viewModelScope.launch { supportRepository?.markTicketOpened(ticketId) }
        }
    }

    fun stageSupportAttachments(uris: List<Uri>) {
        val mgr = attachmentManager ?: return
        viewModelScope.launch {
            _supportAttachmentError.value = null
            var list = _stagedSupportAttachments.value
            for (uri in uris) {
                mgr.stageAndValidateUri(
                    uri = uri,
                    existingCount = list.size,
                    existingTotalBytes = list.sumOf { it.sizeBytes }
                ).onSuccess { staged ->
                    list = list + staged
                    _stagedSupportAttachments.value = list
                }.onFailure { err ->
                    _supportAttachmentError.value = err.localizedMessage ?: "File rejected."
                }
            }
        }
    }

    fun removeStagedSupportAttachment(attachmentId: String) {
        _stagedSupportAttachments.value = _stagedSupportAttachments.value.filterNot { it.id == attachmentId }
        _supportAttachmentError.value = null
    }

    fun sendCustomerSupportReply(ticketId: String, body: String, onSuccess: () -> Unit = {}) {
        val repo = supportRepository ?: return
        viewModelScope.launch {
            _isSupportSubmitting.value = true
            val staged = _stagedSupportAttachments.value
            repo.sendCustomerReply(
                ticketId = ticketId,
                body = body,
                stagedAttachments = staged,
                actorUid = adminUid,
                actorEmail = adminEmail,
                actorName = adminDisplayName,
                onUploadProgress = { attId, prog ->
                    _stagedSupportAttachments.value = _stagedSupportAttachments.value.map {
                        if (it.id == attId) it.copy(uploadProgress = prog) else it
                    }
                }
            ).onSuccess {
                _stagedSupportAttachments.value = emptyList()
                _supportAttachmentError.value = null
                _isSupportSubmitting.value = false
                onSuccess()
            }.onFailure { err ->
                _isSupportSubmitting.value = false
                postBanner(err.localizedMessage ?: "Failed to send support reply.")
            }
        }
    }

    fun retrySupportReply(ticketId: String, message: SupportMessage) {
        val repo = supportRepository ?: return
        viewModelScope.launch {
            repo.retryMessage(ticketId, message, adminUid, adminEmail, adminDisplayName)
                .onFailure { err -> postBanner(err.localizedMessage ?: "Retry failed.") }
        }
    }

    fun addSupportInternalNote(ticketId: String, body: String, onSuccess: () -> Unit = {}) {
        val repo = supportRepository ?: return
        viewModelScope.launch {
            repo.addInternalNote(ticketId, body, adminUid, adminEmail, adminDisplayName)
                .onSuccess {
                    postBanner("Saved private admin note.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to save note.") }
        }
    }

    fun assignSupportTicket(ticketId: String, assigneeUid: String, assigneeEmail: String, assigneeName: String) {
        val repo = supportRepository ?: return
        viewModelScope.launch {
            repo.assignTicket(
                ticketId = ticketId,
                assigneeUid = assigneeUid,
                assigneeEmail = assigneeEmail,
                assigneeName = assigneeName,
                actorUid = adminUid,
                actorName = adminDisplayName.ifBlank { adminEmail }
            ).onSuccess {
                postBanner("Assigned ${it.ticketNumber} to ${assigneeName.ifBlank { "Unassigned" }}.")
            }.onFailure { postBanner(it.localizedMessage ?: "Assignment failed.") }
        }
    }

    fun transitionSupportTicketStatus(ticketId: String, targetStatus: TicketStatus) {
        val repo = supportRepository ?: return
        viewModelScope.launch {
            repo.transitionTicketStatus(
                ticketId = ticketId,
                targetStatus = targetStatus,
                actorUid = adminUid,
                actorName = adminDisplayName.ifBlank { adminEmail }
            ).onSuccess {
                postBanner("Ticket ${it.ticketNumber} set to ${targetStatus.label}.")
            }.onFailure { postBanner(it.localizedMessage ?: "Status update failed.") }
        }
    }

    fun markSupportNotificationRead(notifId: String) {
        viewModelScope.launch { supportRepository?.markNotificationRead(notifId) }
    }

    fun markAllSupportNotificationsRead() {
        viewModelScope.launch { supportRepository?.markAllNotificationsRead() }
    }

    suspend fun ensureAttachmentLocalFile(attachment: SupportAttachment): Result<File> =
        attachmentManager?.ensureLocalFile(attachment) ?: Result.failure(IllegalStateException("Attachment manager unavailable"))

    suspend fun renderPdfPreview(attachment: SupportAttachment): Bitmap? =
        attachmentManager?.renderPdfFirstPageBitmap(attachment)

    fun openAttachmentExternally(attachment: SupportAttachment) {
        val mgr = attachmentManager ?: return
        viewModelScope.launch {
            mgr.openAttachmentExternally(attachment)
                .onFailure { postBanner(it.localizedMessage ?: "No app available to open ${attachment.fileName}.") }
        }
    }
}

private data class PlatformBundle(
    val plans: List<PlanDefinition>,
    val users: List<BusinessUserAccount>,
    val admins: List<PlatformAdminMember>,
    val invites: List<PlatformAdminInvite>,
    val history: List<SubscriptionHistoryRecord>
)

private data class AccountingBundle(
    val accounts: List<AdminAccount>,
    val journals: List<AdminJournalEntry>,
    val taxes: List<AdminTaxRate>,
    val counterparties: List<AdminCounterparty>
)

private data class AdminSupportMetaBundle(
    val history: List<SupportTicketHistory>,
    val activeTicketId: String?,
    val stagedAttachments: List<SupportAttachment>,
    val attachmentError: String?,
    val isSubmitting: Boolean
)

private data class AdminSupportUiBundle(
    val tickets: List<SupportTicket>,
    val notifications: List<AdminSupportNotification>,
    val messages: List<SupportMessage>,
    val internalNotes: List<SupportInternalNote>,
    val history: List<SupportTicketHistory>,
    val activeTicketId: String?,
    val stagedAttachments: List<SupportAttachment>,
    val attachmentError: String?,
    val isSubmitting: Boolean
)
