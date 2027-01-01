package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexbook.business.data.tools.PdfDocumentGenerator
import com.nexbook.business.data.tools.WhatsAppStatementHelper
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.FittedMoneyText
import com.nexbook.business.ui.components.NexbookConfirmDeleteDialog
import com.nexbook.business.ui.components.NexbookDialogSectionTitle
import com.nexbook.business.ui.components.NexbookEmptyState
import com.nexbook.business.ui.components.NexbookFormDialog
import com.nexbook.business.ui.components.NexbookStatusPill
import com.nexbook.business.ui.components.PdfPreviewDialog
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartiesListScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onOpenParty: (String) -> Unit,
    onSaveParty: (Party, () -> Unit) -> Unit,
    onDeleteParty: (Party, () -> Unit) -> Unit = { _, done -> done() },
    onMessage: (String) -> Unit = {},
    onOpenWhatsAppTemplates: () -> Unit = {}
) {
    val company = state.activeCompany ?: return
    val sem = LocalNexbookColors.current
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<PartyType?>(null) }
    var editingParty by remember { mutableStateOf<Party?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var whatsAppTarget by remember { mutableStateOf<Party?>(null) }

    val canManage = RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_PARTIES)

    val filtered = remember(state.parties, query, typeFilter) {
        state.parties.filter { !it.archived }
            .filter { typeFilter == null || it.type == typeFilter || it.type == PartyType.BOTH }
            .filter {
                query.isBlank() || it.name.contains(query, ignoreCase = true) ||
                    it.phoneE164.contains(query, ignoreCase = true) ||
                    it.whatsappE164.contains(query, ignoreCase = true) ||
                    it.city.contains(query, ignoreCase = true) ||
                    it.contactPerson.contains(query, ignoreCase = true)
            }.sortedBy { it.name }
    }

    if (showDialog) {
        PartyEditorDialog(
            uid = state.uid,
            companyId = company.id,
            existing = editingParty,
            partyGroups = state.partyGroups,
            regionalLocations = state.regionalLocations,
            onDismiss = { showDialog = false },
            onSave = { p ->
                onSaveParty(p) { showDialog = false }
            },
            onDelete = editingParty?.let { target -> { onDeleteParty(target) { showDialog = false } } }
        )
    }

    if (whatsAppTarget != null) {
        val target = whatsAppTarget!!
        val targetBal = remember(target, state.accounts, state.journalLines) {
            ReportCalculator.computePartyBalance(target, state.accounts, state.journalLines)
        }
        val targetVouchers = remember(state.vouchers, target.id) {
            state.vouchers.filter { it.partyId == target.id }.sortedByDescending { it.dateIso }
        }
        PartyWhatsAppTemplateDialog(
            state = state,
            party = target,
            balance = targetBal,
            partyVouchers = targetVouchers,
            onOpenWhatsAppTemplates = {
                whatsAppTarget = null
                onOpenWhatsAppTemplates()
            },
            onMessage = onMessage,
            onDismiss = { whatsAppTarget = null }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Parties & CRM Ledgers") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("parties_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = {
                        editingParty = null
                        showDialog = true
                    },
                    modifier = Modifier.testTag("add_party_fab")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Add Party")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name, phone, city") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("parties_search_input")
                )
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("All") })
                    FilterChip(selected = typeFilter == PartyType.CUSTOMER, onClick = { typeFilter = PartyType.CUSTOMER }, label = { Text("Customers") })
                    FilterChip(selected = typeFilter == PartyType.SUPPLIER, onClick = { typeFilter = PartyType.SUPPLIER }, label = { Text("Suppliers") })
                }
            }
            if (filtered.isEmpty()) {
                item {
                    NexbookEmptyState(
                        icon = Icons.Filled.People,
                        title = "No Parties Found",
                        subtitle = if (query.isNotBlank()) "No parties matched \"$query\"." else "Add customers and suppliers to track receivables, payables, and statements.",
                        actionLabel = if (query.isNotBlank()) "Clear Search" else if (canManage) "Add Party" else null,
                        onAction = {
                            if (query.isNotBlank()) query = ""
                            else {
                                editingParty = null
                                showDialog = true
                            }
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { party ->
                    val bal = ReportCalculator.computePartyBalance(party, state.accounts, state.journalLines)
                    val balColor = when {
                        bal > BigDecimal.ZERO -> sem.success
                        bal < BigDecimal.ZERO -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Card(
                        onClick = { onOpenParty(party.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, sem.cardBorder),
                        modifier = Modifier.fillMaxWidth().testTag("party_card_${party.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    party.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${party.type.label} • ${PhoneNumberHelper.formatForDisplay(party.whatsappE164.ifBlank { party.phoneE164 }).ifBlank { "No phone" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                FittedMoneyText(text = Money.format(bal.abs(), company.currencyCode), color = balColor)
                                Text(
                                    when {
                                        bal > BigDecimal.ZERO -> "Receivable"
                                        bal < BigDecimal.ZERO -> "Payable"
                                        else -> "Settled"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = balColor
                                )
                            }
                            IconButton(
                                onClick = { whatsAppTarget = party },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("party_whatsapp_button_${party.id}")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "Send WhatsApp Statement to ${party.name}",
                                    tint = sem.success
                                )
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
fun PartyDetailScreen(
    state: NexbookUiState,
    partyId: String,
    onBack: () -> Unit,
    onSaveParty: (Party, () -> Unit) -> Unit,
    onOpenVoucher: (String) -> Unit,
    onMessage: (String) -> Unit,
    onDeleteParty: (Party, () -> Unit) -> Unit = { _, done -> done() },
    onOpenWhatsAppTemplates: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val party = state.parties.firstOrNull { it.id == partyId } ?: return
    val cur = company.currencyCode

    val balance = remember(party, state.accounts, state.journalLines) {
        ReportCalculator.computePartyBalance(party, state.accounts, state.journalLines)
    }
    val partyVouchers = remember(state.vouchers, partyId) {
        state.vouchers.filter { it.partyId == partyId }.sortedByDescending { it.dateIso }
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showWhatsAppDialog by remember { mutableStateOf(false) }
    var previewPdf by remember { mutableStateOf<File?>(null) }
    var busyPdf by remember { mutableStateOf(false) }

    if (showEditDialog) {
        PartyEditorDialog(
            uid = state.uid,
            companyId = company.id,
            existing = party,
            partyGroups = state.partyGroups,
            regionalLocations = state.regionalLocations,
            onDismiss = { showEditDialog = false },
            onSave = { updated -> onSaveParty(updated) { showEditDialog = false } },
            onDelete = {
                onDeleteParty(party) {
                    showEditDialog = false
                    onBack()
                }
            }
        )
    }

    if (showDeleteConfirm) {
        NexbookConfirmDeleteDialog(
            title = "Delete ${party.name}?",
            message = if (partyVouchers.isNotEmpty()) {
                "\"${party.name}\" has ${partyVouchers.size} linked voucher(s) and is protected from deletion. Edit and mark it Inactive instead."
            } else {
                "Delete \"${party.name}\"? This action cannot be undone."
            },
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                onDeleteParty(party) { onBack() }
            }
        )
    }

    if (showWhatsAppDialog) {
        PartyWhatsAppTemplateDialog(
            state = state,
            party = party,
            balance = balance,
            partyVouchers = partyVouchers,
            onOpenWhatsAppTemplates = {
                showWhatsAppDialog = false
                onOpenWhatsAppTemplates()
            },
            onMessage = onMessage,
            onDismiss = { showWhatsAppDialog = false }
        )
    }

    if (previewPdf != null) {
        PdfPreviewDialog(
            pdfFile = previewPdf!!,
            title = "Statement • ${party.name}",
            onDismiss = { previewPdf = null },
            onMessage = onMessage
        )
    }

    fun buildStatementReport(): ReportResult {
        val rt = if (party.type == PartyType.SUPPLIER) ReportType.SUPPLIER_LEDGER else ReportType.CUSTOMER_LEDGER
        return ReportCalculator.buildReport(
            type = rt,
            company = company,
            accounts = state.accounts,
            parties = state.parties,
            warehouses = state.warehouses,
            items = state.items,
            vouchers = state.vouchers,
            voucherLines = state.voucherLines,
            journalLines = state.journalLines,
            stockMovements = state.stockMovements,
            filter = state.dateFilter,
            selectedPartyId = party.id
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(party.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("party_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_PARTIES)) {
                        IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("party_edit_button")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Party")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Party", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            if (busyPdf) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NexbookStatusPill(
                                text = party.type.label,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (party.archived) {
                                NexbookStatusPill(
                                    text = "Inactive",
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                        FittedMoneyText(text = Money.format(balance.abs(), cur), maxFontSize = 22.sp)
                        Text(
                            when {
                                balance > BigDecimal.ZERO -> "Receivable (Customer owes you)"
                                balance < BigDecimal.ZERO -> "Payable (Credit / Owed to party)"
                                else -> "Settled Balance"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (party.contactPerson.isNotBlank()) Text("Contact: ${party.contactPerson}", style = MaterialTheme.typography.bodySmall)
                        if (party.phoneE164.isNotBlank()) Text("Phone: ${PhoneNumberHelper.formatForDisplay(party.phoneE164)}", style = MaterialTheme.typography.bodySmall)
                        if (party.whatsappE164.isNotBlank()) Text("WhatsApp: ${PhoneNumberHelper.formatForDisplay(party.whatsappE164)}", style = MaterialTheme.typography.bodySmall)
                        if (party.email.isNotBlank()) Text("Email: ${party.email}", style = MaterialTheme.typography.bodySmall)
                        if (party.city.isNotBlank() || party.address.isNotBlank() || party.country.isNotBlank()) {
                            Text(
                                "Address: ${listOf(party.address, party.city, party.state, party.country).filter { it.isNotBlank() }.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (busyPdf) return@Button
                            scope.launch {
                                busyPdf = true
                                val report = buildStatementReport()
                                val file = withContext(Dispatchers.IO) {
                                    runCatching { PdfDocumentGenerator.generateReportPdf(context, company, report, state.dateFilter) }.getOrNull()
                                }
                                busyPdf = false
                                if (file != null && PdfDocumentGenerator.isValidPdfFile(file)) {
                                    previewPdf = file
                                } else onMessage("Unable to generate PDF statement.")
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_party_statement_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Statement PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = { showWhatsAppDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("send_party_whatsapp_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            item { Text("Transaction History (${partyVouchers.size})", style = MaterialTheme.typography.titleMedium) }
            if (partyVouchers.isEmpty()) {
                item {
                    NexbookEmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = "No Transactions Yet",
                        subtitle = "Invoices, receipts, payments, and returns for ${party.name} will appear here."
                    )
                }
            } else {
                items(partyVouchers, key = { it.id }) { v ->
                    VoucherSummaryRowCard(v, party.name, cur, onClick = { onOpenVoucher(v.id) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartyWhatsAppTemplateDialog(
    state: NexbookUiState,
    party: Party,
    balance: BigDecimal,
    partyVouchers: List<Voucher>,
    onOpenWhatsAppTemplates: () -> Unit = {},
    onMessage: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return

    val targetReportType = if (party.type == PartyType.SUPPLIER) ReportType.SUPPLIER_LEDGER else ReportType.CUSTOMER_LEDGER
    val savedTemplate = remember(state.whatsappTemplates, targetReportType) {
        state.whatsappTemplates.firstOrNull { it.reportType == targetReportType }
    }

    var selectedPreset by remember(party.id) { mutableStateOf(PartyStatementPreset.LEDGER_STATEMENT) }
    var templateBody by remember(party.id, selectedPreset, savedTemplate?.templateBody) {
        mutableStateOf(WhatsAppTemplateRegistry.defaultPartyPresetBody(selectedPreset, savedTemplate))
    }
    var attachPdf by remember(party.id) { mutableStateOf(true) }
    var busySending by remember { mutableStateOf(false) }

    val recipientNumber = remember(party.whatsappE164, party.phoneE164) {
        party.whatsappE164.ifBlank { party.phoneE164 }
    }

    val renderedPreview = remember(selectedPreset, templateBody, savedTemplate, company, party, balance, partyVouchers, state.dateFilter) {
        WhatsAppStatementHelper.buildPartyStatementFromTemplate(
            preset = selectedPreset,
            customBody = templateBody,
            savedTemplate = savedTemplate,
            company = company,
            party = party,
            balance = balance,
            recentVouchers = partyVouchers,
            filter = state.dateFilter
        )
    }

    NexbookFormDialog(
        title = "WhatsApp Statement Template",
        subtitle = "${party.name} • ${party.type.label}",
        onDismiss = onDismiss,
        onSave = {
            if (busySending) return@NexbookFormDialog
            scope.launch {
                busySending = true
                val pdfFile = if (attachPdf) {
                    val report = ReportCalculator.buildReport(
                        type = targetReportType,
                        company = company,
                        accounts = state.accounts,
                        parties = state.parties,
                        warehouses = state.warehouses,
                        items = state.items,
                        vouchers = state.vouchers,
                        voucherLines = state.voucherLines,
                        journalLines = state.journalLines,
                        stockMovements = state.stockMovements,
                        filter = state.dateFilter,
                        selectedPartyId = party.id
                    )
                    withContext(Dispatchers.IO) {
                        runCatching {
                            PdfDocumentGenerator.generateReportPdf(context, company, report, state.dateFilter)
                        }.getOrNull()
                    }
                } else null
                busySending = false
                if (attachPdf && (pdfFile == null || !PdfDocumentGenerator.isValidPdfFile(pdfFile))) {
                    onMessage("PDF generation failed — sharing text statement.")
                }
                WhatsAppStatementHelper.sendToWhatsApp(
                    context = context,
                    phoneRaw = recipientNumber,
                    message = renderedPreview,
                    pdfAttachment = pdfFile
                )
                onDismiss()
            }
        },
        saveLabel = if (busySending) "Preparing..." else "Send via WhatsApp",
        saveEnabled = renderedPreview.isNotBlank() && !busySending,
        saveTestTag = "party_whatsapp_send_button",
        dialogTestTag = "party_whatsapp_dialog"
    ) {
        // Recipient Summary Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = sem.success)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (recipientNumber.isNotBlank()) "Recipient: ${PhoneNumberHelper.formatForDisplay(recipientNumber)}" else "No WhatsApp/Phone saved — opens share sheet",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Balance: ${Money.format(balance.abs(), company.currencyCode)} • ${if (balance > BigDecimal.ZERO) "Receivable" else if (balance < BigDecimal.ZERO) "Payable" else "Settled"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        NexbookDialogSectionTitle("Statement Template Preset")
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            PartyStatementPreset.entries.forEach { preset ->
                FilterChip(
                    selected = selectedPreset == preset,
                    onClick = {
                        selectedPreset = preset
                        templateBody = WhatsAppTemplateRegistry.defaultPartyPresetBody(preset, savedTemplate)
                    },
                    label = { Text(preset.label) },
                    modifier = Modifier.testTag("party_wa_preset_${preset.name}")
                )
            }
        }
        Text(
            text = selectedPreset.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        NexbookDialogSectionTitle("Tap Token to Insert")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WhatsAppTemplateRegistry.PARTY_STATEMENT_TOKENS.forEach { token ->
                SuggestionChip(
                    onClick = {
                        templateBody = if (templateBody.endsWith("\n") || templateBody.isBlank()) {
                            "$templateBody$token"
                        } else {
                            "$templateBody $token"
                        }
                    },
                    label = { Text(token, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        OutlinedTextField(
            value = templateBody,
            onValueChange = { templateBody = it },
            label = { Text("Template / Message Body") },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth().testTag("party_whatsapp_message_input")
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Attach Ledger Statement PDF", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Generates A4 ${targetReportType.title} PDF attachment",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = attachPdf,
                onCheckedChange = { attachPdf = it },
                modifier = Modifier.testTag("party_whatsapp_attach_pdf_switch")
            )
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            NexbookDialogSectionTitle("Live Message Preview")
            TextButton(
                onClick = onOpenWhatsAppTemplates,
                modifier = Modifier.heightIn(min = 48.dp).testTag("party_whatsapp_customize_templates_button")
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Customize Saved Templates")
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = sem.successContainer.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, sem.success.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("party_whatsapp_preview_card")
        ) {
            Text(
                text = renderedPreview,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
