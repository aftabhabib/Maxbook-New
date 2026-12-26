package com.nexbook.business.ui.state

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexbook.business.data.local.DemoDataSeeder
import com.nexbook.business.data.local.NexbookDatabase
import com.nexbook.business.data.prefs.AppPreferences
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.data.remote.FirestoreSyncManager
import com.nexbook.business.data.repository.NexbookRepository
import com.nexbook.business.data.repository.SupportRepository
import com.nexbook.business.data.tools.SupportAttachmentManager
import com.nexbook.business.domain.erp.*
import com.nexbook.business.domain.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NexbookUiState(
    val isLoading: Boolean = true,
    val uid: String = "",
    val session: BusinessSession? = null,
    val activePlan: PlanEntitlement = PlanDefaults.forTier(SubscriptionPlanTier.MAX),
    val companies: List<Company> = emptyList(),
    val activeCompany: Company? = null,
    val accounts: List<Account> = emptyList(),
    val parties: List<Party> = emptyList(),
    val warehouses: List<Warehouse> = emptyList(),
    val items: List<Item> = emptyList(),
    val vouchers: List<Voucher> = emptyList(),
    val voucherLines: List<VoucherLine> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val journalLines: List<JournalLine> = emptyList(),
    val stockMovements: List<StockMovement> = emptyList(),
    val teamMembers: List<TeamMember> = emptyList(),
    val auditEvents: List<AuditEvent> = emptyList(),
    val posRegisters: List<PosRegister> = emptyList(),
    val posShifts: List<PosShift> = emptyList(),
    val registerCashMovements: List<RegisterCashMovement> = emptyList(),
    val suspendedCarts: List<SuspendedCart> = emptyList(),
    val whatsappTemplates: List<WhatsAppReportTemplate> = emptyList(),
    val partyGroups: List<PartyGroup> = emptyList(),
    val itemCategories: List<ItemCategory> = emptyList(),
    val units: List<UnitOfMeasure> = emptyList(),
    val brands: List<Brand> = emptyList(),
    val taxRates: List<TaxRate> = emptyList(),
    val priceLists: List<PriceList> = emptyList(),
    val paymentModes: List<PaymentMode> = emptyList(),
    val voucherSeries: List<VoucherSeries> = emptyList(),
    val regionalLocations: List<RegionalLocation> = emptyList(),
    val currentUserRole: UserRole = UserRole.OWNER,
    val preferences: AppPreferences = AppPreferences(),
    val dateFilter: DateRangeFilter = DateRangeFilter(),
    val dashboardMetrics: DashboardMetrics = DashboardMetrics(),
    val syncState: SyncBannerState = SyncBannerState(),
    val statusBanner: String? = null,
    val supportTickets: List<SupportTicket> = emptyList(),
    val activeSupportTicketId: String? = null,
    val activeSupportMessages: List<SupportMessage> = emptyList(),
    val activeSupportHistory: List<SupportTicketHistory> = emptyList(),
    val supportNotifications: List<SupportNotification> = emptyList(),
    val stagedSupportAttachments: List<SupportAttachment> = emptyList(),
    val supportAttachmentError: String? = null,
    val isSupportSubmitting: Boolean = false,
    val erpRecords: List<ErpRecordEnvelope> = emptyList(),
    val companyErpConfig: CompanyErpConfig? = null
) {
    val unreadSupportNotificationsCount: Int
        get() = supportNotifications.count { !it.read }
    val resolvedErpConfig: CompanyErpConfig
        get() = companyErpConfig ?: CompanyErpConfig(companyId = activeCompany?.id.orEmpty())
}

private data class CompanyMastersBundle(
    val accounts: List<Account> = emptyList(),
    val parties: List<Party> = emptyList(),
    val warehouses: List<Warehouse> = emptyList(),
    val items: List<Item> = emptyList()
)

private data class CompanyLedgerBundle(
    val vouchers: List<Voucher> = emptyList(),
    val voucherLines: List<VoucherLine> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val journalLines: List<JournalLine> = emptyList(),
    val stockMovements: List<StockMovement> = emptyList()
)

private data class CompanyPosBundle(
    val registers: List<PosRegister> = emptyList(),
    val shifts: List<PosShift> = emptyList(),
    val cashMovements: List<RegisterCashMovement> = emptyList(),
    val suspendedCarts: List<SuspendedCart> = emptyList()
)

private data class CompanyAdminBundle(
    val teamMembers: List<TeamMember> = emptyList(),
    val auditEvents: List<AuditEvent> = emptyList(),
    val templates: List<WhatsAppReportTemplate> = emptyList()
)

private data class CompanyConfigMastersBundle(
    val partyGroups: List<PartyGroup> = emptyList(),
    val itemCategories: List<ItemCategory> = emptyList(),
    val units: List<UnitOfMeasure> = emptyList(),
    val brands: List<Brand> = emptyList(),
    val taxRates: List<TaxRate> = emptyList(),
    val priceLists: List<PriceList> = emptyList(),
    val paymentModes: List<PaymentMode> = emptyList(),
    val voucherSeries: List<VoucherSeries> = emptyList(),
    val regionalLocations: List<RegionalLocation> = emptyList()
)

