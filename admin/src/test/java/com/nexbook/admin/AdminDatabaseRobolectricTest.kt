package com.nexbook.admin

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nexbook.admin.data.local.AdminDatabase
import com.nexbook.admin.data.local.AdminSyncOutboxEntity
import com.nexbook.admin.data.local.toEntity
import com.nexbook.admin.data.prefs.AdminPreferencesStore
import com.nexbook.admin.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminDatabaseRobolectricTest {

    private lateinit var db: AdminDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AdminDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
        AdminDatabase.clearInstance()
    }

    @Test
    fun `AdminDatabase persists Lite Pro Max plans and BusinessUser accounts`() = runBlocking {
        val defaults = PlanDefaults.defaultPlans()
        db.planDao().upsertAll(defaults.map { it.toEntity() })
        assertEquals(3, db.planDao().getPlans().size)

        val salt = PasswordSecurity.generateSalt()
        val hash = PasswordSecurity.hashPassword("Secret#123", salt)
        val user = BusinessUserAccount(
            id = "lahore_pos",
            username = "lahore_pos",
            displayName = "Imran Khan",
            businessName = "Lahore Cash & Carry",
            tenantUid = PasswordSecurity.generateTenantUid(),
            planId = SubscriptionPlanTier.PRO.id,
            status = BusinessAccountStatus.ACTIVE,
            passwordSalt = salt,
            passwordHash = hash
        )
        db.businessUserDao().upsert(user.toEntity())
        val loaded = db.businessUserDao().getById("lahore_pos")?.toDomain()
        assertNotNull(loaded)
        assertEquals("Lahore Cash & Carry", loaded!!.businessName)
        assertTrue(PasswordSecurity.verifyPassword("Secret#123", loaded.passwordSalt, loaded.passwordHash))

        db.syncOutboxDao().upsert(
            AdminSyncOutboxEntity(
                id = "businessUsers:lahore_pos",
                collectionName = "businessUsers",
                documentId = "lahore_pos",
                operation = "UPSERT",
                payloadJson = "{}",
                status = AdminSyncStatus.PENDING.name,
                retryCount = 0,
                lastError = "",
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        assertEquals(1, db.syncOutboxDao().getPending().size)
    }

    @Test
    fun `AdminPreferencesStore persists dark and light theme modes`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AdminPreferencesStore(context)
        prefs.setThemeMode(AdminThemeMode.DARK)
        assertEquals(AdminThemeMode.DARK, prefs.preferencesFlow.first().themeMode)
        prefs.setThemeMode(AdminThemeMode.LIGHT)
        assertEquals(AdminThemeMode.LIGHT, prefs.preferencesFlow.first().themeMode)
    }

    @Test
    fun `AdminDatabase MIGRATION_1_2 preserves plans and enables invites history and billing tables`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("admin_migration_1_2_test.db")
        if (dbFile.exists()) dbFile.delete()

        val sqlite = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `subscription_plans` (`id` TEXT NOT NULL, `tier` TEXT NOT NULL, `name` TEXT NOT NULL, `tagline` TEXT NOT NULL, `monthlyPricePkr` INTEGER NOT NULL, `monthlyPriceUsd` INTEGER NOT NULL, `maxCompanies` INTEGER NOT NULL, `maxStaffUsers` INTEGER NOT NULL, `maxItems` INTEGER NOT NULL, `maxMonthlyVouchers` INTEGER NOT NULL, `maxWarehouses` INTEGER NOT NULL, `maxPosRegisters` INTEGER NOT NULL, `posEnabled` INTEGER NOT NULL, `thermalPrintingEnabled` INTEGER NOT NULL, `customWhatsappTemplates` INTEGER NOT NULL, `csvImportExport` INTEGER NOT NULL, `backupRestoreEnabled` INTEGER NOT NULL, `auditTrailEnabled` INTEGER NOT NULL, `multiBranchSync` INTEGER NOT NULL, `active` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `business_users` (`id` TEXT NOT NULL, `username` TEXT NOT NULL, `displayName` TEXT NOT NULL, `businessName` TEXT NOT NULL, `contactPhone` TEXT NOT NULL, `contactEmail` TEXT NOT NULL, `tenantUid` TEXT NOT NULL, `planId` TEXT NOT NULL, `status` TEXT NOT NULL, `passwordSalt` TEXT NOT NULL, `passwordHash` TEXT NOT NULL, `expiresAtEpochMs` INTEGER NOT NULL, `notes` TEXT NOT NULL, `createdByUid` TEXT NOT NULL, `createdByEmail` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_business_users_planId` ON `business_users` (`planId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_business_users_status` ON `business_users` (`status`)")
        sqlite.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_business_users_tenantUid` ON `business_users` (`tenantUid`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `platform_admins` (`uid` TEXT NOT NULL, `email` TEXT NOT NULL, `displayName` TEXT NOT NULL, `roleLabel` TEXT NOT NULL, `active` INTEGER NOT NULL, `addedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`uid`))")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `admin_audit_logs` (`id` TEXT NOT NULL, `actorUid` TEXT NOT NULL, `actorEmail` TEXT NOT NULL, `action` TEXT NOT NULL, `targetId` TEXT NOT NULL, `summary` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_admin_audit_logs_createdAtEpochMs` ON `admin_audit_logs` (`createdAtEpochMs`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `admin_sync_outbox` (`id` TEXT NOT NULL, `collectionName` TEXT NOT NULL, `documentId` TEXT NOT NULL, `operation` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `status` TEXT NOT NULL, `retryCount` INTEGER NOT NULL, `lastError` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_admin_sync_outbox_status` ON `admin_sync_outbox` (`status`)")
        sqlite.execSQL("INSERT INTO subscription_plans VALUES ('PRO','PRO','Pro','POS',7900,29,3,5,2500,-1,3,2,1,1,1,1,0,0,1,1,1000)")
        sqlite.execSQL("PRAGMA user_version = 1;")
        sqlite.close()

        val migratedDb = Room.databaseBuilder(context, AdminDatabase::class.java, dbFile.name)
            .addMigrations(AdminDatabase.MIGRATION_1_2, AdminDatabase.MIGRATION_2_3, AdminDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()

        val migratedPlans = migratedDb.planDao().getPlans()
        assertEquals(1, migratedPlans.size)
        assertEquals(7900, migratedPlans.first().priceAmount)
        assertEquals(-1, migratedPlans.first().maxBranches)

        val invite = PlatformAdminInvite(
            emailLower = "coadmin@nexbook.pk",
            email = "coadmin@nexbook.pk",
            displayName = "Co Admin",
            roleLabel = "Co-Admin"
        )
        migratedDb.platformAdminInviteDao().upsert(invite.toEntity())
        assertEquals("Co Admin", migratedDb.platformAdminInviteDao().getByEmail("coadmin@nexbook.pk")?.displayName)

        val history = SubscriptionHistoryRecord(
            id = "h1",
            tenantUid = "biz_abc",
            usernameLower = "al_noor",
            businessName = "Al Noor",
            previousPlanId = "LITE",
            newPlanId = "PRO",
            action = "PLAN_CHANGED",
            amountCharged = "7900.00"
        )
        migratedDb.subscriptionHistoryDao().upsert(history.toEntity())
        assertEquals("PRO", migratedDb.subscriptionHistoryDao().getByTenant("biz_abc").first().newPlanId)

        migratedDb.adminAccountDao().upsertAll(AdminAccountingDefaults.defaultAccounts().map { it.toEntity() })
        assertEquals(10, migratedDb.adminAccountDao().getAll().size)

        migratedDb.close()
        dbFile.delete()
        Unit
    }
}
