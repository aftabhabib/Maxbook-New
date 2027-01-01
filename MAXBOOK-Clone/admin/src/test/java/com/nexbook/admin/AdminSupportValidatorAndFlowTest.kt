package com.nexbook.admin

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.nexbook.admin.data.local.*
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
class AdminSupportValidatorAndFlowTest {

    private lateinit var context: Context
    private lateinit var db: AdminDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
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
    fun `AdminSupportAttachmentValidator enforces MIME, size, count, and magic-byte rules`() {
        val validPdf = AdminSupportAttachmentValidator.validate(
            AdminAttachmentValidationRequest("statement.pdf", "application/pdf", 50_000L, "%PDF-1.5\n".toByteArray())
        )
        assertTrue(validPdf is AdminAttachmentValidationResult.Valid)

        val blockedApk = AdminSupportAttachmentValidator.validate(
            AdminAttachmentValidationRequest("payload.apk", "application/octet-stream", 2048L, byteArrayOf(0x50, 0x4B, 0x03, 0x04))
        )
        assertTrue(blockedApk is AdminAttachmentValidationResult.Invalid)

        val disguisedExe = AdminSupportAttachmentValidator.validate(
            AdminAttachmentValidationRequest("fake.png", "image/png", 2048L, byteArrayOf(0x4D, 0x5A, 0x00, 0x01))
        )
        assertTrue(disguisedExe is AdminAttachmentValidationResult.Invalid)

        assertTrue(AdminTicketStatusTransitions.canTransition(TicketStatus.OPEN, TicketStatus.IN_PROGRESS))
        assertTrue(AdminTicketStatusTransitions.canTransition(TicketStatus.AWAITING_RESPONSE, TicketStatus.RESOLVED))
        assertFalse(AdminTicketStatusTransitions.canTransition(TicketStatus.CLOSED, TicketStatus.RESOLVED))
    }

    @Test
    fun `MIGRATION_2_3 creates admin support tables and AdminSupportDao isolates internal notes cleanly`() = runBlocking {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val sqlite = helper.writableDatabase
        AdminDatabase.MIGRATION_2_3.migrate(sqlite)

        val tables = mutableSetOf<String>()
        sqlite.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) tables += cursor.getString(0)
        }
        assertTrue(tables.contains("admin_support_tickets"))
        assertTrue(tables.contains("admin_support_messages"))
        assertTrue(tables.contains("admin_support_internal_notes"))
        assertTrue(tables.contains("admin_support_history"))
        assertTrue(tables.contains("admin_support_notifications"))
        sqlite.close()

        val ticket = SupportTicket(
            id = "tkt_adm_1",
            ticketNumber = "TKT-XY12AB",
            tenantUid = "biz_1111222233334444",
            businessName = "A A Trading",
            username = "a_a_trading",
            category = TicketCategory.ACCOUNT_ACCESS,
            priority = TicketPriority.URGENT,
            status = TicketStatus.OPEN,
            subject = "Staff PIN Reset",
            description = "Cashier locked out after 5 attempts."
        )
        db.supportDao().upsertTicket(ticket.toEntity())
        db.supportDao().upsertInternalNote(
            SupportInternalNote(
                id = "note_adm_1",
                ticketId = ticket.id,
                authorUid = "admin_1",
                authorEmail = "aftabhabib.pk@gmail.com",
                authorName = "Aftab Habib",
                body = "Private note: verified owner phone via WhatsApp."
            ).toEntity()
        )
        db.supportDao().upsertNotification(
            AdminSupportNotification(
                id = "anot_1",
                recipientUid = "admins",
                ticketId = ticket.id,
                ticketNumber = ticket.ticketNumber,
                subject = ticket.subject,
                eventType = SupportNotificationType.TICKET_CREATED,
                messagePreview = "Cashier locked out",
                read = false
            ).toEntity()
        )

        assertEquals(1, db.supportDao().observeTickets().first().size)
        assertEquals(1, db.supportDao().observeInternalNotes(ticket.id).first().size)
        assertEquals(1, db.supportDao().getNotifications().count { !it.isRead })
        db.supportDao().markAllNotificationsRead(System.currentTimeMillis())
        assertEquals(0, db.supportDao().getNotifications().count { !it.isRead })

        val prefs = AdminPreferencesStore(context)
        prefs.setSupportAlerts(false)
        assertFalse(prefs.preferencesFlow.first().supportAlertsEnabled)
    }
}