private data class ActiveCompanyDataBundle(
    val masters: CompanyMastersBundle = CompanyMastersBundle(),
    val ledger: CompanyLedgerBundle = CompanyLedgerBundle(),
    val pos: CompanyPosBundle = CompanyPosBundle(),
    val admin: CompanyAdminBundle = CompanyAdminBundle(),
    val configMasters: CompanyConfigMastersBundle = CompanyConfigMastersBundle(),
    val erpRecords: List<ErpRecordEnvelope> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class NexbookViewModel(
    private val initialSession: BusinessSession,
    private val repository: NexbookRepository,
    private val preferencesStore: AppPreferencesStore,
    private val syncManager: FirestoreSyncManager,
    private val demoDatabase: NexbookDatabase? = null,
    private val supportRepository: SupportRepository? = null,
    private val attachmentManager: SupportAttachmentManager? = null
) : ViewModel() {

    private val uid: String = initialSession.tenantUid
    private val _dateFilter = MutableStateFlow(DateRangeFilter())
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _activeSupportTicketId = MutableStateFlow<String?>(null)
    private val _stagedSupportAttachments = MutableStateFlow<List<SupportAttachment>>(emptyList())
    private val _supportAttachmentError = MutableStateFlow<String?>(null)
    private val _isSupportSubmitting = MutableStateFlow(false)

    private val supportTicketsFlow: Flow<List<SupportTicket>> =
        supportRepository?.observeTickets(uid) ?: flowOf(emptyList())

    private val supportNotificationsFlow: Flow<List<SupportNotification>> =
        supportRepository?.observeNotifications(uid) ?: flowOf(emptyList())

    private val activeSupportMessagesFlow: Flow<List<SupportMessage>> =
        _activeSupportTicketId.flatMapLatest { ticketId ->
            if (ticketId.isNullOrBlank() || supportRepository == null) flowOf(emptyList())
            else supportRepository.observeMessages(ticketId)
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
        activeSupportHistoryFlow,
        combine(
            _activeSupportTicketId,
            _stagedSupportAttachments,
            _supportAttachmentError,
            _isSupportSubmitting
        ) { a, b, c, d -> Quad(a, b, c, d) }
    ) { tickets, notifs, msgs, hist, meta ->
        SupportUiBundle(
            tickets = tickets,
            notifications = notifs,
            messages = msgs,
            history = hist,
            activeTicketId = meta.first,
            stagedAttachments = meta.second,
            attachmentError = meta.third,
            isSubmitting = meta.fourth
        )
    }

    private val sessionFlow = preferencesStore.sessionFlow
    private val activePlanFlow = sessionFlow
        .map { it?.planId ?: initialSession.planId }
        .distinctUntilChanged()
        .flatMapLatest { planId -> repository.observePlan(planId) }

    private val companiesFlow = repository.observeCompanies(uid)
    private val prefsFlow = preferencesStore.preferencesFlow
    private val activeIdPrefFlow = preferencesStore.observeActiveCompanyId(uid)

    private val activeCompanyFlow: Flow<Pair<List<Company>, Company?>> =
        combine(companiesFlow, activeIdPrefFlow) { companies, prefId ->
            val active = companies.firstOrNull { it.id == prefId && !it.archived }
                ?: companies.firstOrNull { !it.archived }
                ?: companies.firstOrNull()
            companies to active
        }

    private val companyDataFlow: Flow<ActiveCompanyDataBundle> =
        activeCompanyFlow.map { it.second }
            .distinctUntilChangedBy { it?.id.orEmpty() }
            .flatMapLatest { company ->
                val companyId = company?.id.orEmpty()
                if (companyId.isBlank()) {
                    flowOf(ActiveCompanyDataBundle())
                } else {
                    viewModelScope.launch { repository.ensureDefaultMastersIfEmpty(company!!) }
                    val masters = combine(
                        repository.observeAccounts(uid, companyId),
                        repository.observeParties(uid, companyId),
                        repository.observeWarehouses(uid, companyId),
                        repository.observeItems(uid, companyId)
                    ) { a, p, w, i -> CompanyMastersBundle(a, p, w, i) }

                    val ledger = combine(
                        repository.observeVouchers(uid, companyId),
                        repository.observeVoucherLines(uid, companyId),
                        repository.observeJournalEntries(uid, companyId),
                        repository.observeJournalLines(uid, companyId),
                        repository.observeStockMovements(uid, companyId)
                    ) { v, vl, je, jl, sm -> CompanyLedgerBundle(v, vl, je, jl, sm) }

                    val pos = combine(
                        repository.observePosRegisters(uid, companyId),
                        repository.observePosShifts(uid, companyId),
                        repository.observeRegisterCashMovements(uid, companyId),
                        repository.observeSuspendedCarts(uid, companyId)
                    ) { r, s, cm, sc -> CompanyPosBundle(r, s, cm, sc) }

                    val admin = combine(
                        repository.observeTeamMembers(uid, companyId),
                        repository.observeAuditEvents(uid, companyId),
                        repository.observeWhatsAppTemplates(uid, companyId)
                    ) { tm, ae, wt -> CompanyAdminBundle(tm, ae, wt) }

                    val configPartA = combine(
                        repository.observePartyGroups(uid, companyId),
                        repository.observeItemCategories(uid, companyId),
                        repository.observeUnits(uid, companyId),
                        repository.observeBrands(uid, companyId),
                        repository.observeTaxRates(uid, companyId)
                    ) { pg, ic, u, b, tr -> Quint(pg, ic, u, b, tr) }

                    val configPartB = combine(
                        repository.observePriceLists(uid, companyId),
                        repository.observePaymentModes(uid, companyId),
                        repository.observeVoucherSeries(uid, companyId),
                        repository.observeRegionalLocations(uid, companyId)
                    ) { pl, pm, vs, rl -> Quad(pl, pm, vs, rl) }

                    val configMasters = combine(configPartA, configPartB) { a, b ->
                        CompanyConfigMastersBundle(
                            partyGroups = a.first,
                            itemCategories = a.second,
                            units = a.third,
                            brands = a.fourth,
                            taxRates = a.fifth,
                            priceLists = b.first,
                            paymentModes = b.second,
                            voucherSeries = b.third,
                            regionalLocations = b.fourth
                        )
                    }

                    val erpFlow = repository.observeErpRecords(uid, companyId)
                    combine(
                        combine(masters, ledger, pos) { m, l, p -> Triple(m, l, p) },
                        admin,
                        configMasters,
                        erpFlow
                    ) { (m, l, p), a, c, erp ->
                        ActiveCompanyDataBundle(m, l, p, a, c, erp)
                    }
                }
            }

    private val shellMetaFlow = combine(
        prefsFlow,
        repository.syncState,
        _dateFilter,
        _statusBanner,
        combine(sessionFlow, activePlanFlow) { s, p -> s to p }
    ) { prefs, sync, filter, banner, sessionPair ->
        Quint(prefs, sync, filter, banner, sessionPair)
    }

    val uiState: StateFlow<NexbookUiState> = combine(
        activeCompanyFlow,
        companyDataFlow,
        shellMetaFlow,
        supportBundleFlow
    ) { (companies, activeCompany), data, (prefs, sync, filter, banner, sessionPair), sup ->
        val activeSession = sessionPair.first ?: initialSession
        val plan = sessionPair.second
        val email = activeSession.contactEmail
        val matchedMember = data.admin.teamMembers.firstOrNull {
            it.active && it.email.equals(email, ignoreCase = true)
        }
        val role = matchedMember?.role ?: UserRole.OWNER
        val dashboard = if (activeCompany != null) {
            ReportCalculator.computeDashboard(
                company = activeCompany,
                accounts = data.masters.accounts,
                parties = data.masters.parties,
                items = data.masters.items,
                vouchers = data.ledger.vouchers,
                journalLines = data.ledger.journalLines,
                stockMovements = data.ledger.stockMovements,
                filter = filter
            )
        } else DashboardMetrics()

        NexbookUiState(
            isLoading = false,
            uid = uid,
            session = activeSession,
            activePlan = plan,
            companies = companies,
            activeCompany = activeCompany,
            accounts = data.masters.accounts,
            parties = data.masters.parties,
            warehouses = data.masters.warehouses,
            items = data.masters.items,
            vouchers = data.ledger.vouchers,
            voucherLines = data.ledger.voucherLines,
            journalEntries = data.ledger.journalEntries,
            journalLines = data.ledger.journalLines,
            stockMovements = data.ledger.stockMovements,
            teamMembers = data.admin.teamMembers,
            auditEvents = data.admin.auditEvents,
            posRegisters = data.pos.registers,
            posShifts = data.pos.shifts,
            registerCashMovements = data.pos.cashMovements,
            suspendedCarts = data.pos.suspendedCarts,
            whatsappTemplates = data.admin.templates,
            partyGroups = data.configMasters.partyGroups,
            itemCategories = data.configMasters.itemCategories,
            units = data.configMasters.units,
            brands = data.configMasters.brands,
            taxRates = data.configMasters.taxRates,
            priceLists = data.configMasters.priceLists,
            paymentModes = data.configMasters.paymentModes,
            voucherSeries = data.configMasters.voucherSeries,
            regionalLocations = data.configMasters.regionalLocations,
            currentUserRole = role,
            preferences = prefs,
            dateFilter = filter,
            dashboardMetrics = dashboard,
            syncState = sync,
            statusBanner = banner,
            supportTickets = sup.tickets,
            activeSupportTicketId = sup.activeTicketId,
            activeSupportMessages = sup.messages,
            activeSupportHistory = sup.history,
            supportNotifications = sup.notifications,
            stagedSupportAttachments = sup.stagedAttachments,
            supportAttachmentError = sup.attachmentError,
            isSupportSubmitting = sup.isSubmitting,
            erpRecords = data.erpRecords,
            companyErpConfig = data.erpRecords
                .firstOrNull { it.recordKind == ErpRecordKind.COMPANY_CONFIG }
                ?.let { env -> runCatching { erpJson.decodeFromString<CompanyErpConfig>(env.payloadJson) }.getOrNull() }
                ?: activeCompany?.let { CompanyErpConfig(companyId = it.id) }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = NexbookUiState(uid = uid, session = initialSession)
    )

    init {
        if (!initialSession.isDemo && !DemoConstants.isDemoUid(uid)) {
            viewModelScope.launch {
                syncManager.refreshPendingCount(uid)
                syncManager.ensureUserProfile(
                    uid = uid,
                    email = initialSession.contactEmail,
                    displayName = initialSession.displayName.ifBlank { initialSession.username }
                )
                syncManager.startListeners(uid)
                supportRepository?.startListeners(uid)
                syncManager.pushPendingOperations(uid)
            }
        }
    }

    fun resetDemoData() {
        val db = demoDatabase ?: return
        viewModelScope.launch {
            runCatching {
                DemoDataSeeder.resetDemoDatabase(db, preferencesStore)
            }.onSuccess {
                postBanner("Demo sample books reset to fresh state.")
            }.onFailure {
                postBanner(it.localizedMessage ?: "Failed to reset demo data.")
            }
        }
    }

    fun setDateFilter(filter: DateRangeFilter) {
        _dateFilter.value = filter
    }

    fun postBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun switchCompany(companyId: String) {
        viewModelScope.launch {
            preferencesStore.setActiveCompanyId(uid, companyId)
            postBanner("Switched active business book.")
        }
    }

    private val erpJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun saveCompanyErpConfig(config: CompanyErpConfig, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveCompanyErpConfig(config)
                .onSuccess {
                    postBanner("Saved ERP profile & module settings.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to save ERP settings.") }
        }
    }

    fun applyIndustryProfile(companyId: String, profile: IndustryProfileId, onSuccess: () -> Unit = {}) {
        val current = uiState.value.resolvedErpConfig.copy(companyId = companyId)
        val next = current.copy(
            industryProfile = profile,
            enabledModules = (profile.recommendedModules + setOf(ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE))
                .map { it.name }.toSet(),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        saveCompanyErpConfig(next, onSuccess)
    }

    fun switchActiveBranch(branchId: String) {
        val cid = uiState.value.activeCompany?.id ?: return
        val next = uiState.value.resolvedErpConfig.copy(companyId = cid, activeBranchId = branchId)
        saveCompanyErpConfig(next)
    }

    fun saveErpRecord(
        companyId: String,
        recordKind: String,
        id: String = "",
        branchId: String = "",
        title: String,
        code: String = "",
        status: String = "ACTIVE",
        payloadJson: String,
        requiredPermission: Permission? = Permission.CREATE_VOUCHER,
        onSuccess: (ErpRecordEnvelope) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveErpRecord(companyId, recordKind, id, branchId, title, code, status, payloadJson, requiredPermission)
                .onSuccess { env ->
                    postBanner("Saved $title.")
                    onSuccess(env)
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save record.") }
        }
    }

    fun deleteErpRecord(
        companyId: String,
        recordId: String,
        recordKind: String,
        requiredPermission: Permission? = Permission.MANAGE_COMPANY
    ) {
        viewModelScope.launch {
            repository.deleteErpRecord(companyId, recordId, recordKind, requiredPermission)
                .onSuccess { postBanner("Record removed.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to remove record.") }
        }
    }

    fun createCompany(draft: Company, onSuccess: (Company) -> Unit = {}) {
        viewModelScope.launch {
            repository.createCompanyWithDefaults(draft)
                .onSuccess { created ->
                    postBanner("Created ${created.name} with default accounts & POS register.")
                    onSuccess(created)
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to create company.") }
        }
    }

    fun updateCompany(company: Company, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateCompany(company)
                .onSuccess {
                    postBanner("Updated ${company.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to update company.") }
        }
    }

    fun saveAccount(account: Account, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAccount(account)
                .onSuccess {
                    postBanner("Saved account ${account.code} ${account.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save account.") }
        }
    }

    fun deleteAccount(account: Account) {
        viewModelScope.launch {
            repository.deleteAccount(account)
                .onSuccess { postBanner("Deleted account ${account.name}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete account.") }
        }
    }

    fun saveParty(party: Party, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveParty(party)
                .onSuccess {
                    postBanner("Saved ${party.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save party.") }
        }
    }

    fun deleteParty(party: Party, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteParty(party)
                .onSuccess {
                    postBanner("Deleted party ${party.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete party.") }
        }
    }

    fun saveWarehouse(warehouse: Warehouse, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveWarehouse(warehouse)
                .onSuccess {
                    postBanner("Saved warehouse ${warehouse.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save warehouse.") }
        }
    }

    fun deleteWarehouse(warehouse: Warehouse, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteWarehouse(warehouse)
                .onSuccess {
                    postBanner("Deleted warehouse ${warehouse.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete warehouse.") }
        }
    }

    fun saveItem(item: Item, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveItem(item)
                .onSuccess {
                    postBanner("Saved item ${item.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save item.") }
        }
    }

    fun deleteItem(item: Item, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteItem(item)
                .onSuccess {
                    postBanner("Deleted item ${item.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete item.") }
        }
    }

    fun savePartyGroup(group: PartyGroup, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePartyGroup(group)
                .onSuccess {
                    postBanner("Saved party group ${group.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save party group.") }
        }
    }

    fun deletePartyGroup(group: PartyGroup) {
        viewModelScope.launch {
            repository.deletePartyGroup(group)
                .onSuccess { postBanner("Deleted party group ${group.name}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete party group.") }
        }
    }

    fun saveItemCategory(cat: ItemCategory, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveItemCategory(cat)
                .onSuccess {
                    postBanner("Saved category ${cat.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save category.") }
        }
    }

    fun deleteItemCategory(cat: ItemCategory) {
        viewModelScope.launch {
            repository.deleteItemCategory(cat)
                .onSuccess { postBanner("Deleted category ${cat.name}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete category.") }
        }
    }

    fun saveUnitOfMeasure(unit: UnitOfMeasure, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveUnitOfMeasure(unit)
                .onSuccess {
                    postBanner("Saved unit ${unit.name} (${unit.symbol}).")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save unit.") }
        }
    }

    fun deleteUnitOfMeasure(unit: UnitOfMeasure) {
        viewModelScope.launch {
            repository.deleteUnitOfMeasure(unit)
                .onSuccess { postBanner("Deleted unit ${unit.symbol}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete unit.") }
        }
    }

    fun saveBrand(brand: Brand, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveBrand(brand)
                .onSuccess {
                    postBanner("Saved brand ${brand.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save brand.") }
        }
    }

    fun deleteBrand(brand: Brand) {
        viewModelScope.launch {
            repository.deleteBrand(brand)
                .onSuccess { postBanner("Deleted brand ${brand.name}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete brand.") }
        }
    }

    fun saveTaxRate(taxRate: TaxRate, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTaxRate(taxRate)
                .onSuccess {
                    postBanner("Saved tax rate ${taxRate.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save tax rate.") }
        }
    }

    fun deleteTaxRate(taxRate: TaxRate) {
        viewModelScope.launch {
            repository.deleteTaxRate(taxRate)
                .onSuccess { postBanner("Deleted tax rate ${taxRate.name}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete tax rate.") }
        }
    }

    fun savePriceList(priceList: PriceList, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePriceList(priceList)
                .onSuccess {
                    postBanner("Saved price list ${priceList.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save price list.") }
        }
    }

    fun deletePriceList(priceList: PriceList) {
        viewModelScope.launch {
            repository.deletePriceList(priceList)
                .onSuccess { postBanner("Deleted price list ${priceList.name}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete price list.") }
        }
    }

    fun savePaymentMode(mode: PaymentMode, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePaymentMode(mode)
                .onSuccess {
                    postBanner("Saved payment mode ${mode.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save payment mode.") }
        }
    }

    fun deletePaymentMode(mode: PaymentMode) {
        viewModelScope.launch {
            repository.deletePaymentMode(mode)
                .onSuccess { postBanner("Deleted payment mode ${mode.name}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete payment mode.") }
        }
    }

    fun saveVoucherSeries(series: VoucherSeries, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveVoucherSeries(series)
                .onSuccess {
                    postBanner("Saved voucher series ${series.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save voucher series.") }
        }
    }

    fun deleteVoucherSeries(series: VoucherSeries) {
        viewModelScope.launch {
            repository.deleteVoucherSeries(series)
                .onSuccess { postBanner("Deleted voucher series ${series.name}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete voucher series.") }
        }
    }

    fun saveRegionalLocation(location: RegionalLocation, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveRegionalLocation(location)
                .onSuccess {
                    postBanner("Saved region ${location.countryName}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save region.") }
        }
    }

    fun deleteRegionalLocation(location: RegionalLocation) {
        viewModelScope.launch {
            repository.deleteRegionalLocation(location)
                .onSuccess { postBanner("Deleted region ${location.countryName}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete region.") }
        }
    }

    fun saveVoucher(
        voucher: Voucher,
        lines: List<VoucherLine>,
        paymentSplits: List<PosPaymentSplit> = emptyList(),
        onSuccess: (Voucher) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveVoucher(voucher, lines, paymentSplits)
                .onSuccess { saved ->
                    postBanner("Saved ${saved.voucherType.label} ${saved.voucherNumber}.")
                    onSuccess(saved)
                }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to save voucher.") }
        }
    }

    fun convertQuotationToSalesInvoice(quotation: Voucher, onSuccess: (Voucher) -> Unit = {}) {
        viewModelScope.launch {
            val state = uiState.value
            val lines = state.voucherLines.filter { it.voucherId == quotation.id }
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val invoiceDraft = quotation.copy(
                id = "",
                voucherNumber = "",
                voucherType = VoucherType.SALES_INVOICE,
                status = VoucherStatus.POSTED,
                dateIso = today,
                notes = listOf(quotation.notes, "Converted from Quotation ${quotation.voucherNumber}")
                    .filter { it.isNotBlank() }.joinToString(" • "),
                referenceNo = quotation.voucherNumber
            )
            val clonedLines = lines.map { it.copy(id = "", voucherId = "") }
            repository.saveVoucher(invoiceDraft, clonedLines)
                .onSuccess { saved ->
                    postBanner("Converted ${quotation.voucherNumber} to ${saved.voucherNumber}.")
                    onSuccess(saved)
                }
                .onFailure { postBanner(it.localizedMessage ?: "Conversion failed.") }
        }
    }

    fun reverseVoucher(voucherId: String) {
        viewModelScope.launch {
            repository.reverseVoucher(voucherId)
                .onSuccess { postBanner("Voucher reversed with compensating journal & stock entries.") }
                .onFailure { postBanner(it.localizedMessage ?: "Reversal failed.") }
        }
    }

    fun cancelVoucher(voucher: Voucher) {
        viewModelScope.launch {
            val lines = uiState.value.voucherLines.filter { it.voucherId == voucher.id }
            repository.saveVoucher(voucher.copy(status = VoucherStatus.CANCELLED), lines)
                .onSuccess { postBanner("Marked ${voucher.voucherNumber} as Cancelled.") }
                .onFailure { postBanner(it.localizedMessage ?: "Cancel failed.") }
        }
    }

    fun deleteDraftVoucher(voucherId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteDraftVoucher(voucherId)
                .onSuccess {
                    postBanner("Draft voucher deleted.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to delete draft.") }
        }
    }

    fun savePosRegister(register: PosRegister, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePosRegister(register)
                .onSuccess {
                    postBanner("Saved POS register ${register.name}.")
                    onSuccess()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to save register.") }
        }
    }

    fun openPosShift(companyId: String, registerId: String, openingFloat: String) {
        viewModelScope.launch {
            repository.openPosShift(companyId, registerId, openingFloat)
                .onSuccess { postBanner("POS shift opened.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to open shift.") }
        }
    }

    fun closePosShift(shiftId: String, actualCashCounted: String, notes: String) {
        viewModelScope.launch {
            repository.closePosShift(shiftId, actualCashCounted, notes)
                .onSuccess { s -> postBanner("Shift closed. Variance: ${s.cashVariance}") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to close shift.") }
        }
    }

    fun recordRegisterCashMovement(
        companyId: String,
        registerId: String,
        shiftId: String,
        type: RegisterCashMovementType,
        amount: String,
        reason: String
    ) {
        viewModelScope.launch {
            repository.recordRegisterCashMovement(companyId, registerId, shiftId, type, amount, reason)
                .onSuccess { postBanner("${type.label} recorded.") }
                .onFailure { postBanner(it.localizedMessage ?: "Cash movement failed.") }
        }
    }

    fun completePosSale(
        companyId: String,
        register: PosRegister,
        shift: PosShift?,
        partyId: String,
        cartItems: List<SuspendedCartItem>,
        invoiceDiscount: BigDecimal,
        paymentSplits: List<PosPaymentSplit>,
        tenderedTotal: BigDecimal,
        notes: String,
        onSuccess: (Voucher) -> Unit
    ) {
        viewModelScope.launch {
            repository.completePosSale(
                companyId, register, shift, partyId, cartItems,
                invoiceDiscount, paymentSplits, tenderedTotal, notes
            ).onSuccess { v ->
                postBanner("Sale completed: ${v.voucherNumber}")
                onSuccess(v)
            }.onFailure {
                postBanner(it.localizedMessage ?: "POS checkout failed.")
            }
        }
    }

    fun completePosReturn(
        sourceVoucher: Voucher,
        returnLines: List<VoucherLine>,
        refundMethod: PosPaymentMethod,
        register: PosRegister?,
        shift: PosShift?,
        onSuccess: (Voucher) -> Unit
    ) {
        viewModelScope.launch {
            repository.completePosReturn(sourceVoucher, returnLines, refundMethod, register, shift)
                .onSuccess { v ->
                    postBanner("POS Return posted: ${v.voucherNumber}")
                    onSuccess(v)
                }
                .onFailure { postBanner(it.localizedMessage ?: "POS return failed.") }
        }
    }

    fun incrementReprintCount(voucher: Voucher, onDone: (Voucher) -> Unit) {
        viewModelScope.launch {
            repository.incrementReprintCount(voucher)
                .onSuccess(onDone)
                .onFailure { postBanner(it.localizedMessage ?: "Reprint update failed.") }
        }
    }

    fun holdPosCart(
        companyId: String,
        registerId: String,
        label: String,
        partyId: String,
        items: List<SuspendedCartItem>,
        invoiceDiscount: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.holdPosCart(companyId, registerId, label, partyId, items, invoiceDiscount, notes)
                .onSuccess { postBanner("Cart held as \"$label\".") }
                .onFailure { postBanner(it.localizedMessage ?: "Failed to hold cart.") }
        }
    }

    fun deleteSuspendedCart(companyId: String, cartId: String) {
        viewModelScope.launch {
            repository.deleteSuspendedCart(companyId, cartId)
        }
    }

    fun saveWhatsAppTemplate(template: WhatsAppReportTemplate) {
        viewModelScope.launch {
            repository.saveWhatsAppTemplate(template)
                .onSuccess { postBanner("Saved WhatsApp template for ${template.reportType.title}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Template save failed.") }
        }
    }

    fun resetWhatsAppTemplate(companyId: String, reportType: ReportType) {
        viewModelScope.launch {
            repository.resetWhatsAppTemplate(companyId, reportType)
                .onSuccess { postBanner("Reset ${reportType.title} template to default.") }
                .onFailure { postBanner(it.localizedMessage ?: "Reset failed.") }
        }
    }

    fun resetAllWhatsAppTemplates(companyId: String) {
        viewModelScope.launch {
            repository.resetAllWhatsAppTemplates(companyId)
                .onSuccess { postBanner("All 21 WhatsApp templates restored to defaults.") }
                .onFailure { postBanner(it.localizedMessage ?: "Reset failed.") }
        }
    }

    fun saveTeamMember(member: TeamMember) {
        viewModelScope.launch {
            repository.saveTeamMember(member)
                .onSuccess { postBanner("Saved team member ${member.displayName}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Team update failed.") }
        }
    }

    fun deleteTeamMember(companyId: String, memberId: String) {
        viewModelScope.launch {
            repository.deleteTeamMember(companyId, memberId)
                .onSuccess { postBanner("Removed team member.") }
                .onFailure { postBanner(it.localizedMessage ?: "Remove failed.") }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            repository.syncNow()
                .onSuccess { count -> postBanner(if (count > 0) "Synced $count pending change(s)." else "All books up to date.") }
                .onFailure { postBanner("Sync retry needed: ${it.localizedMessage}") }
        }
    }

    suspend fun exportBackupJson(companyId: String): Result<String> = repository.exportBackupJson(companyId)

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            repository.restoreBackupJson(rawJson)
                .onSuccess { count -> postBanner("Restored $count business book(s) & queued cloud sync.") }
                .onFailure { postBanner(it.localizedMessage ?: "Restore failed.") }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesStore.setThemeMode(mode) }
    }

    fun setLanguageCode(code: String) {
        viewModelScope.launch { preferencesStore.setLanguageCode(code) }
    }

    fun setDashboardLayout(order: List<DashboardWidgetId>, hidden: Set<DashboardWidgetId>) {
        viewModelScope.launch {
            preferencesStore.setDashboardLayout(
                orderCsv = DashboardWidgetId.serializeOrder(order),
                hiddenCsv = DashboardWidgetId.serializeHidden(hidden)
            )
        }
    }

    fun setLowStockAlerts(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setLowStockAlerts(enabled) }
    }

    fun setSupportAlerts(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setSupportAlerts(enabled) }
    }

    fun openSupportTicket(ticketId: String?) {
        _activeSupportTicketId.value = ticketId
        if (ticketId.isNullOrBlank()) {
            supportRepository?.stopTicketDetailListeners()
        } else {
            supportRepository?.startTicketDetailListeners(uid, ticketId)
            viewModelScope.launch { supportRepository?.markTicketOpened(ticketId) }
        }
    }

    fun stageSupportAttachments(uris: List<Uri>) {
        val mgr = attachmentManager ?: return
        viewModelScope.launch {
            _supportAttachmentError.value = null
            var list = _stagedSupportAttachments.value
            for (uri in uris) {
                val res = mgr.stageAndValidateUri(
                    uri = uri,
                    existingCount = list.size,
                    existingTotalBytes = list.sumOf { it.sizeBytes }
                )
                res.onSuccess { staged ->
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

    fun clearStagedSupportAttachments() {
        _stagedSupportAttachments.value = emptyList()
        _supportAttachmentError.value = null
    }

    fun createSupportTicket(
        category: TicketCategory,
        priority: TicketPriority,
        subject: String,
        description: String,
        onSuccess: (SupportTicket) -> Unit = {}
    ) {
        val repo = supportRepository ?: return
        val company = uiState.value.activeCompany
        viewModelScope.launch {
            _isSupportSubmitting.value = true
            repo.createTicket(
                category = category,
                priority = priority,
                subject = subject,
                description = description,
                companyId = company?.id.orEmpty(),
                companyName = company?.name.orEmpty(),
                stagedAttachments = _stagedSupportAttachments.value,
                onUploadProgress = { attId, prog ->
                    _stagedSupportAttachments.value = _stagedSupportAttachments.value.map {
                        if (it.id == attId) it.copy(uploadProgress = prog) else it
                    }
                }
            ).onSuccess { created ->
                _stagedSupportAttachments.value = emptyList()
                _supportAttachmentError.value = null
                _isSupportSubmitting.value = false
                postBanner("Support ticket ${created.ticketNumber} created.")
                onSuccess(created)
            }.onFailure { err ->
                _isSupportSubmitting.value = false
                postBanner(err.localizedMessage ?: "Failed to submit support ticket.")
            }
        }
    }

    fun sendSupportMessage(ticketId: String, body: String, onSuccess: () -> Unit = {}) {
        val repo = supportRepository ?: return
        viewModelScope.launch {
            _isSupportSubmitting.value = true
            val staged = _stagedSupportAttachments.value
            repo.sendMessage(
                ticketId = ticketId,
                body = body,
                stagedAttachments = staged,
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
                postBanner(err.localizedMessage ?: "Message failed to send.")
            }
        }
    }

    fun retrySupportMessage(ticketId: String, message: SupportMessage) {
        val repo = supportRepository ?: return
        viewModelScope.launch {
            repo.retryMessage(ticketId, message)
                .onFailure { err -> postBanner(err.localizedMessage ?: "Retry failed.") }
        }
    }

    fun updateSupportTicketStatus(ticketId: String, targetStatus: TicketStatus) {
        val repo = supportRepository ?: return
        viewModelScope.launch {
            repo.updateTicketStatus(ticketId, targetStatus)
                .onSuccess { postBanner("Ticket ${it.ticketNumber} marked ${targetStatus.label}.") }
                .onFailure { postBanner(it.localizedMessage ?: "Unable to update ticket status.") }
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

    fun setTourCompleted(completed: Boolean) {
        viewModelScope.launch { preferencesStore.setTourCompleted(completed) }
    }

    fun configurePin(pin: String, enableAppLock: Boolean, enableBiometric: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { preferencesStore.configurePin(pin, enableAppLock, enableBiometric) }
                .onSuccess {
                    postBanner("App Lock PIN updated.")
                    onDone()
                }
                .onFailure { postBanner(it.localizedMessage ?: "Invalid PIN") }
        }
    }

    fun updateAppLockSettings(enableAppLock: Boolean, enableBiometric: Boolean) {
        viewModelScope.launch { preferencesStore.updateAppLockSettings(enableAppLock, enableBiometric) }
    }

    fun clearPinAndDisableLock() {
        viewModelScope.launch {
            preferencesStore.clearPinAndDisableLock()
            postBanner("App Lock disabled and PIN cleared.")
        }
    }

    suspend fun verifyPin(pin: String): Boolean = preferencesStore.verifyPin(pin)

    suspend fun encodeImageUriToBase64(context: Context, uri: Uri, maxDim: Int = 320): String =
        withContext(Dispatchers.IO) {
            runCatching {
                val orig = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: return@runCatching ""
                val dims = listOf(maxDim, 240, 180, 128).distinct()
                val firstDim = dims.first()
                val firstScale = minOf(firstDim.toFloat() / orig.width, firstDim.toFloat() / orig.height, 1f)
                val firstScaled = if (firstScale < 1f) {
                    Bitmap.createScaledBitmap(
                        orig,
                        (orig.width * firstScale).toInt().coerceAtLeast(1),
                        (orig.height * firstScale).toInt().coerceAtLeast(1),
                        true
                    )
                } else orig
                val pngStream = ByteArrayOutputStream()
                firstScaled.compress(Bitmap.CompressFormat.PNG, 90, pngStream)
                val pngBytes = pngStream.toByteArray()
                if (pngBytes.size <= 240_000) {
                    return@runCatching Base64.encodeToString(pngBytes, Base64.NO_WRAP)
                }

                for (targetDim in dims) {
                    val scale = minOf(targetDim.toFloat() / orig.width, targetDim.toFloat() / orig.height, 1f)
                    val w = (orig.width * scale).toInt().coerceAtLeast(1)
                    val h = (orig.height * scale).toInt().coerceAtLeast(1)
                    val scaled = if (scale < 1f) Bitmap.createScaledBitmap(orig, w, h, true) else orig
                    for (quality in listOf(85, 70, 55)) {
                        val baos = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                        val raw = baos.toByteArray()
                        if (raw.size <= 250_000) {
                            return@runCatching Base64.encodeToString(raw, Base64.NO_WRAP)
                        }
                    }
                }
                ""
            }.getOrDefault("")
        }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
private data class SupportUiBundle(
    val tickets: List<SupportTicket> = emptyList(),
    val notifications: List<SupportNotification> = emptyList(),
    val messages: List<SupportMessage> = emptyList(),
    val history: List<SupportTicketHistory> = emptyList(),
    val activeTicketId: String? = null,
    val stagedAttachments: List<SupportAttachment> = emptyList(),
    val attachmentError: String? = null,
    val isSubmitting: Boolean = false
)


