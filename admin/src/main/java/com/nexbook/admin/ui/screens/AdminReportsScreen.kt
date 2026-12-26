package com.nexbook.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexbook.admin.domain.*
import com.nexbook.admin.ui.components.AdminPdfPreviewDialog
import com.nexbook.admin.ui.components.AdminShareHelper
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.state.AdminViewModel
import com.nexbook.admin.ui.theme.LocalAdminColors
import kotlinx.coroutines.launch
import java.io.File

private enum class AdminReportKind(val title: String) {
    REVENUE_BY_TENANT("Business Revenue"),
    TRIAL_BALANCE("Trial Balance"),
    PROFIT_AND_LOSS("Profit & Loss"),
    BALANCE_SHEET("Balance Sheet"),
    CASH_FLOW("Cash Flow Summary")
}

@Composable
fun AdminReportsScreen(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalAdminColors.current

    var selectedReport by remember { mutableStateOf(AdminReportKind.REVENUE_BY_TENANT) }
    var selectedPeriod by remember { mutableStateOf(AdminReportPeriod.MONTHLY) }
    var customStart by remember { mutableStateOf(AdminAccountingEngine.todayIso()) }
    var customEnd by remember { mutableStateOf(AdminAccountingEngine.todayIso()) }
    var previewPdf by remember { mutableStateOf<Pair<String, File>?>(null) }

    previewPdf?.let { (title, file) ->
        AdminPdfPreviewDialog(
            title = title,
            pdfFile = file,
            onDismiss = { previewPdf = null },
            onSavedNotice = { viewModel.postBanner(it) }
        )
    }

    val (startIso, endIso) = remember(selectedPeriod, customStart, customEnd) {
        selectedPeriod.dateRangeIso(customStart, customEnd)
    }

    val revRows = remember(state.businessUsers, state.invoices, startIso, endIso) {
        AdminAccountingEngine.computeBusinessRevenueReport(state.businessUsers, state.invoices, startIso, endIso)
    }
    val tb = remember(state.accounts, state.journals, startIso, endIso) {
        AdminAccountingEngine.computeTrialBalance(state.accounts, state.journals, startIso, endIso)
    }
    val pnl = remember(state.accounts, state.journals, startIso, endIso) {
        AdminAccountingEngine.computeProfitAndLoss(state.accounts, state.journals, startIso, endIso)
    }
    val bs = remember(state.accounts, state.journals, endIso) {
        AdminAccountingEngine.computeBalanceSheet(state.accounts, state.journals, endIso)
    }
    val cf = remember(state.accounts, state.payments, state.journals, startIso, endIso) {
        AdminAccountingEngine.computeCashFlow(state.accounts, state.payments, state.journals, startIso, endIso)
    }

    val tableData: Triple<List<String>, List<List<String>>, String> = remember(selectedReport, revRows, tb, pnl, bs, cf) {
        when (selectedReport) {
            AdminReportKind.REVENUE_BY_TENANT -> Triple(
                listOf("Business", "Plan", "Invoices", "Invoiced", "Collected", "Outstanding"),
                revRows.map { r ->
                    listOf(
                        r.businessName,
                        r.planId,
                        r.invoiceCount.toString(),
                        AdminMoney.canonical(r.invoicedTotal),
                        AdminMoney.canonical(r.collectedTotal),
                        AdminMoney.canonical(r.outstandingTotal)
                    )
                },
                "Tenants Billed: ${revRows.size} | Invoiced: ${AdminMoney.format(revRows.fold(java.math.BigDecimal.ZERO) { a, r -> a.add(r.invoicedTotal) })} | Collected: ${AdminMoney.format(revRows.fold(java.math.BigDecimal.ZERO) { a, r -> a.add(r.collectedTotal) })}"
            )
            AdminReportKind.TRIAL_BALANCE -> Triple(
                listOf("Code", "Account", "Type", "Debit", "Credit"),
                tb.rows.map { r ->
                    listOf(r.account.code, r.account.name, r.account.type.label, AdminMoney.canonical(r.debitTotal), AdminMoney.canonical(r.creditTotal))
                },
                "Total Dr: ${AdminMoney.format(tb.totalDebit)} | Total Cr: ${AdminMoney.format(tb.totalCredit)} | ${if (tb.isBalanced) "Balanced" else "Out of Balance"}"
            )
            AdminReportKind.PROFIT_AND_LOSS -> Triple(
                listOf("Code", "Account", "Section", "Amount"),
                pnl.incomeRows.map { listOf(it.account.code, it.account.name, "Income", AdminMoney.canonical(it.amount)) } +
                    pnl.expenseRows.map { listOf(it.account.code, it.account.name, "Expense", AdminMoney.canonical(it.amount)) },
                "Total Income: ${AdminMoney.format(pnl.totalIncome)} | Expenses: ${AdminMoney.format(pnl.totalExpenses)} | Net Profit: ${AdminMoney.format(pnl.netProfit)}"
            )
            AdminReportKind.BALANCE_SHEET -> Triple(
                listOf("Code", "Account", "Section", "Balance"),
                bs.assets.map { listOf(it.account.code, it.account.name, "Asset", AdminMoney.canonical(it.amount)) } +
                    bs.liabilities.map { listOf(it.account.code, it.account.name, "Liability", AdminMoney.canonical(it.amount)) } +
                    bs.equityRows.map { listOf(it.account.code, it.account.name, "Equity", AdminMoney.canonical(it.amount)) } +
                    listOf(listOf("RE", "Current Retained Earnings", "Equity", AdminMoney.canonical(bs.retainedEarnings))),
                "Total Assets: ${AdminMoney.format(bs.totalAssets)} | Liabilities + Equity: ${AdminMoney.format(bs.totalLiabilitiesAndEquity)}"
            )
            AdminReportKind.CASH_FLOW -> Triple(
                listOf("Metric", "Period", "Amount"),
                listOf(
                    listOf("Cash & Bank Inflows", "$startIso to $endIso", AdminMoney.canonical(cf.inflows)),
                    listOf("Cash & Bank Outflows", "$startIso to $endIso", AdminMoney.canonical(cf.outflows)),
                    listOf("Net Cash Flow", "$startIso to $endIso", AdminMoney.canonical(cf.netCashFlow)),
                    listOf("Closing Cash & Bank Balance", "As of $endIso", AdminMoney.canonical(cf.closingCashBalance))
                ),
                "Net Cash Flow: ${AdminMoney.format(cf.netCashFlow)} | Closing Cash: ${AdminMoney.format(cf.closingCashBalance)}"
            )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Financial Reports & Exports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Period: $startIso to $endIso", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                AdminReportKind.entries.forEach { kind ->
                    FilterChip(
                        selected = selectedReport == kind,
                        onClick = { selectedReport = kind },
                        label = { Text(kind.title) }
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                AdminReportPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period.label) }
                    )
                }
            }
        }

        if (selectedPeriod == AdminReportPeriod.CUSTOM) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = customStart, onValueChange = { customStart = it }, label = { Text("Start (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = customEnd, onValueChange = { customEnd = it }, label = { Text("End (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Button(
                    onClick = {
                        scope.launch {
                            viewModel.generateReportPdf(selectedReport.title, "Period: $startIso to $endIso", tableData.first, tableData.second, tableData.third)
                                .onSuccess { previewPdf = selectedReport.title to it }
                                .onFailure { viewModel.postBanner(it.localizedMessage ?: "PDF failed") }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_report_pdf_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF Preview")
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            viewModel.generateReportPdf(selectedReport.title, "Period: $startIso to $endIso", tableData.first, tableData.second, tableData.third)
                                .onSuccess { AdminShareHelper.printPdfFile(context, it, selectedReport.title) }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print")
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            viewModel.exportExcelWorkbook(
                                filePrefix = "maxbook_${selectedReport.name.lowercase()}",
                                sheets = listOf(selectedReport.title to (listOf(tableData.first) + tableData.second))
                            ).onSuccess { uri ->
                                AdminShareHelper.shareUri(context, uri, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Export Excel")
                            }.onFailure { viewModel.postBanner(it.localizedMessage ?: "Excel export failed") }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_report_xlsx_button")
                ) {
                    Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Excel (.xlsx)")
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            viewModel.exportCsvTable("maxbook_${selectedReport.name.lowercase()}", tableData.first, tableData.second)
                                .onSuccess { uri -> AdminShareHelper.shareUri(context, uri, "text/csv", "Export CSV") }
                                .onFailure { viewModel.postBanner(it.localizedMessage ?: "CSV export failed") }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CSV")
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, sem.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tableData.third,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        if (tableData.second.isEmpty()) {
            item {
                EmptyConsoleCard(
                    icon = Icons.Filled.Assessment,
                    title = "No records for ${selectedReport.title}",
                    subtitle = "No matching entries found in period $startIso to $endIso."
                )
            }
        } else {
            items(tableData.second) { row ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(row.firstOrNull().orEmpty(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(row.lastOrNull().orEmpty(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        if (row.size > 2) {
                            val details = tableData.first.drop(1).dropLast(1).mapIndexed { i, header ->
                                "$header: ${row.getOrElse(i + 1) { "" }}"
                            }.joinToString(" • ")
                            Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
