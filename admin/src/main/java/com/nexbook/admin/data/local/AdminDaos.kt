package com.nexbook.admin.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanDao {
    @Query("SELECT * FROM subscription_plans ORDER BY sortOrder ASC, priceAmount ASC, monthlyPricePkr ASC")
    fun observePlans(): Flow<List<PlanDefinitionEntity>>

    @Query("SELECT * FROM subscription_plans ORDER BY sortOrder ASC, priceAmount ASC, monthlyPricePkr ASC")
    suspend fun getPlans(): List<PlanDefinitionEntity>

    @Query("SELECT * FROM subscription_plans WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PlanDefinitionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(plans: List<PlanDefinitionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plan: PlanDefinitionEntity)

    @Query("DELETE FROM subscription_plans WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface BusinessUserDao {
    @Query("SELECT * FROM business_users ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<BusinessUserEntity>>

    @Query("SELECT * FROM business_users ORDER BY updatedAtEpochMs DESC")
    suspend fun getAll(): List<BusinessUserEntity>

    @Query("SELECT * FROM business_users WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BusinessUserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: BusinessUserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(users: List<BusinessUserEntity>)

    @Query("DELETE FROM business_users WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PlatformAdminDao {
    @Query("SELECT * FROM platform_admins ORDER BY addedAtEpochMs ASC")
    fun observeAdmins(): Flow<List<PlatformAdminEntity>>

    @Query("SELECT * FROM platform_admins WHERE uid = :uid LIMIT 1")
    suspend fun getByUid(uid: String): PlatformAdminEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(admin: PlatformAdminEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(admins: List<PlatformAdminEntity>)

    @Query("DELETE FROM platform_admins WHERE uid = :uid")
    suspend fun deleteByUid(uid: String)
}

@Dao
interface PlatformAdminInviteDao {
    @Query("SELECT * FROM platform_admin_invites ORDER BY invitedAtEpochMs DESC")
    fun observeInvites(): Flow<List<PlatformAdminInviteEntity>>

    @Query("SELECT * FROM platform_admin_invites WHERE emailLower = :emailLower LIMIT 1")
    suspend fun getByEmail(emailLower: String): PlatformAdminInviteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(invite: PlatformAdminInviteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(invites: List<PlatformAdminInviteEntity>)

    @Query("DELETE FROM platform_admin_invites WHERE emailLower = :emailLower")
    suspend fun deleteByEmail(emailLower: String)
}

@Dao
interface SubscriptionHistoryDao {
    @Query("SELECT * FROM subscription_history ORDER BY createdAtEpochMs DESC LIMIT 500")
    fun observeAll(): Flow<List<SubscriptionHistoryEntity>>

    @Query("SELECT * FROM subscription_history WHERE tenantUid = :tenantUid ORDER BY createdAtEpochMs DESC")
    suspend fun getByTenant(tenantUid: String): List<SubscriptionHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SubscriptionHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SubscriptionHistoryEntity>)
}

@Dao
interface AdminAccountDao {
    @Query("SELECT * FROM admin_accounts ORDER BY code ASC")
    fun observeAll(): Flow<List<AdminAccountEntity>>

    @Query("SELECT * FROM admin_accounts ORDER BY code ASC")
    suspend fun getAll(): List<AdminAccountEntity>

    @Query("SELECT * FROM admin_accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AdminAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: AdminAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(accounts: List<AdminAccountEntity>)
}

@Dao
interface AdminJournalDao {
    @Query("SELECT * FROM admin_journal_entries ORDER BY entryDateIso DESC, createdAtEpochMs DESC")
    fun observeAll(): Flow<List<AdminJournalEntryEntity>>

    @Query("SELECT * FROM admin_journal_entries ORDER BY entryDateIso DESC, createdAtEpochMs DESC")
    suspend fun getAll(): List<AdminJournalEntryEntity>

    @Query("SELECT * FROM admin_journal_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AdminJournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AdminJournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<AdminJournalEntryEntity>)
}

@Dao
interface AdminTaxRateDao {
    @Query("SELECT * FROM admin_tax_rates ORDER BY ratePercent ASC")
    fun observeAll(): Flow<List<AdminTaxRateEntity>>

    @Query("SELECT * FROM admin_tax_rates ORDER BY ratePercent ASC")
    suspend fun getAll(): List<AdminTaxRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rate: AdminTaxRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rates: List<AdminTaxRateEntity>)

    @Query("DELETE FROM admin_tax_rates WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AdminCounterpartyDao {
    @Query("SELECT * FROM admin_counterparties ORDER BY name ASC")
    fun observeAll(): Flow<List<AdminCounterpartyEntity>>

    @Query("SELECT * FROM admin_counterparties ORDER BY name ASC")
    suspend fun getAll(): List<AdminCounterpartyEntity>

    @Query("SELECT * FROM admin_counterparties WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AdminCounterpartyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AdminCounterpartyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AdminCounterpartyEntity>)

    @Query("DELETE FROM admin_counterparties WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AdminInvoiceDao {
    @Query("SELECT * FROM admin_invoices ORDER BY issueDateIso DESC, createdAtEpochMs DESC")
    fun observeAll(): Flow<List<AdminInvoiceEntity>>

    @Query("SELECT * FROM admin_invoices ORDER BY issueDateIso DESC, createdAtEpochMs DESC")
    suspend fun getAll(): List<AdminInvoiceEntity>

    @Query("SELECT * FROM admin_invoices WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AdminInvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(invoice: AdminInvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(invoices: List<AdminInvoiceEntity>)

    @Query("DELETE FROM admin_invoices WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AdminPaymentDao {
    @Query("SELECT * FROM admin_payments ORDER BY paymentDateIso DESC, createdAtEpochMs DESC")
    fun observeAll(): Flow<List<AdminPaymentEntity>>

    @Query("SELECT * FROM admin_payments ORDER BY paymentDateIso DESC, createdAtEpochMs DESC")
    suspend fun getAll(): List<AdminPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(payment: AdminPaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(payments: List<AdminPaymentEntity>)

    @Query("DELETE FROM admin_payments WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AdminAuditDao {
    @Query("SELECT * FROM admin_audit_logs ORDER BY createdAtEpochMs DESC LIMIT 250")
    fun observeLogs(): Flow<List<AdminAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: AdminAuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(logs: List<AdminAuditLogEntity>)
}

@Dao
interface AdminSyncOutboxDao {
    @Query("SELECT * FROM admin_sync_outbox ORDER BY createdAtEpochMs ASC")
    suspend fun getPending(): List<AdminSyncOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(op: AdminSyncOutboxEntity)

    @Query("DELETE FROM admin_sync_outbox WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AdminSupportDao {
    @Query("SELECT * FROM admin_support_tickets ORDER BY lastActivityAtEpochMs DESC")
    fun observeTickets(): Flow<List<AdminSupportTicketEntity>>

    @Query("SELECT * FROM admin_support_tickets WHERE id = :ticketId LIMIT 1")
    suspend fun getTicketById(ticketId: String): AdminSupportTicketEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTicket(ticket: AdminSupportTicketEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTickets(tickets: List<AdminSupportTicketEntity>)

    @Query("SELECT * FROM admin_support_messages WHERE ticketId = :ticketId ORDER BY createdAtEpochMs ASC")
    fun observeMessages(ticketId: String): Flow<List<AdminSupportMessageEntity>>

    @Query("SELECT * FROM admin_support_messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): AdminSupportMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: AdminSupportMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<AdminSupportMessageEntity>)

    @Query("SELECT * FROM admin_support_internal_notes WHERE ticketId = :ticketId ORDER BY createdAtEpochMs DESC")
    fun observeInternalNotes(ticketId: String): Flow<List<AdminSupportInternalNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInternalNote(note: AdminSupportInternalNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInternalNotes(notes: List<AdminSupportInternalNoteEntity>)

    @Query("SELECT * FROM admin_support_history WHERE ticketId = :ticketId ORDER BY createdAtEpochMs DESC")
    fun observeHistory(ticketId: String): Flow<List<AdminSupportHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: AdminSupportHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistoryList(items: List<AdminSupportHistoryEntity>)

    @Query("SELECT * FROM admin_support_notifications ORDER BY createdAtEpochMs DESC LIMIT 120")
    fun observeNotifications(): Flow<List<AdminSupportNotificationEntity>>

    @Query("SELECT * FROM admin_support_notifications")
    suspend fun getNotifications(): List<AdminSupportNotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(notification: AdminSupportNotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotifications(notifications: List<AdminSupportNotificationEntity>)

    @Query("UPDATE admin_support_notifications SET isRead = 1, readAtEpochMs = :readAt WHERE id = :id")
    suspend fun markNotificationRead(id: String, readAt: Long)

    @Query("UPDATE admin_support_notifications SET isRead = 1, readAtEpochMs = :readAt WHERE isRead = 0")
    suspend fun markAllNotificationsRead(readAt: Long)
}

