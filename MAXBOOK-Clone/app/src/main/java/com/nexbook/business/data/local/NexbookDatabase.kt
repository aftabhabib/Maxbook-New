package com.nexbook.business.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CompanyEntity::class,
        AccountEntity::class,
        PartyEntity::class,
        WarehouseEntity::class,
        ItemEntity::class,
        VoucherEntity::class,
        VoucherLineEntity::class,
        JournalEntryEntity::class,
        JournalLineEntity::class,
        StockMovementEntity::class,
        TeamMemberEntity::class,
        AuditEventEntity::class,
        SyncOperationEntity::class,
        PosRegisterEntity::class,
        PosShiftEntity::class,
        RegisterCashMovementEntity::class,
        SuspendedCartEntity::class,
        WhatsAppTemplateEntity::class,
        PartyGroupEntity::class,
        ItemCategoryEntity::class,
        UnitOfMeasureEntity::class,
        BrandEntity::class,
        TaxRateEntity::class,
        PriceListEntity::class,
        PaymentModeEntity::class,
        VoucherSeriesEntity::class,
        RegionalLocationEntity::class,
        CachedBusinessUserEntity::class,
        CachedPlanEntity::class,
        SupportTicketEntity::class,
        SupportMessageEntity::class,
        SupportHistoryEntity::class,
        SupportNotificationEntity::class,
        ErpRecordEntity::class
    ],
    version = 7,
    exportSchema = true
)
abstract class NexbookDatabase : RoomDatabase() {
    abstract fun companyDao(): CompanyDao
    abstract fun accountDao(): AccountDao
    abstract fun partyDao(): PartyDao
    abstract fun warehouseDao(): WarehouseDao
    abstract fun itemDao(): ItemDao
    abstract fun voucherDao(): VoucherDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun adminDao(): AdminDao
    abstract fun posDao(): PosDao
    abstract fun whatsAppTemplateDao(): WhatsAppTemplateDao
    abstract fun syncOperationDao(): SyncOperationDao
    abstract fun masterDao(): MasterDao
    abstract fun businessAuthCacheDao(): BusinessAuthCacheDao
    abstract fun supportDao(): SupportDao
    abstract fun erpRecordDao(): ErpRecordDao

