package com.nexbook.business.data.tools

import androidx.room.withTransaction
import com.nexbook.business.data.local.*
import com.nexbook.business.data.remote.FirestoreCollections
import com.nexbook.business.data.remote.WhatsAppTemplatePayload
import com.nexbook.business.domain.erp.ErpRecordEnvelope
import com.nexbook.business.domain.model.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.util.UUID

@Serializable
data class NexbookBackupPayload(
    val schemaVersion: Int = 4,
    val appId: String = "com.nexbook.business",
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val companies: List<Company> = emptyList(),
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
    val erpRecords: List<ErpRecordEnvelope> = emptyList()
)

@Serializable
data class NexbookBackupEnvelope(
    val checksumSha256: String,
    val payload: NexbookBackupPayload
)

object BackupRestoreManager {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val compactJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun exportBackupJson(db: NexbookDatabase, userId: String): String {
        val companies = db.companyDao().getCompanies(userId).map { it.toDomain() }
        val accounts = mutableListOf<Account>()
        val parties = mutableListOf<Party>()
        val warehouses = mutableListOf<Warehouse>()
        val items = mutableListOf<Item>()
        val vouchers = mutableListOf<Voucher>()
        val voucherLines = mutableListOf<VoucherLine>()
        val journalEntries = mutableListOf<JournalEntry>()
        val journalLines = mutableListOf<JournalLine>()
        val stockMovements = mutableListOf<StockMovement>()
        val teamMembers = mutableListOf<TeamMember>()
        val auditEvents = mutableListOf<AuditEvent>()
        val posRegisters = mutableListOf<PosRegister>()
        val posShifts = mutableListOf<PosShift>()
        val registerCashMovements = mutableListOf<RegisterCashMovement>()
        val suspendedCarts = mutableListOf<SuspendedCart>()
        val whatsappTemplates = mutableListOf<WhatsAppReportTemplate>()
        val partyGroups = mutableListOf<PartyGroup>()
        val itemCategories = mutableListOf<ItemCategory>()
        val units = mutableListOf<UnitOfMeasure>()
        val brands = mutableListOf<Brand>()
        val taxRates = mutableListOf<TaxRate>()
        val priceLists = mutableListOf<PriceList>()
        val paymentModes = mutableListOf<PaymentMode>()
        val voucherSeries = mutableListOf<VoucherSeries>()
        val regionalLocations = mutableListOf<RegionalLocation>()
        val erpRecords = mutableListOf<ErpRecordEnvelope>()

        companies.forEach { c ->
            accounts += db.accountDao().getAccounts(userId, c.id).map { it.toDomain() }
            parties += db.partyDao().getParties(userId, c.id).map { it.toDomain() }
            warehouses += db.warehouseDao().getWarehouses(userId, c.id).map { it.toDomain() }
            items += db.itemDao().getItems(userId, c.id).map { it.toDomain() }
            vouchers += db.voucherDao().getVouchers(userId, c.id).map { it.toDomain() }
            voucherLines += db.voucherDao().getVoucherLines(userId, c.id).map { it.toDomain() }
            journalEntries += db.ledgerDao().getJournalEntries(userId, c.id).map { it.toDomain() }
            journalLines += db.ledgerDao().getJournalLines(userId, c.id).map { it.toDomain() }
            stockMovements += db.ledgerDao().getStockMovements(userId, c.id).map { it.toDomain() }
            teamMembers += db.adminDao().getTeamMembers(userId, c.id).map { it.toDomain() }
            auditEvents += db.adminDao().getAuditEvents(userId, c.id).map { it.toDomain() }
            posRegisters += db.posDao().getRegisters(userId, c.id).map { it.toDomain() }
            posShifts += db.posDao().getShifts(userId, c.id).map { it.toDomain() }
            registerCashMovements += db.posDao().getCashMovements(userId, c.id).map { it.toDomain() }
            suspendedCarts += db.posDao().getSuspendedCarts(userId, c.id).map { it.toDomain() }
            whatsappTemplates += db.whatsAppTemplateDao().getTemplates(userId, c.id).map { it.toDomain() }
            partyGroups += db.masterDao().getPartyGroups(userId, c.id).map { it.toDomain() }
            itemCategories += db.masterDao().getItemCategories(userId, c.id).map { it.toDomain() }
            units += db.masterDao().getUnits(userId, c.id).map { it.toDomain() }
            brands += db.masterDao().getBrands(userId, c.id).map { it.toDomain() }
            taxRates += db.masterDao().getTaxRates(userId, c.id).map { it.toDomain() }
            priceLists += db.masterDao().getPriceLists(userId, c.id).map { it.toDomain() }
            paymentModes += db.masterDao().getPaymentModes(userId, c.id).map { it.toDomain() }
            voucherSeries += db.masterDao().getVoucherSeries(userId, c.id).map { it.toDomain() }
            regionalLocations += db.masterDao().getRegionalLocations(userId, c.id).map { it.toDomain() }
            erpRecords += db.erpRecordDao().getRecords(userId, c.id).map { it.toEnvelope() }
        }

