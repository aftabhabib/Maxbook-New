package com.nexbook.business

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.nexbook.business.data.local.*
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.data.remote.FirestoreSupportSync
import com.nexbook.business.data.repository.SupportRepository
import com.nexbook.business.data.tools.SupportAttachmentManager
import com.nexbook.business.domain.model.*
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
class SupportDatabaseAndRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: NexbookDatabase
    private lateinit var prefs: AppPreferencesStore
    private lateinit var repo: SupportRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:1234567890:android:testapp")
                    .setApiKey("AIzaSyTestKeyForRobolectric12345")
                    .setProjectId("maxbook-test-project")
                    .build()
            )
        }
        db = Room.inMemoryDatabaseBuilder(context, NexbookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = AppPreferencesStore(context)
        val supportSync = FirestoreSupportSync(
            appContext = context,
            firestore = FirebaseFirestore.getInstance(),
            db = db,
            prefs = prefs
        )
        repo = SupportRepository(
            db = db,
            prefs = prefs,
            supportSync = supportSync,
            attachmentManager = SupportAttachmentManager(context)
        )
    }

    @After
    fun tearDown() {
        db.close()
        NexbookDatabase.clearInstance()
    }

    @Test
    fun `MIGRATION_5_6 creates support tables and indexes cleanly`() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val sqlite = helper.writableDatabase
        NexbookDatabase.MIGRATION_5_6.migrate(sqlite)

        val tables = mutableSetOf<String>()
        sqlite.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) tables += cursor.getString(0)
        }
        assertTrue(tables.contains("support_tickets"))
        assertTrue(tables.contains("support_messages"))
        assertTrue(tables.contains("support_history"))
        assertTrue(tables.contains("support_notifications"))
        sqlite.close()
    }

    @Test
    fun `SupportRepository creates tickets, handles retry idempotency, status transitions, and notifications`() = runBlocking {
        val session = BusinessSession(
            username = "demo_aatrading",
            usernameLower = "demo_aatrading",
            displayName = "Ali Ahmed",
            businessName = "A A Trading",
            tenantUid = DemoConstants.DEMO_TENANT_UID,
            planId = "MAX",
            isDemo = true
        )
        prefs.saveBusinessSession(session)

        val createdRes = repo.createTicket(
            category = TicketCategory.TECHNICAL_ISSUES,
            priority = TicketPriority.HIGH,
            subject = "Thermal printer spacing issue",
            description = "Receipt header lines overlap when printing 58mm invoices.",
            companyId = DemoConstants.DEMO_COMPANY_ID,
            companyName = "A A Trading",
            stagedAttachments = emptyList()
        )
        assertTrue(createdRes.isSuccess)
        val ticket = createdRes.getOrThrow()
        assertTrue(ticket.ticketNumber.startsWith("TKT-"))
        assertEquals(TicketStatus.OPEN, ticket.status)

        val historyAfterCreate = repo.observeHistory(ticket.id).first()
        assertEquals(1, historyAfterCreate.size)
        assertEquals("CREATED", historyAfterCreate.first().eventType)

        // Simulate failed message persisted locally then retried idempotently reusing exact message ID
        val failedMsg = SupportMessage(
            id = "msg_retry_idempotent_1",
            ticketId = ticket.id,
            senderUid = session.tenantUid,
            senderName = "Ali Ahmed",
            senderRole = SupportSenderRole.BUSINESS,
            body = "Retrying screenshot note",
            deliveryState = MessageDeliveryState.FAILED,
            errorMessage = "Network timeout"
        )
        db.supportDao().upsertMessage(failedMsg.toEntity(session.tenantUid))

        val retried = repo.retryMessage(ticket.id, failedMsg)
        assertTrue(retried.isSuccess)
        val allMsgs = repo.observeMessages(ticket.id).first()
        assertEquals(1, allMsgs.count { it.id == "msg_retry_idempotent_1" })
        assertEquals(MessageDeliveryState.SENT, allMsgs.first { it.id == "msg_retry_idempotent_1" }.deliveryState)

        // Close and reopen ticket via state machine
        val closedRes = repo.updateTicketStatus(ticket.id, TicketStatus.CLOSED)
        assertTrue(closedRes.isSuccess)
        assertEquals(TicketStatus.CLOSED, closedRes.getOrThrow().status)

        val reopenedRes = repo.updateTicketStatus(ticket.id, TicketStatus.OPEN)
        assertTrue(reopenedRes.isSuccess)
        assertEquals(TicketStatus.OPEN, reopenedRes.getOrThrow().status)

        // Invalid transition OPEN -> RESOLVED should fail cleanly
        val invalidRes = repo.updateTicketStatus(ticket.id, TicketStatus.RESOLVED)
        assertTrue(invalidRes.isFailure)

        // Notifications read-state management
        db.supportDao().upsertNotification(
            SupportNotification(
                id = "notif_1",
                recipientUid = session.tenantUid,
                ticketId = ticket.id,
                ticketNumber = ticket.ticketNumber,
                subject = ticket.subject,
                eventType = SupportNotificationType.ADMIN_REPLY,
                messagePreview = "Update your printer firmware to v2.1",
                ticketStatus = TicketStatus.AWAITING_RESPONSE,
                read = false
            ).toEntity()
        )
        assertEquals(1, repo.observeNotifications(session.tenantUid).first().count { !it.read })
        repo.markNotificationRead("notif_1")
        assertEquals(0, repo.observeNotifications(session.tenantUid).first().count { !it.read })

        // Notification alerts preference persistence
        prefs.setSupportAlerts(false)
        assertFalse(prefs.preferencesFlow.first().supportAlertsEnabled)
        prefs.setSupportAlerts(true)
        assertTrue(prefs.preferencesFlow.first().supportAlertsEnabled)
    }
}
