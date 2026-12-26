package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import com.nexbook.business.data.tools.PdfDocumentGenerator
import com.nexbook.business.data.tools.WhatsAppStatementHelper
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.DateRangeFilterBar
import com.nexbook.business.ui.components.NexbookTabHeader
import com.nexbook.business.ui.components.PdfPreviewDialog
import com.nexbook.business.ui.i18n.LocalAppStrings
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import com.nexbook.business.ui.theme.PureWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ReportsHubScreen(
    state: NexbookUiState,
    onSyncNow: () -> Unit,
    onDateFilterChange: (DateRangeFilter) -> Unit,
    onOpenReport: (ReportType) -> Unit,
    onOpenWhatsAppTemplates: () -> Unit
) {
    val sem = LocalNexbookColors.current
    val strings = LocalAppStrings.current
    val company = state.activeCompany ?: return
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ReportCategory?>(null) }

    val reports = remember(query, selectedCategory) {
        ReportType.entries.filter { rt ->
            val matchCat = selectedCategory == null || rt.category == selectedCategory
            val matchQ = query.isBlank() ||
                rt.title.contains(query, ignoreCase = true) ||
                rt.subtitle.contains(query, ignoreCase = true)
            matchCat && matchQ
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("reports_hub_list")
    ) {
        item {
            NexbookTabHeader(
                title = strings.tabReports,
                subtitle = "21 live financial, party & stock reports",
                syncState = state.syncState,
                onSyncClick = onSyncNow
            )
        }

        item {
            DateRangeFilterBar(activeFilter = state.dateFilter, onFilterSelected = onDateFilterChange)
        }

        item {
            Card(
                onClick = onOpenWhatsAppTemplates,
                colors = CardDefaults.cardColors(containerColor = sem.successContainer.copy(alpha = 0.7f)),
                border = BorderStroke(1.dp, sem.success.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("open_whatsapp_templates_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = sem.onSuccessContainer)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Customize WhatsApp Report Templates", style = MaterialTheme.typography.titleSmall, color = sem.onSuccessContainer)
                        Text("Edit message placeholders for all 21 reports (${company.name}).", style = MaterialTheme.typography.bodySmall, color = sem.onSuccessContainer)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open Templates", tint = sem.onSuccessContainer)
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search reports (e.g., Balance Sheet, Stock, Ledger)") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("reports_search_input")
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All (21)") })
                ReportCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        items(reports, key = { it.name }) { rt ->
            Card(
                onClick = { onOpenReport(rt) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                modifier = Modifier.fillMaxWidth().testTag("report_item_${rt.name}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (rt.category) {
                                    ReportCategory.FINANCIAL -> Icons.Filled.Assessment
                                    ReportCategory.PARTY -> Icons.Filled.People
                                    ReportCategory.SALES_AND_PURCHASE -> Icons.AutoMirrored.Filled.ReceiptLong
                                    ReportCategory.INVENTORY -> Icons.Filled.Inventory
                                },
                                contentDescription = rt.title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rt.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(rt.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
    state: NexbookUiState,
    reportType: ReportType,
    onDateFilterChange: (DateRangeFilter) -> Unit,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return

    var selectedPartyId by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf("") }
    var selectedItemId by remember { mutableStateOf("") }
    var selectedWarehouseId by remember { mutableStateOf("") }
    var orientation by remember { mutableStateOf(PdfOrientation.AUTO) }
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var busyPdf by remember { mutableStateOf(false) }

    val result = remember(
        reportType, company, state.accounts, state.parties, state.warehouses, state.items,
        state.vouchers, state.voucherLines, state.journalLines, state.stockMovements,
        state.dateFilter, selectedPartyId, selectedAccountId, selectedItemId, selectedWarehouseId
    ) {
        ReportCalculator.buildReport(
            type = reportType,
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
            selectedPartyId = selectedPartyId.takeIf { it.isNotBlank() },
            selectedAccountId = selectedAccountId.takeIf { it.isNotBlank() },
            selectedItemId = selectedItemId.takeIf { it.isNotBlank() },
            selectedWarehouseId = selectedWarehouseId.takeIf { it.isNotBlank() }
        )
    }

    fun buildAndShowPdf(targetOrientation: PdfOrientation) {
        if (busyPdf) return
        scope.launch {
            busyPdf = true
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    PdfDocumentGenerator.generateReportPdf(context, company, result, state.dateFilter, targetOrientation)
                }.getOrNull()
            }
            busyPdf = false
            if (file != null && PdfDocumentGenerator.isValidPdfFile(file)) {
                pdfFile = file
            } else {
                onMessage("Failed to generate report PDF.")
            }
        }
    }

    if (pdfFile != null) {
        PdfPreviewDialog(
            pdfFile = pdfFile!!,
            title = result.title,
            orientation = orientation,
            onOrientationChange = { newOri ->
                orientation = newOri
                buildAndShowPdf(newOri)
            },
            onDismiss = { pdfFile = null },
            onMessage = onMessage
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(reportType.title) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("report_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            if (busyPdf) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            DateRangeFilterBar(activeFilter = state.dateFilter, onFilterSelected = onDateFilterChange)

            if (reportType == ReportType.CUSTOMER_LEDGER || reportType == ReportType.SUPPLIER_LEDGER) {
                EntitySelectorField(
                    label = "Filter Party (Optional)",
                    selectedLabel = state.parties.firstOrNull { it.id == selectedPartyId }?.name ?: "All Parties",
                    options = listOf("" to "All Parties") + state.parties.filter { !it.archived }.map { it.id to it.name },
                    onSelected = { selectedPartyId = it }
                )
            } else if (reportType == ReportType.GENERAL_LEDGER) {
                EntitySelectorField(
                    label = "Filter Account (Optional)",
                    selectedLabel = state.accounts.firstOrNull { it.id == selectedAccountId }?.let { "${it.code} ${it.name}" } ?: "All Accounts",
                    options = listOf("" to "All Accounts") + state.accounts.map { it.id to "${it.code} ${it.name}" },
                    onSelected = { selectedAccountId = it }
                )
            } else if (reportType == ReportType.WAREHOUSE_STOCK) {
                EntitySelectorField(
                    label = "Filter Warehouse (Optional)",
                    selectedLabel = state.warehouses.firstOrNull { it.id == selectedWarehouseId }?.name ?: "All Warehouses",
                    options = listOf("" to "All Warehouses") + state.warehouses.map { it.id to it.name },
                    onSelected = { selectedWarehouseId = it }
                )
            } else if (reportType == ReportType.STOCK_LEDGER) {
                EntitySelectorField(
                    label = "Filter Item (Optional)",
                    selectedLabel = state.items.firstOrNull { it.id == selectedItemId }?.name ?: "All Items",
                    options = listOf("" to "All Items") + state.items.map { it.id to "${it.sku} • ${it.name}" },
                    onSelected = { selectedItemId = it }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { buildAndShowPdf(orientation) },
                    enabled = !busyPdf,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_report_pdf_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF")
                }
                FilledTonalButton(
                    onClick = {
                        if (busyPdf) return@FilledTonalButton
                        scope.launch {
                            busyPdf = true
                            val file = withContext(Dispatchers.IO) {
                                runCatching {
                                    PdfDocumentGenerator.generateReportPdf(context, company, result, state.dateFilter, orientation)
                                }.getOrNull()
                            }
                            busyPdf = false
                            val tpl = state.whatsappTemplates.firstOrNull { it.reportType == reportType }
                                ?: WhatsAppTemplateRegistry.defaultTemplateFor(state.uid, company.id, reportType)
                            val entityLabel = state.parties.firstOrNull { it.id == selectedPartyId }?.name
                                ?: state.accounts.firstOrNull { it.id == selectedAccountId }?.name
                                ?: state.items.firstOrNull { it.id == selectedItemId }?.name
                                ?: state.warehouses.firstOrNull { it.id == selectedWarehouseId }?.name
                                ?: "All"
                            val message = WhatsAppTemplateRegistry.render(tpl, result, company, state.dateFilter, entityLabel)
                            val targetParty = state.parties.firstOrNull { it.id == selectedPartyId }
                            val phone = targetParty?.whatsappE164?.ifBlank { targetParty.phoneE164 }
                            WhatsAppStatementHelper.sendToWhatsApp(context, phone, message, file)
                        }
                    },
                    enabled = !busyPdf,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("send_report_whatsapp_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp")
                }
            }

            if (result.table.footerSummary.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = result.table.footerSummary,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Horizontal Scrollable Data Table
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                val hScroll = rememberScrollState()
                LazyColumn(modifier = Modifier.fillMaxSize().horizontalScroll(hScroll)) {
                    item {
                        Row(
                            modifier = Modifier
                                .background(sem.tableHeaderBg)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            result.table.headers.forEach { h ->
                                Text(
                                    text = h,
                                    color = PureWhite,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(120.dp).padding(end = 8.dp)
                                )
                            }
                        }
                    }
                    if (result.table.rows.isEmpty()) {
                        item {
                            Text(
                                "No records matched this period or filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        items(result.table.rows) { row ->
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                row.forEach { cell ->
                                    Text(
                                        text = cell,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(120.dp).padding(end = 8.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}
