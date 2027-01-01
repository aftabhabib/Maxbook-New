package com.nexbook.business

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nexbook.business.data.local.*
import com.nexbook.business.data.tools.BackupRestoreManager
import com.nexbook.business.data.tools.CsvImportExportManager
import com.nexbook.business.data.tools.WhatsAppStatementHelper
import com.nexbook.business.domain.model.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NexbookDatabaseRobolectricTest {

    private lateinit var db: NexbookDatabase
    private val uid = "user_robo_1"

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NexbookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
        NexbookDatabase.clearInstance()
    }

    @Test
    fun `Multi-company isolation keeps parties and items separate per company`() = runBlocking {
        val compA = Company(id = "comp_a", userId = uid, name = "Company Alpha", currencyCode = "PKR")
        val compB = Company(id = "comp_b", userId = uid, name = "Company Beta", currencyCode = "USD")
        db.companyDao().upsertAll(listOf(compA.toEntity(), compB.toEntity()))

        val partyA = Party(id = "pty_a", userId = uid, companyId = compA.id, name = "Alpha Buyer", type = PartyType.CUSTOMER)
        val partyB = Party(id = "pty_b", userId = uid, companyId = compB.id, name = "Beta Buyer", type = PartyType.CUSTOMER)
        db.partyDao().upsertAll(listOf(partyA.toEntity(), partyB.toEntity()))

        val aParties = db.partyDao().getParties(uid, compA.id)
        val bParties = db.partyDao().getParties(uid, compB.id)
        assertEquals(listOf("Alpha Buyer"), aParties.map { it.name })
        assertEquals(listOf("Beta Buyer"), bParties.map { it.name })
    }

    @Test
    fun `BackupRestoreManager verifies SHA-256 checksum rejects tampering and restores atomically`() = runBlocking {
        val comp = Company(id = "comp_bak", userId = uid, name = "Lahore Wholesale", currencyCode = "PKR")
        val accounts = AccountingEngine.defaultAccounts(uid, comp.id)
        db.companyDao().upsert(comp.toEntity())
        db.accountDao().upsertAll(accounts.map { it.toEntity() })
        db.erpRecordDao().upsert(
            ErpRecordEntity(
                id = "erp_bak_1",
                userId = uid,
                companyId = comp.id,
                branchId = "",
                recordKind = "BRANCH",
                title = "Head Office",
                code = "HQ",
                status = "ACTIVE",
                payloadJson = "{}",
                updatedAtEpochMs = 5000L
            )
        )

        val backupJson = BackupRestoreManager.exportBackupJson(db, uid)
        assertTrue(backupJson.contains("checksumSha256"))
        assertTrue(backupJson.contains("Lahore Wholesale"))
        assertTrue(backupJson.contains("Head Office"))

        // Tamper payload character -> checksum check must fail
        val tampered = backupJson.replace("Lahore Wholesale", "Tampered Traders")
        val tamperedResult = BackupRestoreManager.restoreBackupAtomic(db, uid, tampered)
        assertTrue("Tampered backup should fail checksum", tamperedResult.isFailure)

        // Clear local DB and restore cleanly
        db.erpRecordDao().deleteAllForUser(uid)
        db.accountDao().deleteAllForUser(uid)
        db.companyDao().deleteAllForUser(uid)
        assertTrue(db.companyDao().getCompanies(uid).isEmpty())

        val restoreResult = BackupRestoreManager.restoreBackupAtomic(db, uid, backupJson)
        assertTrue(restoreResult.isSuccess)
        assertEquals(1, db.companyDao().getCompanies(uid).size)
        assertEquals(10, db.accountDao().getAccounts(uid, comp.id).size)
        assertEquals("Head Office", db.erpRecordDao().getById("erp_bak_1", uid)?.title)
        val pendingOps = db.syncOperationDao().getPendingForUser(uid)
        assertTrue("Expected pending sync ops queued after restore", pendingOps.isNotEmpty())
        assertTrue("Expected erpRecords sync op queued after restore", pendingOps.any { it.collectionName == "erpRecords" })
    }

    @Test
    fun `CsvImportExportManager exports and re-imports skipping duplicates`() {
        val p1 = Party(id = "p1", userId = uid, companyId = "c1", name = "Bilal Traders", type = PartyType.CUSTOMER, phoneE164 = "+923001112233")
        val csv = CsvImportExportManager.exportPartiesCsv(listOf(p1))
        val (imported, result) = CsvImportExportManager.parsePartiesCsv(
            csvText = csv + "\nNew Mart,SUPPLIER,03211234567,new@mart.pk,Lahore,Mall Rd,,50000,15,0,false",
            userId = uid,
            companyId = "c1",
            existingParties = listOf(p1)
        )
        assertEquals(1, imported.size)
        assertEquals(1, result.skippedDuplicates)
        assertEquals("New Mart", imported.first().name)
        assertEquals("+923211234567", imported.first().phoneE164)
    }

    @Test
    fun `WhatsAppStatementHelper formats party statement accurately`() {
        val company = Company(id = "c1", userId = uid, name = "Al-Noor Traders", currencyCode = "PKR")
        val party = Party(id = "p1", userId = uid, companyId = "c1", name = "Zaid Retail", type = PartyType.CUSTOMER)
        val msg = WhatsAppStatementHelper.buildPartyStatementMessage(
            company = company,
            party = party,
            balance = BigDecimal("12500.00"),
            recentVouchers = listOf(
                Voucher(
                    id = "v1",
                    userId = uid,
                    companyId = "c1",
                    voucherNumber = "SINV-0009",
                    voucherType = VoucherType.SALES_INVOICE,
                    dateIso = "2026-07-08",
                    totalAmount = "12500.00"
                )
            )
        )
        assertTrue(msg.contains("Al-Noor Traders"))
        assertTrue(msg.contains("Zaid Retail"))
        assertTrue(msg.contains("SINV-0009"))
        assertTrue(msg.contains("Rs. 12,500.00"))
    }

    @Test
    fun `BusinessMasterDefaults and all 9 Master DAOs persist filter by company and back up cleanly`(): Unit = runBlocking {
        val comp = Company(id = "comp_m1", userId = uid, name = "Crescent Mart", currencyCode = "PKR")
        val accounts = AccountingEngine.defaultAccounts(uid, comp.id)
        val cashAccId = accounts.first { it.subType == AccountSubType.CASH }.id
        val bankAccId = accounts.first { it.subType == AccountSubType.BANK }.id
        db.companyDao().upsert(comp.toEntity())
        db.accountDao().upsertAll(accounts.map { it.toEntity() })

        val partyGroups = BusinessMasterDefaults.defaultPartyGroups(uid, comp.id)
        val categories = BusinessMasterDefaults.defaultCategories(uid, comp.id)
        val units = BusinessMasterDefaults.defaultUnits(uid, comp.id)
        val brands = BusinessMasterDefaults.defaultBrands(uid, comp.id)
        val taxes = BusinessMasterDefaults.defaultTaxRates(uid, comp.id)
        val priceLists = BusinessMasterDefaults.defaultPriceLists(uid, comp.id, comp.currencyCode)
        val modes = BusinessMasterDefaults.defaultPaymentModes(uid, comp.id, cashAccId, bankAccId)
        val series = BusinessMasterDefaults.defaultVoucherSeries(uid, comp.id)
        val regions = BusinessMasterDefaults.defaultRegions(uid, comp.id, comp.country, comp.currencyCode)

        db.masterDao().upsertPartyGroups(partyGroups.map { it.toEntity() })
        db.masterDao().upsertItemCategories(categories.map { it.toEntity() })
        db.masterDao().upsertUnits(units.map { it.toEntity() })
        db.masterDao().upsertBrands(brands.map { it.toEntity() })
        db.masterDao().upsertTaxRates(taxes.map { it.toEntity() })
        db.masterDao().upsertPriceLists(priceLists.map { it.toEntity() })
        db.masterDao().upsertPaymentModes(modes.map { it.toEntity() })
        db.masterDao().upsertVoucherSeriesList(series.map { it.toEntity() })
        db.masterDao().upsertRegionalLocations(regions.map { it.toEntity() })

        assertEquals(partyGroups.size, db.masterDao().getPartyGroups(uid, comp.id).size)
        assertEquals(categories.size, db.masterDao().getItemCategories(uid, comp.id).size)
        assertEquals(units.size, db.masterDao().getUnits(uid, comp.id).size)
        assertEquals(brands.size, db.masterDao().getBrands(uid, comp.id).size)
        assertEquals(taxes.size, db.masterDao().getTaxRates(uid, comp.id).size)
        assertEquals(priceLists.size, db.masterDao().getPriceLists(uid, comp.id).size)
        assertEquals(modes.size, db.masterDao().getPaymentModes(uid, comp.id).size)
        assertEquals(series.size, db.masterDao().getVoucherSeries(uid, comp.id).size)
        assertEquals(regions.size, db.masterDao().getRegionalLocations(uid, comp.id).size)

        // Export and restore v3 backup with all masters
        val backupJson = BackupRestoreManager.exportBackupJson(db, uid)
        assertTrue(backupJson.contains("Wholesale Distributors"))
        assertTrue(backupJson.contains("VoucherSeries") || backupJson.contains("voucherSeries"))

        db.companyDao().deleteAllForUser(uid)
        assertTrue(db.masterDao().getTaxRates(uid, comp.id).isEmpty())

        val restored = BackupRestoreManager.restoreBackupAtomic(db, uid, backupJson)
        assertTrue("Restore failed: ${restored.exceptionOrNull()}", restored.isSuccess)
        assertEquals(partyGroups.size, db.masterDao().getPartyGroups(uid, comp.id).size)
        assertEquals(taxes.size, db.masterDao().getTaxRates(uid, comp.id).size)
        assertEquals(series.size, db.masterDao().getVoucherSeries(uid, comp.id).size)
        assertEquals(regions.size, db.masterDao().getRegionalLocations(uid, comp.id).size)
    }

    @Test
    fun `MIGRATION_2_3 upgrades v2 SQLite tables preserving data and enabling v3 masters`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration_v2_v3_test.db")
        if (dbFile.exists()) dbFile.delete()

        val sqlite = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL("PRAGMA foreign_keys = OFF;")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `companies` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `name` TEXT NOT NULL, `legalName` TEXT NOT NULL, `businessType` TEXT NOT NULL, `taxId` TEXT NOT NULL, `registrationNo` TEXT NOT NULL, `phoneE164` TEXT NOT NULL, `email` TEXT NOT NULL, `website` TEXT NOT NULL, `address` TEXT NOT NULL, `city` TEXT NOT NULL, `country` TEXT NOT NULL, `currencyCode` TEXT NOT NULL, `timezone` TEXT NOT NULL, `fyStartDate` TEXT NOT NULL, `fyEndDate` TEXT NOT NULL, `logoBase64` TEXT NOT NULL, `archived` INTEGER NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_companies_userId` ON `companies` (`userId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `accounts` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `code` TEXT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `subType` TEXT NOT NULL, `openingBalance` TEXT NOT NULL, `systemAccount` INTEGER NOT NULL, `archived` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_userId_companyId` ON `accounts` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `parties` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `phoneE164` TEXT NOT NULL, `email` TEXT NOT NULL, `address` TEXT NOT NULL, `city` TEXT NOT NULL, `taxId` TEXT NOT NULL, `creditLimit` TEXT NOT NULL, `paymentTermsDays` INTEGER NOT NULL, `openingBalance` TEXT NOT NULL, `openingBalanceReceivable` INTEGER NOT NULL, `notes` TEXT NOT NULL, `archived` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_parties_userId_companyId` ON `parties` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `warehouses` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `name` TEXT NOT NULL, `code` TEXT NOT NULL, `address` TEXT NOT NULL, `defaultWarehouse` INTEGER NOT NULL, `archived` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_warehouses_userId_companyId` ON `warehouses` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `items` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `sku` TEXT NOT NULL, `barcode` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `unit` TEXT NOT NULL, `salePrice` TEXT NOT NULL, `costPrice` TEXT NOT NULL, `taxRatePercent` TEXT NOT NULL, `reorderPoint` TEXT NOT NULL, `openingQty` TEXT NOT NULL, `valuationMethod` TEXT NOT NULL, `trackBatch` INTEGER NOT NULL, `defaultWarehouseId` TEXT NOT NULL, `imageBase64` TEXT NOT NULL, `archived` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_items_userId_companyId` ON `items` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_items_companyId_barcode` ON `items` (`companyId`, `barcode`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `vouchers` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `voucherNumber` TEXT NOT NULL, `voucherType` TEXT NOT NULL, `status` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `dueDateIso` TEXT NOT NULL, `partyId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `targetAccountId` TEXT NOT NULL, `warehouseId` TEXT NOT NULL, `targetWarehouseId` TEXT NOT NULL, `subtotalAmount` TEXT NOT NULL, `discountAmount` TEXT NOT NULL, `taxAmount` TEXT NOT NULL, `totalAmount` TEXT NOT NULL, `notes` TEXT NOT NULL, `referenceNo` TEXT NOT NULL, `posTransaction` INTEGER NOT NULL, `registerId` TEXT NOT NULL, `shiftId` TEXT NOT NULL, `cashierName` TEXT NOT NULL, `paymentBreakdownJson` TEXT NOT NULL, `paidAmount` TEXT NOT NULL, `changeAmount` TEXT NOT NULL, `invoiceDiscountAmount` TEXT NOT NULL, `returnSourceVoucherId` TEXT NOT NULL, `reprintCount` INTEGER NOT NULL, `createdByUid` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_vouchers_userId_companyId` ON `vouchers` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_vouchers_companyId_dateIso` ON `vouchers` (`companyId`, `dateIso`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `voucher_lines` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `voucherId` TEXT NOT NULL, `lineIndex` INTEGER NOT NULL, `itemId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `description` TEXT NOT NULL, `quantity` TEXT NOT NULL, `unitPrice` TEXT NOT NULL, `discountAmount` TEXT NOT NULL, `taxRatePercent` TEXT NOT NULL, `taxAmount` TEXT NOT NULL, `lineTotal` TEXT NOT NULL, `debitAmount` TEXT NOT NULL, `creditAmount` TEXT NOT NULL, `batchCode` TEXT NOT NULL, `expiryIso` TEXT NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_voucher_lines_userId_companyId` ON `voucher_lines` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_voucher_lines_voucherId` ON `voucher_lines` (`voucherId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `journal_entries` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `voucherId` TEXT NOT NULL, `voucherNumber` TEXT NOT NULL, `voucherType` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `description` TEXT NOT NULL, `reversed` INTEGER NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_userId_companyId` ON `journal_entries` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_voucherId` ON `journal_entries` (`voucherId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `journal_lines` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `journalEntryId` TEXT NOT NULL, `voucherId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `partyId` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `debitAmount` TEXT NOT NULL, `creditAmount` TEXT NOT NULL, `memo` TEXT NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_lines_userId_companyId` ON `journal_lines` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_lines_accountId` ON `journal_lines` (`accountId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_lines_voucherId` ON `journal_lines` (`voucherId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `stock_movements` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `voucherId` TEXT NOT NULL, `voucherNumber` TEXT NOT NULL, `itemId` TEXT NOT NULL, `warehouseId` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `movementType` TEXT NOT NULL, `quantityDelta` TEXT NOT NULL, `unitCost` TEXT NOT NULL, `totalValue` TEXT NOT NULL, `batchCode` TEXT NOT NULL, `expiryIso` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_movements_userId_companyId` ON `stock_movements` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_movements_itemId` ON `stock_movements` (`itemId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_movements_voucherId` ON `stock_movements` (`voucherId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `displayName` TEXT NOT NULL, `email` TEXT NOT NULL, `role` TEXT NOT NULL, `active` INTEGER NOT NULL, `invitedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_userId_companyId` ON `team_members` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `audit_events` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `actorUid` TEXT NOT NULL, `actorName` TEXT NOT NULL, `action` TEXT NOT NULL, `entityType` TEXT NOT NULL, `entityId` TEXT NOT NULL, `summary` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_events_userId_companyId` ON `audit_events` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `sync_operations` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `collectionName` TEXT NOT NULL, `documentId` TEXT NOT NULL, `operation` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `status` TEXT NOT NULL, `retryCount` INTEGER NOT NULL, `lastError` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_operations_userId_status` ON `sync_operations` (`userId`, `status`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `pos_registers` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `name` TEXT NOT NULL, `code` TEXT NOT NULL, `warehouseId` TEXT NOT NULL, `cashAccountId` TEXT NOT NULL, `bankAccountId` TEXT NOT NULL, `receiptHeader` TEXT NOT NULL, `receiptFooter` TEXT NOT NULL, `active` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`companyId`) REFERENCES `companies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_pos_registers_userId_companyId` ON `pos_registers` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_pos_registers_companyId` ON `pos_registers` (`companyId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `pos_shifts` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `registerId` TEXT NOT NULL, `cashierUid` TEXT NOT NULL, `cashierName` TEXT NOT NULL, `status` TEXT NOT NULL, `openedAtEpochMs` INTEGER NOT NULL, `closedAtEpochMs` INTEGER NOT NULL, `openingFloat` TEXT NOT NULL, `cashSalesTotal` TEXT NOT NULL, `bankSalesTotal` TEXT NOT NULL, `cardSalesTotal` TEXT NOT NULL, `creditSalesTotal` TEXT NOT NULL, `cashRefundsTotal` TEXT NOT NULL, `cashInTotal` TEXT NOT NULL, `cashOutTotal` TEXT NOT NULL, `expectedCash` TEXT NOT NULL, `actualCashCounted` TEXT NOT NULL, `cashVariance` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`registerId`) REFERENCES `pos_registers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_pos_shifts_userId_companyId` ON `pos_shifts` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_pos_shifts_registerId` ON `pos_shifts` (`registerId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `register_cash_movements` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `registerId` TEXT NOT NULL, `shiftId` TEXT NOT NULL, `movementType` TEXT NOT NULL, `amount` TEXT NOT NULL, `reason` TEXT NOT NULL, `createdByName` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`shiftId`) REFERENCES `pos_shifts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_register_cash_movements_userId_companyId` ON `register_cash_movements` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_register_cash_movements_shiftId` ON `register_cash_movements` (`shiftId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `suspended_carts` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `registerId` TEXT NOT NULL, `label` TEXT NOT NULL, `partyId` TEXT NOT NULL, `itemsJson` TEXT NOT NULL, `invoiceDiscount` TEXT NOT NULL, `notes` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`companyId`) REFERENCES `companies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_suspended_carts_userId_companyId` ON `suspended_carts` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_suspended_carts_companyId` ON `suspended_carts` (`companyId`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `whatsapp_templates` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `companyId` TEXT NOT NULL, `reportType` TEXT NOT NULL, `title` TEXT NOT NULL, `templateBody` TEXT NOT NULL, `custom` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`companyId`) REFERENCES `companies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_whatsapp_templates_userId_companyId` ON `whatsapp_templates` (`userId`, `companyId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_whatsapp_templates_companyId` ON `whatsapp_templates` (`companyId`)")

        sqlite.execSQL("INSERT INTO companies VALUES ('c_mig','u1','Legacy Traders','','Retail','','','','','','','Lahore','Pakistan','PKR','Asia/Karachi','2026-07-01','2027-06-30','',0,1000,1000)")
        sqlite.execSQL("INSERT INTO accounts VALUES ('a_mig','u1','c_mig','1010','Cash in Hand','ASSET','CASH','1000.00',1,0,1000)")
        sqlite.execSQL("INSERT INTO parties VALUES ('p_mig','u1','c_mig','Legacy Customer','CUSTOMER','','','','Lahore','','0.00',0,'0.00',1,'',0,1000)")
        sqlite.execSQL("INSERT INTO items VALUES ('i_mig','u1','c_mig','LEG-1','','Sugar 1kg','General','KG','150.00','120.00','0.00','5.000','10.000','WEIGHTED_AVG',0,'','',0,1000)")
        sqlite.execSQL("INSERT INTO vouchers VALUES ('v_mig','u1','c_mig','SINV-0001','SALES_INVOICE','POSTED','2026-07-02','','p_mig','a_mig','','','','150.00','0.00','0.00','150.00','','',0,'','','','[]','0.00','0.00','0.00','',0,'u1',1000,1000)")
        sqlite.execSQL("PRAGMA user_version = 2;")
        sqlite.close()

        val migratedDb = Room.databaseBuilder(context, NexbookDatabase::class.java, dbFile.name)
            .addMigrations(
                NexbookDatabase.MIGRATION_1_2,
                NexbookDatabase.MIGRATION_2_3,
                NexbookDatabase.MIGRATION_3_4,
                NexbookDatabase.MIGRATION_4_5,
                NexbookDatabase.MIGRATION_5_6,
                NexbookDatabase.MIGRATION_6_7
            )
            .allowMainThreadQueries()
            .build()

        val companies = migratedDb.companyDao().getCompanies("u1")
        assertEquals(listOf("Legacy Traders"), companies.map { it.name })
        val items = migratedDb.itemDao().getItems("u1", "c_mig")
        assertEquals("GOODS", items.first().itemType)
        val accounts = migratedDb.accountDao().getAccounts("u1", "c_mig")
        assertEquals("ASSETS", accounts.first().accountGroup)

        // Verify all new master tables work post-migration
        val brand = Brand("b1", "u1", "c_mig", "NexBrand", "NexCorp")
        migratedDb.masterDao().upsertBrand(brand.toEntity())
        assertEquals(listOf("NexBrand"), migratedDb.masterDao().getBrands("u1", "c_mig").map { it.name })

        // Verify v4/v5 auth & plan cache tables work post-migration
        val cachedUser = CachedBusinessUserEntity(
            id = "al_noor",
            username = "al_noor",
            displayName = "Al Noor Manager",
            businessName = "Al Noor Traders",
            contactEmail = "owner@alnoor.pk",
            tenantUid = "biz_0123456789abcdef",
            planId = "PRO",
            status = "ACTIVE",
            passwordSalt = "c2FsdA==",
            passwordHash = "pbkdf2$1234",
            expiresAtEpochMs = 0L,
            updatedAtEpochMs = 2000L
        )
        migratedDb.businessAuthCacheDao().upsertBusinessUser(cachedUser)
        migratedDb.businessAuthCacheDao().upsertPlan(PlanDefaults.forTier(SubscriptionPlanTier.PRO).toEntity())
        assertEquals("biz_0123456789abcdef", migratedDb.businessAuthCacheDao().getBusinessUser("al_noor")?.tenantUid)
        assertEquals("al_noor", migratedDb.businessAuthCacheDao().getBusinessUserByEmail("owner@alnoor.pk")?.id)
        val cachedPro = migratedDb.businessAuthCacheDao().getPlan("PRO")
        assertEquals(3, cachedPro?.maxCompanies)
        assertEquals("MONTHLY", cachedPro?.billingCycle)
        assertTrue(cachedPro?.isActive == true)
        assertEquals(3, cachedPro?.maxBranches)

        // Verify v7 erp_records table works post-migration
        migratedDb.erpRecordDao().upsert(
            ErpRecordEntity(
                id = "erp_mig_1",
                userId = "u1",
                companyId = "c_mig",
                branchId = "",
                recordKind = "BRANCH",
                title = "Main Branch",
                code = "BR-01",
                status = "ACTIVE",
                payloadJson = "{}",
                updatedAtEpochMs = 2000L
            )
        )
        assertEquals("Main Branch", migratedDb.erpRecordDao().getById("erp_mig_1", "u1")?.title)

        migratedDb.close()
        dbFile.delete()
        Unit
    }

    @Test
    fun `DemoDataSeeder seeds MAXBOOK DEMO dataset completely isolated from sync outbox and resets cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = com.nexbook.business.data.prefs.AppPreferencesStore(context)
        DemoDataSeeder.seedIfEmpty(db, prefs)

        val demoUid = DemoConstants.DEMO_TENANT_UID
        val demoCid = DemoConstants.DEMO_COMPANY_ID
        val companies = db.companyDao().getCompanies(demoUid)
        assertEquals(1, companies.size)
        assertEquals("MAXBOOK DEMO", companies.first().name)
        assertTrue(db.partyDao().getParties(demoUid, demoCid).size >= 5)
        assertTrue(db.itemDao().getItems(demoUid, demoCid).size >= 6)
        assertTrue(db.voucherDao().getVouchers(demoUid, demoCid).isNotEmpty())
        assertTrue(db.posDao().getRegisters(demoUid, demoCid).isNotEmpty())

        // Crucially, demo mode must never enqueue cloud Firestore sync operations
        assertTrue(db.syncOperationDao().getPendingForUser(demoUid).isEmpty())

        // Mutate and reset demo sandbox cleanly
        db.partyDao().upsert(Party("extra_demo", demoUid, demoCid, "Temp Demo Party", PartyType.CUSTOMER).toEntity())
        assertTrue(db.partyDao().getParties(demoUid, demoCid).any { it.id == "extra_demo" })
        DemoDataSeeder.resetDemoDatabase(db, prefs)
        assertFalse(db.partyDao().getParties(demoUid, demoCid).any { it.id == "extra_demo" })
        assertEquals("MAXBOOK DEMO", db.companyDao().getCompanies(demoUid).first().name)
    }
}
