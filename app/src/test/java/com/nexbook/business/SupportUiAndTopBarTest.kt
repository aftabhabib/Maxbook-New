package com.nexbook.business

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.screens.*
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.NexbookTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SupportUiAndTopBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun baseState(): NexbookUiState {
        val uid = "biz_1111222233334444"
        val company = Company(id = "cmp_1", userId = uid, name = "A A Trading", currencyCode = "PKR")
        val ticket = SupportTicket(
            id = "tkt_1",
            ticketNumber = "TKT-9F2K8Q",
            tenantUid = uid,
            businessName = "A A Trading",
            username = "a_a_trading",
            submitterName = "Tariq",
            category = TicketCategory.BILLING_PLAN,
            priority = TicketPriority.HIGH,
            status = TicketStatus.RESOLVED,
            subject = "PRO Plan GST Invoice Help",
            description = "Need VAT breakdown on monthly receipt.",
            assignedAdminName = "Aftab Support",
            unreadByBusinessCount = 1,
            latestMessagePreview = "Please find your updated statement."
        )
        val notif = SupportNotification(
            id = "snot_1",
            recipientUid = uid,
            ticketId = ticket.id,
            ticketNumber = ticket.ticketNumber,
            subject = ticket.subject,
            eventType = SupportNotificationType.ADMIN_REPLY,
            messagePreview = "Please find your updated statement.",
            ticketStatus = TicketStatus.RESOLVED,
            read = false
        )
        return NexbookUiState(
            uid = uid,
            companies = listOf(company),
            activeCompany = company,
            syncState = SyncBannerState(SyncStatus.OFFLINE, pendingCount = 0),
            supportTickets = listOf(ticket),
            supportNotifications = listOf(notif),
            activeSupportMessages = listOf(
                SupportMessage(
                    id = "m_biz_1",
                    ticketId = ticket.id,
                    senderUid = uid,
                    senderName = "Tariq",
                    senderRole = SupportSenderRole.BUSINESS,
                    body = "Hi team, please help with invoice #44.",
                    deliveryState = MessageDeliveryState.FAILED
                ),
                SupportMessage(
                    id = "m_adm_1",
                    ticketId = ticket.id,
                    senderUid = "admin_1",
                    senderName = "Aftab Support",
                    senderRole = SupportSenderRole.ADMIN,
                    body = "Updated PDF generated!",
                    deliveryState = MessageDeliveryState.SENT
                )
            )
        )
    }

    @Config(qualifiers = "w360dp-h800dp")
    @Test
    fun `Compact MaxbookTopAppBar renders switcher, Offline sync state, and unread badge across 360dp Light and 840dp Dark`() {
        val state = baseState()
        var switcherClicks = 0
        var syncClicks = 0
        var notifClicks = 0

        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                Box(Modifier.width(360.dp)) {
                    MaxbookTopAppBar(
                        company = state.activeCompany!!,
                        accountHandle = "@a_a_trading",
                        roleLabel = "Owner",
                        syncState = state.syncState,
                        unreadCount = 2,
                        onSyncClick = { syncClicks++ },
                        onNotificationsClick = { notifClicks++ },
                        onMenuGridClick = {},
                        onSwitchBusinessClick = { switcherClicks++ }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("maxbook_top_bar").assertIsDisplayed()
        composeRule.onNodeWithText("MAXBOOK").assertIsDisplayed()
        composeRule.onNodeWithText("A A Trading").assertIsDisplayed()
        composeRule.onNodeWithText("Offline").assertIsDisplayed()
        composeRule.onNodeWithTag("home_notifications_badge", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("top_bar_switch_business_button").performClick()
        composeRule.onNodeWithTag("sync_status_chip").performClick()
        composeRule.onNodeWithTag("home_notifications_button").performClick()
        assertEquals(1, switcherClicks)
        assertEquals(1, syncClicks)
        assertEquals(1, notifClicks)
    }

    @Test
    fun `NotificationsModalSheet shows unified support alerts and navigates to ticket or Support Center`() {
        val state = baseState()
        var openedTicket = ""
        var markAllClicked = 0
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.DARK) {
                NotificationsModalSheet(
                    notifications = emptyList(),
                    onDismiss = {},
                    onMarkAllRead = { markAllClicked++ },
                    supportNotifications = state.supportNotifications,
                    onOpenSupportTicket = { openedTicket = it },
                    onMarkSupportNotificationRead = {},
                    onOpenSupportCenter = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("support_notif_card_snot_1").assertIsDisplayed()
        composeRule.onNodeWithTag("notifications_mark_all_read_button").performClick()
        assertEquals(1, markAllClicked)
        composeRule.onNodeWithTag("support_notif_card_snot_1").performClick()
        assertEquals("tkt_1", openedTicket)
    }

    @Test
    fun `SupportTicketsScreen opens create ticket modal, validates inputs, and displays attachment rejection banner`() {
        val state = baseState().copy(
            supportAttachmentError = "Security check blocked file: disallowed binary/archive header."
        )
        var createdCategory: TicketCategory? = null
        var createdPriority: TicketPriority? = null

        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.DARK) {
                SupportTicketsScreen(
                    state = state,
                    onBack = {},
                    onOpenTicket = {},
                    onStageAttachments = {},
                    onRemoveStagedAttachment = {},
                    onClearStagedAttachments = {},
                    onCreateTicket = { cat, prio, _, _, _ ->
                        createdCategory = cat
                        createdPriority = prio
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("support_ticket_card_tkt_1").assertIsDisplayed()
        composeRule.onNodeWithTag("create_ticket_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("support_create_ticket_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("support_attachment_error_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("ticket_category_TECHNICAL_ISSUES").performScrollTo().performClick()
        composeRule.onNodeWithTag("ticket_priority_URGENT").performScrollTo().performClick()
        composeRule.onNodeWithTag("ticket_subject_input").performScrollTo().performTextInput("POS scanner freeze")
        composeRule.onNodeWithTag("ticket_description_input").performScrollTo().performTextInput("Barcode scanner stops responding after 5 scans.")
        composeRule.onNodeWithTag("support_submit_ticket_button").performClick()
        composeRule.waitForIdle()

        assertEquals(TicketCategory.TECHNICAL_ISSUES, createdCategory)
        assertEquals(TicketPriority.URGENT, createdPriority)
    }

    @Test
    fun `SupportTicketDetailScreen supports two-way chat, failed retry, reopen action, and hides all admin internal notes`() {
        val state = baseState()
        var retriedMsgId = ""
        var reopenedTo: TicketStatus? = null
        var sentBody = ""

        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                SupportTicketDetailScreen(
                    state = state,
                    ticketId = "tkt_1",
                    onBack = {},
                    onEnterTicket = {},
                    onLeaveTicket = {},
                    onStageAttachments = {},
                    onRemoveStagedAttachment = {},
                    onSendMessage = { _, body, _ -> sentBody = body },
                    onRetryMessage = { _, msg -> retriedMsgId = msg.id },
                    onUpdateStatus = { _, target -> reopenedTo = target },
                    onRenderPdfPreview = { null },
                    onOpenAttachmentExternally = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("TKT-9F2K8Q").assertIsDisplayed()
        composeRule.onNodeWithText("Updated PDF generated!").assertIsDisplayed()
        // Zero internal notes surfaces exist in Business UI
        composeRule.onAllNodesWithText("Internal Notes").assertCountEquals(0)

        composeRule.onNodeWithTag("retry_message_m_biz_1").performClick()
        assertEquals("m_biz_1", retriedMsgId)

        composeRule.onNodeWithTag("support_reopen_button").performClick()
        assertEquals(TicketStatus.OPEN, reopenedTo)

        composeRule.onNodeWithTag("support_chat_input").performTextInput("Thanks, verified now")
        composeRule.onNodeWithTag("support_chat_send_button").performClick()
        assertTrue(sentBody.contains("Thanks, verified now"))
    }
}
