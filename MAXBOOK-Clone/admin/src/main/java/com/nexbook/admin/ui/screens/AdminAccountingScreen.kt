package com.nexbook.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexbook.admin.domain.*
import com.nexbook.admin.ui.components.AdminFormDialog
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.state.AdminViewModel
import com.nexbook.admin.ui.theme.LocalAdminColors
import java.math.BigDecimal
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAccountingScreen(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    val sem = LocalAdminColors.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Chart of Accounts, 1 = Journals, 2 = General Ledger
    var showNewAccountDialog by remember { mutableStateOf(false) }
    var showJournalDialog by remember { mutableStateOf(false) }
    var selectedLedgerAccountId by remember(state.accounts) {
        mutableStateOf(state.accounts.firstOrNull()?.id.orEmpty())
    }

    if (showNewAccountDialog) {
        NewAdminAccountDialog(
            onDismiss = { showNewAccountDialog = false },
            onSave = { account ->
                viewModel.saveAccount(account) { showNewAccountDialog = false }
            }
        )
    }

    if (showJournalDialog && state.accounts.size >= 2) {
        ManualJournalDialog(
            accounts = state.accounts,
            onDismiss = { showJournalDialog = false },
            onPost = { dateIso, memo, lines ->
                viewModel.postManualJournal(dateIso, memo, lines) { showJournalDialog = false }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Accounts (${state.accounts.size})") },
                modifier = Modifier.testTag("admin_acct_tab_coa")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("Journals (${state.journals.size})") },
                modifier = Modifier.testTag("admin_acct_tab_journals")
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text("Ledger") },
                modifier = Modifier.testTag("admin_acct_tab_ledger")
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { showJournalDialog = true },
                        enabled = state.accounts.size >= 2,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_post_journal_button")
                    ) {
                        Icon(Icons.Filled.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Journal Entry")
                    }
                    OutlinedButton(
                        onClick = { showNewAccountDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_add_account_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Account")
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    items(state.accounts.sortedBy { it.code }, key = { it.id }) { account ->
                        val balance = AdminAccountingEngine.computeAccountNetBalance(account, state.journals)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, sem.cardBorder),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${account.code} • ${account.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${account.type.label} (${account.subType})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = AdminMoney.format(balance),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (balance < BigDecimal.ZERO) sem.danger else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                1 -> {
                    if (state.journals.isEmpty()) {
                        item {
                            EmptyConsoleCard(
                                icon = Icons.Filled.AccountBalance,
                                title = "No journal entries posted yet",
                                subtitle = "Invoices, receipts, and manual adjustments automatically generate balanced double-entry journals."
                            )
                        }
                    } else {
                        items(state.journals, key = { it.id }) { je ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("${je.entryNumber} • ${je.sourceType}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(je.entryDateIso, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (je.memo.isNotBlank()) {
                                        Text(je.memo, style = MaterialTheme.typography.bodySmall)
                                    }
                                    HorizontalDivider(color = sem.cardBorder)
                                    je.lines.forEach { ln ->
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("${ln.accountCode} ${ln.accountName}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            val dr = AdminMoney.parse(ln.debit)
                                            val cr = AdminMoney.parse(ln.credit)
                                            Text(
                                                if (dr > BigDecimal.ZERO) "Dr ${AdminMoney.format(dr)}" else "Cr ${AdminMoney.format(cr)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Text("Select Account for Ledger", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.accounts.sortedBy { it.code }.forEach { acc ->
                                FilterChip(
                                    selected = acc.id == selectedLedgerAccountId,
                                    onClick = { selectedLedgerAccountId = acc.id },
                                    label = { Text("${acc.code} ${acc.name}") }
                                )
                            }
                        }
                    }
                    val chosen = state.accounts.firstOrNull { it.id == selectedLedgerAccountId }
                    if (chosen != null) {
                        val lines = AdminAccountingEngine.computeGeneralLedger(chosen, state.journals, "2000-01-01", "2099-12-31")
                        if (lines.isEmpty()) {
                            item {
                                EmptyConsoleCard(
                                    icon = Icons.Filled.MenuBook,
                                    title = "No movements on ${chosen.code} ${chosen.name}",
                                    subtitle = "Opening Balance: ${AdminMoney.format(chosen.openingBalance)}"
                                )
                            }
                        } else {
                            items(lines) { l ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${l.dateIso} • ${l.entryNumber}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            Text(l.memo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                if (l.debit > BigDecimal.ZERO) "Dr ${AdminMoney.format(l.debit)}" else "Cr ${AdminMoney.format(l.credit)}",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Text("Bal: ${AdminMoney.format(l.runningBalance)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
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
}

@Composable
internal fun EmptyConsoleCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val sem = LocalAdminColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, sem.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(24.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewAdminAccountDialog(
    onDismiss: () -> Unit,
    onSave: (AdminAccount) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AdminAccountType.EXPENSE) }
    var opening by remember { mutableStateOf("0.00") }
    var err by remember { mutableStateOf("") }

    AdminFormDialog(
        title = "New Console Account",
        onDismiss = onDismiss,
        onSave = {
            if (code.isBlank() || name.isBlank()) {
                err = "Account code and name are required."
                return@AdminFormDialog
            }
            onSave(AdminAccount(id = "", code = code.trim(), name = name.trim(), type = type, openingBalance = opening))
        },
        saveLabel = "Save Account",
        errorMessage = err
    ) {
        OutlinedTextField(value = code, onValueChange = { code = it; err = "" }, label = { Text("Account Code *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = name, onValueChange = { name = it; err = "" }, label = { Text("Account Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Account Type", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AdminAccountType.entries.forEach { t ->
                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
            }
        }
        OutlinedTextField(
            value = opening,
            onValueChange = { opening = it },
            label = { Text("Opening Balance") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualJournalDialog(
    accounts: List<AdminAccount>,
    onDismiss: () -> Unit,
    onPost: (dateIso: String, memo: String, lines: List<AdminJournalLine>) -> Unit
) {
    var dateIso by remember { mutableStateOf(AdminAccountingEngine.todayIso()) }
    var memo by remember { mutableStateOf("") }
    var debitAccount by remember { mutableStateOf(accounts.first()) }
    var creditAccount by remember { mutableStateOf(accounts.getOrElse(1) { accounts.first() }) }
    var amount by remember { mutableStateOf("") }
    var drExpanded by remember { mutableStateOf(false) }
    var crExpanded by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }

    AdminFormDialog(
        title = "Post Double-Entry Journal",
        onDismiss = onDismiss,
        onSave = {
            val amt = AdminMoney.parse(amount)
            if (memo.isBlank() || amt <= BigDecimal.ZERO) {
                err = "Enter memo and amount greater than zero."
                return@AdminFormDialog
            }
            if (debitAccount.id == creditAccount.id) {
                err = "Debit and credit accounts should differ."
                return@AdminFormDialog
            }
            val amtStr = AdminMoney.canonical(amt)
            val lines = listOf(
                AdminJournalLine(UUID.randomUUID().toString(), debitAccount.id, debitAccount.code, debitAccount.name, debit = amtStr, credit = "0.00", description = memo.trim()),
                AdminJournalLine(UUID.randomUUID().toString(), creditAccount.id, creditAccount.code, creditAccount.name, debit = "0.00", credit = amtStr, description = memo.trim())
            )
            onPost(dateIso.trim(), memo.trim(), lines)
        },
        saveLabel = "Post Journal",
        errorMessage = err
    ) {
        OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = memo, onValueChange = { memo = it; err = "" }, label = { Text("Narration / Memo *") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        ExposedDropdownMenuBox(expanded = drExpanded, onExpandedChange = { drExpanded = it }) {
            OutlinedTextField(
                value = "${debitAccount.code} ${debitAccount.name}",
                onValueChange = {},
                readOnly = true,
                label = { Text("Debit Account (Dr)") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(drExpanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = drExpanded, onDismissRequest = { drExpanded = false }) {
                accounts.forEach { acc ->
                    DropdownMenuItem(
                        text = { Text("${acc.code} ${acc.name}") },
                        onClick = { debitAccount = acc; drExpanded = false }
                    )
                }
            }
        }

        ExposedDropdownMenuBox(expanded = crExpanded, onExpandedChange = { crExpanded = it }) {
            OutlinedTextField(
                value = "${creditAccount.code} ${creditAccount.name}",
                onValueChange = {},
                readOnly = true,
                label = { Text("Credit Account (Cr)") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(crExpanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = crExpanded, onDismissRequest = { crExpanded = false }) {
                accounts.forEach { acc ->
                    DropdownMenuItem(
                        text = { Text("${acc.code} ${acc.name}") },
                        onClick = { creditAccount = acc; crExpanded = false }
                    )
                }
            }
        }

        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it; err = "" },
            label = { Text("Amount *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
