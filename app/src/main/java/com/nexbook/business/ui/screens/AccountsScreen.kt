package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexbook.business.data.tools.PdfDocumentGenerator
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.FittedMoneyText
import com.nexbook.business.ui.components.NexbookEmptyState
import com.nexbook.business.ui.components.PdfPreviewDialog
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSaveAccount: (Account, () -> Unit) -> Unit,
    onDeleteAccount: (Account) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val cur = company.currencyCode

    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<AccountType?>(null) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var ledgerAccount by remember { mutableStateOf<Account?>(null) }
    var previewPdf by remember { mutableStateOf<File?>(null) }
    var busyPdf by remember { mutableStateOf(false) }

    val accountsById = remember(state.accounts) { state.accounts.associateBy { it.id } }

    val filtered = remember(state.accounts, query, typeFilter) {
        state.accounts
            .filter { typeFilter == null || it.type == typeFilter }
            .filter {
                query.isBlank() || it.name.contains(query, true) ||
                    it.code.contains(query, true) || it.accountGroup.label.contains(query, true)
            }
            .sortedBy { it.code }
    }

    if (showEditor) {
        AccountEditorDialog(
            uid = state.uid,
            companyId = company.id,
            allAccounts = state.accounts,
            existing = editingAccount,
            onDismiss = { showEditor = false },
            onSave = { acc -> onSaveAccount(acc) { showEditor = false } },
            onDelete = if (editingAccount != null && !editingAccount!!.systemAccount) {
                {
                    onDeleteAccount(editingAccount!!)
                    showEditor = false
                }
            } else null
        )
    }

    if (ledgerAccount != null) {
        val acc = ledgerAccount!!
        val lines = remember(state.journalLines, acc.id) {
            state.journalLines.filter { it.accountId == acc.id }.sortedByDescending { it.dateIso }
        }
        ModalBottomSheet(onDismissRequest = { ledgerAccount = null }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${acc.code} ${acc.name}", style = MaterialTheme.typography.titleLarge)
                        Text("${acc.accountGroup.label} • ${acc.type.label} (${acc.subType.label})", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = {
                        scope.launch {
                            busyPdf = true
                            val rep = ReportCalculator.buildReport(
                                type = ReportType.GENERAL_LEDGER,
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
                                selectedAccountId = acc.id
                            )
                            val file = withContext(Dispatchers.IO) {
                                runCatching { PdfDocumentGenerator.generateReportPdf(context, company, rep, state.dateFilter) }.getOrNull()
                            }
                            busyPdf = false
                            if (file != null && PdfDocumentGenerator.isValidPdfFile(file)) previewPdf = file
                        }
                    }) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export Account Ledger PDF")
                    }
                }
                if (lines.isEmpty()) {
                    Text("No journal postings for this account yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    lines.take(20).forEach { jl ->
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${jl.dateIso} • ${jl.memo}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "Dr ${jl.debitAmount} / Cr ${jl.creditAmount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_ACCOUNTS)) {
                    OutlinedButton(
                        onClick = {
                            editingAccount = acc
                            ledgerAccount = null
                            showEditor = true
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Edit Account Settings") }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (previewPdf != null) {
        PdfPreviewDialog(
            pdfFile = previewPdf!!,
            title = "Chart of Accounts & Balances",
            onDismiss = { previewPdf = null },
            onMessage = onMessage
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Chart of Accounts") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("accounts_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (busyPdf) return@IconButton
                            scope.launch {
                                busyPdf = true
                                val rows = filtered.map { acc ->
                                    val bal = ReportCalculator.computeAccountBalance(acc, state.journalLines)
                                    listOf(acc.code, acc.name, acc.accountGroup.label, acc.subType.label, Money.format(bal, cur))
                                }
                                val rep = ReportResult(
                                    reportType = ReportType.TRIAL_BALANCE,
                                    title = "Chart of Accounts",
                                    subtitle = "All general ledger accounts and live balances",
                                    currency = cur,
                                    table = ReportTable(
                                        headers = listOf("Code", "Account", "Group", "Sub-Type", "Balance ($cur)"),
                                        rows = rows,
                                        footerSummary = "Total Accounts: ${rows.size}"
                                    )
                                )
                                val file = withContext(Dispatchers.IO) {
                                    runCatching { PdfDocumentGenerator.generateReportPdf(context, company, rep, state.dateFilter) }.getOrNull()
                                }
                                busyPdf = false
                                if (file != null && PdfDocumentGenerator.isValidPdfFile(file)) previewPdf = file
                            }
                        },
                        modifier = Modifier.testTag("export_coa_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export COA PDF")
                    }
                }
            )
        },
        floatingActionButton = {
            if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_ACCOUNTS)) {
                FloatingActionButton(
                    onClick = {
                        editingAccount = null
                        showEditor = true
                    },
                    modifier = Modifier.testTag("add_account_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Account")
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (busyPdf) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search account code, group or name") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)
            ) {
                FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("All") })
                AccountType.entries.forEach { t ->
                    FilterChip(selected = typeFilter == t, onClick = { typeFilter = if (typeFilter == t) null else t }, label = { Text(t.label) })
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filtered.isEmpty()) {
                    item {
                        NexbookEmptyState(
                            icon = Icons.Filled.AccountBalance,
                            title = "No Accounts",
                            subtitle = "Create ledger accounts for assets, liabilities, equity, income, and expenses.",
                            actionLabel = if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_ACCOUNTS)) "Add Account" else null,
                            onAction = { editingAccount = null; showEditor = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { acc ->
                        val bal = ReportCalculator.computeAccountBalance(acc, state.journalLines)
                        val parentName = accountsById[acc.parentAccountId]?.let { "↳ ${it.code} ${it.name}" }.orEmpty()
                        Card(
                            onClick = { ledgerAccount = acc },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, sem.cardBorder),
                            modifier = Modifier.fillMaxWidth().testTag("account_card_${acc.code}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${acc.code} • ${acc.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        listOfNotNull(
                                            acc.accountGroup.label,
                                            acc.subType.label,
                                            if (acc.systemAccount) "System" else null,
                                            if (acc.archived) "Inactive" else null
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (parentName.isNotBlank()) {
                                        Text(parentName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                FittedMoneyText(text = Money.format(bal, cur))
                            }
                        }
                    }
                }
            }
        }
    }
}
