package com.nexbook.admin

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.nexbook.admin.domain.*
import com.nexbook.admin.ui.navigation.AdminNotificationsModalSheet
import com.nexbook.admin.ui.screens.AdminSupportTicketDetailScreen
import com.nexbook.admin.ui.screens.AdminSupportTicketsScreen
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.theme.AdminTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminSupportUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleAdminState(): AdminUiState {
        val ticket = SupportTicket(
            id = "tkt_admin_1",
            ticketNumber = "TKT-AD77MN",
            tenantUid = "biz_1111222233334444",
            businessName = "A A Trading",
            username = "a_a_trading",
            submitterName = "Tariq",
            submitterEmail = "owner@aatrading.pk",
            category = TicketCategory.TECHNICAL_ISSUES,
            priority = TicketPriority.URGENT,
            status = TicketStatus.OPEN,
            subject = "Cloud sync paused after offline billing",
            description = "3 offline vouchers waiting to sync.",
            unreadByAdminCount = 1,
            latestMessagePreview = "3 offline vouchers waiting to sync."
        )
        val msg = SupportMessage(
            id = "msg_cust_1",
            ticketId = ticket.id,
            senderUid = ticket.tenantUid,
            senderName = "Tariq",
            senderRole = SupportSenderRole.BUSINESS,
            body = "Please check our tenant quota status."
        )
        val internalNote = SupportInternalNote(
            id = "note_1",
            ticketId = ticket.id,
            authorUid = "admin_1",
            authorEmail = "aftabhabib.pk@gmail.com",
            authorName = "Aftab Habib",
            body = "Tenant PRO subscription renewed yesterday; quota looks healthy."
        )
        val history = SupportTicketHistory(
            id = "hist_1",
            ticketId = ticket.id,
            actorUid = ticket.tenantUid,
            actorName = "Tariq",
            actorRole = SupportSenderRole.BUSINESS.name,
            eventType = "CREATED",
            toValue = TicketStatus.OPEN.name,
            summary = "Ticket TKT-AD77MN opened."
        )
        val notif = AdminSupportNotification(
            id = "an_1",
            recipientUid = "admins",
            ticketId = ticket.id,
            ticketNumber = ticket.ticketNumber,
            subject = ticket.subject,
            eventType = SupportNotificationType.TICKET_CREATED,
            messagePreview = "A A Trading: Cloud sync paused",
            read = false
        )
        return AdminUiState(
            isLoading = false,
            adminUid = "admin_1",
            adminEmail = "aftabhabib.pk@gmail.com",
            adminDisplayName = "Aftab Habib",
            supportTickets = listOf(ticket),
            activeSupportMessages = listOf(msg),
            activeSupportInternalNotes = listOf(internalNote),
            activeSupportHistory = listOf(history),
            supportNotifications = listOf(notif)
        )
    }

    @Test
    fun `AdminSupportTicketsScreen filters search and opens ticket detail`() {
        val state = sampleAdminState()
        var openedTicket = ""
        composeRule.setContent {
            AdminTheme(themeMode = AdminThemeMode.DARK) {
                AdminSupportTicketsScreen(
                    state = state,
                    onOpenTicket = { openedTicket = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_ticket_card_tkt_admin_1").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_support_search_input").performTextInput("TKT-AD77")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_ticket_card_tkt_admin_1").performClick()
        assertEquals("tkt_admin_1", openedTicket)
    }

    @Test
    fun `AdminSupportTicketDetailScreen switches Customer Chat, Internal Notes with private banner, and History`() {
        val state = sampleAdminState()
        var sentReply = ""
        var savedNote = ""
        var assignedUid = ""
        var nextStatus: TicketStatus? = null

        composeRule.setContent {
            AdminTheme(themeMode = AdminThemeMode.LIGHT) {
                AdminSupportTicketDetailScreen(
                    state = state,
                    ticketId = "tkt_admin_1",
                    onEnterTicket = {},
                    onLeaveTicket = {},
                    onStageAttachments = {},
                    onRemoveStagedAttachment = {},
                    onSendCustomerReply = { _, body, _ -> sentReply = body },
                    onRetryMessage = { _, _ -> },
                    onAddInternalNote = { _, body, _ -> savedNote = body },
                    onAssignTicket = { _, uid, _, _ -> assignedUid = uid },
                    onTransitionStatus = { _, target -> nextStatus = target },
                    onRenderPdfPreview = { null },
                    onOpenAttachmentExternally = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Please check our tenant quota status.").assertIsDisplayed()

        // Send customer reply
        composeRule.onNodeWithTag("admin_chat_reply_input").performTextInput("Your tenant sync is now active.")
        composeRule.onNodeWithTag("admin_chat_reply_send_button").performClick()
        assertEquals("Your tenant sync is now active.", sentReply)

        // Assign to me
        composeRule.onNodeWithTag("admin_assign_ticket_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("assign_to_me_button").performClick()
        assertEquals("admin_1", assignedUid)

        // Transition status
        composeRule.onNodeWithTag("admin_status_ticket_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_transition_status_IN_PROGRESS").performClick()
        assertEquals(TicketStatus.IN_PROGRESS, nextStatus)

        // Switch to Internal Notes tab -> private admin-only banner & add note
        composeRule.onNodeWithTag("admin_ticket_tab_INTERNAL_NOTES").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_internal_notes_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Private to MAXBOOK Admins • Never shared with Business users").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_internal_note_input").performTextInput("Follow up in 24h")
        composeRule.onNodeWithTag("admin_internal_note_send_button").performClick()
        assertEquals("Follow up in 24h", savedNote)

        // Switch to History tab
        composeRule.onNodeWithTag("admin_ticket_tab_HISTORY").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_ticket_history_list").assertIsDisplayed()
    }

    @Test
    fun `AdminNotificationsModalSheet displays unread support alert and deep-links to ticket`() {
        val state = sampleAdminState()
        var opened = ""
        composeRule.setContent {
            AdminTheme(themeMode = AdminThemeMode.DARK) {
                AdminNotificationsModalSheet(
                    notifications = state.supportNotifications,
                    unreadCount = 1,
                    onDismiss = {},
                    onMarkRead = {},
                    onMarkAllRead = {},
                    onOpenTicket = { opened = it },
                    onOpenSupportCenter = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_card_an_1").assertIsDisplayed().performClick()
        assertEquals("tkt_admin_1", opened)
    }
}
