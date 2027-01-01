package com.nexbook.admin.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nexbook.admin.domain.*
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.theme.LocalAdminColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminTicketDetailTab(val label: String) {
    CUSTOMER_CHAT("Customer Chat"),
    INTERNAL_NOTES("Internal Notes"),
    HISTORY("History")
}

@Composable
fun AdminPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun AdminSupportStatusPill(status: TicketStatus, modifier: Modifier = Modifier) {
    val sem = LocalAdminColors.current
    val (bg, fg) = when (status) {
        TicketStatus.OPEN -> sem.infoBg to sem.info
        TicketStatus.IN_PROGRESS -> sem.warningBg to sem.warning
        TicketStatus.AWAITING_RESPONSE -> sem.dangerBg to sem.danger
        TicketStatus.RESOLVED -> sem.successBg to sem.success
        TicketStatus.CLOSED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    AdminPill(text = status.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
private fun AdminSupportPriorityPill(priority: TicketPriority, modifier: Modifier = Modifier) {
    val sem = LocalAdminColors.current
    val (bg, fg) = when (priority) {
        TicketPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        TicketPriority.MEDIUM -> sem.infoBg to sem.info
        TicketPriority.HIGH -> sem.warningBg to sem.warning
        TicketPriority.URGENT -> sem.dangerBg to sem.danger
    }
    AdminPill(text = priority.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun AdminSupportTicketsScreen(
    state: AdminUiState,
    onOpenTicket: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalAdminColors.current
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<TicketStatus?>(null) }
    var onlyMine by remember { mutableStateOf(false) }

    val filteredTickets = remember(state.supportTickets, searchQuery, statusFilter, onlyMine, state.adminUid) {
        state.supportTickets.filter { t ->
            val matchesStatus = statusFilter == null || t.status == statusFilter
            val matchesMine = !onlyMine || t.assignedAdminUid == state.adminUid
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                t.ticketNumber.contains(q, ignoreCase = true) ||
                t.subject.contains(q, ignoreCase = true) ||
                t.businessName.contains(q, ignoreCase = true) ||
                t.username.contains(q, ignoreCase = true) ||
                t.submitterEmail.contains(q, ignoreCase = true) ||
                t.latestMessagePreview.contains(q, ignoreCase = true)
            matchesStatus && matchesMine && matchesQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Support & Complaints Desk",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${state.openSupportTicketsCount} active • ${state.supportTickets.size} total ticket(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilterChip(
                    selected = onlyMine,
                    onClick = { onlyMine = !onlyMine },
                    label = { Text("Assigned to me") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_support_filter_mine")
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Ticket ID, business, email, or subject") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_support_search_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All (${state.supportTickets.size})") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_support_filter_ALL")
                )
                TicketStatus.entries.forEach { st ->
                    val count = state.supportTickets.count { it.status == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text("${st.label} ($count)") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_support_filter_${st.name}")
                    )
                }
            }
        }

        HorizontalDivider()

        if (filteredTickets.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                            .testTag("admin_support_empty")
                    ) {
                        Icon(
                            Icons.Filled.SupportAgent,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            if (state.supportTickets.isEmpty()) "No Support Tickets Yet" else "No Matching Tickets",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (state.supportTickets.isEmpty()) {
                                "Business tenant complaints and live chat tickets appear here in real time."
                            } else {
                                "Try clearing your search or status filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_support_tickets_list")
            ) {
                items(filteredTickets, key = { it.id }) { ticket ->
                    Card(
                        onClick = { onOpenTicket(ticket.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (ticket.unreadByAdminCount > 0) 1.5.dp else 1.dp,
                            color = if (ticket.unreadByAdminCount > 0) MaterialTheme.colorScheme.primary else sem.cardBorder
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ticket_card_${ticket.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AdminPill(
                                    text = ticket.ticketNumber,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                AdminSupportStatusPill(ticket.status)
                                AdminSupportPriorityPill(ticket.priority)
                                Spacer(Modifier.weight(1f))
                                if (ticket.unreadByAdminCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text("${ticket.unreadByAdminCount} new")
                                    }
                                }
                            }

                            Text(
                                text = ticket.subject,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = "${ticket.businessName.ifBlank { ticket.username }} • ${ticket.category.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = ticket.latestMessagePreview.ifBlank { ticket.description },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val assigneeLabel = if (ticket.assignedAdminName.isNotBlank()) {
                                    "Agent: ${ticket.assignedAdminName}"
                                } else {
                                    "Unassigned"
                                }
                                Text(
                                    text = assigneeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (ticket.attachmentCount > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Text("${ticket.attachmentCount}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Text(
                                        text = formatAdminSupportTimestamp(ticket.lastActivityAtEpochMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSupportTicketDetailScreen(
    state: AdminUiState,
    ticketId: String,
    onEnterTicket: (String) -> Unit,
    onLeaveTicket: () -> Unit,
    onStageAttachments: (List<Uri>) -> Unit,
    onRemoveStagedAttachment: (String) -> Unit,
    onSendCustomerReply: (ticketId: String, body: String, onSuccess: () -> Unit) -> Unit,
    onRetryMessage: (ticketId: String, message: SupportMessage) -> Unit,
    onAddInternalNote: (ticketId: String, body: String, onSuccess: () -> Unit) -> Unit,
    onAssignTicket: (ticketId: String, assigneeUid: String, assigneeEmail: String, assigneeName: String) -> Unit,
    onTransitionStatus: (ticketId: String, targetStatus: TicketStatus) -> Unit,
    onRenderPdfPreview: suspend (SupportAttachment) -> Bitmap?,
    onOpenAttachmentExternally: (SupportAttachment) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalAdminColors.current
    val ticket = remember(state.supportTickets, ticketId) {
        state.supportTickets.firstOrNull { it.id == ticketId }
    }
    var selectedTab by remember { mutableStateOf(AdminTicketDetailTab.CUSTOMER_CHAT) }
    var customerReplyText by remember { mutableStateOf("") }
    var internalNoteText by remember { mutableStateOf("") }
    var showAssignDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }

    val chatListState = rememberLazyListState()

    DisposableEffect(ticketId) {
        onEnterTicket(ticketId)
        onDispose { onLeaveTicket() }
    }

    LaunchedEffect(state.activeSupportMessages.size, selectedTab) {
        if (selectedTab == AdminTicketDetailTab.CUSTOMER_CHAT && state.activeSupportMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(state.activeSupportMessages.size)
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(AdminSupportAttachmentValidator.MAX_FILES_PER_MESSAGE)
    ) { uris ->
        if (uris.isNotEmpty()) onStageAttachments(uris)
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onStageAttachments(uris)
    }

    if (ticket == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.fillMaxSize().padding(24.dp)
        ) {
            Text(
                "Support ticket not found or syncing...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("admin_support_ticket_missing")
            )
        }
        return
    }

    if (showAssignDialog) {
        AlertDialog(
            onDismissRequest = { showAssignDialog = false },
            title = { Text("Assign ${ticket.ticketNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Assign this ticket to yourself or another authorized Co-Admin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            onAssignTicket(
                                ticket.id,
                                state.adminUid,
                                state.adminEmail,
                                state.adminDisplayName.ifBlank { state.adminEmail }
                            )
                            showAssignDialog = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("assign_to_me_button")
                    ) {
                        Icon(Icons.Filled.PersonPin, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Assign to Me (${state.adminDisplayName.ifBlank { state.adminEmail }})")
                    }
                    state.platformAdmins
                        .filter { it.uid != state.adminUid && it.active }
                        .forEach { admin ->
                            OutlinedButton(
                                onClick = {
                                    onAssignTicket(
                                        ticket.id,
                                        admin.uid,
                                        admin.email,
                                        admin.displayName.ifBlank { admin.email }
                                    )
                                    showAssignDialog = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(admin.displayName.ifBlank { admin.email })
                            }
                        }
                    if (ticket.assignedAdminUid.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onAssignTicket(ticket.id, "", "", "")
                                showAssignDialog = false
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Clear Assignment")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAssignDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (showStatusDialog) {
        val allowed = AdminTicketStatusTransitions.allowedTransitions(ticket.status)
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            title = { Text("Update Status • ${ticket.ticketNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Current status: ${ticket.status.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    allowed.forEach { target ->
                        FilledTonalButton(
                            onClick = {
                                onTransitionStatus(ticket.id, target)
                                showStatusDialog = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_transition_status_${target.name}")
                        ) {
                            Text(target.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showStatusDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Ticket Header Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AdminPill(
                        text = ticket.ticketNumber,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    AdminSupportStatusPill(ticket.status)
                    AdminSupportPriorityPill(ticket.priority)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = ticket.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = ticket.subject,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${ticket.businessName.ifBlank { ticket.username }} • ${ticket.submitterName.ifBlank { ticket.submitterEmail }} • Agent: ${ticket.assignedAdminName.ifBlank { "Unassigned" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { showAssignDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_assign_ticket_button")
                    ) {
                        Icon(Icons.Filled.PersonPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Assign", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { showStatusDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_status_ticket_button")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Status", maxLines = 1)
                    }
                }
            }
        }

        // 3-Tab Switcher: Customer Chat / Internal Notes / History
        PrimaryTabRow(selectedTabIndex = selectedTab.ordinal) {
            AdminTicketDetailTab.entries.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    text = {
                        val badgeSuffix = when (tab) {
                            AdminTicketDetailTab.CUSTOMER_CHAT -> " (${state.activeSupportMessages.size})"
                            AdminTicketDetailTab.INTERNAL_NOTES -> " (${state.activeSupportInternalNotes.size})"
                            AdminTicketDetailTab.HISTORY -> " (${state.activeSupportHistory.size})"
                        }
                        Text("${tab.label}$badgeSuffix", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    modifier = Modifier.testTag("admin_ticket_tab_${tab.name}")
                )
            }
        }

        when (selectedTab) {
            AdminTicketDetailTab.CUSTOMER_CHAT -> {
                LazyColumn(
                    state = chatListState,
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("admin_customer_chat_list")
                ) {
                    item(key = "admin_initial_ticket_desc") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            border = BorderStroke(1.dp, sem.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Original Submission • ${ticket.submitterName.ifBlank { ticket.businessName }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        formatAdminSupportTimestamp(ticket.createdAtEpochMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(ticket.description, style = MaterialTheme.typography.bodyMedium)
                                if (ticket.attachments.isNotEmpty()) {
                                    AdminAttachmentGallery(
                                        attachments = ticket.attachments,
                                        onRenderPdfPreview = onRenderPdfPreview,
                                        onOpenExternally = onOpenAttachmentExternally
                                    )
                                }
                            }
                        }
                    }

                    items(state.activeSupportMessages, key = { it.id }) { msg ->
                        val isAdminMsg = msg.senderRole == SupportSenderRole.ADMIN
                        Column(
                            horizontalAlignment = if (isAdminMsg) Alignment.End else Alignment.Start,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = if (isAdminMsg) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                contentColor = if (isAdminMsg) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isAdminMsg) 16.dp else 4.dp,
                                    bottomEnd = if (isAdminMsg) 4.dp else 16.dp
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isAdminMsg) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else sem.cardBorder
                                ),
                                modifier = Modifier
                                    .widthIn(max = 520.dp)
                                    .fillMaxWidth(0.88f)
                                    .testTag("admin_support_message_${msg.id}")
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isAdminMsg) "${msg.senderName.ifBlank { "Admin" }} • Support" else "${msg.senderName.ifBlank { ticket.businessName }} • Customer",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = formatAdminSupportTimestamp(msg.createdAtEpochMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (msg.body.isNotBlank()) {
                                        Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                                    }

                                    if (msg.attachments.isNotEmpty()) {
                                        AdminAttachmentGallery(
                                            attachments = msg.attachments,
                                            onRenderPdfPreview = onRenderPdfPreview,
                                            onOpenExternally = onOpenAttachmentExternally
                                        )
                                    }

                                    if (isAdminMsg) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.End,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            when (msg.deliveryState) {
                                                MessageDeliveryState.SENDING -> Text(
                                                    "Sending...",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                MessageDeliveryState.SENT -> {
                                                    val seen = msg.readByBusinessAtEpochMs > 0L
                                                    Icon(
                                                        imageVector = if (seen) Icons.Filled.DoneAll else Icons.Filled.Done,
                                                        contentDescription = if (seen) "Seen by customer" else "Sent",
                                                        tint = if (seen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (seen) "Seen" else "Sent",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                MessageDeliveryState.FAILED -> {
                                                    TextButton(
                                                        onClick = { onRetryMessage(ticket.id, msg) },
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("admin_retry_message_${msg.id}")
                                                    ) {
                                                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Failed • Retry", color = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        AdminStagedAttachmentsTray(
                            attachments = state.stagedSupportAttachments,
                            errorMessage = state.supportAttachmentError,
                            isSubmitting = state.isSupportSubmitting,
                            onRemove = onRemoveStagedAttachment
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !state.isSupportSubmitting,
                                modifier = Modifier.testTag("admin_attach_image_button")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = "Attach images")
                            }
                            IconButton(
                                onClick = {
                                    documentPicker.launch(arrayOf("application/pdf", "text/plain", "text/csv", "image/*"))
                                },
                                enabled = !state.isSupportSubmitting,
                                modifier = Modifier.testTag("admin_attach_file_button")
                            ) {
                                Icon(Icons.Filled.AttachFile, contentDescription = "Attach file")
                            }
                            OutlinedTextField(
                                value = customerReplyText,
                                onValueChange = { if (it.length <= 2000) customerReplyText = it },
                                placeholder = { Text("Reply to customer...") },
                                maxLines = 4,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_chat_reply_input")
                            )
                            val canSend = !state.isSupportSubmitting &&
                                (customerReplyText.isNotBlank() || state.stagedSupportAttachments.isNotEmpty())
                            FilledIconButton(
                                onClick = {
                                    onSendCustomerReply(ticket.id, customerReplyText.trim()) {
                                        customerReplyText = ""
                                    }
                                },
                                enabled = canSend,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("admin_chat_reply_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send customer reply")
                            }
                        }
                    }
                }
            }

            AdminTicketDetailTab.INTERNAL_NOTES -> {
                Surface(
                    color = sem.warningBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_internal_notes_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = "Private admin notes",
                            tint = sem.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Private to MAXBOOK Admins • Never shared with Business users",
                            style = MaterialTheme.typography.labelMedium,
                            color = sem.warning,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("admin_internal_notes_list")
                ) {
                    if (state.activeSupportInternalNotes.isEmpty()) {
                        item {
                            Text(
                                "No internal admin notes yet. Add private investigation notes below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(state.activeSupportInternalNotes, key = { it.id }) { note ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.warning.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = note.authorName.ifBlank { note.authorEmail },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = sem.warning
                                        )
                                        Text(
                                            text = formatAdminSupportTimestamp(note.createdAtEpochMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(note.body, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    OutlinedTextField(
                        value = internalNoteText,
                        onValueChange = { if (it.length <= 2000) internalNoteText = it },
                        placeholder = { Text("Add private admin note...") },
                        maxLines = 4,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_internal_note_input")
                    )
                    FilledIconButton(
                        onClick = {
                            onAddInternalNote(ticket.id, internalNoteText.trim()) {
                                internalNoteText = ""
                            }
                        },
                        enabled = internalNoteText.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("admin_internal_note_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Save internal note")
                    }
                }
            }

            AdminTicketDetailTab.HISTORY -> {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("admin_ticket_history_list")
                ) {
                    if (state.activeSupportHistory.isEmpty()) {
                        item {
                            Text(
                                "No status or assignment audit events recorded yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(state.activeSupportHistory, key = { it.id }) { ev ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = ev.eventType.replace('_', ' '),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = formatAdminSupportTimestamp(ev.createdAtEpochMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(ev.summary, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "Actor: ${ev.actorName} (${ev.actorRole})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStagedAttachmentsTray(
    attachments: List<SupportAttachment>,
    errorMessage: String?,
    isSubmitting: Boolean,
    onRemove: (String) -> Unit
) {
    if (attachments.isEmpty() && errorMessage.isNullOrBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        if (!errorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_support_attachment_error_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        attachments.forEach { att ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, LocalAdminColors.current.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = when {
                                att.isImage -> Icons.Filled.Image
                                att.isPdf -> Icons.Filled.PictureAsPdf
                                else -> Icons.Filled.Description
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(att.fileName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${att.extension.uppercase()} • ${att.formattedSize}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!isSubmitting) {
                            IconButton(onClick = { onRemove(att.id) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove ${att.fileName}", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (isSubmitting && att.uploadProgress in 0.01f..0.99f) {
                        LinearProgressIndicator(progress = { att.uploadProgress }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAttachmentGallery(
    attachments: List<SupportAttachment>,
    onRenderPdfPreview: suspend (SupportAttachment) -> Bitmap?,
    onOpenExternally: (SupportAttachment) -> Unit
) {
    if (attachments.isEmpty()) return
    var fullscreenImageAttachment by remember { mutableStateOf<SupportAttachment?>(null) }

    fullscreenImageAttachment?.let { target ->
        AdminImagePreviewDialog(
            attachment = target,
            onOpenExternal = { onOpenExternally(target) },
            onDismiss = { fullscreenImageAttachment = null }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        attachments.forEach { att ->
            val context = LocalContext.current
            val sem = LocalAdminColors.current
            var pdfBitmap by remember(att.id, att.downloadUrl, att.localCachePath) { mutableStateOf<Bitmap?>(null) }
            var pdfLoading by remember(att.id) { mutableStateOf(false) }

            LaunchedEffect(att.id, att.downloadUrl, att.localCachePath) {
                if (att.isPdf) {
                    pdfLoading = true
                    pdfBitmap = onRenderPdfPreview(att)
                    pdfLoading = false
                }
            }

            val imageModel: Any? = remember(att.localCachePath, att.downloadUrl) {
                val local = att.localCachePath.takeIf { it.isNotBlank() }?.let { File(it) }
                when {
                    local != null && local.exists() -> local
                    att.downloadUrl.startsWith("file://") -> Uri.parse(att.downloadUrl)
                    att.downloadUrl.isNotBlank() -> att.downloadUrl
                    else -> null
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, sem.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(8.dp)) {
                    if (att.isImage && imageModel != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(imageModel).crossfade(true).build(),
                            contentDescription = att.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClickLabel = "Preview ${att.fileName}") { fullscreenImageAttachment = att }
                        )
                    } else if (att.isPdf) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable(onClickLabel = "Open ${att.fileName}") { onOpenExternally(att) }
                        ) {
                            val bmp = pdfBitmap
                            when {
                                bmp != null -> Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "First page of ${att.fileName}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                                pdfLoading -> CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                                    Text("Tap Open to view PDF", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = when {
                                att.isImage -> Icons.Filled.Image
                                att.isPdf -> Icons.Filled.PictureAsPdf
                                else -> Icons.Filled.Description
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(att.fileName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${att.extension.uppercase()} • ${att.formattedSize}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(
                            onClick = { onOpenExternally(att) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminImagePreviewDialog(
    attachment: SupportAttachment,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val model: Any? = remember(attachment.localCachePath, attachment.downloadUrl) {
        val local = attachment.localCachePath.takeIf { it.isNotBlank() }?.let { File(it) }
        when {
            local != null && local.exists() -> local
            attachment.downloadUrl.startsWith("file://") -> Uri.parse(attachment.downloadUrl)
            else -> attachment.downloadUrl
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.94f),
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                ) {
                    Text(
                        text = attachment.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenExternal, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Open App", color = Color.White)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp)) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(model).crossfade(true).build(),
                        contentDescription = attachment.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

private fun formatAdminSupportTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date(epochMs))
}
