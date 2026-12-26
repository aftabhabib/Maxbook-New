package com.nexbook.business.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.nexbook.business.data.local.*
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.data.remote.FirestoreCollections
import com.nexbook.business.data.remote.FirestoreSyncManager
import com.nexbook.business.data.remote.WhatsAppTemplatePayload
import com.nexbook.business.data.tools.BackupRestoreManager
import com.nexbook.business.data.work.SyncWorker
import com.nexbook.business.domain.erp.*
import com.nexbook.business.domain.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class NexbookRepository(
    private val appContext: Context,
    private val db: NexbookDatabase,
    private val prefs: AppPreferencesStore,
    private val syncManager: FirestoreSyncManager
) {
    private val json = Json { encodeDefaults = true }
    val syncState: StateFlow<SyncBannerState> = syncManager.syncBannerState

    private suspend fun requireActiveSession(): BusinessSession {
        val session = prefs.currentSession()
            ?: throw IllegalStateException("Please sign in with your MAXBOOK Business username and password.")
        if (session.isSuspended) {
            throw IllegalStateException("Account suspended by MAXBOOK Admin.")
        }
        if (session.isExpired) {
            throw IllegalStateException("Subscription plan expired. Renew via MAXBOOK Admin.")
        }
        return session
    }

    private suspend fun requireUid(): String = requireActiveSession().tenantUid

    private suspend fun requirePlan(): PlanEntitlement {
        val session = requireActiveSession()
        val cached = db.businessAuthCacheDao().getPlan(session.planId)?.toDomain()
        return cached ?: PlanDefaults.forPlanId(session.planId)
    }

    fun observePlan(planId: String): Flow<PlanEntitlement> {
        val cleanPlanId = PlanDefaults.normalizePlanId(planId)
        return db.businessAuthCacheDao().observePlan(cleanPlanId).map { entity ->
            entity?.toDomain() ?: PlanDefaults.forPlanId(cleanPlanId)
        }
    }

    private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun nextId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    // --- Reactive Observations ---

    fun observeCompanies(uid: String): Flow<List<Company>> =
        db.companyDao().observeCompanies(uid).map { list -> list.map { it.toDomain() } }

    fun observeAccounts(uid: String, companyId: String): Flow<List<Account>> =
        db.accountDao().observeAccounts(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeParties(uid: String, companyId: String): Flow<List<Party>> =
        db.partyDao().observeParties(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeWarehouses(uid: String, companyId: String): Flow<List<Warehouse>> =
        db.warehouseDao().observeWarehouses(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeItems(uid: String, companyId: String): Flow<List<Item>> =
        db.itemDao().observeItems(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeVouchers(uid: String, companyId: String): Flow<List<Voucher>> =
        db.voucherDao().observeVouchers(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeVoucherLines(uid: String, companyId: String): Flow<List<VoucherLine>> =
        db.voucherDao().observeVoucherLines(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeJournalEntries(uid: String, companyId: String): Flow<List<JournalEntry>> =
        db.ledgerDao().observeJournalEntries(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeJournalLines(uid: String, companyId: String): Flow<List<JournalLine>> =
        db.ledgerDao().observeJournalLines(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeStockMovements(uid: String, companyId: String): Flow<List<StockMovement>> =
        db.ledgerDao().observeStockMovements(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeTeamMembers(uid: String, companyId: String): Flow<List<TeamMember>> =
        db.adminDao().observeTeamMembers(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeAuditEvents(uid: String, companyId: String): Flow<List<AuditEvent>> =
        db.adminDao().observeAuditEvents(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observePosRegisters(uid: String, companyId: String): Flow<List<PosRegister>> =
        db.posDao().observeRegisters(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observePosShifts(uid: String, companyId: String): Flow<List<PosShift>> =
        db.posDao().observeShifts(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeRegisterCashMovements(uid: String, companyId: String): Flow<List<RegisterCashMovement>> =
        db.posDao().observeCashMovements(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeSuspendedCarts(uid: String, companyId: String): Flow<List<SuspendedCart>> =
        db.posDao().observeSuspendedCarts(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeWhatsAppTemplates(uid: String, companyId: String): Flow<List<WhatsAppReportTemplate>> =
        db.whatsAppTemplateDao().observeTemplates(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observePartyGroups(uid: String, companyId: String): Flow<List<PartyGroup>> =
        db.masterDao().observePartyGroups(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeItemCategories(uid: String, companyId: String): Flow<List<ItemCategory>> =
        db.masterDao().observeItemCategories(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeUnits(uid: String, companyId: String): Flow<List<UnitOfMeasure>> =
        db.masterDao().observeUnits(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeBrands(uid: String, companyId: String): Flow<List<Brand>> =
        db.masterDao().observeBrands(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeTaxRates(uid: String, companyId: String): Flow<List<TaxRate>> =
        db.masterDao().observeTaxRates(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observePriceLists(uid: String, companyId: String): Flow<List<PriceList>> =
        db.masterDao().observePriceLists(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observePaymentModes(uid: String, companyId: String): Flow<List<PaymentMode>> =
        db.masterDao().observePaymentModes(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeVoucherSeries(uid: String, companyId: String): Flow<List<VoucherSeries>> =
        db.masterDao().observeVoucherSeries(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeRegionalLocations(uid: String, companyId: String): Flow<List<RegionalLocation>> =
        db.masterDao().observeRegionalLocations(uid, companyId).map { list -> list.map { it.toDomain() } }

    fun observeErpRecords(uid: String, companyId: String): Flow<List<ErpRecordEnvelope>> =
        db.erpRecordDao().observeRecords(uid, companyId).map { list -> list.map { it.toEnvelope() } }

    private suspend fun getCompanyErpConfigInternal(uid: String, companyId: String): CompanyErpConfig {
        val raw = db.erpRecordDao().getById("${companyId}_erp_config", uid)?.payloadJson
        return if (!raw.isNullOrBlank()) {
            runCatching { json.decodeFromString<CompanyErpConfig>(raw) }
                .getOrDefault(CompanyErpConfig(companyId = companyId))
        } else {
            CompanyErpConfig(companyId = companyId)
        }
    }

    private suspend fun queueMasterSync(
        userId: String,
        companyId: String,
        docId: String,
        kind: String,
        name: String,
        code: String,
        active: Boolean,
        updatedAtEpochMs: Long,
        payloadJson: String
    ) {
        val wrapper = MasterRecordPayload(
            id = docId,
            userId = userId,
            companyId = companyId,
            masterKind = kind,
            name = name,
            code = code,
            active = active,
            payloadJson = payloadJson,
            updatedAtEpochMs = updatedAtEpochMs
        )
        queueSync(userId, companyId, FirestoreCollections.BUSINESS_MASTERS, docId, "UPSERT", json.encodeToString(wrapper))
    }

    private suspend fun queueSync(
        userId: String,
        companyId: String,
        collection: String,
        docId: String,
        operation: String,
        payloadJson: String
    ) {
        if (DemoConstants.isDemoUid(userId)) return
        db.syncOperationDao().upsert(
            SyncOperationEntity(
                id = "${collection}_$docId",
                userId = userId,
                companyId = companyId,
                collectionName = collection,
                documentId = docId,
                operation = operation,
                payloadJson = payloadJson,
                status = SyncStatus.PENDING.name,
                retryCount = 0,
                lastError = "",
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    private suspend fun recordAudit(
        userId: String,
        companyId: String,
        actorName: String,
        action: String,
        entityType: String,
        entityId: String,
        summary: String
    ) {
        val ev = AuditEvent(
            id = nextId("aud"),
            userId = userId,
            companyId = companyId,
            actorUid = userId,
            actorName = actorName,
            action = action,
            entityType = entityType,
            entityId = entityId,
            summary = summary
        )
        db.adminDao().upsertAuditEvent(ev.toEntity())
        queueSync(userId, companyId, FirestoreCollections.AUDIT_LOGS, ev.id, "UPSERT", json.encodeToString(ev))
    }

    private suspend fun resolveUserRole(uid: String, companyId: String): UserRole {
        val members = db.adminDao().getTeamMembers(uid, companyId)
        val session = prefs.currentSession()
        val match = members.firstOrNull {
            it.active && (
                (session != null && it.email.equals(session.contactEmail, ignoreCase = true)) ||
                    it.id.endsWith("_tm_owner")
                )
        }
        return if (match != null) enumValueOrDefault(match.role, UserRole.OWNER) else UserRole.OWNER
    }

    private suspend fun actorDisplayName(): String {
        val session = prefs.currentSession()
        return session?.displayName?.takeIf { it.isNotBlank() }
            ?: session?.username
            ?: "Owner"
    }

    // --- Company Lifecycle ---

    suspend fun createCompanyWithDefaults(draft: Company): Result<Company> = runSafely {
        val session = requireActiveSession()
        val uid = session.tenantUid
        val plan = requirePlan()
        val existingCount = db.companyDao().getCompanies(uid).count { !it.archived }
        if (plan.maxCompanies >= 0 && existingCount >= plan.maxCompanies) {
            throw IllegalStateException("Your ${plan.name} plan allows up to ${plan.maxCompanies} company book(s). Ask MAXBOOK Admin to upgrade.")
        }
        val companyId = draft.id.ifBlank { nextId("cmp") }
        val company = draft.copy(
            id = companyId,
            userId = uid,
            createdAtEpochMs = System.currentTimeMillis(),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        val accounts = AccountingEngine.defaultAccounts(uid, companyId)
        val mainWarehouse = Warehouse(
            id = "${companyId}_wh_main",
            userId = uid,
            companyId = companyId,
            name = "Main Warehouse",
            code = "WH-01",
            address = company.address,
            defaultWarehouse = true
        )
        val cashAccId = accounts.firstOrNull { it.code == AccountingEngine.CODE_CASH }?.id.orEmpty()
        val bankAccId = accounts.firstOrNull { it.code == AccountingEngine.CODE_BANK }?.id.orEmpty()
        val defaultRegister = PosRegister(
            id = "${companyId}_reg_01",
            userId = uid,
            companyId = companyId,
            name = "Main Counter",
            code = "REG-01",
            warehouseId = mainWarehouse.id,
            cashAccountId = cashAccId,
            bankAccountId = bankAccId,
            receiptHeader = company.name,
            receiptFooter = "Thank you for your business!"
        )
        val templates = WhatsAppTemplateRegistry.defaultTemplates(uid, companyId)
        val ownerMember = TeamMember(
            id = "${companyId}_tm_owner",
            userId = uid,
            companyId = companyId,
            displayName = actorDisplayName(),
            email = session.contactEmail.ifBlank { "${session.usernameLower}@maxbook.local" },
            role = UserRole.OWNER,
            active = true
        )

        val partyGroups = BusinessMasterDefaults.defaultPartyGroups(uid, companyId)
        val categories = BusinessMasterDefaults.defaultCategories(uid, companyId)
        val units = BusinessMasterDefaults.defaultUnits(uid, companyId)
        val brands = BusinessMasterDefaults.defaultBrands(uid, companyId)
        val taxRates = BusinessMasterDefaults.defaultTaxRates(uid, companyId)
        val priceLists = BusinessMasterDefaults.defaultPriceLists(uid, companyId, company.currencyCode)
        val paymentModes = BusinessMasterDefaults.defaultPaymentModes(uid, companyId, cashAccId, bankAccId)
        val voucherSeries = BusinessMasterDefaults.defaultVoucherSeries(uid, companyId)
        val regions = BusinessMasterDefaults.defaultRegions(uid, companyId, company.country, company.currencyCode)

        db.withTransaction {
            db.companyDao().upsert(company.toEntity())
            queueSync(uid, companyId, FirestoreCollections.COMPANIES, company.id, "UPSERT", json.encodeToString(company))

            db.accountDao().upsertAll(accounts.map { it.toEntity() })
            accounts.forEach { queueSync(uid, companyId, FirestoreCollections.ACCOUNTS, it.id, "UPSERT", json.encodeToString(it)) }

            db.warehouseDao().upsert(mainWarehouse.toEntity())
            queueSync(uid, companyId, FirestoreCollections.WAREHOUSES, mainWarehouse.id, "UPSERT", json.encodeToString(mainWarehouse))

            db.posDao().upsertRegister(defaultRegister.toEntity())
            queueSync(uid, companyId, FirestoreCollections.POS_REGISTERS, defaultRegister.id, "UPSERT", json.encodeToString(defaultRegister))

            db.whatsAppTemplateDao().upsertAll(templates.map { it.toEntity() })
            templates.forEach { t ->
                val p = WhatsAppTemplatePayload(t.id, t.userId, t.companyId, t.reportType.name, t.title, t.templateBody, t.custom, t.updatedAtEpochMs)
                queueSync(uid, companyId, FirestoreCollections.WHATSAPP_TEMPLATES, t.id, "UPSERT", json.encodeToString(p))
            }

            db.adminDao().upsertTeamMember(ownerMember.toEntity())
            queueSync(uid, companyId, FirestoreCollections.TEAM_MEMBERS, ownerMember.id, "UPSERT", json.encodeToString(ownerMember))

            db.masterDao().upsertPartyGroups(partyGroups.map { it.toEntity() })
            partyGroups.forEach { queueMasterSync(uid, companyId, it.id, MasterKind.PARTY_GROUP, it.name, "", it.active, it.updatedAtEpochMs, json.encodeToString(it)) }

            db.masterDao().upsertItemCategories(categories.map { it.toEntity() })
            categories.forEach { queueMasterSync(uid, companyId, it.id, MasterKind.ITEM_CATEGORY, it.name, "", it.active, it.updatedAtEpochMs, json.encodeToString(it)) }

            db.masterDao().upsertUnits(units.map { it.toEntity() })
            units.forEach { queueMasterSync(uid, companyId, it.id, MasterKind.UNIT, it.name, it.symbol, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }

            db.masterDao().upsertBrands(brands.map { it.toEntity() })
            brands.forEach { queueMasterSync(uid, companyId, it.id, MasterKind.BRAND, it.name, "", it.active, it.updatedAtEpochMs, json.encodeToString(it)) }

            db.masterDao().upsertTaxRates(taxRates.map { it.toEntity() })
            taxRates.forEach { queueMasterSync(uid, companyId, it.id, MasterKind.TAX_RATE, it.name, it.code, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }

            db.masterDao().upsertPriceLists(priceLists.map { it.toEntity() })
            priceLists.forEach { queueMasterSync(uid, companyId, it.id, MasterKind.PRICE_LIST, it.name, it.code, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }

            db.masterDao().upsertPaymentModes(paymentModes.map { it.toEntity() })
            paymentModes.forEach { queueMasterSync(uid, companyId, it.id, MasterKind.PAYMENT_MODE, it.name, it.modeType.name, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }

            db.masterDao().upsertVoucherSeriesList(voucherSeries.map { it.toEntity() })
            voucherSeries.forEach { queueMasterSync(uid, companyId, it.id, MasterKind.VOUCHER_SERIES, it.name, it.prefix, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }

            db.masterDao().upsertRegionalLocations(regions.map { it.toEntity() })
            regions.forEach { queueMasterSync(uid, companyId, it.id, MasterKind.REGIONAL_LOCATION, "${it.countryName} - ${it.stateName}".trim(' ', '-'), it.stateCode.ifBlank { it.countryCode }, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }

            recordAudit(uid, companyId, actorDisplayName(), "CREATE_COMPANY", "Company", companyId, "Created company ${company.name}")
        }
        prefs.setActiveCompanyId(uid, companyId)
        SyncWorker.enqueueImmediate(appContext, uid)
        company
    }

    suspend fun ensureDefaultMastersIfEmpty(company: Company): Result<Unit> = runSafely {
        val uid = prefs.currentSession()?.tenantUid?.takeIf { it.isNotBlank() } ?: company.userId
        val cid = company.id
        if (uid.isBlank() || cid.isBlank()) return@runSafely
        val accounts = db.accountDao().getAccounts(uid, cid).map { it.toDomain() }
        val cashAccId = accounts.firstOrNull { it.subType == AccountSubType.CASH }?.id.orEmpty()
        val bankAccId = accounts.firstOrNull { it.subType == AccountSubType.BANK }?.id.orEmpty()

        val needGroups = db.masterDao().getPartyGroups(uid, cid).isEmpty()
        val needCats = db.masterDao().getItemCategories(uid, cid).isEmpty()
        val needUnits = db.masterDao().getUnits(uid, cid).isEmpty()
        val needBrands = db.masterDao().getBrands(uid, cid).isEmpty()
        val needTax = db.masterDao().getTaxRates(uid, cid).isEmpty()
        val needPrice = db.masterDao().getPriceLists(uid, cid).isEmpty()
        val needModes = db.masterDao().getPaymentModes(uid, cid).isEmpty()
        val needSeries = db.masterDao().getVoucherSeries(uid, cid).isEmpty()
        val needRegions = db.masterDao().getRegionalLocations(uid, cid).isEmpty()

        if (!needGroups && !needCats && !needUnits && !needBrands && !needTax && !needPrice && !needModes && !needSeries && !needRegions) {
            return@runSafely
        }

        db.withTransaction {
            if (needGroups) {
                val list = BusinessMasterDefaults.defaultPartyGroups(uid, cid)
                db.masterDao().upsertPartyGroups(list.map { it.toEntity() })
                list.forEach { queueMasterSync(uid, cid, it.id, MasterKind.PARTY_GROUP, it.name, "", it.active, it.updatedAtEpochMs, json.encodeToString(it)) }
            }
            if (needCats) {
                val list = BusinessMasterDefaults.defaultCategories(uid, cid)
                db.masterDao().upsertItemCategories(list.map { it.toEntity() })
                list.forEach { queueMasterSync(uid, cid, it.id, MasterKind.ITEM_CATEGORY, it.name, "", it.active, it.updatedAtEpochMs, json.encodeToString(it)) }
            }
            if (needUnits) {
                val list = BusinessMasterDefaults.defaultUnits(uid, cid)
                db.masterDao().upsertUnits(list.map { it.toEntity() })
                list.forEach { queueMasterSync(uid, cid, it.id, MasterKind.UNIT, it.name, it.symbol, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }
            }
            if (needBrands) {
                val list = BusinessMasterDefaults.defaultBrands(uid, cid)
                db.masterDao().upsertBrands(list.map { it.toEntity() })
                list.forEach { queueMasterSync(uid, cid, it.id, MasterKind.BRAND, it.name, "", it.active, it.updatedAtEpochMs, json.encodeToString(it)) }
            }
            if (needTax) {
                val list = BusinessMasterDefaults.defaultTaxRates(uid, cid)
                db.masterDao().upsertTaxRates(list.map { it.toEntity() })
                list.forEach { queueMasterSync(uid, cid, it.id, MasterKind.TAX_RATE, it.name, it.code, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }
            }
            if (needPrice) {
                val list = BusinessMasterDefaults.defaultPriceLists(uid, cid, company.currencyCode)
                db.masterDao().upsertPriceLists(list.map { it.toEntity() })
                list.forEach { queueMasterSync(uid, cid, it.id, MasterKind.PRICE_LIST, it.name, it.code, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }
            }
            if (needModes) {
                val list = BusinessMasterDefaults.defaultPaymentModes(uid, cid, cashAccId, bankAccId)
                db.masterDao().upsertPaymentModes(list.map { it.toEntity() })
                list.forEach { queueMasterSync(uid, cid, it.id, MasterKind.PAYMENT_MODE, it.name, it.modeType.name, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }
            }
            if (needSeries) {
                val list = BusinessMasterDefaults.defaultVoucherSeries(uid, cid)
                db.masterDao().upsertVoucherSeriesList(list.map { it.toEntity() })
                list.forEach { queueMasterSync(uid, cid, it.id, MasterKind.VOUCHER_SERIES, it.name, it.prefix, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }
            }
            if (needRegions) {
                val list = BusinessMasterDefaults.defaultRegions(uid, cid, company.country, company.currencyCode)
                db.masterDao().upsertRegionalLocations(list.map { it.toEntity() })
                list.forEach { queueMasterSync(uid, cid, it.id, MasterKind.REGIONAL_LOCATION, "${it.countryName} - ${it.stateName}".trim(' ', '-'), it.stateCode.ifBlank { it.countryCode }, it.active, it.updatedAtEpochMs, json.encodeToString(it)) }
            }
        }
    }

    suspend fun updateCompany(company: Company): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, company.id), Permission.MANAGE_COMPANY)
        val updated = company.copy(userId = uid, updatedAtEpochMs = System.currentTimeMillis())
        db.withTransaction {
            db.companyDao().upsert(updated.toEntity())
            queueSync(uid, updated.id, FirestoreCollections.COMPANIES, updated.id, "UPSERT", json.encodeToString(updated))
            recordAudit(uid, updated.id, actorDisplayName(), "UPDATE_COMPANY", "Company", updated.id, "Updated ${updated.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    // --- Accounts, Parties, Warehouses, Items ---

    suspend fun saveAccount(account: Account): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, account.companyId), Permission.MANAGE_ACCOUNTS)
        require(account.code.isNotBlank() && account.name.isNotBlank()) { "Account code and name are required." }
        val existingDup = db.accountDao().getAccounts(uid, account.companyId)
            .any { it.id != account.id && it.code.equals(account.code.trim(), ignoreCase = true) }
        require(!existingDup) { "Account code '${account.code}' already exists." }
        val entity = account.copy(
            id = account.id.ifBlank { nextId("acc") },
            userId = uid,
            code = account.code.trim(),
            name = account.name.trim(),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        db.withTransaction {
            db.accountDao().upsert(entity.toEntity())
            queueSync(uid, entity.companyId, FirestoreCollections.ACCOUNTS, entity.id, "UPSERT", json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_ACCOUNT", "Account", entity.id, "Saved ${entity.code} ${entity.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteAccount(account: Account): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, account.companyId), Permission.MANAGE_ACCOUNTS)
        require(!account.systemAccount) { "System accounts cannot be deleted." }
        val used = db.ledgerDao().getJournalLines(uid, account.companyId).any { it.accountId == account.id } ||
            db.voucherDao().getVouchers(uid, account.companyId).any { it.accountId == account.id || it.targetAccountId == account.id } ||
            db.masterDao().getPaymentModes(uid, account.companyId).any { it.linkedAccountId == account.id }
        require(!used) { "Account has linked vouchers, ledger lines, or payment modes; mark it inactive instead." }
        db.withTransaction {
            db.accountDao().deleteById(account.id, uid)
            queueSync(uid, account.companyId, FirestoreCollections.ACCOUNTS, account.id, "DELETE", "")
            recordAudit(uid, account.companyId, actorDisplayName(), "DELETE_ACCOUNT", "Account", account.id, "Deleted ${account.code} ${account.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun saveParty(party: Party): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, party.companyId), Permission.MANAGE_PARTIES)
        require(party.name.isNotBlank()) { "Party name is required." }
        val normalizedPhone = if (party.phoneE164.isNotBlank()) {
            PhoneNumberHelper.normalizeToE164(party.phoneE164)
                ?: throw IllegalArgumentException("Invalid mobile number. Use E.164 or local PK format (e.g. 03001234567).")
        } else ""
        val normalizedWa = if (party.whatsappE164.isNotBlank()) {
            PhoneNumberHelper.normalizeToE164(party.whatsappE164)
                ?: throw IllegalArgumentException("Invalid WhatsApp number. Use E.164 or local PK format.")
        } else normalizedPhone
        val entity = party.copy(
            id = party.id.ifBlank { nextId("pty") },
            userId = uid,
            name = party.name.trim(),
            phoneE164 = normalizedPhone,
            whatsappE164 = normalizedWa,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        db.withTransaction {
            db.partyDao().upsert(entity.toEntity())
            queueSync(uid, entity.companyId, FirestoreCollections.PARTIES, entity.id, "UPSERT", json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_PARTY", "Party", entity.id, "Saved ${entity.type.label} ${entity.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteParty(party: Party): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, party.companyId), Permission.MANAGE_PARTIES)
        val hasVouchers = db.voucherDao().getVouchers(uid, party.companyId).any { it.partyId == party.id }
        val hasLedger = db.ledgerDao().getJournalLines(uid, party.companyId).any { it.partyId == party.id }
        require(!hasVouchers && !hasLedger) {
            "Party has linked vouchers or ledger entries and cannot be deleted. Mark as Inactive instead."
        }
        db.withTransaction {
            db.partyDao().deleteById(party.id, uid)
            queueSync(uid, party.companyId, FirestoreCollections.PARTIES, party.id, "DELETE", "")
            recordAudit(uid, party.companyId, actorDisplayName(), "DELETE_PARTY", "Party", party.id, "Deleted party ${party.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun saveWarehouse(warehouse: Warehouse): Result<Unit> = runSafely {
        val uid = requireUid()
        val plan = requirePlan()
        RolePermissions.requirePermission(resolveUserRole(uid, warehouse.companyId), Permission.MANAGE_INVENTORY)
        require(warehouse.name.isNotBlank() && warehouse.code.isNotBlank()) { "Warehouse name and code are required." }
        val existingWarehouses = db.warehouseDao().getWarehouses(uid, warehouse.companyId)
        if (warehouse.id.isBlank() && plan.maxWarehouses >= 0 && existingWarehouses.count { !it.archived } >= plan.maxWarehouses) {
            throw IllegalStateException("Your ${plan.name} plan allows up to ${plan.maxWarehouses} warehouse(s). Upgrade via MAXBOOK Admin.")
        }
        val dup = existingWarehouses
            .any { it.id != warehouse.id && (it.name.equals(warehouse.name.trim(), true) || it.code.equals(warehouse.code.trim(), true)) }
        require(!dup) { "Warehouse with same name or code already exists." }
        val entity = warehouse.copy(
            id = warehouse.id.ifBlank { nextId("wh") },
            userId = uid,
            name = warehouse.name.trim(),
            code = warehouse.code.trim().uppercase(),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        db.withTransaction {
            if (entity.defaultWarehouse) {
                val others = db.warehouseDao().getWarehouses(uid, entity.companyId)
                    .filter { it.id != entity.id && it.defaultWarehouse }
                    .map { it.copy(defaultWarehouse = false, updatedAtEpochMs = System.currentTimeMillis()) }
                if (others.isNotEmpty()) {
                    db.warehouseDao().upsertAll(others)
                    others.forEach { queueSync(uid, entity.companyId, FirestoreCollections.WAREHOUSES, it.id, "UPSERT", json.encodeToString(it.toDomain())) }
                }
            }
            db.warehouseDao().upsert(entity.toEntity())
            queueSync(uid, entity.companyId, FirestoreCollections.WAREHOUSES, entity.id, "UPSERT", json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_WAREHOUSE", "Warehouse", entity.id, "Saved warehouse ${entity.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteWarehouse(warehouse: Warehouse): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, warehouse.companyId), Permission.MANAGE_INVENTORY)
        require(!warehouse.defaultWarehouse) { "Default warehouse cannot be deleted." }
        val used = db.ledgerDao().getStockMovements(uid, warehouse.companyId).any { it.warehouseId == warehouse.id } ||
            db.voucherDao().getVouchers(uid, warehouse.companyId).any { it.warehouseId == warehouse.id || it.targetWarehouseId == warehouse.id } ||
            db.itemDao().getItems(uid, warehouse.companyId).any { it.defaultWarehouseId == warehouse.id } ||
            db.posDao().getRegisters(uid, warehouse.companyId).any { it.warehouseId == warehouse.id }
        require(!used) { "Warehouse is referenced by items, stock movements, vouchers, or POS registers; deactivate it instead." }
        db.withTransaction {
            db.warehouseDao().deleteById(warehouse.id, uid)
            queueSync(uid, warehouse.companyId, FirestoreCollections.WAREHOUSES, warehouse.id, "DELETE", "")
            recordAudit(uid, warehouse.companyId, actorDisplayName(), "DELETE_WAREHOUSE", "Warehouse", warehouse.id, "Deleted warehouse ${warehouse.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun saveItem(item: Item): Result<Unit> = runSafely {
        val uid = requireUid()
        val plan = requirePlan()
        RolePermissions.requirePermission(resolveUserRole(uid, item.companyId), Permission.MANAGE_INVENTORY)
        require(item.name.isNotBlank()) { "Item name is required." }
        val existingItems = db.itemDao().getItems(uid, item.companyId)
        if (item.id.isBlank() && plan.maxItems >= 0 && existingItems.count { !it.archived } >= plan.maxItems) {
            throw IllegalStateException("Your ${plan.name} plan allows up to ${plan.maxItems} inventory item(s). Upgrade via MAXBOOK Admin.")
        }
        val resolvedSku = item.sku.trim().ifBlank {
            SkuGenerator.generateSku(
                name = item.name,
                category = item.category,
                brand = item.brandName,
                existingSkus = existingItems.filter { it.id != item.id }.map { it.sku },
                isService = item.itemType == ItemType.SERVICE
            )
        }
        val dupSku = existingItems.any { it.id != item.id && it.sku.equals(resolvedSku, true) }
        require(!dupSku) { "Item SKU '$resolvedSku' already exists." }
        if (item.itemCode.isNotBlank()) {
            val dupCode = existingItems.any { it.id != item.id && it.itemCode.equals(item.itemCode.trim(), true) }
            require(!dupCode) { "Item Code '${item.itemCode}' already exists." }
        }
        val entity = item.copy(
            id = item.id.ifBlank { nextId("itm") },
            userId = uid,
            name = item.name.trim(),
            sku = resolvedSku,
            itemCode = item.itemCode.trim(),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        db.withTransaction {
            db.itemDao().upsert(entity.toEntity())
            queueSync(uid, entity.companyId, FirestoreCollections.ITEMS, entity.id, "UPSERT", json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_ITEM", "Item", entity.id, "Saved ${entity.itemType.label} ${entity.sku} ${entity.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteItem(item: Item): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, item.companyId), Permission.MANAGE_INVENTORY)
        val used = db.voucherDao().getVoucherLines(uid, item.companyId).any { it.itemId == item.id } ||
            db.ledgerDao().getStockMovements(uid, item.companyId).any { it.itemId == item.id }
        require(!used) { "Item has transaction or stock history and cannot be deleted. Archive it instead." }
        db.withTransaction {
            db.itemDao().deleteById(item.id, uid)
            queueSync(uid, item.companyId, FirestoreCollections.ITEMS, item.id, "DELETE", "")
            recordAudit(uid, item.companyId, actorDisplayName(), "DELETE_ITEM", "Item", item.id, "Deleted item ${item.sku} ${item.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    // --- Business Hub Configuration Masters CRUD ---

    suspend fun savePartyGroup(group: PartyGroup): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, group.companyId), Permission.MANAGE_PARTIES)
        require(group.name.isNotBlank()) { "Party group name is required." }
        val dup = db.masterDao().getPartyGroups(uid, group.companyId).any { it.id != group.id && it.name.equals(group.name.trim(), true) }
        require(!dup) { "Party group '${group.name}' already exists." }
        val entity = group.copy(id = group.id.ifBlank { nextId("pg") }, userId = uid, name = group.name.trim(), updatedAtEpochMs = System.currentTimeMillis())
        db.withTransaction {
            db.masterDao().upsertPartyGroup(entity.toEntity())
            queueMasterSync(uid, entity.companyId, entity.id, MasterKind.PARTY_GROUP, entity.name, "", entity.active, entity.updatedAtEpochMs, json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_PARTY_GROUP", "PartyGroup", entity.id, "Saved party group ${entity.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deletePartyGroup(group: PartyGroup): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, group.companyId), Permission.MANAGE_PARTIES)
        val refs = db.partyDao().getParties(uid, group.companyId).count { it.groupId == group.id }
        require(refs == 0) { "Party group is assigned to $refs party record(s). Reassign or mark inactive instead." }
        db.withTransaction {
            db.masterDao().deletePartyGroup(group.id, uid)
            queueSync(uid, group.companyId, FirestoreCollections.BUSINESS_MASTERS, group.id, "DELETE", "")
            recordAudit(uid, group.companyId, actorDisplayName(), "DELETE_PARTY_GROUP", "PartyGroup", group.id, "Deleted party group ${group.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun saveItemCategory(cat: ItemCategory): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, cat.companyId), Permission.MANAGE_INVENTORY)
        require(cat.name.isNotBlank()) { "Category name is required." }
        val dup = db.masterDao().getItemCategories(uid, cat.companyId).any { it.id != cat.id && it.name.equals(cat.name.trim(), true) && it.parentCategoryId == cat.parentCategoryId }
        require(!dup) { "Category '${cat.name}' already exists under this parent." }
        val entity = cat.copy(id = cat.id.ifBlank { nextId("cat") }, userId = uid, name = cat.name.trim(), updatedAtEpochMs = System.currentTimeMillis())
        db.withTransaction {
            db.masterDao().upsertItemCategory(entity.toEntity())
            queueMasterSync(uid, entity.companyId, entity.id, MasterKind.ITEM_CATEGORY, entity.name, "", entity.active, entity.updatedAtEpochMs, json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_CATEGORY", "ItemCategory", entity.id, "Saved category ${entity.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteItemCategory(cat: ItemCategory): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, cat.companyId), Permission.MANAGE_INVENTORY)
        val itemRefs = db.itemDao().getItems(uid, cat.companyId).count { it.category.equals(cat.name, true) || it.subcategory.equals(cat.name, true) }
        val childRefs = db.masterDao().getItemCategories(uid, cat.companyId).count { it.parentCategoryId == cat.id }
        require(itemRefs == 0 && childRefs == 0) { "Category is used by $itemRefs item(s) or $childRefs subcategory(ies)." }
        db.withTransaction {
            db.masterDao().deleteItemCategory(cat.id, uid)
            queueSync(uid, cat.companyId, FirestoreCollections.BUSINESS_MASTERS, cat.id, "DELETE", "")
            recordAudit(uid, cat.companyId, actorDisplayName(), "DELETE_CATEGORY", "ItemCategory", cat.id, "Deleted category ${cat.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun saveUnitOfMeasure(unit: UnitOfMeasure): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, unit.companyId), Permission.MANAGE_INVENTORY)
        require(unit.name.isNotBlank() && unit.symbol.isNotBlank()) { "Unit name and short symbol are required." }
        val dup = db.masterDao().getUnits(uid, unit.companyId).any { it.id != unit.id && (it.symbol.equals(unit.symbol.trim(), true) || it.name.equals(unit.name.trim(), true)) }
        require(!dup) { "Unit '${unit.name} (${unit.symbol})' already exists." }
        val entity = unit.copy(id = unit.id.ifBlank { nextId("uom") }, userId = uid, name = unit.name.trim(), symbol = unit.symbol.trim().uppercase(), updatedAtEpochMs = System.currentTimeMillis())
        db.withTransaction {
            db.masterDao().upsertUnit(entity.toEntity())
            queueMasterSync(uid, entity.companyId, entity.id, MasterKind.UNIT, entity.name, entity.symbol, entity.active, entity.updatedAtEpochMs, json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_UNIT", "UnitOfMeasure", entity.id, "Saved unit ${entity.name} (${entity.symbol})")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteUnitOfMeasure(unit: UnitOfMeasure): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, unit.companyId), Permission.MANAGE_INVENTORY)
        val itemRefs = db.itemDao().getItems(uid, unit.companyId).count { it.unit.equals(unit.symbol, true) || it.unit.equals(unit.name, true) }
        val childRefs = db.masterDao().getUnits(uid, unit.companyId).count { it.baseUnitId == unit.id }
        require(itemRefs == 0 && childRefs == 0) { "Unit is assigned to $itemRefs item(s) or $childRefs derived unit(s)." }
        db.withTransaction {
            db.masterDao().deleteUnit(unit.id, uid)
            queueSync(uid, unit.companyId, FirestoreCollections.BUSINESS_MASTERS, unit.id, "DELETE", "")
            recordAudit(uid, unit.companyId, actorDisplayName(), "DELETE_UNIT", "UnitOfMeasure", unit.id, "Deleted unit ${unit.symbol}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun saveBrand(brand: Brand): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, brand.companyId), Permission.MANAGE_INVENTORY)
        require(brand.name.isNotBlank()) { "Brand name is required." }
        val dup = db.masterDao().getBrands(uid, brand.companyId).any { it.id != brand.id && it.name.equals(brand.name.trim(), true) }
        require(!dup) { "Brand '${brand.name}' already exists." }
        val entity = brand.copy(id = brand.id.ifBlank { nextId("brd") }, userId = uid, name = brand.name.trim(), updatedAtEpochMs = System.currentTimeMillis())
        db.withTransaction {
            db.masterDao().upsertBrand(entity.toEntity())
            queueMasterSync(uid, entity.companyId, entity.id, MasterKind.BRAND, entity.name, "", entity.active, entity.updatedAtEpochMs, json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_BRAND", "Brand", entity.id, "Saved brand ${entity.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteBrand(brand: Brand): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, brand.companyId), Permission.MANAGE_INVENTORY)
        val refs = db.itemDao().getItems(uid, brand.companyId).count { it.brandId == brand.id || it.brandName.equals(brand.name, true) }
        require(refs == 0) { "Brand is used by $refs item(s)." }
        db.withTransaction {
            db.masterDao().deleteBrand(brand.id, uid)
            queueSync(uid, brand.companyId, FirestoreCollections.BUSINESS_MASTERS, brand.id, "DELETE", "")
            recordAudit(uid, brand.companyId, actorDisplayName(), "DELETE_BRAND", "Brand", brand.id, "Deleted brand ${brand.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun saveTaxRate(taxRate: TaxRate): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, taxRate.companyId), Permission.MANAGE_INVENTORY)
        require(taxRate.name.isNotBlank()) { "Tax name is required." }
        val pct = Money.parse(taxRate.ratePercent)
        require(pct >= BigDecimal.ZERO && pct <= BigDecimal(100)) { "Tax rate must be between 0% and 100%." }
        val dup = db.masterDao().getTaxRates(uid, taxRate.companyId).any { it.id != taxRate.id && (it.name.equals(taxRate.name.trim(), true) || (taxRate.code.isNotBlank() && it.code.equals(taxRate.code.trim(), true))) }
        require(!dup) { "Tax rate '${taxRate.name}' or code '${taxRate.code}' already exists." }
        val entity = taxRate.copy(id = taxRate.id.ifBlank { nextId("tax") }, userId = uid, name = taxRate.name.trim(), code = taxRate.code.trim().uppercase(), ratePercent = Money.toCanonical(pct), updatedAtEpochMs = System.currentTimeMillis())
        db.withTransaction {
            db.masterDao().upsertTaxRate(entity.toEntity())
            queueMasterSync(uid, entity.companyId, entity.id, MasterKind.TAX_RATE, entity.name, entity.code, entity.active, entity.updatedAtEpochMs, json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_TAX_RATE", "TaxRate", entity.id, "Saved tax ${entity.name} (${entity.ratePercent}%)")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteTaxRate(taxRate: TaxRate): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, taxRate.companyId), Permission.MANAGE_INVENTORY)
        val targetRate = Money.parse(taxRate.ratePercent)
        val refs = if (targetRate > BigDecimal.ZERO) {
            db.itemDao().getItems(uid, taxRate.companyId).count { Money.parse(it.taxRatePercent).compareTo(targetRate) == 0 }
        } else 0
        require(refs == 0) { "Tax rate is used by $refs item(s)." }
        db.withTransaction {
            db.masterDao().deleteTaxRate(taxRate.id, uid)
            queueSync(uid, taxRate.companyId, FirestoreCollections.BUSINESS_MASTERS, taxRate.id, "DELETE", "")
            recordAudit(uid, taxRate.companyId, actorDisplayName(), "DELETE_TAX_RATE", "TaxRate", taxRate.id, "Deleted tax ${taxRate.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun savePriceList(priceList: PriceList): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, priceList.companyId), Permission.MANAGE_INVENTORY)
        require(priceList.name.isNotBlank() && priceList.code.isNotBlank()) { "Price list name and code are required." }
        val dup = db.masterDao().getPriceLists(uid, priceList.companyId).any { it.id != priceList.id && (it.name.equals(priceList.name.trim(), true) || it.code.equals(priceList.code.trim(), true)) }
        require(!dup) { "Price list '${priceList.name}' already exists." }
        val entity = priceList.copy(id = priceList.id.ifBlank { nextId("pl") }, userId = uid, name = priceList.name.trim(), code = priceList.code.trim().uppercase(), updatedAtEpochMs = System.currentTimeMillis())
        db.withTransaction {
            db.masterDao().upsertPriceList(entity.toEntity())
            queueMasterSync(uid, entity.companyId, entity.id, MasterKind.PRICE_LIST, entity.name, entity.code, entity.active, entity.updatedAtEpochMs, json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_PRICE_LIST", "PriceList", entity.id, "Saved price list ${entity.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deletePriceList(priceList: PriceList): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, priceList.companyId), Permission.MANAGE_INVENTORY)
        val refs = db.voucherDao().getVouchers(uid, priceList.companyId).count { it.priceListId == priceList.id }
        require(refs == 0) { "Price list is linked to $refs voucher(s); mark inactive instead." }
        db.withTransaction {
            db.masterDao().deletePriceList(priceList.id, uid)
            queueSync(uid, priceList.companyId, FirestoreCollections.BUSINESS_MASTERS, priceList.id, "DELETE", "")
            recordAudit(uid, priceList.companyId, actorDisplayName(), "DELETE_PRICE_LIST", "PriceList", priceList.id, "Deleted price list ${priceList.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun savePaymentMode(mode: PaymentMode): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, mode.companyId), Permission.MANAGE_ACCOUNTS)
        require(mode.name.isNotBlank()) { "Payment mode name is required." }
        val dup = db.masterDao().getPaymentModes(uid, mode.companyId).any { it.id != mode.id && it.name.equals(mode.name.trim(), true) }
        require(!dup) { "Payment mode '${mode.name}' already exists." }
        val entity = mode.copy(id = mode.id.ifBlank { nextId("pm") }, userId = uid, name = mode.name.trim(), updatedAtEpochMs = System.currentTimeMillis())
        db.withTransaction {
            db.masterDao().upsertPaymentMode(entity.toEntity())
            queueMasterSync(uid, entity.companyId, entity.id, MasterKind.PAYMENT_MODE, entity.name, entity.modeType.name, entity.active, entity.updatedAtEpochMs, json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_PAYMENT_MODE", "PaymentMode", entity.id, "Saved payment mode ${entity.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deletePaymentMode(mode: PaymentMode): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, mode.companyId), Permission.MANAGE_ACCOUNTS)
        val refs = db.voucherDao().getVouchers(uid, mode.companyId).count { it.paymentModeId == mode.id }
        require(refs == 0) { "Payment mode is referenced by $refs voucher(s); mark inactive instead." }
        db.withTransaction {
            db.masterDao().deletePaymentMode(mode.id, uid)
            queueSync(uid, mode.companyId, FirestoreCollections.BUSINESS_MASTERS, mode.id, "DELETE", "")
            recordAudit(uid, mode.companyId, actorDisplayName(), "DELETE_PAYMENT_MODE", "PaymentMode", mode.id, "Deleted payment mode ${mode.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun saveVoucherSeries(series: VoucherSeries): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, series.companyId), Permission.MANAGE_ACCOUNTS)
        require(series.name.isNotBlank() && series.prefix.isNotBlank()) { "Series name and prefix are required." }
        require(series.nextNumber >= 1 && series.paddingLength in 1..10) { "Next number must be >= 1 and padding between 1 and 10." }
        val dup = db.masterDao().getVoucherSeries(uid, series.companyId).any {
            it.id != series.id && it.name.equals(series.name.trim(), true) && it.voucherType == series.voucherType.name
        }
        require(!dup) { "Voucher series '${series.name}' already exists for ${series.voucherType.label}." }
        val entity = series.copy(id = series.id.ifBlank { nextId("vs") }, userId = uid, name = series.name.trim(), prefix = series.prefix.trim(), updatedAtEpochMs = System.currentTimeMillis())
        db.withTransaction {
            if (entity.active) {
                val others = db.masterDao().getVoucherSeries(uid, entity.companyId)
                    .filter { it.id != entity.id && it.voucherType == entity.voucherType.name && it.active }
                    .map { it.copy(active = false, updatedAtEpochMs = System.currentTimeMillis()) }
                if (others.isNotEmpty()) {
                    db.masterDao().upsertVoucherSeriesList(others)
                    others.forEach {
                        val d = it.toDomain()
                        queueMasterSync(uid, d.companyId, d.id, MasterKind.VOUCHER_SERIES, d.name, d.prefix, d.active, d.updatedAtEpochMs, json.encodeToString(d))
                    }
                }
            }
            db.masterDao().upsertVoucherSeries(entity.toEntity())
            queueMasterSync(uid, entity.companyId, entity.id, MasterKind.VOUCHER_SERIES, entity.name, entity.prefix, entity.active, entity.updatedAtEpochMs, json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_VOUCHER_SERIES", "VoucherSeries", entity.id, "Saved series ${entity.name} (${entity.prefix})")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteVoucherSeries(series: VoucherSeries): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, series.companyId), Permission.MANAGE_ACCOUNTS)
        val used = db.voucherDao().getVouchers(uid, series.companyId).count {
            it.voucherType == series.voucherType.name && it.voucherNumber.startsWith(series.prefix, ignoreCase = true)
        }
        require(used == 0) { "Voucher series has generated $used voucher(s); mark inactive instead." }
        db.withTransaction {
            db.masterDao().deleteVoucherSeries(series.id, uid)
            queueSync(uid, series.companyId, FirestoreCollections.BUSINESS_MASTERS, series.id, "DELETE", "")
            recordAudit(uid, series.companyId, actorDisplayName(), "DELETE_VOUCHER_SERIES", "VoucherSeries", series.id, "Deleted series ${series.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun saveRegionalLocation(location: RegionalLocation): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, location.companyId), Permission.MANAGE_PARTIES)
        require(location.countryName.isNotBlank()) { "Country name is required." }
        val dup = db.masterDao().getRegionalLocations(uid, location.companyId).any {
            it.id != location.id && it.countryName.equals(location.countryName.trim(), true) && it.stateName.equals(location.stateName.trim(), true)
        }
        require(!dup) { "Location '${location.countryName} / ${location.stateName}' already exists." }
        val entity = location.copy(
            id = location.id.ifBlank { nextId("regl") },
            userId = uid,
            countryName = location.countryName.trim(),
            countryCode = location.countryCode.trim().uppercase(),
            stateName = location.stateName.trim(),
            stateCode = location.stateCode.trim().uppercase(),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        val displayTitle = listOf(entity.countryName, entity.stateName).filter { it.isNotBlank() }.joinToString(" - ")
        db.withTransaction {
            db.masterDao().upsertRegionalLocation(entity.toEntity())
            queueMasterSync(uid, entity.companyId, entity.id, MasterKind.REGIONAL_LOCATION, displayTitle, entity.stateCode.ifBlank { entity.countryCode }, entity.active, entity.updatedAtEpochMs, json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_REGION", "RegionalLocation", entity.id, "Saved location $displayTitle")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteRegionalLocation(location: RegionalLocation): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, location.companyId), Permission.MANAGE_PARTIES)
        val partyRefs = db.partyDao().getParties(uid, location.companyId).count {
            (it.country.equals(location.countryName, true) && (location.stateName.isBlank() || it.state.equals(location.stateName, true)))
        }
        require(partyRefs == 0) { "Location is used by $partyRefs party address(es); mark inactive instead." }
        db.withTransaction {
            db.masterDao().deleteRegionalLocation(location.id, uid)
            queueSync(uid, location.companyId, FirestoreCollections.BUSINESS_MASTERS, location.id, "DELETE", "")
            recordAudit(uid, location.companyId, actorDisplayName(), "DELETE_REGION", "RegionalLocation", location.id, "Deleted region ${location.countryName} ${location.stateName}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    // --- Vouchers & Double-Entry Posting ---

    suspend fun saveVoucher(
        voucher: Voucher,
        lines: List<VoucherLine>,
        paymentSplits: List<PosPaymentSplit> = emptyList()
    ): Result<Voucher> = runSafely {
        val uid = requireUid()
        val plan = requirePlan()
        val role = resolveUserRole(uid, voucher.companyId)
        val isNew = voucher.id.isBlank()
        RolePermissions.requirePermission(role, if (isNew) Permission.CREATE_VOUCHER else Permission.EDIT_VOUCHER)
        if (isNew && plan.maxMonthlyVouchers >= 0) {
            val monthPrefix = voucher.dateIso.take(7).ifBlank { todayIso().take(7) }
            val monthCount = db.voucherDao().getVouchers(uid, voucher.companyId)
                .count { it.dateIso.startsWith(monthPrefix) }
            if (monthCount >= plan.maxMonthlyVouchers) {
                throw IllegalStateException("Monthly limit of ${plan.maxMonthlyVouchers} voucher(s) reached on ${plan.name} plan. Upgrade via MAXBOOK Admin.")
            }
        }

        val existing = if (!isNew) db.voucherDao().getVoucherById(voucher.id, uid)?.toDomain() else null
        if (existing != null && existing.status == VoucherStatus.REVERSED) {
            throw IllegalStateException("Reversed vouchers are permanently locked.")
        }
        if (existing != null && existing.status == VoucherStatus.POSTED && voucher.status != VoucherStatus.CANCELLED) {
            throw IllegalStateException("Posted vouchers cannot be silently edited; reverse and create a new voucher.")
        }
        val erpCfg = getCompanyErpConfigInternal(uid, voucher.companyId)
        if (voucher.status == VoucherStatus.POSTED && ErpAnalyticsEngine.isDateLocked(voucher.dateIso, erpCfg.lockedThroughDateIso)) {
            throw IllegalStateException("Accounting period is locked through ${erpCfg.lockedThroughDateIso}. Reopen the period in Finance+ to post dated ${voucher.dateIso}.")
        }

        val vId = voucher.id.ifBlank { nextId("vch") }
        val activeSeries = if (voucher.voucherNumber.isBlank()) {
            db.masterDao().getVoucherSeries(uid, voucher.companyId)
                .map { it.toDomain() }
                .firstOrNull { it.active && it.voucherType == voucher.voucherType }
        } else null

        val finalNumber = voucher.voucherNumber.ifBlank {
            if (activeSeries != null) {
                val padded = activeSeries.nextNumber.toString().padStart(activeSeries.paddingLength, '0')
                "${activeSeries.prefix}$padded${activeSeries.suffix}"
            } else {
                val count = db.voucherDao().getVouchers(uid, voucher.companyId)
                    .count { it.voucherType == voucher.voucherType.name } + 1
                "${voucher.voucherType.prefix}-${count.toString().padStart(4, '0')}"
            }
        }
        val normalizedVoucher = voucher.copy(
            id = vId,
            userId = uid,
            voucherNumber = finalNumber,
            createdByUid = voucher.createdByUid.ifBlank { uid },
            updatedAtEpochMs = System.currentTimeMillis()
        )
        val normalizedLines = lines.mapIndexed { idx, l ->
            l.copy(
                id = l.id.ifBlank { nextId("vl") },
                userId = uid,
                companyId = normalizedVoucher.companyId,
                voucherId = vId,
                lineIndex = idx
            )
        }

        val accounts = db.accountDao().getAccounts(uid, normalizedVoucher.companyId).map { it.toDomain() }
        val items = db.itemDao().getItems(uid, normalizedVoucher.companyId).map { it.toDomain() }
        val posting = AccountingEngine.buildPosting(normalizedVoucher, normalizedLines, accounts, items, paymentSplits)

        db.withTransaction {
            if (activeSeries != null) {
                val bumped = activeSeries.copy(
                    nextNumber = activeSeries.nextNumber + 1,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
                db.masterDao().upsertVoucherSeries(bumped.toEntity())
                queueMasterSync(uid, bumped.companyId, bumped.id, MasterKind.VOUCHER_SERIES, bumped.name, bumped.prefix, bumped.active, bumped.updatedAtEpochMs, json.encodeToString(bumped))
            }

            db.voucherDao().deleteLinesForVoucher(vId, uid)
            db.voucherDao().upsertVoucher(normalizedVoucher.toEntity())
            queueSync(uid, normalizedVoucher.companyId, FirestoreCollections.VOUCHERS, vId, "UPSERT", json.encodeToString(normalizedVoucher))

            if (normalizedLines.isNotEmpty()) {
                db.voucherDao().upsertLines(normalizedLines.map { it.toEntity() })
                normalizedLines.forEach {
                    queueSync(uid, normalizedVoucher.companyId, FirestoreCollections.VOUCHER_LINES, it.id, "UPSERT", json.encodeToString(it))
                }
            }

            if (posting.journalEntry != null) {
                db.ledgerDao().upsertJournalEntry(posting.journalEntry.toEntity())
                queueSync(uid, normalizedVoucher.companyId, FirestoreCollections.JOURNAL_ENTRIES, posting.journalEntry.id, "UPSERT", json.encodeToString(posting.journalEntry))
            }
            if (posting.journalLines.isNotEmpty()) {
                db.ledgerDao().upsertJournalLines(posting.journalLines.map { it.toEntity() })
                posting.journalLines.forEach {
                    queueSync(uid, normalizedVoucher.companyId, FirestoreCollections.JOURNAL_LINES, it.id, "UPSERT", json.encodeToString(it))
                }
            }
            if (posting.stockMovements.isNotEmpty()) {
                db.ledgerDao().upsertStockMovements(posting.stockMovements.map { it.toEntity() })
                posting.stockMovements.forEach {
                    queueSync(uid, normalizedVoucher.companyId, FirestoreCollections.STOCK_MOVEMENTS, it.id, "UPSERT", json.encodeToString(it))
                }
            }

            recordAudit(
                uid,
                normalizedVoucher.companyId,
                actorDisplayName(),
                "SAVE_VOUCHER",
                "Voucher",
                vId,
                "${normalizedVoucher.status.label} ${normalizedVoucher.voucherType.label} ${normalizedVoucher.voucherNumber} (${normalizedVoucher.totalAmount})"
            )
        }
        SyncWorker.enqueueImmediate(appContext, uid)
        normalizedVoucher
    }

    suspend fun reverseVoucher(voucherId: String): Result<Unit> = runSafely {
        val uid = requireUid()
        val v = db.voucherDao().getVoucherById(voucherId, uid)?.toDomain()
            ?: error("Voucher not found")
        RolePermissions.requirePermission(resolveUserRole(uid, v.companyId), Permission.REVERSE_VOUCHER)
        require(v.status == VoucherStatus.POSTED) { "Only POSTED vouchers can be reversed." }
        val erpCfg = getCompanyErpConfigInternal(uid, v.companyId)
        if (ErpAnalyticsEngine.isDateLocked(v.dateIso, erpCfg.lockedThroughDateIso)) {
            throw IllegalStateException("Cannot reverse a voucher inside locked period (through ${erpCfg.lockedThroughDateIso}).")
        }

        val origLines = db.ledgerDao().getJournalLinesForVoucher(voucherId, uid).map { it.toDomain() }
        val origMoves = db.ledgerDao().getStockMovementsForVoucher(voucherId, uid).map { it.toDomain() }
        val rev = AccountingEngine.buildReversal(v, origLines, origMoves, todayIso())
        val updatedVoucher = v.copy(status = VoucherStatus.REVERSED, updatedAtEpochMs = System.currentTimeMillis())

        db.withTransaction {
            db.voucherDao().upsertVoucher(updatedVoucher.toEntity())
            queueSync(uid, v.companyId, FirestoreCollections.VOUCHERS, v.id, "UPSERT", json.encodeToString(updatedVoucher))

            val origEntries = db.ledgerDao().getJournalEntries(uid, v.companyId).filter { it.voucherId == v.id && !it.reversed }
            origEntries.forEach { je ->
                val marked = je.copy(reversed = true)
                db.ledgerDao().upsertJournalEntry(marked)
                queueSync(uid, v.companyId, FirestoreCollections.JOURNAL_ENTRIES, marked.id, "UPSERT", json.encodeToString(marked.toDomain()))
            }

            if (rev.journalEntry != null) {
                db.ledgerDao().upsertJournalEntry(rev.journalEntry.toEntity())
                queueSync(uid, v.companyId, FirestoreCollections.JOURNAL_ENTRIES, rev.journalEntry.id, "UPSERT", json.encodeToString(rev.journalEntry))
            }
            if (rev.journalLines.isNotEmpty()) {
                db.ledgerDao().upsertJournalLines(rev.journalLines.map { it.toEntity() })
                rev.journalLines.forEach {
                    queueSync(uid, v.companyId, FirestoreCollections.JOURNAL_LINES, it.id, "UPSERT", json.encodeToString(it))
                }
            }
            if (rev.stockMovements.isNotEmpty()) {
                db.ledgerDao().upsertStockMovements(rev.stockMovements.map { it.toEntity() })
                rev.stockMovements.forEach {
                    queueSync(uid, v.companyId, FirestoreCollections.STOCK_MOVEMENTS, it.id, "UPSERT", json.encodeToString(it))
                }
            }
            recordAudit(uid, v.companyId, actorDisplayName(), "REVERSE_VOUCHER", "Voucher", v.id, "Reversed ${v.voucherNumber}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteDraftVoucher(voucherId: String): Result<Unit> = runSafely {
        val uid = requireUid()
        val v = db.voucherDao().getVoucherById(voucherId, uid)?.toDomain() ?: error("Voucher not found")
        RolePermissions.requirePermission(resolveUserRole(uid, v.companyId), Permission.DELETE_VOUCHER)
        require(v.status == VoucherStatus.DRAFT) { "Only DRAFT vouchers can be deleted; reverse posted vouchers instead." }
        val lines = db.voucherDao().getLinesForVoucher(voucherId, uid)
        db.withTransaction {
            db.voucherDao().deleteLinesForVoucher(voucherId, uid)
            db.voucherDao().deleteVoucher(voucherId, uid)
            lines.forEach { queueSync(uid, v.companyId, FirestoreCollections.VOUCHER_LINES, it.id, "DELETE", "") }
            queueSync(uid, v.companyId, FirestoreCollections.VOUCHERS, v.id, "DELETE", "")
            recordAudit(uid, v.companyId, actorDisplayName(), "DELETE_DRAFT", "Voucher", v.id, "Deleted draft ${v.voucherNumber}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    // --- POS Terminal & Shift Lifecycle ---

    suspend fun savePosRegister(register: PosRegister): Result<Unit> = runSafely {
        val uid = requireUid()
        val plan = requirePlan()
        require(plan.posEnabled) { "POS Registers require the Pro or Max plan. Ask MAXBOOK Admin to upgrade." }
        RolePermissions.requirePermission(resolveUserRole(uid, register.companyId), Permission.MANAGE_REGISTERS)
        val existingRegs = db.posDao().getRegisters(uid, register.companyId)
        if (register.id.isBlank() && plan.maxPosRegisters >= 0 && existingRegs.count { it.active } >= plan.maxPosRegisters) {
            throw IllegalStateException("Your ${plan.name} plan allows up to ${plan.maxPosRegisters} POS register(s).")
        }
        val entity = register.copy(
            id = register.id.ifBlank { nextId("reg") },
            userId = uid,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        db.withTransaction {
            db.posDao().upsertRegister(entity.toEntity())
            queueSync(uid, entity.companyId, FirestoreCollections.POS_REGISTERS, entity.id, "UPSERT", json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_REGISTER", "PosRegister", entity.id, "Saved POS register ${entity.name}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun openPosShift(companyId: String, registerId: String, openingFloat: String): Result<PosShift> = runSafely {
        val uid = requireUid()
        require(requirePlan().posEnabled) { "POS Terminal requires the Pro or Max plan." }
        RolePermissions.requirePermission(resolveUserRole(uid, companyId), Permission.USE_POS)
        val existingOpen = db.posDao().getShifts(uid, companyId).any {
            it.registerId == registerId && it.status == PosShiftStatus.OPEN.name
        }
        require(!existingOpen) { "An open shift already exists for this register." }

        val floatAmt = Money.toCanonical(Money.parse(openingFloat))
        val shift = PosShift(
            id = nextId("shf"),
            userId = uid,
            companyId = companyId,
            registerId = registerId,
            cashierUid = uid,
            cashierName = actorDisplayName(),
            status = PosShiftStatus.OPEN,
            openedAtEpochMs = System.currentTimeMillis(),
            openingFloat = floatAmt,
            expectedCash = floatAmt
        )
        db.withTransaction {
            db.posDao().upsertShift(shift.toEntity())
            queueSync(uid, companyId, FirestoreCollections.POS_SHIFTS, shift.id, "UPSERT", json.encodeToString(shift))
            recordAudit(uid, companyId, actorDisplayName(), "OPEN_SHIFT", "PosShift", shift.id, "Opened shift with float $floatAmt")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
        shift
    }

    suspend fun closePosShift(shiftId: String, actualCashCounted: String, notes: String): Result<PosShift> = runSafely {
        val uid = requireUid()
        val existing = db.posDao().getShiftById(shiftId, uid)?.toDomain() ?: error("Shift not found")
        RolePermissions.requirePermission(resolveUserRole(uid, existing.companyId), Permission.USE_POS)
        require(existing.status == PosShiftStatus.OPEN) { "Shift is already closed." }

        val expected = Money.parse(existing.expectedCash)
        val counted = Money.parse(actualCashCounted)
        val variance = Money.scale(counted.subtract(expected))
        val closed = existing.copy(
            status = PosShiftStatus.CLOSED,
            closedAtEpochMs = System.currentTimeMillis(),
            actualCashCounted = Money.toCanonical(counted),
            cashVariance = Money.toCanonical(variance),
            notes = notes,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        db.withTransaction {
            db.posDao().upsertShift(closed.toEntity())
            queueSync(uid, closed.companyId, FirestoreCollections.POS_SHIFTS, closed.id, "UPSERT", json.encodeToString(closed))
            recordAudit(uid, closed.companyId, actorDisplayName(), "CLOSE_SHIFT", "PosShift", closed.id, "Closed shift; variance=${closed.cashVariance}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
        closed
    }

    suspend fun recordRegisterCashMovement(
        companyId: String,
        registerId: String,
        shiftId: String,
        type: RegisterCashMovementType,
        amount: String,
        reason: String
    ): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, companyId), Permission.MANAGE_REGISTERS)
        val shift = db.posDao().getShiftById(shiftId, uid)?.toDomain() ?: error("Open shift required")
        require(shift.status == PosShiftStatus.OPEN) { "Shift is closed." }
        val amt = Money.parse(amount)
        require(amt > BigDecimal.ZERO) { "Amount must be greater than zero." }

        val move = RegisterCashMovement(
            id = nextId("rcm"),
            userId = uid,
            companyId = companyId,
            registerId = registerId,
            shiftId = shiftId,
            movementType = type,
            amount = Money.toCanonical(amt),
            reason = reason.ifBlank { type.label },
            createdByName = actorDisplayName()
        )
        val newCashIn = if (type == RegisterCashMovementType.CASH_IN) Money.parse(shift.cashInTotal).add(amt) else Money.parse(shift.cashInTotal)
        val newCashOut = if (type == RegisterCashMovementType.CASH_OUT) Money.parse(shift.cashOutTotal).add(amt) else Money.parse(shift.cashOutTotal)
        val newExpected = recalculateExpectedCash(shift, newCashIn = newCashIn, newCashOut = newCashOut)
        val updatedShift = shift.copy(
            cashInTotal = Money.toCanonical(newCashIn),
            cashOutTotal = Money.toCanonical(newCashOut),
            expectedCash = Money.toCanonical(newExpected),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        db.withTransaction {
            db.posDao().upsertCashMovement(move.toEntity())
            queueSync(uid, companyId, FirestoreCollections.REGISTER_CASH_MOVEMENTS, move.id, "UPSERT", json.encodeToString(move))
            db.posDao().upsertShift(updatedShift.toEntity())
            queueSync(uid, companyId, FirestoreCollections.POS_SHIFTS, updatedShift.id, "UPSERT", json.encodeToString(updatedShift))
            recordAudit(uid, companyId, actorDisplayName(), type.name, "RegisterCashMovement", move.id, "${type.label} ${move.amount}: ${move.reason}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun completePosSale(
        companyId: String,
        register: PosRegister,
        shift: PosShift?,
        partyId: String,
        cartItems: List<SuspendedCartItem>,
        invoiceDiscount: BigDecimal,
        paymentSplits: List<PosPaymentSplit>,
        tenderedTotal: BigDecimal,
        notes: String
    ): Result<Voucher> = runSafely {
        val uid = requireUid()
        require(requirePlan().posEnabled) { "POS Checkout requires the Pro or Max plan." }
        val role = resolveUserRole(uid, companyId)
        RolePermissions.requirePermission(role, Permission.USE_POS)
        if (invoiceDiscount > BigDecimal.ZERO || cartItems.any { Money.parse(it.discountAmount) > BigDecimal.ZERO }) {
            RolePermissions.requirePermission(role, Permission.POS_DISCOUNT)
        }
        if (paymentSplits.any { it.method == PosPaymentMethod.CREDIT }) {
            RolePermissions.requirePermission(role, Permission.POS_PARTIAL_PAYMENT)
        }
        require(cartItems.isNotEmpty()) { "Cart is empty." }

        val itemsMap = db.itemDao().getItems(uid, companyId).associateBy { it.id }
        var subtotal = BigDecimal.ZERO
        var lineDiscSum = BigDecimal.ZERO
        var taxSum = BigDecimal.ZERO

        val lines = cartItems.mapIndexed { idx, c ->
            val qty = Money.parseQty(c.quantity)
            val price = Money.parse(c.unitPrice)
            val disc = Money.parse(c.discountAmount)
            val rate = Money.parse(c.taxRatePercent)
            val base = Money.scale(qty.multiply(price).subtract(disc).max(BigDecimal.ZERO))
            val tax = Money.scale(base.multiply(rate).divide(BigDecimal(100)))
            val lineTotal = Money.scale(base.add(tax))
            subtotal = subtotal.add(Money.scale(qty.multiply(price)))
            lineDiscSum = lineDiscSum.add(disc)
            taxSum = taxSum.add(tax)
            VoucherLine(
                id = nextId("vl"),
                userId = uid,
                companyId = companyId,
                voucherId = "",
                lineIndex = idx,
                itemId = c.itemId,
                description = c.itemName,
                quantity = Money.toCanonicalQty(qty),
                unitPrice = Money.toCanonical(price),
                discountAmount = Money.toCanonical(disc),
                taxRatePercent = Money.toCanonical(rate),
                taxAmount = Money.toCanonical(tax),
                lineTotal = Money.toCanonical(lineTotal)
            )
        }

        val totalDiscount = Money.scale(lineDiscSum.add(invoiceDiscount))
        val grandTotal = Money.scale(subtotal.subtract(totalDiscount).add(taxSum).max(BigDecimal.ZERO))
        val nonCreditPaid = paymentSplits
            .filter { it.method != PosPaymentMethod.CREDIT }
            .fold(BigDecimal.ZERO) { s, p -> s.add(Money.parse(p.amount)) }
        val change = Money.scale(tenderedTotal.subtract(nonCreditPaid).max(BigDecimal.ZERO))

        val posNumberCount = db.voucherDao().getVouchers(uid, companyId).count { it.posTransaction } + 1
        val voucherNumber = "POS-${posNumberCount.toString().padStart(5, '0')}"

        val voucher = Voucher(
            id = "",
            userId = uid,
            companyId = companyId,
            voucherNumber = voucherNumber,
            voucherType = VoucherType.SALES_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = todayIso(),
            partyId = partyId,
            accountId = register.cashAccountId,
            warehouseId = register.warehouseId,
            subtotalAmount = Money.toCanonical(subtotal),
            discountAmount = Money.toCanonical(totalDiscount),
            taxAmount = Money.toCanonical(taxSum),
            totalAmount = Money.toCanonical(grandTotal),
            notes = notes.ifBlank { "POS Sale (${register.code})" },
            posTransaction = true,
            registerId = register.id,
            shiftId = shift?.id.orEmpty(),
            cashierName = actorDisplayName(),
            paymentBreakdownJson = json.encodeToString(paymentSplits),
            paidAmount = Money.toCanonical(nonCreditPaid),
            changeAmount = Money.toCanonical(change),
            invoiceDiscountAmount = Money.toCanonical(invoiceDiscount)
        )

        val saved = saveVoucher(voucher, lines, paymentSplits).getOrThrow()

        if (shift != null && shift.status == PosShiftStatus.OPEN) {
            var cAdd = BigDecimal.ZERO
            var bAdd = BigDecimal.ZERO
            var cardAdd = BigDecimal.ZERO
            var crAdd = BigDecimal.ZERO
            paymentSplits.forEach { split ->
                val a = Money.parse(split.amount)
                when (split.method) {
                    PosPaymentMethod.CASH -> cAdd = cAdd.add(a)
                    PosPaymentMethod.BANK -> bAdd = bAdd.add(a)
                    PosPaymentMethod.CARD -> cardAdd = cardAdd.add(a)
                    PosPaymentMethod.CREDIT -> crAdd = crAdd.add(a)
                }
            }
            val newCashSales = Money.parse(shift.cashSalesTotal).add(cAdd)
            val updatedShift = shift.copy(
                cashSalesTotal = Money.toCanonical(newCashSales),
                bankSalesTotal = Money.toCanonical(Money.parse(shift.bankSalesTotal).add(bAdd)),
                cardSalesTotal = Money.toCanonical(Money.parse(shift.cardSalesTotal).add(cardAdd)),
                creditSalesTotal = Money.toCanonical(Money.parse(shift.creditSalesTotal).add(crAdd)),
                expectedCash = Money.toCanonical(recalculateExpectedCash(shift, newCashSales = newCashSales)),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            db.posDao().upsertShift(updatedShift.toEntity())
            queueSync(uid, companyId, FirestoreCollections.POS_SHIFTS, updatedShift.id, "UPSERT", json.encodeToString(updatedShift))
            SyncWorker.enqueueImmediate(appContext, uid)
        }
        saved
    }

    suspend fun completePosReturn(
        sourceVoucher: Voucher,
        returnLines: List<VoucherLine>,
        refundMethod: PosPaymentMethod,
        register: PosRegister?,
        shift: PosShift?
    ): Result<Voucher> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, sourceVoucher.companyId), Permission.POS_REFUND)
        require(returnLines.isNotEmpty()) { "Select at least one item to return." }

        val subtotal = returnLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.unitPrice).multiply(Money.parseQty(l.quantity))) }
        val taxSum = returnLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.taxAmount)) }
        val total = returnLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.lineTotal)) }

        val splits = listOf(PosPaymentSplit(method = refundMethod, amount = Money.toCanonical(total)))
        val retCount = db.voucherDao().getVouchers(uid, sourceVoucher.companyId).count { it.voucherType == VoucherType.SALES_RETURN.name } + 1
        val voucher = Voucher(
            id = "",
            userId = uid,
            companyId = sourceVoucher.companyId,
            voucherNumber = "PRTN-${retCount.toString().padStart(5, '0')}",
            voucherType = VoucherType.SALES_RETURN,
            status = VoucherStatus.POSTED,
            dateIso = todayIso(),
            partyId = sourceVoucher.partyId,
            accountId = register?.cashAccountId ?: sourceVoucher.accountId,
            warehouseId = register?.warehouseId ?: sourceVoucher.warehouseId,
            subtotalAmount = Money.toCanonical(subtotal),
            taxAmount = Money.toCanonical(taxSum),
            totalAmount = Money.toCanonical(total),
            notes = "POS Return for ${sourceVoucher.voucherNumber}",
            posTransaction = true,
            registerId = register?.id ?: sourceVoucher.registerId,
            shiftId = shift?.id.orEmpty(),
            cashierName = actorDisplayName(),
            paymentBreakdownJson = json.encodeToString(splits),
            paidAmount = Money.toCanonical(total),
            returnSourceVoucherId = sourceVoucher.id
        )
        val saved = saveVoucher(voucher, returnLines, splits).getOrThrow()

        if (shift != null && shift.status == PosShiftStatus.OPEN && refundMethod == PosPaymentMethod.CASH) {
            val newRefunds = Money.parse(shift.cashRefundsTotal).add(total)
            val updatedShift = shift.copy(
                cashRefundsTotal = Money.toCanonical(newRefunds),
                expectedCash = Money.toCanonical(recalculateExpectedCash(shift, newCashRefunds = newRefunds)),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            db.posDao().upsertShift(updatedShift.toEntity())
            queueSync(uid, sourceVoucher.companyId, FirestoreCollections.POS_SHIFTS, updatedShift.id, "UPSERT", json.encodeToString(updatedShift))
            SyncWorker.enqueueImmediate(appContext, uid)
        }
        saved
    }

    suspend fun incrementReprintCount(voucher: Voucher): Result<Voucher> = runSafely {
        val uid = requireUid()
        val updated = voucher.copy(
            reprintCount = voucher.reprintCount + 1,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        db.withTransaction {
            db.voucherDao().upsertVoucher(updated.toEntity())
            queueSync(uid, updated.companyId, FirestoreCollections.VOUCHERS, updated.id, "UPSERT", json.encodeToString(updated))
            recordAudit(uid, updated.companyId, actorDisplayName(), "REPRINT_RECEIPT", "Voucher", updated.id, "Reprinted ${updated.voucherNumber} (#${updated.reprintCount})")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
        updated
    }

    suspend fun holdPosCart(
        companyId: String,
        registerId: String,
        label: String,
        partyId: String,
        items: List<SuspendedCartItem>,
        invoiceDiscount: String,
        notes: String
    ): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, companyId), Permission.USE_POS)
        require(items.isNotEmpty()) { "Cannot hold an empty cart." }
        val cart = SuspendedCart(
            id = nextId("cart"),
            userId = uid,
            companyId = companyId,
            registerId = registerId,
            label = label.ifBlank { "Held Cart" },
            partyId = partyId,
            itemsJson = json.encodeToString(items),
            invoiceDiscount = invoiceDiscount,
            notes = notes
        )
        db.withTransaction {
            db.posDao().upsertSuspendedCart(cart.toEntity())
            queueSync(uid, companyId, FirestoreCollections.SUSPENDED_CARTS, cart.id, "UPSERT", json.encodeToString(cart))
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteSuspendedCart(companyId: String, cartId: String): Result<Unit> = runSafely {
        val uid = requireUid()
        db.withTransaction {
            db.posDao().deleteSuspendedCart(cartId, uid)
            queueSync(uid, companyId, FirestoreCollections.SUSPENDED_CARTS, cartId, "DELETE", "")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    // --- WhatsApp Templates ---

    suspend fun saveWhatsAppTemplate(template: WhatsAppReportTemplate): Result<Unit> = runSafely {
        val uid = requireUid()
        require(requirePlan().customWhatsappTemplates) {
            "Custom WhatsApp templates require Pro or Max plan. Contact MAXBOOK Admin to upgrade."
        }
        RolePermissions.requirePermission(resolveUserRole(uid, template.companyId), Permission.MANAGE_WHATSAPP_TEMPLATES)
        val entity = template.copy(userId = uid, custom = true, updatedAtEpochMs = System.currentTimeMillis())
        val payload = WhatsAppTemplatePayload(
            entity.id, entity.userId, entity.companyId, entity.reportType.name,
            entity.title, entity.templateBody, entity.custom, entity.updatedAtEpochMs
        )
        db.withTransaction {
            db.whatsAppTemplateDao().upsert(entity.toEntity())
            queueSync(uid, entity.companyId, FirestoreCollections.WHATSAPP_TEMPLATES, entity.id, "UPSERT", json.encodeToString(payload))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_WA_TEMPLATE", "WhatsAppTemplate", entity.id, "Updated ${entity.reportType.title} WhatsApp template")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun resetWhatsAppTemplate(companyId: String, reportType: ReportType): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, companyId), Permission.MANAGE_WHATSAPP_TEMPLATES)
        val def = WhatsAppTemplateRegistry.defaultTemplateFor(uid, companyId, reportType)
        val payload = WhatsAppTemplatePayload(
            def.id, def.userId, def.companyId, def.reportType.name,
            def.title, def.templateBody, def.custom, def.updatedAtEpochMs
        )
        db.withTransaction {
            db.whatsAppTemplateDao().upsert(def.toEntity())
            queueSync(uid, companyId, FirestoreCollections.WHATSAPP_TEMPLATES, def.id, "UPSERT", json.encodeToString(payload))
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun resetAllWhatsAppTemplates(companyId: String): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, companyId), Permission.MANAGE_WHATSAPP_TEMPLATES)
        val defs = WhatsAppTemplateRegistry.defaultTemplates(uid, companyId)
        db.withTransaction {
            db.whatsAppTemplateDao().upsertAll(defs.map { it.toEntity() })
            defs.forEach { def ->
                val payload = WhatsAppTemplatePayload(
                    def.id, def.userId, def.companyId, def.reportType.name,
                    def.title, def.templateBody, def.custom, def.updatedAtEpochMs
                )
                queueSync(uid, companyId, FirestoreCollections.WHATSAPP_TEMPLATES, def.id, "UPSERT", json.encodeToString(payload))
            }
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    // --- Team & Backup & Sync ---

    suspend fun saveTeamMember(member: TeamMember): Result<Unit> = runSafely {
        val uid = requireUid()
        val plan = requirePlan()
        RolePermissions.requirePermission(resolveUserRole(uid, member.companyId), Permission.MANAGE_USERS)
        val existingMembers = db.adminDao().getTeamMembers(uid, member.companyId)
        if (member.id.isBlank() && plan.maxStaffUsers >= 0 && existingMembers.count { it.active } >= plan.maxStaffUsers) {
            throw IllegalStateException("Your ${plan.name} plan allows up to ${plan.maxStaffUsers} active team member(s). Upgrade via MAXBOOK Admin.")
        }
        val entity = member.copy(id = member.id.ifBlank { nextId("tm") }, userId = uid)
        db.withTransaction {
            db.adminDao().upsertTeamMember(entity.toEntity())
            queueSync(uid, entity.companyId, FirestoreCollections.TEAM_MEMBERS, entity.id, "UPSERT", json.encodeToString(entity))
            recordAudit(uid, entity.companyId, actorDisplayName(), "SAVE_TEAM_MEMBER", "TeamMember", entity.id, "${entity.displayName} (${entity.role.label})")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun deleteTeamMember(companyId: String, memberId: String): Result<Unit> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, companyId), Permission.MANAGE_USERS)
        db.withTransaction {
            db.adminDao().deleteTeamMember(memberId, uid)
            queueSync(uid, companyId, FirestoreCollections.TEAM_MEMBERS, memberId, "DELETE", "")
            recordAudit(uid, companyId, actorDisplayName(), "DELETE_TEAM_MEMBER", "TeamMember", memberId, "Removed team member")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun exportBackupJson(companyId: String): Result<String> = runSafely {
        val uid = requireUid()
        require(requirePlan().backupRestoreEnabled) { "JSON Backup & Restore requires the Max plan. Ask MAXBOOK Admin to upgrade." }
        RolePermissions.requirePermission(resolveUserRole(uid, companyId), Permission.BACKUP_RESTORE)
        BackupRestoreManager.exportBackupJson(db, uid)
    }

    suspend fun restoreBackupJson(rawJson: String): Result<Int> = runSafely {
        val uid = requireUid()
        require(requirePlan().backupRestoreEnabled) { "JSON Backup & Restore requires the Max plan. Ask MAXBOOK Admin to upgrade." }
        val count = BackupRestoreManager.restoreBackupAtomic(db, uid, rawJson).getOrThrow()
        val firstCompany = db.companyDao().getCompanies(uid).firstOrNull()
        if (firstCompany != null) {
            prefs.setActiveCompanyId(uid, firstCompany.id)
        }
        SyncWorker.enqueueImmediate(appContext, uid)
        count
    }

    suspend fun syncNow(): Result<Int> = runSafely {
        val uid = requireUid()
        if (DemoConstants.isDemoUid(uid)) return@runSafely 0
        syncManager.pushPendingOperations(uid).getOrThrow()
    }

    private fun recalculateExpectedCash(
        shift: PosShift,
        newCashSales: BigDecimal = Money.parse(shift.cashSalesTotal),
        newCashRefunds: BigDecimal = Money.parse(shift.cashRefundsTotal),
        newCashIn: BigDecimal = Money.parse(shift.cashInTotal),
        newCashOut: BigDecimal = Money.parse(shift.cashOutTotal)
    ): BigDecimal {
        return Money.scale(
            Money.parse(shift.openingFloat)
                .add(newCashSales)
                .add(newCashIn)
                .subtract(newCashRefunds)
                .subtract(newCashOut)
        )
    }

    // --- MAXBOOK 2.0 Modular ERP Records ---

    suspend fun saveErpRecord(
        companyId: String,
        recordKind: String,
        id: String = "",
        branchId: String = "",
        title: String,
        code: String = "",
        status: String = "ACTIVE",
        payloadJson: String,
        requiredPermission: Permission? = Permission.CREATE_VOUCHER
    ): Result<ErpRecordEnvelope> = runSafely {
        val uid = requireUid()
        if (requiredPermission != null) {
            RolePermissions.requirePermission(resolveUserRole(uid, companyId), requiredPermission)
        }
        if (recordKind == ErpRecordKind.BRANCH && id.isBlank()) {
            val plan = requirePlan()
            val branchCount = db.erpRecordDao().getRecordsByKind(uid, companyId, ErpRecordKind.BRANCH)
                .count { it.status == "ACTIVE" }
            if (plan.maxBranches >= 0 && branchCount >= plan.maxBranches) {
                throw IllegalStateException("Your ${plan.name} plan allows up to ${plan.maxBranches} branch(es). Upgrade via MAXBOOK Console.")
            }
        }
        val cleanId = id.ifBlank { nextId(recordKind.lowercase().take(4)) }
        val env = ErpRecordEnvelope(
            id = cleanId,
            userId = uid,
            companyId = companyId,
            branchId = branchId,
            recordKind = recordKind,
            title = title.trim(),
            code = code.trim(),
            status = status,
            payloadJson = payloadJson,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        db.withTransaction {
            db.erpRecordDao().upsert(env.toEntity())
            queueSync(uid, companyId, FirestoreCollections.ERP_RECORDS, env.id, "UPSERT", json.encodeToString(env))
            recordAudit(uid, companyId, actorDisplayName(), "SAVE_ERP_$recordKind", recordKind, env.id, "Saved ${env.title} (${env.status})")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
        env
    }

    suspend fun deleteErpRecord(
        companyId: String,
        recordId: String,
        recordKind: String,
        requiredPermission: Permission? = Permission.MANAGE_COMPANY
    ): Result<Unit> = runSafely {
        val uid = requireUid()
        if (requiredPermission != null) {
            RolePermissions.requirePermission(resolveUserRole(uid, companyId), requiredPermission)
        }
        db.withTransaction {
            db.erpRecordDao().deleteById(recordId, uid)
            queueSync(uid, companyId, FirestoreCollections.ERP_RECORDS, recordId, "DELETE", "")
            recordAudit(uid, companyId, actorDisplayName(), "DELETE_ERP_$recordKind", recordKind, recordId, "Deleted $recordKind record")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
    }

    suspend fun saveCompanyErpConfig(config: CompanyErpConfig): Result<CompanyErpConfig> = runSafely {
        val uid = requireUid()
        RolePermissions.requirePermission(resolveUserRole(uid, config.companyId), Permission.MANAGE_COMPANY)
        val normalized = config.copy(
            enabledModules = (config.enabledModuleIds()).map { it.name }.toSet(),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        val docId = "${config.companyId}_erp_config"
        val env = ErpRecordEnvelope(
            id = docId,
            userId = uid,
            companyId = config.companyId,
            recordKind = ErpRecordKind.COMPANY_CONFIG,
            title = normalized.industryProfile.displayName,
            code = normalized.industryProfile.name,
            status = "ACTIVE",
            payloadJson = json.encodeToString(normalized),
            updatedAtEpochMs = normalized.updatedAtEpochMs
        )
        db.withTransaction {
            db.erpRecordDao().upsert(env.toEntity())
            queueSync(uid, config.companyId, FirestoreCollections.ERP_RECORDS, env.id, "UPSERT", json.encodeToString(env))
            recordAudit(uid, config.companyId, actorDisplayName(), "UPDATE_ERP_CONFIG", "CompanyErpConfig", env.id, "Profile=${normalized.industryProfile.displayName}, Lock=${normalized.lockedThroughDateIso.ifBlank { "Open" }}")
        }
        SyncWorker.enqueueImmediate(appContext, uid)
        normalized
    }

    private inline fun <T> runSafely(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
