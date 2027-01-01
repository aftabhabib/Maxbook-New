package com.nexbook.business.ui.screens.erp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.erp.*
import com.nexbook.business.domain.model.Money
import com.nexbook.business.domain.model.Permission
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import kotlinx.serialization.encodeToString
import java.math.BigDecimal
import java.time.YearMonth
import java.util.UUID

private enum class FinanceTab(val label: String) {
    BRANCHES("Branches"),
    BUDGETS("Budgets"),
    ASSETS("Assets"),
    LOANS("Loans/FX")
}

@Composable
fun ErpFinanceWorkspaceScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSaveRecord: (String, String, String, String, String, String, String, Permission?) -> Unit,
    onDeleteRecord: (String, String, String) -> Unit
) {
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val cur = company.currencyCode
    var tab by remember { mutableStateOf(FinanceTab.BRANCHES) }
    var showAddDialog by remember { mutableStateOf(false) }

    val branches = remember(state.erpRecords) { decodeErpRecords<BranchRecord>(state.erpRecords, ErpRecordKind.BRANCH) }
    val costCenters = remember(state.erpRecords) { decodeErpRecords<CostCenterRecord>(state.erpRecords, ErpRecordKind.COST_CENTER) }
    val budgets = remember(state.erpRecords) { decodeErpRecords<BudgetRecord>(state.erpRecords, ErpRecordKind.BUDGET) }
    val assets = remember(state.erpRecords) { decodeErpRecords<FixedAssetRecord>(state.erpRecords, ErpRecordKind.FIXED_ASSET) }
    val loans = remember(state.erpRecords) { decodeErpRecords<LoanRecord>(state.erpRecords, ErpRecordKind.LOAN) }
    val fxRates = remember(state.erpRecords) { decodeErpRecords<ExchangeRateRecord>(state.erpRecords, ErpRecordKind.EXCHANGE_RATE) }
    val recurringRules = remember(state.erpRecords) { decodeErpRecords<RecurringRuleRecord>(state.erpRecords, ErpRecordKind.RECURRING_RULE) }

    val budgetRows = remember(budgets, state.accounts, state.journalLines) {
        ErpAnalyticsEngine.computeBudgetVsActual(budgets.map { it.second }, state.accounts, state.journalLines)
    }

    if (showAddDialog) {
        when (tab) {
            FinanceTab.BRANCHES -> AddBranchOrCostCenterDialog(
                branchLimitReached = state.activePlan.maxBranches > 0 && branches.size >= state.activePlan.maxBranches,
                branchLimitLabel = state.activePlan.formatLimit(state.activePlan.maxBranches),
                onDismiss = { showAddDialog = false },
                onAddBranch = { name, code, city ->
                    val id = "br_${UUID.randomUUID().toString().take(8)}"
                    val rec = BranchRecord(id = id, name = name, code = code.uppercase(), city = city)
                    onSaveRecord(company.id, ErpRecordKind.BRANCH, id, name, code.uppercase(), "ACTIVE", erpUiJson.encodeToString(rec), Permission.MANAGE_COMPANY)
                    showAddDialog = false
                },
                onAddCostCenter = { name, code, dept ->
                    val id = "cc_${UUID.randomUUID().toString().take(8)}"
                    val rec = CostCenterRecord(id = id, name = name, code = code.uppercase(), department = dept)
                    onSaveRecord(company.id, ErpRecordKind.COST_CENTER, id, name, code.uppercase(), "ACTIVE", erpUiJson.encodeToString(rec), Permission.MANAGE_ACCOUNTS)
                    showAddDialog = false
                }
            )
            FinanceTab.BUDGETS -> AddBudgetDialog(
                accounts = state.accounts,
                currencyCode = cur,
                onDismiss = { showAddDialog = false },
                onSave = { name, accId, accName, period, startIso, endIso, amount ->
                    val id = "bdg_${UUID.randomUUID().toString().take(8)}"
                    val rec = BudgetRecord(id, name, accId, accName, "", period, startIso, endIso, amount, cur)
                    onSaveRecord(company.id, ErpRecordKind.BUDGET, id, name, period, "ACTIVE", erpUiJson.encodeToString(rec), Permission.MANAGE_ACCOUNTS)
                    showAddDialog = false
                }
            )
            FinanceTab.ASSETS -> AddFixedAssetDialog(
                currencyCode = cur,
                onDismiss = { showAddDialog = false },
                onSave = { code, name, dateIso, cost, salvage, lifeMonths, method ->
                    val id = "ast_${UUID.randomUUID().toString().take(8)}"
                    val rec = FixedAssetRecord(id, code.uppercase(), name, "Equipment", "", dateIso, cost, salvage, lifeMonths, method, "20.00", cur)
                    onSaveRecord(company.id, ErpRecordKind.FIXED_ASSET, id, name, code.uppercase(), "IN_SERVICE", erpUiJson.encodeToString(rec), Permission.MANAGE_ACCOUNTS)
                    showAddDialog = false
                }
            )
            FinanceTab.LOANS -> AddLoanOrFxDialog(
                baseCurrency = cur,
                onDismiss = { showAddDialog = false },
                onAddLoan = { lender, principal, rate, startIso ->
                    val id = "ln_${UUID.randomUUID().toString().take(8)}"
                    val rec = LoanRecord(id, lender, principal, rate, principal, "0.00", startIso, "", cur)
                    onSaveRecord(company.id, ErpRecordKind.LOAN, id, lender, "LOAN", "ACTIVE", erpUiJson.encodeToString(rec), Permission.MANAGE_ACCOUNTS)
                    showAddDialog = false
                },
                onAddFx = { from, to, rate ->
                    val id = "fx_${UUID.randomUUID().toString().take(8)}"
                    val rec = ExchangeRateRecord(id, from.uppercase(), to.uppercase(), rate, todayIsoDate())
                    onSaveRecord(company.id, ErpRecordKind.EXCHANGE_RATE, id, "${from.uppercase()}/${to.uppercase()}", rate, "ACTIVE", erpUiJson.encodeToString(rec), Permission.MANAGE_ACCOUNTS)
                    showAddDialog = false
                },
                onAddRecurring = { title, freq, amount ->
                    val id = "rec_${UUID.randomUUID().toString().take(8)}"
                    val rec = RecurringRuleRecord(id, title, "EXPENSE", freq, amount, cur, todayIsoDate(), "", "ACTIVE")
                    onSaveRecord(company.id, ErpRecordKind.RECURRING_RULE, id, title, freq, "ACTIVE", erpUiJson.encodeToString(rec), Permission.MANAGE_ACCOUNTS)
                    showAddDialog = false
                }
            )
        }
    }

    Scaffold(
        topBar = {
            ErpTopBar(
                title = "Advanced Finance",
                subtitle = "${company.name} • $cur",
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add ${tab.label}") },
                modifier = Modifier.testTag("erp_finance_add_fab")
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ScrollableTabRow(selectedTabIndex = tab.ordinal, edgePadding = 12.dp) {
                FinanceTab.entries.forEach { t ->
                    Tab(
                        selected = tab == t,
                        onClick = { tab = t },
                        text = { Text(t.label) },
                        modifier = Modifier.testTag("erp_finance_tab_${t.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (tab) {
                    FinanceTab.BRANCHES -> {
                        item {
                            Text(
                                "Branches (${branches.size} / ${state.activePlan.formatLimit(state.activePlan.maxBranches)})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (branches.isEmpty()) {
                            item { ErpEmptyState("No branches yet", "Add branch offices or retail locations.", "Add Branch") { showAddDialog = true } }
                        } else {
                            items(branches, key = { it.first.id }) { (env, b) ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${b.code} • ${b.name}", fontWeight = FontWeight.Bold)
                                            Text(b.city.ifBlank { "Location not set" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete branch")
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text("Cost Centers (${costCenters.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        items(costCenters, key = { it.first.id }) { (env, cc) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${cc.code} • ${cc.name}", fontWeight = FontWeight.Bold)
                                        Text(cc.department.ifBlank { "General" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete cost center")
                                    }
                                }
                            }
                        }
                    }

                    FinanceTab.BUDGETS -> {
                        if (budgetRows.isEmpty()) {
                            item { ErpEmptyState("No budgets configured", "Compare planned account limits against live posted ledger actuals.", "Add Budget") { showAddDialog = true } }
                        } else {
                            items(budgetRows, key = { it.budget.id }) { row ->
                                val pct = row.utilizationPercent.toFloat().coerceIn(0f, 100f) / 100f
                                val over = row.variance < BigDecimal.ZERO
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(row.budget.name, fontWeight = FontWeight.Bold)
                                                Text("${row.budget.accountName} • ${row.budget.periodLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            ErpBadgePill(
                                                if (over) "Over" else "${row.utilizationPercent}%",
                                                if (over) MaterialTheme.colorScheme.errorContainer else sem.success.copy(alpha = 0.16f),
                                                if (over) MaterialTheme.colorScheme.onErrorContainer else sem.success
                                            )
                                            IconButton(onClick = { onDeleteRecord(company.id, row.budget.id, ErpRecordKind.BUDGET) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete budget")
                                            }
                                        }
                                        LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Actual: ${Money.format(row.actualAmount, row.budget.currencyCode)}", style = MaterialTheme.typography.labelSmall)
                                            Text("Budget: ${Money.format(row.budgetAmount, row.budget.currencyCode)}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    FinanceTab.ASSETS -> {
                        if (assets.isEmpty()) {
                            item { ErpEmptyState("No fixed assets", "Track equipment cost and calculate straight-line or declining depreciation.", "Add Asset") { showAddDialog = true } }
                        } else {
                            items(assets, key = { it.first.id }) { (env, a) ->
                                val dep = remember(a) { ErpAnalyticsEngine.computeDepreciation(a) }
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${a.assetCode} • ${a.name}", fontWeight = FontWeight.Bold)
                                                Text("${a.method.label} • ${a.usefulLifeMonths} mo • Acquired ${a.purchaseDateIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete asset")
                                            }
                                        }
                                        Text("Cost: ${Money.format(Money.parse(a.purchaseCost), a.currencyCode)} | Monthly Dep: ${Money.format(dep.monthlyDepreciation, a.currencyCode)}", style = MaterialTheme.typography.labelSmall)
                                        Text("Accumulated (${dep.elapsedMonths} mo): ${Money.format(dep.accumulatedDepreciation, a.currencyCode)} | NBV: ${Money.format(dep.netBookValue, a.currencyCode)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    FinanceTab.LOANS -> {
                        item {
                            Text("Exchange Rates (${fxRates.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Explicit manual rates only. Reports never sum mixed currencies without a configured rate.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(fxRates, key = { it.first.id }) { (env, fx) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("1 ${fx.fromCurrency} = ${fx.rate} ${fx.toCurrency}", fontWeight = FontWeight.Bold)
                                        Text("Effective ${fx.effectiveDateIso} • ${fx.sourceNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete FX rate")
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("Loans & Facilities (${loans.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        items(loans, key = { it.first.id }) { (env, ln) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ln.lenderName, fontWeight = FontWeight.Bold)
                                        Text("Principal: ${Money.format(Money.parse(ln.principalAmount), ln.currencyCode)} • APR ${ln.annualInterestRatePercent}%", style = MaterialTheme.typography.bodySmall)
                                        Text("Started ${ln.startDateIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete loan")
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("Recurring Schedules (${recurringRules.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Manual reminders only — never auto-posts vouchers without user confirmation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(recurringRules, key = { it.first.id }) { (env, rr) ->
                            val isActive = rr.status == "ACTIVE"
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rr.title, fontWeight = FontWeight.Bold)
                                        Text("${rr.frequency} • ${Money.format(Money.parse(rr.amount), rr.currencyCode)} • Next ${rr.nextRunDateIso}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Switch(
                                        checked = isActive,
                                        onCheckedChange = { on ->
                                            val newStatus = if (on) "ACTIVE" else "PAUSED"
                                            val upd = rr.copy(status = newStatus)
                                            onSaveRecord(company.id, ErpRecordKind.RECURRING_RULE, env.id, upd.title, upd.frequency, newStatus, erpUiJson.encodeToString(upd), Permission.MANAGE_ACCOUNTS)
                                        }
                                    )
                                    IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete recurring schedule")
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
private fun AddBranchOrCostCenterDialog(
    branchLimitReached: Boolean,
    branchLimitLabel: String,
    onDismiss: () -> Unit,
    onAddBranch: (String, String, String) -> Unit,
    onAddCostCenter: (String, String, String) -> Unit
) {
    var isCostCenter by remember { mutableStateOf(branchLimitReached) }
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var extra by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isCostCenter) "New Cost Center" else "New Branch") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isCostCenter,
                        onClick = { isCostCenter = false },
                        label = { Text("Branch") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = isCostCenter,
                        onClick = { isCostCenter = true },
                        label = { Text("Cost Center") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                if (!isCostCenter && branchLimitReached) {
                    Text(
                        "Branch limit reached ($branchLimitLabel) for your current plan. Upgrade in MAXBOOK CONSOLE or add a Cost Center.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (e.g. BR-01)") }, singleLine = true)
                OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text(if (isCostCenter) "Department" else "City") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && code.isNotBlank() && (isCostCenter || !branchLimitReached),
                onClick = {
                    if (isCostCenter) onAddCostCenter(name.trim(), code.trim(), extra.trim())
                    else onAddBranch(name.trim(), code.trim(), extra.trim())
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddBudgetDialog(
    accounts: List<com.nexbook.business.domain.model.Account>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedAcc by remember { mutableStateOf(accounts.firstOrNull()) }
    var amount by remember { mutableStateOf("") }
    val today = todayIsoDate()
    val month = today.take(7)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Account Budget ($currencyCode)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Budget Name") }, singleLine = true)
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Planned Amount") }, singleLine = true)
                Text("Account: ${selectedAcc?.name ?: "None"}", style = MaterialTheme.typography.labelMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAcc?.id == acc.id,
                            onClick = { selectedAcc = acc },
                            label = { Text(acc.name.take(16)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && selectedAcc != null && Money.parse(amount) > BigDecimal.ZERO,
                onClick = {
                    val acc = selectedAcc ?: return@Button
                    val endIso = runCatching { YearMonth.parse(month).atEndOfMonth().toString() }.getOrDefault("$month-28")
                    onSave(name.trim(), acc.id, acc.name, month, "$month-01", endIso, Money.toCanonical(Money.parse(amount)))
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddFixedAssetDialog(
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Int, DepreciationMethod) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(todayIsoDate()) }
    var cost by remember { mutableStateOf("") }
    var salvage by remember { mutableStateOf("0") }
    var lifeMonths by remember { mutableStateOf("60") }
    var method by remember { mutableStateOf(DepreciationMethod.STRAIGHT_LINE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Fixed Asset ($currencyCode)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Asset Code") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Asset Name") }, singleLine = true)
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Purchase Date (yyyy-MM-dd)") }, singleLine = true)
                OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Purchase Cost") }, singleLine = true)
                OutlinedTextField(value = salvage, onValueChange = { salvage = it }, label = { Text("Salvage Value") }, singleLine = true)
                OutlinedTextField(value = lifeMonths, onValueChange = { lifeMonths = it }, label = { Text("Useful Life (Months)") }, singleLine = true)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    DepreciationMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = code.isNotBlank() && name.isNotBlank() && Money.parse(cost) > BigDecimal.ZERO,
                onClick = {
                    onSave(code.trim(), name.trim(), dateIso.trim(), Money.toCanonical(Money.parse(cost)), Money.toCanonical(Money.parse(salvage)), lifeMonths.toIntOrNull()?.coerceAtLeast(1) ?: 60, method)
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddLoanOrFxDialog(
    baseCurrency: String,
    onDismiss: () -> Unit,
    onAddLoan: (String, String, String, String) -> Unit,
    onAddFx: (String, String, String) -> Unit,
    onAddRecurring: (String, String, String) -> Unit
) {
    var mode by remember { mutableStateOf(0) } // 0 = FX, 1 = Loan, 2 = Recurring
    var field1 by remember { mutableStateOf("USD") }
    var field2 by remember { mutableStateOf(baseCurrency) }
    var field3 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (mode) {
                    0 -> "Add Exchange Rate"
                    1 -> "Add Loan Facility"
                    else -> "Add Recurring Schedule"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(selected = mode == 0, onClick = { mode = 0; field1 = "USD"; field2 = baseCurrency; field3 = "" }, label = { Text("FX Rate") }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(selected = mode == 1, onClick = { mode = 1; field1 = ""; field2 = ""; field3 = "12" }, label = { Text("Loan") }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(selected = mode == 2, onClick = { mode = 2; field1 = ""; field2 = "MONTHLY"; field3 = "" }, label = { Text("Recurring") }, modifier = Modifier.heightIn(min = 48.dp))
                }
                OutlinedTextField(
                    value = field1,
                    onValueChange = { field1 = it },
                    label = {
                        Text(
                            when (mode) {
                                0 -> "From Currency"
                                1 -> "Lender Name"
                                else -> "Schedule Title"
                            }
                        )
                    },
                    singleLine = true
                )
                OutlinedTextField(
                    value = field2,
                    onValueChange = { field2 = it },
                    label = {
                        Text(
                            when (mode) {
                                0 -> "To Currency"
                                1 -> "Principal Amount"
                                else -> "Frequency (WEEKLY/MONTHLY/YEARLY)"
                            }
                        )
                    },
                    singleLine = true
                )
                OutlinedTextField(
                    value = field3,
                    onValueChange = { field3 = it },
                    label = {
                        Text(
                            when (mode) {
                                0 -> "Rate (1 From = X To)"
                                1 -> "Annual Rate %"
                                else -> "Amount ($baseCurrency)"
                            }
                        )
                    },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                enabled = field1.isNotBlank() && field2.isNotBlank() && field3.isNotBlank(),
                onClick = {
                    when (mode) {
                        0 -> onAddFx(field1.trim(), field2.trim(), field3.trim())
                        1 -> onAddLoan(field1.trim(), Money.toCanonical(Money.parse(field2)), field3.trim(), todayIsoDate())
                        else -> onAddRecurring(field1.trim(), field2.trim().uppercase().ifBlank { "MONTHLY" }, Money.toCanonical(Money.parse(field3)))
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