    companion object {
        const val DB_NAME = "nexbook_business.db"
        const val DB_DEMO_NAME = "nexbook_demo.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE companies ADD COLUMN website TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE companies ADD COLUMN logoBase64 TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE items ADD COLUMN imageBase64 TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE vouchers ADD COLUMN posTransaction INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vouchers ADD COLUMN registerId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vouchers ADD COLUMN shiftId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vouchers ADD COLUMN cashierName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vouchers ADD COLUMN paymentBreakdownJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE vouchers ADD COLUMN paidAmount TEXT NOT NULL DEFAULT '0.00'")
                db.execSQL("ALTER TABLE vouchers ADD COLUMN changeAmount TEXT NOT NULL DEFAULT '0.00'")
                db.execSQL("ALTER TABLE vouchers ADD COLUMN invoiceDiscountAmount TEXT NOT NULL DEFAULT '0.00'")
                db.execSQL("ALTER TABLE vouchers ADD COLUMN returnSourceVoucherId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vouchers ADD COLUMN reprintCount INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pos_registers (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        code TEXT NOT NULL,
                        warehouseId TEXT NOT NULL,
                        cashAccountId TEXT NOT NULL,
                        bankAccountId TEXT NOT NULL,
                        receiptHeader TEXT NOT NULL,
                        receiptFooter TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pos_registers_userId_companyId ON pos_registers(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pos_registers_companyId ON pos_registers(companyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pos_shifts (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        registerId TEXT NOT NULL,
                        cashierUid TEXT NOT NULL,
                        cashierName TEXT NOT NULL,
                        status TEXT NOT NULL,
                        openedAtEpochMs INTEGER NOT NULL,
                        closedAtEpochMs INTEGER NOT NULL,
                        openingFloat TEXT NOT NULL,
                        cashSalesTotal TEXT NOT NULL,
                        bankSalesTotal TEXT NOT NULL,
                        cardSalesTotal TEXT NOT NULL,
                        creditSalesTotal TEXT NOT NULL,
                        cashRefundsTotal TEXT NOT NULL,
                        cashInTotal TEXT NOT NULL,
                        cashOutTotal TEXT NOT NULL,
                        expectedCash TEXT NOT NULL,
                        actualCashCounted TEXT NOT NULL,
                        cashVariance TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(registerId) REFERENCES pos_registers(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pos_shifts_userId_companyId ON pos_shifts(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pos_shifts_registerId ON pos_shifts(registerId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS register_cash_movements (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        registerId TEXT NOT NULL,
                        shiftId TEXT NOT NULL,
                        movementType TEXT NOT NULL,
                        amount TEXT NOT NULL,
                        reason TEXT NOT NULL,
                        createdByName TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(shiftId) REFERENCES pos_shifts(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_register_cash_movements_userId_companyId ON register_cash_movements(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_register_cash_movements_shiftId ON register_cash_movements(shiftId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS suspended_carts (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        registerId TEXT NOT NULL,
                        label TEXT NOT NULL,
                        partyId TEXT NOT NULL,
                        itemsJson TEXT NOT NULL,
                        invoiceDiscount TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_suspended_carts_userId_companyId ON suspended_carts(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_suspended_carts_companyId ON suspended_carts(companyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS whatsapp_templates (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        reportType TEXT NOT NULL,
                        title TEXT NOT NULL,
                        templateBody TEXT NOT NULL,
                        custom INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_whatsapp_templates_userId_companyId ON whatsapp_templates(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_whatsapp_templates_companyId ON whatsapp_templates(companyId)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accounts ADD COLUMN accountGroup TEXT NOT NULL DEFAULT 'ASSETS'")
                db.execSQL("ALTER TABLE accounts ADD COLUMN parentAccountId TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE parties ADD COLUMN groupId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE parties ADD COLUMN contactPerson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE parties ADD COLUMN whatsappE164 TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE parties ADD COLUMN shippingAddress TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE parties ADD COLUMN state TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE parties ADD COLUMN country TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE items ADD COLUMN itemType TEXT NOT NULL DEFAULT 'GOODS'")
                db.execSQL("ALTER TABLE items ADD COLUMN itemCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE items ADD COLUMN subcategory TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE items ADD COLUMN brandId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE items ADD COLUMN brandName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE items ADD COLUMN wholesalePrice TEXT NOT NULL DEFAULT '0.00'")
                db.execSQL("ALTER TABLE items ADD COLUMN discountPercent TEXT NOT NULL DEFAULT '0.00'")
                db.execSQL("ALTER TABLE items ADD COLUMN minStockLevel TEXT NOT NULL DEFAULT '0.000'")
                db.execSQL("ALTER TABLE items ADD COLUMN maxStockLevel TEXT NOT NULL DEFAULT '0.000'")
                db.execSQL("ALTER TABLE items ADD COLUMN serialNumbersJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE items ADD COLUMN imeiSupported INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE items ADD COLUMN description TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE vouchers ADD COLUMN paymentModeId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vouchers ADD COLUMN priceListId TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS party_groups (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        defaultDiscountPercent TEXT NOT NULL,
                        defaultCreditLimit TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_party_groups_userId_companyId ON party_groups(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_party_groups_companyId ON party_groups(companyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS item_categories (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        parentCategoryId TEXT NOT NULL,
                        parentCategoryName TEXT NOT NULL,
                        description TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_item_categories_userId_companyId ON item_categories(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_item_categories_companyId ON item_categories(companyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS units_of_measure (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        symbol TEXT NOT NULL,
                        baseUnitId TEXT NOT NULL,
                        conversionFactor TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_units_of_measure_userId_companyId ON units_of_measure(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_units_of_measure_companyId ON units_of_measure(companyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS brands (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        manufacturer TEXT NOT NULL,
                        description TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_brands_userId_companyId ON brands(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_brands_companyId ON brands(companyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tax_rates (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        code TEXT NOT NULL,
                        ratePercent TEXT NOT NULL,
                        taxType TEXT NOT NULL,
                        inclusive INTEGER NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tax_rates_userId_companyId ON tax_rates(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tax_rates_companyId ON tax_rates(companyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS price_lists (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        code TEXT NOT NULL,
                        currencyCode TEXT NOT NULL,
                        adjustmentType TEXT NOT NULL,
                        percentageAdjustment TEXT NOT NULL,
                        itemOverridesJson TEXT NOT NULL,
                        description TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_price_lists_userId_companyId ON price_lists(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_price_lists_companyId ON price_lists(companyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS payment_modes (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        modeType TEXT NOT NULL,
                        linkedAccountId TEXT NOT NULL,
                        instructions TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_payment_modes_userId_companyId ON payment_modes(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_payment_modes_companyId ON payment_modes(companyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS voucher_series (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        voucherType TEXT NOT NULL,
                        name TEXT NOT NULL,
                        prefix TEXT NOT NULL,
                        nextNumber INTEGER NOT NULL,
                        paddingLength INTEGER NOT NULL,
                        suffix TEXT NOT NULL,
                        resetPolicy TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_voucher_series_userId_companyId ON voucher_series(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_voucher_series_companyId ON voucher_series(companyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS regional_locations (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        countryName TEXT NOT NULL,
                        countryCode TEXT NOT NULL,
                        stateName TEXT NOT NULL,
                        stateCode TEXT NOT NULL,
                        currencyCode TEXT NOT NULL,
                        taxRegionCode TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_regional_locations_userId_companyId ON regional_locations(userId, companyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_regional_locations_companyId ON regional_locations(companyId)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cached_business_users (
                        id TEXT NOT NULL PRIMARY KEY,
                        username TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        businessName TEXT NOT NULL,
                        contactEmail TEXT NOT NULL,
                        tenantUid TEXT NOT NULL,
                        planId TEXT NOT NULL,
                        status TEXT NOT NULL,
                        passwordSalt TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        expiresAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cached_subscription_plans (
                        id TEXT NOT NULL PRIMARY KEY,
                        tier TEXT NOT NULL,
                        name TEXT NOT NULL,
                        tagline TEXT NOT NULL,
                        monthlyPricePkr INTEGER NOT NULL,
                        monthlyPriceUsd INTEGER NOT NULL,
                        maxCompanies INTEGER NOT NULL,
                        maxStaffUsers INTEGER NOT NULL,
                        maxItems INTEGER NOT NULL,
                        maxMonthlyVouchers INTEGER NOT NULL,
                        maxWarehouses INTEGER NOT NULL,
                        maxPosRegisters INTEGER NOT NULL,
                        posEnabled INTEGER NOT NULL,
                        thermalPrintingEnabled INTEGER NOT NULL,
                        customWhatsappTemplates INTEGER NOT NULL,
                        csvImportExport INTEGER NOT NULL,
                        backupRestoreEnabled INTEGER NOT NULL,
                        auditTrailEnabled INTEGER NOT NULL,
                        multiBranchSync INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN billingCycle TEXT NOT NULL DEFAULT 'MONTHLY'")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN durationDays INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'PKR'")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN priceAmount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN trialDays INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN isSystemPlan INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS support_tickets (
                        id TEXT NOT NULL PRIMARY KEY,
                        ticketNumber TEXT NOT NULL,
                        tenantUid TEXT NOT NULL,
                        businessName TEXT NOT NULL,
                        username TEXT NOT NULL,
                        submitterName TEXT NOT NULL,
                        submitterEmail TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        companyName TEXT NOT NULL,
                        category TEXT NOT NULL,
                        priority TEXT NOT NULL,
                        status TEXT NOT NULL,
                        subject TEXT NOT NULL,
                        description TEXT NOT NULL,
                        assignedAdminUid TEXT NOT NULL,
                        assignedAdminEmail TEXT NOT NULL,
                        assignedAdminName TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        lastActivityAtEpochMs INTEGER NOT NULL,
                        latestMessagePreview TEXT NOT NULL,
                        latestMessageSenderRole TEXT NOT NULL,
                        unreadByBusinessCount INTEGER NOT NULL,
                        unreadByAdminCount INTEGER NOT NULL,
                        attachmentCount INTEGER NOT NULL,
                        attachmentsJson TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_support_tickets_tenantUid ON support_tickets(tenantUid)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_support_tickets_lastActivityAtEpochMs ON support_tickets(lastActivityAtEpochMs)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS support_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        ticketId TEXT NOT NULL,
                        tenantUid TEXT NOT NULL,
                        senderUid TEXT NOT NULL,
                        senderName TEXT NOT NULL,
                        senderRole TEXT NOT NULL,
                        body TEXT NOT NULL,
                        attachmentsJson TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        deliveryState TEXT NOT NULL,
                        readByBusinessAtEpochMs INTEGER NOT NULL,
                        readByAdminAtEpochMs INTEGER NOT NULL,
                        errorMessage TEXT NOT NULL,
                        FOREIGN KEY(ticketId) REFERENCES support_tickets(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_support_messages_ticketId_createdAtEpochMs ON support_messages(ticketId, createdAtEpochMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_support_messages_tenantUid ON support_messages(tenantUid)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS support_history (
                        id TEXT NOT NULL PRIMARY KEY,
                        ticketId TEXT NOT NULL,
                        tenantUid TEXT NOT NULL,
                        actorUid TEXT NOT NULL,
                        actorName TEXT NOT NULL,
                        actorRole TEXT NOT NULL,
                        eventType TEXT NOT NULL,
                        fromValue TEXT NOT NULL,
                        toValue TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(ticketId) REFERENCES support_tickets(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_support_history_ticketId_createdAtEpochMs ON support_history(ticketId, createdAtEpochMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_support_history_tenantUid ON support_history(tenantUid)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS support_notifications (
                        id TEXT NOT NULL PRIMARY KEY,
                        recipientUid TEXT NOT NULL,
                        ticketId TEXT NOT NULL,
                        ticketNumber TEXT NOT NULL,
                        subject TEXT NOT NULL,
                        eventType TEXT NOT NULL,
                        messagePreview TEXT NOT NULL,
                        ticketStatus TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        isRead INTEGER NOT NULL,
                        readAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_support_notifications_recipientUid_createdAtEpochMs ON support_notifications(recipientUid, createdAtEpochMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_support_notifications_ticketId ON support_notifications(ticketId)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN maxBranches INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN crmEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN procurementEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN manufacturingEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN hrPayrollEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN projectsEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN advancedFinanceEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN biAnalyticsEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE cached_subscription_plans ADD COLUMN automationEnabled INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS erp_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        companyId TEXT NOT NULL,
                        branchId TEXT NOT NULL,
                        recordKind TEXT NOT NULL,
                        title TEXT NOT NULL,
                        code TEXT NOT NULL,
                        status TEXT NOT NULL,
                        payloadJson TEXT NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(companyId) REFERENCES companies(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_erp_records_userId_companyId_recordKind ON erp_records(userId, companyId, recordKind)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_erp_records_companyId ON erp_records(companyId)")
            }
        }

        @Volatile
        private var INSTANCE: NexbookDatabase? = null

        @Volatile
        private var DEMO_INSTANCE: NexbookDatabase? = null

        fun getInstance(context: Context): NexbookDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NexbookDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { INSTANCE = it }
            }

        fun getDemoInstance(context: Context): NexbookDatabase =
            DEMO_INSTANCE ?: synchronized(this) {
                DEMO_INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NexbookDatabase::class.java,
                    DB_DEMO_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { DEMO_INSTANCE = it }
            }

        fun create(context: Context): NexbookDatabase = getInstance(context)

        fun clearInstance() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
                DEMO_INSTANCE?.close()
                DEMO_INSTANCE = null
            }
        }
    }
}
