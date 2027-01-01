package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexbook.business.data.tools.PdfDocumentGenerator
import com.nexbook.business.data.tools.WhatsAppStatementHelper
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.FittedMoneyText
import com.nexbook.business.ui.components.NexbookConfirmDeleteDialog
import com.nexbook.business.ui.components.PdfPreviewDialog
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoucherDetailScreen(
    state: NexbookUiState,
    voucherId: String,
    onBack: () -> Unit,
    onEditDraft: (Voucher) -> Unit,
    onReverseVoucher: (String) -> Unit,
    onCancelVoucher: (Voucher) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onConvertQuotation: (Voucher, onConverted: (String) -> Unit) -> Unit,
    onIncrementReprint: (Voucher, onUpdated: (Voucher) -> Unit) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val voucher = state.vouchers.firstOrNull { it.id == voucherId }
    if (voucher == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Voucher Detail") },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    }
                )
            }
        ) { pad ->
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(pad)) {
                Text("Voucher not found.")
            }
        }
        return
    }

    val lines = remember(state.voucherLines, voucher.id) {
        state.voucherLines.filter { it.voucherId == voucher.id }.sortedBy { it.lineIndex }
    }
    val journalLines = remember(state.journalLines, voucher.id) {
        state.journalLines.filter { it.voucherId == voucher.id }
    }
    val party = remember(state.parties, voucher.partyId) { state.parties.firstOrNull { it.id == voucher.partyId } }
    val itemsById = remember(state.items) { state.items.associateBy { it.id } }
    val accountsById = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val cur = company.currencyCode

    var previewPdfFile by remember { mutableStateOf<File?>(null) }
    var busyPdf by remember { mutableStateOf(false) }
    var showReverseConfirm by remember { mutableStateOf(false) }
    var showDeleteDraftConfirm by remember { mutableStateOf(false) }
    var showCancelQuoteConfirm by remember { mutableStateOf(false) }

    if (previewPdfFile != null) {
        PdfPreviewDialog(
            pdfFile = previewPdfFile!!,
            title = "${voucher.voucherType.label} • ${voucher.voucherNumber}",
            onDismiss = { previewPdfFile = null },
            onMessage = onMessage
        )
    }

    if (showReverseConfirm) {
        NexbookConfirmDeleteDialog(
            title = "Reverse Voucher?",
            message = "This posts compensating opposite journal and stock entries and permanently locks ${voucher.voucherNumber}.",
            confirmLabel = "Reverse",
            onDismiss = { showReverseConfirm = false },
            onConfirm = {
                showReverseConfirm = false
                onReverseVoucher(voucher.id)
            }
        )
    }

    if (showDeleteDraftConfirm) {
        NexbookConfirmDeleteDialog(
            title = "Delete Draft ${voucher.voucherNumber}?",
            message = "This draft voucher and its lines will be permanently removed.",
            onDismiss = { showDeleteDraftConfirm = false },
            onConfirm = {
                showDeleteDraftConfirm = false
                onDeleteDraft(voucher.id)
            }
        )
    }

    if (showCancelQuoteConfirm) {
        NexbookConfirmDeleteDialog(
            title = "Cancel Quotation ${voucher.voucherNumber}?",
            message = "Mark this quotation as Cancelled so it cannot be converted to an invoice?",
            confirmLabel = "Cancel Quote",
            onDismiss = { showCancelQuoteConfirm = false },
            onConfirm = {
                showCancelQuoteConfirm = false
                onCancelVoucher(voucher)
            }
        )
    }

    fun exportVoucherPdf(format: ReceiptPrintFormat) {
        if (busyPdf) return
        scope.launch {
            busyPdf = true
            val genTarget = if (voucher.reprintCount > 0 || format != ReceiptPrintFormat.A4_INVOICE) {
                var updated = voucher
                onIncrementReprint(voucher) { updated = it }
                updated
            } else voucher
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    PdfDocumentGenerator.generateVoucherPdf(
                        context = context,
                        company = company,
                        voucher = genTarget,
                        lines = lines,
                        party = party,
                        items = state.items,
                        accounts = state.accounts,
                        printFormat = format
                    )
                }.getOrNull()
            }
            busyPdf = false
            if (file != null && PdfDocumentGenerator.isValidPdfFile(file)) {
                previewPdfFile = file
            } else {
                onMessage("Failed to build voucher PDF.")
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(voucher.voucherNumber) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("voucher_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp)
                .widthIn(max = 760.dp)
        ) {
            if (busyPdf) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(voucher.voucherType.label, style = MaterialTheme.typography.titleLarge)
                            Text("Date: ${voucher.dateIso} • Status: ${voucher.status.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FittedMoneyText(text = Money.format(Money.parse(voucher.totalAmount), cur), color = MaterialTheme.colorScheme.primary, maxFontSize = 18.sp)
                    }
                    HorizontalDivider()
                    Text("Party: ${party?.name ?: if (voucher.posTransaction) "Walk-in Customer" else "Internal / Account"}", style = MaterialTheme.typography.bodyMedium)
                    if (voucher.notes.isNotBlank()) {
                        Text("Notes: ${voucher.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (voucher.posTransaction) {
                        Text("POS Cashier: ${voucher.cashierName} • Reprints: ${voucher.reprintCount}", style = MaterialTheme.typography.labelSmall, color = sem.info)
                    }
                }
            }

            // Actions FlowRow
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { exportVoucherPdf(ReceiptPrintFormat.A4_INVOICE) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("voucher_pdf_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("A4 PDF")
                }
                if (voucher.posTransaction || voucher.voucherType == VoucherType.SALES_INVOICE) {
                    FilledTonalButton(
                        onClick = { exportVoucherPdf(ReceiptPrintFormat.THERMAL_80MM) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("80mm Receipt") }
                    FilledTonalButton(
                        onClick = { exportVoucherPdf(ReceiptPrintFormat.THERMAL_58MM) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("58mm Receipt") }
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                PdfDocumentGenerator.generateVoucherPdf(context, company, voucher, lines, party, state.items, state.accounts)
                            }
                            val msg = "*${company.name}*\n${voucher.voucherType.label} *${voucher.voucherNumber}*\nDate: ${voucher.dateIso}\nTotal: *${Money.format(Money.parse(voucher.totalAmount), cur)}*\n_Sent via MAXBOOK_"
                            val recipient = party?.whatsappE164?.ifBlank { party.phoneE164 }
                            WhatsAppStatementHelper.sendToWhatsApp(context, recipient, msg, file)
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp")
                }
                if (voucher.voucherType == VoucherType.QUOTATION && voucher.status != VoucherStatus.CANCELLED &&
                    RolePermissions.hasPermission(state.currentUserRole, Permission.CREATE_VOUCHER)
                ) {
                    Button(
                        onClick = { onConvertQuotation(voucher) { } },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("convert_quotation_button")
                    ) {
                        Icon(Icons.Filled.Transform, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Convert to Sales Invoice")
                    }
                }
                if (voucher.status == VoucherStatus.DRAFT && RolePermissions.hasPermission(state.currentUserRole, Permission.EDIT_VOUCHER)) {
                    FilledTonalButton(onClick = { onEditDraft(voucher) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Edit Draft") }
                }
                if (voucher.status == VoucherStatus.DRAFT && RolePermissions.hasPermission(state.currentUserRole, Permission.DELETE_VOUCHER)) {
                    OutlinedButton(
                        onClick = { showDeleteDraftConfirm = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Delete Draft") }
                }
                if (voucher.status == VoucherStatus.POSTED && voucher.voucherType.postsToLedger &&
                    RolePermissions.hasPermission(state.currentUserRole, Permission.REVERSE_VOUCHER)
                ) {
                    OutlinedButton(
                        onClick = { showReverseConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("reverse_voucher_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reverse")
                    }
                }
                if (voucher.voucherType == VoucherType.QUOTATION && voucher.status == VoucherStatus.POSTED) {
                    OutlinedButton(
                        onClick = { showCancelQuoteConfirm = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Cancel Quote") }
                }
            }

            if (lines.isNotEmpty()) {
                Text("Voucher Lines", style = MaterialTheme.typography.titleMedium)
                lines.forEach { l ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, sem.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp).fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(itemsById[l.itemId]?.name ?: accountsById[l.accountId]?.name ?: l.description, style = MaterialTheme.typography.titleSmall)
                                if (voucher.voucherType == VoucherType.JOURNAL) {
                                    Text("Dr ${l.debitAmount} | Cr ${l.creditAmount}", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    Text("Qty ${l.quantity} × ${l.unitPrice} (Tax ${l.taxAmount})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (voucher.voucherType != VoucherType.JOURNAL) {
                                Text(Money.format(Money.parse(l.lineTotal), cur), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (journalLines.isNotEmpty()) {
                Text("Double-Entry Ledger Postings", style = MaterialTheme.typography.titleMedium)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                        journalLines.forEach { jl ->
                            val accName = accountsById[jl.accountId]?.let { "${it.code} ${it.name}" } ?: jl.accountId
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(accName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    if (jl.memo.isNotBlank()) Text(jl.memo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val dr = Money.parse(jl.debitAmount)
                                    val cr = Money.parse(jl.creditAmount)
                                    if (dr > java.math.BigDecimal.ZERO) Text("Dr ${Money.format(dr, cur)}", style = MaterialTheme.typography.bodySmall, color = sem.success)
                                    if (cr > java.math.BigDecimal.ZERO) Text("Cr ${Money.format(cr, cur)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
