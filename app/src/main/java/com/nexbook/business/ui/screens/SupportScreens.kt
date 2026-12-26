package com.nexbook.business.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.NexbookEmptyState
import com.nexbook.business.ui.components.NexbookFormDialog
import com.nexbook.business.ui.components.NexbookStatusPill
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportTicketsScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onOpenTicket: (String) -> Unit,
    onStageAttachments: (List<Uri>) -> Unit,
    onRemoveStagedAttachment: (String) -> Unit,
    onClearStagedAttachments: () -> Unit,
    onCreateTicket: (
        category: TicketCategory,
        priority: TicketPriority,
        subject: String,
        description: String,
        onCreated: (SupportTicket) -> Unit
    ) -> Unit
) {
    val sem = LocalNexbookColors.current
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<TicketStatus?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredTickets = remember(state.supportTickets, searchQuery, statusFilter) {
        state.supportTickets.filter { ticket ->
            val matchesStatus = statusFilter == null || ticket.status == statusFilter
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                ticket.ticketNumber.contains(q, ignoreCase = true) ||
                ticket.subject.contains(q, ignoreCase = true) ||
                ticket.category.label.contains(q, ignoreCase = true) ||
                ticket.latestMessagePreview.contains(q, ignoreCase = true)
            matchesStatus && matchesQuery
        }
    }

    if (showCreateDialog) {
        CreateSupportTicketDialog(
            stagedAttachments = state.stagedSupportAttachments,
            attachmentError = state.supportAttachmentError,
            isSubmitting = state.isSupportSubmitting,
            onStageAttachments = onStageAttachments,
            onRemoveStagedAttachment = onRemoveStagedAttachment,
            onDismiss = {
                onClearStagedAttachments()
                showCreateDialog = false
            },
            onSubmit = { category, priority, subject, description ->
                onCreateTicket(category, priority, subject, description) { created ->
                    showCreateDialog = false
                    onOpenTicket(created.id)
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Support & Complaints", fontWeight = FontWeight.Bold)
                        Text(
                            "${state.supportTickets.size} ticket(s) • Real-time helpdesk",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("support_list_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("support_new_ticket_top_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Filled.AddComment, contentDescription = null) },
                text = { Text("New Ticket") },
                modifier = Modifier.testTag("create_ticket_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Ticket ID (TKT-...), subject, or issue") },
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
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("support_search_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All (${state.supportTickets.size})") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("support_filter_ALL")
                )
                TicketStatus.entries.forEach { status ->
                    val count = state.supportTickets.count { it.status == status }
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = if (statusFilter == status) null else status },
                        label = { Text("${status.label} ($count)") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("support_filter_${status.name}")
                    )
                }
            }

            if (filteredTickets.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    NexbookEmptyState(
                        icon = Icons.Filled.SupportAgent,
                        title = if (state.supportTickets.isEmpty()) "No Support Tickets Yet" else "No Matching Tickets",
                        subtitle = if (state.supportTickets.isEmpty()) {
                            "Need help with billing, technical issues, or complaints? Create a ticket and chat directly with MAXBOOK Support."
                        } else {
                            "Try clearing your search or status filter."
                        },
                        actionLabel = if (state.supportTickets.isEmpty()) "Create Support Ticket" else null,
                        onAction = if (state.supportTickets.isEmpty()) ({ showCreateDialog = true }) else null,
                        testTag = "support_tickets_empty"
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("support_tickets_list")
                ) {
                    items(filteredTickets, key = { it.id }) { ticket ->
                        Card(
                            onClick = { onOpenTicket(ticket.id) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                width = if (ticket.unreadByBusinessCount > 0) 1.5.dp else 1.dp,
                                color = if (ticket.unreadByBusinessCount > 0) MaterialTheme.colorScheme.primary else sem.cardBorder
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_ticket_card_${ticket.id}")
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
                                    NexbookStatusPill(
                                        text = ticket.ticketNumber,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    SupportStatusPill(ticket.status)
                                    SupportPriorityPill(ticket.priority)
                                    Spacer(Modifier.weight(1f))
                                    if (ticket.unreadByBusinessCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text("${ticket.unreadByBusinessCount} new")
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
                                    Text(
                                        text = ticket.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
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
                                            text = formatSupportTimestamp(ticket.lastActivityAtEpochMs),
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateSupportTicketDialog(
    stagedAttachments: List<SupportAttachment>,
    attachmentError: String?,
    isSubmitting: Boolean,
    onStageAttachments: (List<Uri>) -> Unit,
    onRemoveStagedAttachment: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (TicketCategory, TicketPriority, String, String) -> Unit
) {
    var category by remember { mutableStateOf(TicketCategory.GENERAL_COMPLAINTS) }
    var priority by remember { mutableStateOf(TicketPriority.MEDIUM) }
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(SupportAttachmentValidator.MAX_FILES_PER_MESSAGE)
    ) { uris ->
        if (uris.isNotEmpty()) onStageAttachments(uris)
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onStageAttachments(uris)
    }

    NexbookFormDialog(
        title = "Create Support Ticket",
        subtitle = "Unique Ticket ID assigned on submission • Max 5 files (2 MB each)",
        onDismiss = { if (!isSubmitting) onDismiss() },
        onSave = {
            when {
                subject.trim().length < 4 -> validationError = "Please enter a brief subject (at least 4 characters)."
                description.trim().length < 10 -> validationError = "Please describe your issue in at least 10 characters."
                else -> {
                    validationError = ""
                    onSubmit(category, priority, subject.trim(), description.trim())
                }
            }
        },
        saveLabel = if (isSubmitting) "Submitting..." else "Submit Ticket",
        saveEnabled = !isSubmitting,
        saveTestTag = "support_submit_ticket_button",
        errorMessage = validationError,
        dialogTestTag = "support_create_ticket_dialog"
    ) {
        Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TicketCategory.entries.forEach { item ->
                FilterChip(
                    selected = category == item,
                    onClick = { category = item },
                    label = { Text(item.label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ticket_category_${item.name}")
                )
            }
        }

        Text("Priority", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            TicketPriority.entries.forEach { prio ->
                FilterChip(
                    selected = priority == prio,
                    onClick = { priority = prio },
                    label = { Text(prio.label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ticket_priority_${prio.name}")
                )
            }
        }

        OutlinedTextField(
            value = subject,
            onValueChange = { if (it.length <= 160) subject = it },
            label = { Text("Subject") },
            placeholder = { Text("Summarize the issue or request") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("ticket_subject_input")
        )

        OutlinedTextField(
            value = description,
            onValueChange = { if (it.length <= 3000) description = it },
            label = { Text("Detailed Description") },
            placeholder = { Text("Include steps, invoice/voucher ID, or error details") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("ticket_description_input")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("ticket_attach_image_button")
            ) {
                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Images")
            }
            OutlinedButton(
                onClick = {
                    documentPicker.launch(arrayOf("application/pdf", "text/plain", "text/csv", "image/*"))
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("ticket_attach_file_button")
            ) {
                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("PDF / Docs")
            }
        }

        StagedAttachmentsTray(
            attachments = stagedAttachments,
            errorMessage = attachmentError,
            isSubmitting = isSubmitting,
            onRemove = onRemoveStagedAttachment
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportTicketDetailScreen(
    state: NexbookUiState,
    ticketId: String,
    onBack: () -> Unit,
    onEnterTicket: (String) -> Unit,
    onLeaveTicket: () -> Unit,
    onStageAttachments: (List<Uri>) -> Unit,
    onRemoveStagedAttachment: (String) -> Unit,
    onSendMessage: (ticketId: String, body: String, onDone: () -> Unit) -> Unit,
    onRetryMessage: (ticketId: String, message: SupportMessage) -> Unit,
    onUpdateStatus: (ticketId: String, target: TicketStatus) -> Unit,
    onRenderPdfPreview: suspend (SupportAttachment) -> Bitmap?,
    onOpenAttachmentExternally: (SupportAttachment) -> Unit
) {
    val sem = LocalNexbookColors.current
    val ticket = remember(state.supportTickets, ticketId) {
        state.supportTickets.firstOrNull { it.id == ticketId }
    }
    var composerText by remember { mutableStateOf("") }
    var showDetailsSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    DisposableEffect(ticketId) {
        onEnterTicket(ticketId)
        onDispose { onLeaveTicket() }
    }

    LaunchedEffect(state.activeSupportMessages.size) {
        if (state.activeSupportMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.activeSupportMessages.size)
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(SupportAttachmentValidator.MAX_FILES_PER_MESSAGE)
    ) { uris ->
        if (uris.isNotEmpty()) onStageAttachments(uris)
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onStageAttachments(uris)
    }

    if (showDetailsSheet && ticket != null) {
        TicketMetadataAndHistorySheet(
            ticket = ticket,
            history = state.activeSupportHistory,
            allowedTransitions = TicketStatusTransitions.allowedTransitions(ticket.status, isAdmin = false),
            onTransition = { target ->
                onUpdateStatus(ticket.id, target)
                showDetailsSheet = false
            },
            onRenderPdfPreview = onRenderPdfPreview,
            onOpenAttachmentExternally = onOpenAttachmentExternally,
            onDismiss = { showDetailsSheet = false }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ticket?.ticketNumber ?: "Support Chat",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (ticket != null) {
                                SupportStatusPill(ticket.status)
                            }
                        }
                        if (ticket != null) {
                            Text(
                                text = ticket.subject,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("support_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (ticket != null) {
                        IconButton(
                            onClick = { showDetailsSheet = true },
                            modifier = Modifier.testTag("support_ticket_info_button")
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = "Ticket details & history")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (ticket == null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp)) {
                NexbookEmptyState(
                    icon = Icons.Filled.SupportAgent,
                    title = "Ticket Unavailable",
                    subtitle = "This ticket could not be loaded or is syncing.",
                    testTag = "support_ticket_not_found"
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Compact summary & quick actions bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${ticket.category.label} • Priority: ${ticket.priority.label}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val assignedText = if (ticket.assignedAdminName.isNotBlank()) {
                            "Agent: ${ticket.assignedAdminName}"
                        } else {
                            "Awaiting agent assignment"
                        }
                        Text(
                            text = assignedText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (ticket.status == TicketStatus.CLOSED || ticket.status == TicketStatus.RESOLVED) {
                        FilledTonalButton(
                            onClick = { onUpdateStatus(ticket.id, TicketStatus.OPEN) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("support_reopen_button")
                        ) {
                            Text("Reopen")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onUpdateStatus(ticket.id, TicketStatus.CLOSED) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("support_close_button")
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
            HorizontalDivider()

            // Live chat messages list
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("support_chat_list")
            ) {
                item(key = "initial_ticket_card") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, sem.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Original Ticket • ${ticket.ticketNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatSupportTimestamp(ticket.createdAtEpochMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(ticket.description, style = MaterialTheme.typography.bodyMedium)
                            if (ticket.attachments.isNotEmpty()) {
                                AttachmentGallery(
                                    attachments = ticket.attachments,
                                    onRenderPdfPreview = onRenderPdfPreview,
                                    onOpenExternally = onOpenAttachmentExternally
                                )
                            }
                        }
                    }
                }

                items(state.activeSupportMessages, key = { it.id }) { msg ->
                    val isMine = msg.senderRole == SupportSenderRole.BUSINESS
                    Column(
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            contentColor = if (isMine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isMine) 16.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 16.dp
                            ),
                            border = BorderStroke(1.dp, if (isMine) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else sem.cardBorder),
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth(0.88f)
                                .testTag("support_message_${msg.id}")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isMine) "${msg.senderName.ifBlank { "You" }} • Business" else "${msg.senderName.ifBlank { "MAXBOOK Support" }} • Admin",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = formatSupportTimestamp(msg.createdAtEpochMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (msg.body.isNotBlank()) {
                                    Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                                }

                                if (msg.attachments.isNotEmpty()) {
                                    AttachmentGallery(
                                        attachments = msg.attachments,
                                        onRenderPdfPreview = onRenderPdfPreview,
                                        onOpenExternally = onOpenAttachmentExternally
                                    )
                                }

                                if (isMine) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        when (msg.deliveryState) {
                                            MessageDeliveryState.SENDING -> {
                                                Text(
                                                    "Sending...",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            MessageDeliveryState.SENT -> {
                                                val seen = msg.readByAdminAtEpochMs > 0L
                                                Icon(
                                                    imageVector = if (seen) Icons.Filled.DoneAll else Icons.Filled.Done,
                                                    contentDescription = if (seen) "Read by support" else "Sent",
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
                                                        .testTag("retry_message_${msg.id}")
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
                    if (ticket.status == TicketStatus.CLOSED) {
                        Text(
                            "This ticket is closed. Tap Reopen above if you need further assistance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        StagedAttachmentsTray(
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
                                modifier = Modifier.testTag("chat_attach_image_button")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = "Attach images")
                            }
                            IconButton(
                                onClick = {
                                    documentPicker.launch(arrayOf("application/pdf", "text/plain", "text/csv", "image/*"))
                                },
                                enabled = !state.isSupportSubmitting,
                                modifier = Modifier.testTag("chat_attach_file_button")
                            ) {
                                Icon(Icons.Filled.AttachFile, contentDescription = "Attach file")
                            }
                            OutlinedTextField(
                                value = composerText,
                                onValueChange = { if (it.length <= 2000) composerText = it },
                                placeholder = { Text("Write a reply...") },
                                maxLines = 4,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("support_chat_input")
                            )
                            val canSend = !state.isSupportSubmitting &&
                                (composerText.isNotBlank() || state.stagedSupportAttachments.isNotEmpty())
                            FilledIconButton(
                                onClick = {
                                    onSendMessage(ticket.id, composerText.trim()) {
                                        composerText = ""
                                    }
                                },
                                enabled = canSend,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("support_chat_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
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
private fun TicketMetadataAndHistorySheet(
    ticket: SupportTicket,
    history: List<SupportTicketHistory>,
    allowedTransitions: Set<TicketStatus>,
    onTransition: (TicketStatus) -> Unit,
    onRenderPdfPreview: suspend (SupportAttachment) -> Bitmap?,
    onOpenAttachmentExternally: (SupportAttachment) -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalNexbookColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
        ) {
            item {
                Text("${ticket.ticketNumber} • Ticket Details", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(ticket.subject, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${ticket.category.label} • Priority: ${ticket.priority.label} • Status: ${ticket.status.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (allowedTransitions.isNotEmpty()) {
                item {
                    Text("Update Ticket Status", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        allowedTransitions.forEach { target ->
                            FilledTonalButton(
                                onClick = { onTransition(target) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (target == TicketStatus.OPEN) "Reopen" else target.label)
                            }
                        }
                    }
                }
            }
            if (ticket.attachments.isNotEmpty()) {
                item {
                    Text("Initial Ticket Attachments", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    AttachmentGallery(
                        attachments = ticket.attachments,
                        onRenderPdfPreview = onRenderPdfPreview,
                        onOpenExternally = onOpenAttachmentExternally
                    )
                }
            }
            item {
                Text("Activity Timeline", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            items(history, key = { it.id }) { ev ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(10.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(ev.eventType.replace('_', ' '), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(formatSupportTimestamp(ev.createdAtEpochMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(ev.summary, style = MaterialTheme.typography.bodySmall)
                        Text("By ${ev.actorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
