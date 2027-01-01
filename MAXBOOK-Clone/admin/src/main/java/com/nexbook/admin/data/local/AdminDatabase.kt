package com.nexbook.admin.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlanDefinitionEntity::class,
        BusinessUserEntity::class,
        PlatformAdminEntity::class,
        PlatformAdminInviteEntity::class,
        SubscriptionHistoryEntity::class,
        AdminAccountEntity::class,
        AdminJournalEntryEntity::class,
        AdminTaxRateEntity::class,
        AdminCounterpartyEntity::class,
        AdminInvoiceEntity::class,
        AdminPaymentEntity::class,
        AdminAuditLogEntity::class,
        AdminSyncOutboxEntity::class,
        AdminSupportTicketEntity::class,
        AdminSupportMessageEntity::class,
        AdminSupportInternalNoteEntity::class,
        AdminSupportHistoryEntity::class,
        AdminSupportNotificationEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AdminDatabase : RoomDatabase() {
    abstract fun planDao(): PlanDao
    abstract fun businessUserDao(): BusinessUserDao
    abstract fun platformAdminDao(): PlatformAdminDao
    abstract fun platformAdminInviteDao(): PlatformAdminInviteDao
    abstract fun subscriptionHistoryDao(): SubscriptionHistoryDao
    abstract fun adminAccountDao(): AdminAccountDao
    abstract fun adminJournalDao(): AdminJournalDao
    abstract fun adminTaxRateDao(): AdminTaxRateDao
    abstract fun adminCounterpartyDao(): AdminCounterpartyDao
    abstract fun adminInvoiceDao(): AdminInvoiceDao
    abstract fun adminPaymentDao(): AdminPaymentDao
    abstract fun auditDao(): AdminAuditDao
    abstract fun syncOutboxDao(): AdminSyncOutboxDao
    abstract fun supportDao(): AdminSupportDao

    companion object {
        const val DB_NAME = "nexbook_admin.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN billingCycle TEXT NOT NULL DEFAULT 'MONTHLY'")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN durationDays INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'PKR'")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN priceAmount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN trialDays INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN isSystemPlan INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 10")
                db.execSQL("UPDATE subscription_plans SET priceAmount = monthlyPricePkr WHERE priceAmount = 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS platform_admin_invites (
                        emailLower TEXT NOT NULL PRIMARY KEY,
                        email TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        roleLabel TEXT NOT NULL,
                        invitedByUid TEXT NOT NULL,
                        invitedByEmail TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        invitedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS subscription_history (
                        id TEXT NOT NULL PRIMARY KEY,
                        tenantUid TEXT NOT NULL,
                        usernameLower TEXT NOT NULL,
                        businessName TEXT NOT NULL,
                        previousPlanId TEXT NOT NULL,
                        newPlanId TEXT NOT NULL,
                        action TEXT NOT NULL,
                        amountCharged TEXT NOT NULL,
                        currencyCode TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        actorUid TEXT NOT NULL,
                        actorEmail TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_subscription_history_tenantUid ON subscription_history(tenantUid)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_subscription_history_createdAtEpochMs ON subscription_history(createdAtEpochMs)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_accounts (
                        id TEXT NOT NULL PRIMARY KEY,
                        code TEXT NOT NULL,
                        name TEXT NOT NULL,
                        type TEXT NOT NULL,
                        subType TEXT NOT NULL,
                        openingBalance TEXT NOT NULL,
                        systemAccount INTEGER NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_accounts_code ON admin_accounts(code)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_journal_entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        entryNumber TEXT NOT NULL,
                        entryDateIso TEXT NOT NULL,
                        sourceType TEXT NOT NULL,
                        sourceId TEXT NOT NULL,
                        memo TEXT NOT NULL,
                        linesJson TEXT NOT NULL,
                        totalDebit TEXT NOT NULL,
                        totalCredit TEXT NOT NULL,
                        reversed INTEGER NOT NULL,
                        createdByUid TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_journal_entries_entryDateIso ON admin_journal_entries(entryDateIso)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_journal_entries_createdAtEpochMs ON admin_journal_entries(createdAtEpochMs)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_tax_rates (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        code TEXT NOT NULL,
                        ratePercent TEXT NOT NULL,
                        isDefault INTEGER NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_counterparties (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        type TEXT NOT NULL,
                        tenantUid TEXT NOT NULL,
                        phoneE164 TEXT NOT NULL,
                        email TEXT NOT NULL,
                        address TEXT NOT NULL,
                        country TEXT NOT NULL,
                        taxId TEXT NOT NULL,
                        openingBalance TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_counterparties_tenantUid ON admin_counterparties(tenantUid)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_invoices (
                        id TEXT NOT NULL PRIMARY KEY,
                        docType TEXT NOT NULL,
                        docNumber TEXT NOT NULL,
                        counterpartyId TEXT NOT NULL,
                        counterpartyName TEXT NOT NULL,
                        counterpartyPhone TEXT NOT NULL,
                        counterpartyEmail TEXT NOT NULL,
                        tenantUid TEXT NOT NULL,
                        planId TEXT NOT NULL,
                        issueDateIso TEXT NOT NULL,
                        dueDateIso TEXT NOT NULL,
                        currencyCode TEXT NOT NULL,
                        linesJson TEXT NOT NULL,
                        subtotal TEXT NOT NULL,
                        taxAmount TEXT NOT NULL,
                        discountAmount TEXT NOT NULL,
                        totalAmount TEXT NOT NULL,
                        paidAmount TEXT NOT NULL,
                        status TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        journalEntryId TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_invoices_issueDateIso ON admin_invoices(issueDateIso)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_invoices_counterpartyId ON admin_invoices(counterpartyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_invoices_tenantUid ON admin_invoices(tenantUid)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_payments (
                        id TEXT NOT NULL PRIMARY KEY,
                        receiptNumber TEXT NOT NULL,
                        direction TEXT NOT NULL,
                        counterpartyId TEXT NOT NULL,
                        counterpartyName TEXT NOT NULL,
                        invoiceId TEXT NOT NULL,
                        invoiceNumber TEXT NOT NULL,
                        paymentDateIso TEXT NOT NULL,
                        methodAccountId TEXT NOT NULL,
                        methodName TEXT NOT NULL,
                        currencyCode TEXT NOT NULL,
                        amount TEXT NOT NULL,
                        referenceNo TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        journalEntryId TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_payments_paymentDateIso ON admin_payments(paymentDateIso)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_payments_invoiceId ON admin_payments(invoiceId)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_support_tickets (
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
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_support_tickets_tenantUid ON admin_support_tickets(tenantUid)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_support_tickets_status ON admin_support_tickets(status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_support_tickets_lastActivityAtEpochMs ON admin_support_tickets(lastActivityAtEpochMs)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_support_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        ticketId TEXT NOT NULL,
                        senderUid TEXT NOT NULL,
                        senderName TEXT NOT NULL,
                        senderRole TEXT NOT NULL,
                        body TEXT NOT NULL,
                        attachmentsJson TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        deliveryState TEXT NOT NULL,
                        readByBusinessAtEpochMs INTEGER NOT NULL,
                        readByAdminAtEpochMs INTEGER NOT NULL,
                        errorMessage TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_support_messages_ticketId_createdAtEpochMs ON admin_support_messages(ticketId, createdAtEpochMs)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_support_internal_notes (
                        id TEXT NOT NULL PRIMARY KEY,
                        ticketId TEXT NOT NULL,
                        authorUid TEXT NOT NULL,
                        authorEmail TEXT NOT NULL,
                        authorName TEXT NOT NULL,
                        body TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_support_internal_notes_ticketId_createdAtEpochMs ON admin_support_internal_notes(ticketId, createdAtEpochMs)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_support_history (
                        id TEXT NOT NULL PRIMARY KEY,
                        ticketId TEXT NOT NULL,
                        actorUid TEXT NOT NULL,
                        actorName TEXT NOT NULL,
                        actorRole TEXT NOT NULL,
                        eventType TEXT NOT NULL,
                        fromValue TEXT NOT NULL,
                        toValue TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_support_history_ticketId_createdAtEpochMs ON admin_support_history(ticketId, createdAtEpochMs)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_support_notifications (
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
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_support_notifications_createdAtEpochMs ON admin_support_notifications(createdAtEpochMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_support_notifications_ticketId ON admin_support_notifications(ticketId)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN maxBranches INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN crmEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN procurementEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN manufacturingEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN hrPayrollEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN projectsEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN advancedFinanceEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN biAnalyticsEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE subscription_plans ADD COLUMN automationEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: AdminDatabase? = null

        fun getInstance(context: Context): AdminDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AdminDatabase::class.java,
                    DB_NAME
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }

        fun clearInstance() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