        val payload = NexbookBackupPayload(
            schemaVersion = 4,
            companies = companies,
            accounts = accounts,
            parties = parties,
            warehouses = warehouses,
            items = items,
            vouchers = vouchers,
            voucherLines = voucherLines,
            journalEntries = journalEntries,
            journalLines = journalLines,
            stockMovements = stockMovements,
            teamMembers = teamMembers,
            auditEvents = auditEvents,
            posRegisters = posRegisters,
            posShifts = posShifts,
            registerCashMovements = registerCashMovements,
            suspendedCarts = suspendedCarts,
            whatsappTemplates = whatsappTemplates,
            partyGroups = partyGroups,
            itemCategories = itemCategories,
            units = units,
            brands = brands,
            taxRates = taxRates,
            priceLists = priceLists,
            paymentModes = paymentModes,
            voucherSeries = voucherSeries,
            regionalLocations = regionalLocations,
            erpRecords = erpRecords
        )
        val payloadStr = compactJson.encodeToString(payload)
        val checksum = sha256(payloadStr)
        return json.encodeToString(NexbookBackupEnvelope(checksumSha256 = checksum, payload = payload))
    }

    suspend fun restoreBackupAtomic(db: NexbookDatabase, userId: String, rawJson: String): Result<Int> = runCatching {
        val envelope = json.decodeFromString<NexbookBackupEnvelope>(rawJson)
        val expectedHash = sha256(compactJson.encodeToString(envelope.payload))
        require(envelope.checksumSha256.equals(expectedHash, ignoreCase = true)) {
            "Backup checksum verification failed. File may be corrupted or modified."
        }
        val p = envelope.payload
        require(p.companies.isNotEmpty()) { "Backup contains no companies to restore." }

        val companies = p.companies.map { it.copy(userId = userId) }
        val accounts = p.accounts.map { it.copy(userId = userId) }
        val parties = p.parties.map { it.copy(userId = userId) }
        val warehouses = p.warehouses.map { it.copy(userId = userId) }
        val items = p.items.map { it.copy(userId = userId) }
        val vouchers = p.vouchers.map { it.copy(userId = userId) }
        val voucherLines = p.voucherLines.map { it.copy(userId = userId) }
        val journalEntries = p.journalEntries.map { it.copy(userId = userId) }
        val journalLines = p.journalLines.map { it.copy(userId = userId) }
        val stockMovements = p.stockMovements.map { it.copy(userId = userId) }
        val teamMembers = p.teamMembers.map { it.copy(userId = userId) }
        val auditEvents = p.auditEvents.map { it.copy(userId = userId) }
        val posRegisters = p.posRegisters.map { it.copy(userId = userId) }
        val posShifts = p.posShifts.map { it.copy(userId = userId) }
        val cashMoves = p.registerCashMovements.map { it.copy(userId = userId) }
        val carts = p.suspendedCarts.map { it.copy(userId = userId) }
        val templates = p.whatsappTemplates.map { it.copy(userId = userId) }
        val partyGroups = p.partyGroups.map { it.copy(userId = userId) }
        val itemCategories = p.itemCategories.map { it.copy(userId = userId) }
        val units = p.units.map { it.copy(userId = userId) }
        val brands = p.brands.map { it.copy(userId = userId) }
        val taxRates = p.taxRates.map { it.copy(userId = userId) }
        val priceLists = p.priceLists.map { it.copy(userId = userId) }
        val paymentModes = p.paymentModes.map { it.copy(userId = userId) }
        val voucherSeries = p.voucherSeries.map { it.copy(userId = userId) }
        val regionalLocations = p.regionalLocations.map { it.copy(userId = userId) }
        val erpRecords = p.erpRecords.map { it.copy(userId = userId) }

        val syncOps = mutableListOf<SyncOperationEntity>()
        fun queue(col: String, companyId: String, docId: String, payloadStr: String) {
            syncOps += SyncOperationEntity(
                id = "sync_${UUID.randomUUID().toString().take(12)}",
                userId = userId,
                companyId = companyId,
                collectionName = col,
                documentId = docId,
                operation = "UPSERT",
                payloadJson = payloadStr,
                status = SyncStatus.PENDING.name,
                retryCount = 0,
                lastError = "",
                createdAtEpochMs = System.currentTimeMillis()
            )
        }

        fun queueMaster(id: String, companyId: String, kind: String, name: String, code: String, active: Boolean, updatedAt: Long, itemJson: String) {
            val mp = MasterRecordPayload(id, userId, companyId, kind, name, code, active, itemJson, updatedAt)
            queue(FirestoreCollections.BUSINESS_MASTERS, companyId, id, compactJson.encodeToString(mp))
        }

        companies.forEach { queue(FirestoreCollections.COMPANIES, it.id, it.id, compactJson.encodeToString(it)) }
        accounts.forEach { queue(FirestoreCollections.ACCOUNTS, it.companyId, it.id, compactJson.encodeToString(it)) }
        parties.forEach { queue(FirestoreCollections.PARTIES, it.companyId, it.id, compactJson.encodeToString(it)) }
        warehouses.forEach { queue(FirestoreCollections.WAREHOUSES, it.companyId, it.id, compactJson.encodeToString(it)) }
        items.forEach { queue(FirestoreCollections.ITEMS, it.companyId, it.id, compactJson.encodeToString(it)) }
        vouchers.forEach { queue(FirestoreCollections.VOUCHERS, it.companyId, it.id, compactJson.encodeToString(it)) }
        voucherLines.forEach { queue(FirestoreCollections.VOUCHER_LINES, it.companyId, it.id, compactJson.encodeToString(it)) }
        journalEntries.forEach { queue(FirestoreCollections.JOURNAL_ENTRIES, it.companyId, it.id, compactJson.encodeToString(it)) }
        journalLines.forEach { queue(FirestoreCollections.JOURNAL_LINES, it.companyId, it.id, compactJson.encodeToString(it)) }
        stockMovements.forEach { queue(FirestoreCollections.STOCK_MOVEMENTS, it.companyId, it.id, compactJson.encodeToString(it)) }
        teamMembers.forEach { queue(FirestoreCollections.TEAM_MEMBERS, it.companyId, it.id, compactJson.encodeToString(it)) }
        posRegisters.forEach { queue(FirestoreCollections.POS_REGISTERS, it.companyId, it.id, compactJson.encodeToString(it)) }
        posShifts.forEach { queue(FirestoreCollections.POS_SHIFTS, it.companyId, it.id, compactJson.encodeToString(it)) }
        cashMoves.forEach { queue(FirestoreCollections.REGISTER_CASH_MOVEMENTS, it.companyId, it.id, compactJson.encodeToString(it)) }
        carts.forEach { queue(FirestoreCollections.SUSPENDED_CARTS, it.companyId, it.id, compactJson.encodeToString(it)) }
        templates.forEach {
            val tplPayload = WhatsAppTemplatePayload(
                id = it.id,
                userId = it.userId,
                companyId = it.companyId,
                reportType = it.reportType.name,
                title = it.title,
                templateBody = it.templateBody,
                custom = it.custom,
                updatedAtEpochMs = it.updatedAtEpochMs
            )
            queue(FirestoreCollections.WHATSAPP_TEMPLATES, it.companyId, it.id, compactJson.encodeToString(tplPayload))
        }
        partyGroups.forEach { queueMaster(it.id, it.companyId, MasterKind.PARTY_GROUP, it.name, "", it.active, it.updatedAtEpochMs, compactJson.encodeToString(it)) }
        itemCategories.forEach { queueMaster(it.id, it.companyId, MasterKind.ITEM_CATEGORY, it.name, "", it.active, it.updatedAtEpochMs, compactJson.encodeToString(it)) }
        units.forEach { queueMaster(it.id, it.companyId, MasterKind.UNIT, it.name, it.symbol, it.active, it.updatedAtEpochMs, compactJson.encodeToString(it)) }
        brands.forEach { queueMaster(it.id, it.companyId, MasterKind.BRAND, it.name, "", it.active, it.updatedAtEpochMs, compactJson.encodeToString(it)) }
        taxRates.forEach { queueMaster(it.id, it.companyId, MasterKind.TAX_RATE, it.name, it.code, it.active, it.updatedAtEpochMs, compactJson.encodeToString(it)) }
        priceLists.forEach { queueMaster(it.id, it.companyId, MasterKind.PRICE_LIST, it.name, it.code, it.active, it.updatedAtEpochMs, compactJson.encodeToString(it)) }
        paymentModes.forEach { queueMaster(it.id, it.companyId, MasterKind.PAYMENT_MODE, it.name, it.modeType.name, it.active, it.updatedAtEpochMs, compactJson.encodeToString(it)) }
        voucherSeries.forEach { queueMaster(it.id, it.companyId, MasterKind.VOUCHER_SERIES, it.name, it.prefix, it.active, it.updatedAtEpochMs, compactJson.encodeToString(it)) }
        regionalLocations.forEach { queueMaster(it.id, it.companyId, MasterKind.REGIONAL_LOCATION, "${it.countryName} - ${it.stateName}".trim(' ', '-'), it.stateCode.ifBlank { it.countryCode }, it.active, it.updatedAtEpochMs, compactJson.encodeToString(it)) }
        erpRecords.forEach { queue(FirestoreCollections.ERP_RECORDS, it.companyId, it.id, compactJson.encodeToString(it)) }

        db.withTransaction {
            db.masterDao().deleteAllRegionalLocationsForUser(userId)
            db.masterDao().deleteAllVoucherSeriesForUser(userId)
            db.masterDao().deleteAllPaymentModesForUser(userId)
            db.masterDao().deleteAllPriceListsForUser(userId)
            db.masterDao().deleteAllTaxRatesForUser(userId)
            db.masterDao().deleteAllBrandsForUser(userId)
            db.masterDao().deleteAllUnitsForUser(userId)
            db.masterDao().deleteAllItemCategoriesForUser(userId)
            db.masterDao().deleteAllPartyGroupsForUser(userId)
            db.posDao().deleteAllSuspendedCartsForUser(userId)
            db.posDao().deleteAllCashMovementsForUser(userId)
            db.posDao().deleteAllShiftsForUser(userId)
            db.posDao().deleteAllRegistersForUser(userId)
            db.whatsAppTemplateDao().deleteAllForUser(userId)
            db.adminDao().deleteAllAuditEventsForUser(userId)
            db.adminDao().deleteAllTeamMembersForUser(userId)
            db.ledgerDao().deleteAllStockMovementsForUser(userId)
            db.ledgerDao().deleteAllJournalLinesForUser(userId)
            db.ledgerDao().deleteAllJournalEntriesForUser(userId)
            db.voucherDao().deleteAllLinesForUser(userId)
            db.voucherDao().deleteAllVouchersForUser(userId)
            db.itemDao().deleteAllForUser(userId)
            db.warehouseDao().deleteAllForUser(userId)
            db.partyDao().deleteAllForUser(userId)
            db.accountDao().deleteAllForUser(userId)
            db.erpRecordDao().deleteAllForUser(userId)
            db.companyDao().deleteAllForUser(userId)
            db.syncOperationDao().deleteAllForUser(userId)

            db.companyDao().upsertAll(companies.map { it.toEntity() })
            db.accountDao().upsertAll(accounts.map { it.toEntity() })
            db.partyDao().upsertAll(parties.map { it.toEntity() })
            db.warehouseDao().upsertAll(warehouses.map { it.toEntity() })
            db.itemDao().upsertAll(items.map { it.toEntity() })
            db.voucherDao().upsertVouchers(vouchers.map { it.toEntity() })
            db.voucherDao().upsertLines(voucherLines.map { it.toEntity() })
            db.ledgerDao().upsertJournalEntries(journalEntries.map { it.toEntity() })
            db.ledgerDao().upsertJournalLines(journalLines.map { it.toEntity() })
            db.ledgerDao().upsertStockMovements(stockMovements.map { it.toEntity() })
            db.adminDao().upsertTeamMembers(teamMembers.map { it.toEntity() })
            db.adminDao().upsertAuditEvents(auditEvents.map { it.toEntity() })
            db.posDao().upsertRegisters(posRegisters.map { it.toEntity() })
            db.posDao().upsertShifts(posShifts.map { it.toEntity() })
            db.posDao().upsertCashMovements(cashMoves.map { it.toEntity() })
            db.posDao().upsertSuspendedCarts(carts.map { it.toEntity() })
            db.whatsAppTemplateDao().upsertAll(templates.map { it.toEntity() })
            db.masterDao().upsertPartyGroups(partyGroups.map { it.toEntity() })
            db.masterDao().upsertItemCategories(itemCategories.map { it.toEntity() })
            db.masterDao().upsertUnits(units.map { it.toEntity() })
            db.masterDao().upsertBrands(brands.map { it.toEntity() })
            db.masterDao().upsertTaxRates(taxRates.map { it.toEntity() })
            db.masterDao().upsertPriceLists(priceLists.map { it.toEntity() })
            db.masterDao().upsertPaymentModes(paymentModes.map { it.toEntity() })
            db.masterDao().upsertVoucherSeriesList(voucherSeries.map { it.toEntity() })
            db.masterDao().upsertRegionalLocations(regionalLocations.map { it.toEntity() })
            db.erpRecordDao().upsertAll(erpRecords.map { it.toEntity() })
            syncOps.forEach { db.syncOperationDao().upsert(it) }
        }
        companies.size
    }
}
