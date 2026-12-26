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
import java.util.UUID

private enum class OpsTab(val label: String) {
    BOM("BOM & MRP"),
    PROJECTS("Projects"),
    HR("HR & Payroll")
}

@Composable
fun ErpOperationsScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSaveRecord: (String, String, String, String, String, String, String, Permission?) -> Unit,
    onDeleteRecord: (String, String, String) -> Unit
) {
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val cur = company.currencyCode
    var tab by remember { mutableStateOf(OpsTab.BOM) }
    var showAdd by remember { mutableStateOf(false) }

    val boms = remember(state.erpRecords) { decodeErpRecords<BomRecord>(state.erpRecords, ErpRecordKind.BOM) }
    val orders = remember(state.erpRecords) { decodeErpRecords<ProductionOrderRecord>(state.erpRecords, ErpRecordKind.PRODUCTION_ORDER) }
    val requisitions = remember(state.erpRecords) { decodeErpRecords<PurchaseRequisitionRecord>(state.erpRecords, ErpRecordKind.PURCHASE_REQUISITION) }
    val projects = remember(state.erpRecords) { decodeErpRecords<ProjectRecord>(state.erpRecords, ErpRecordKind.PROJECT) }
    val timesheets = remember(state.erpRecords) { decodeErpRecords<TimesheetRecord>(state.erpRecords, ErpRecordKind.TIMESHEET) }
    val employees = remember(state.erpRecords) { decodeErpRecords<EmployeeRecord>(state.erpRecords, ErpRecordKind.EMPLOYEE) }
    val leaveRequests = remember(state.erpRecords) { decodeErpRecords<LeaveRequestRecord>(state.erpRecords, ErpRecordKind.LEAVE_REQUEST) }
    val payrollRuns = remember(state.erpRecords) { decodeErpRecords<PayrollRunRecord>(state.erpRecords, ErpRecordKind.PAYROLL_RUN) }
    var showTimesheetDialog by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    if (showAdd) {
        when (tab) {
            OpsTab.BOM -> AddBomDialog(
                items = state.items,
                onDismiss = { showAdd = false },
                onSave = { code, finishedName, compName, compId, qtyPerUnit ->
                    val id = "bom_${UUID.randomUUID().toString().take(8)}"
                    val rec = BomRecord(
                        id = id,
                        code = code.uppercase(),
                        finishedItemName = finishedName,
                        outputQty = "1.000",
                        components = listOf(BomComponent(compId, compName, qtyPerUnit))
                    )
                    onSaveRecord(company.id, ErpRecordKind.BOM, id, finishedName, code.uppercase(), "ACTIVE", erpUiJson.encodeToString(rec), Permission.MANAGE_INVENTORY)
                    showAdd = false
                }
            )
            OpsTab.PROJECTS -> AddProjectDialog(cur, onDismiss = { showAdd = false }) { code, name, client, budget, cost ->
                val id = "prj_${UUID.randomUUID().toString().take(8)}"
                val rec = ProjectRecord(id, code.uppercase(), name, client, budget, "0.00", cost, cur, todayIsoDate())
                onSaveRecord(company.id, ErpRecordKind.PROJECT, id, name, code.uppercase(), "ACTIVE", erpUiJson.encodeToString(rec), Permission.CREATE_VOUCHER)
                showAdd = false
            }
            OpsTab.HR -> AddEmployeeDialog(cur, onDismiss = { showAdd = false }) { code, name, role, salary ->
                val id = "emp_${UUID.randomUUID().toString().take(8)}"
                val rec = EmployeeRecord(id, code.uppercase(), name, role, "General", "", salary, cur, todayIsoDate())
                onSaveRecord(company.id, ErpRecordKind.EMPLOYEE, id, name, code.uppercase(), "ACTIVE", erpUiJson.encodeToString(rec), Permission.MANAGE_USERS)
                showAdd = false
            }
        }
    }
    if (showTimesheetDialog) {
        AddTimesheetDialog(
            projects = projects.map { it.second },
            onDismiss = { showTimesheetDialog = false },
            onSave = { projectId, projectName, worker, hours, rate, billable ->
                val id = "ts_${UUID.randomUUID().toString().take(8)}"
                val rec = TimesheetRecord(id, projectId, projectName, worker, todayIsoDate(), hours, rate, billable)
                onSaveRecord(company.id, ErpRecordKind.TIMESHEET, id, "$worker — $projectName", "${hours}h", if (billable) "BILLABLE" else "NON_BILLABLE", erpUiJson.encodeToString(rec), Permission.CREATE_VOUCHER)
                showTimesheetDialog = false
            }
        )
    }
    if (showLeaveDialog) {
        AddLeaveDialog(
            employees = employees.map { it.second },
            onDismiss = { showLeaveDialog = false },
            onSave = { empId, empName, leaveType, days, reason ->
                val id = "lv_${UUID.randomUUID().toString().take(8)}"
                val today = todayIsoDate()
                val rec = LeaveRequestRecord(id, empId, empName, leaveType, today, today, days, "PENDING", reason)
                onSaveRecord(company.id, ErpRecordKind.LEAVE_REQUEST, id, "$empName ($leaveType)", "${days}d", "PENDING", erpUiJson.encodeToString(rec), Permission.MANAGE_USERS)
                showLeaveDialog = false
            }
        )
    }

    Scaffold(
        topBar = { ErpTopBar("Operations & People", "${company.name} • $cur", onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add") },
                modifier = Modifier.testTag("erp_ops_add_fab")
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab.ordinal) {
                OpsTab.entries.forEach { t ->
                    Tab(
                        selected = tab == t,
                        onClick = { tab = t },
                        text = { Text(t.label) },
                        modifier = Modifier.testTag("erp_ops_tab_${t.name.lowercase()}")
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (tab) {
                    OpsTab.BOM -> {
                        if (boms.isEmpty()) {
                            item { ErpEmptyState("No Bills of Materials", "Define component recipes and check live stock shortfalls.", "Add BOM") { showAdd = true } }
                        } else {
                            items(boms, key = { it.first.id }) { (env, bom) ->
                                val mrp = remember(bom, state.items, state.stockMovements) {
                                    ErpAnalyticsEngine.computeMrpShortfalls(bom, BigDecimal(10), state.items, state.stockMovements)
                                }
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${bom.code} • ${bom.finishedItemName}", fontWeight = FontWeight.Bold)
                                                Text("Outputs ${bom.outputQty} unit(s) • ${bom.components.size} component(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete BOM")
                                            }
                                        }
                                        mrp.forEach { row ->
                                            val short = row.shortfallQty > BigDecimal.ZERO
                                            val prId = "pr_mrp_${bom.id}_${row.componentName.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(20)}"
                                            val prExists = requisitions.any { it.first.id == prId }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    "For 10 units → ${row.componentName}: need ${row.requiredQty}, on hand ${row.onHandQty}" +
                                                        if (short) " (SHORT ${row.shortfallQty})" else " (OK)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (short) MaterialTheme.colorScheme.error else sem.success,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (short) {
                                                    TextButton(
                                                        enabled = !prExists,
                                                        onClick = {
                                                            val pr = PurchaseRequisitionRecord(
                                                                id = prId,
                                                                reqNumber = "PR-MRP-${bom.code.take(6).uppercase()}",
                                                                itemSummary = "${row.componentName} (for ${bom.finishedItemName})",
                                                                quantity = row.shortfallQty.stripTrailingZeros().toPlainString(),
                                                                currencyCode = cur,
                                                                requestedBy = state.session?.displayName.orEmpty(),
                                                                neededByDateIso = todayIsoDate(),
                                                                department = "Production",
                                                                status = "DRAFT",
                                                                notes = "MRP shortfall for 10 units of ${bom.finishedItemName}"
                                                            )
                                                            onSaveRecord(company.id, ErpRecordKind.PURCHASE_REQUISITION, prId, pr.itemSummary, pr.reqNumber, "DRAFT", erpUiJson.encodeToString(pr), Permission.CREATE_VOUCHER)
                                                        },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) {
                                                        Text(if (prExists) "PR Ready" else "Draft PR")
                                                    }
                                                }
                                            }
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                val oid = "wo_${UUID.randomUUID().toString().take(8)}"
                                                val num = "WO-${(orders.size + 1).toString().padStart(4, '0')}"
                                                val wo = ProductionOrderRecord(oid, num, bom.id, bom.finishedItemName, "10.000", "0.000", todayIsoDate())
                                                onSaveRecord(company.id, ErpRecordKind.PRODUCTION_ORDER, oid, "$num • ${bom.finishedItemName}", num, "PLANNED", erpUiJson.encodeToString(wo), Permission.MANAGE_INVENTORY)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Create 10-Unit Production Order") }
                                    }
                                }
                            }
                        }
                        if (orders.isNotEmpty()) {
                            item { Text("Production Orders (${orders.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                            items(orders, key = { it.first.id }) { (env, wo) ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${wo.orderNumber} • ${wo.finishedItemName}", fontWeight = FontWeight.Bold)
                                                Text("Planned ${wo.plannedQty} • Completed ${wo.completedQty} • Started ${wo.startDateIso}", style = MaterialTheme.typography.bodySmall)
                                            }
                                            ErpBadgePill(
                                                wo.status,
                                                when (wo.status) {
                                                    "COMPLETED" -> sem.success.copy(alpha = 0.16f)
                                                    "CANCELLED" -> MaterialTheme.colorScheme.errorContainer
                                                    else -> MaterialTheme.colorScheme.primaryContainer
                                                },
                                                when (wo.status) {
                                                    "COMPLETED" -> sem.success
                                                    "CANCELLED" -> MaterialTheme.colorScheme.onErrorContainer
                                                    else -> MaterialTheme.colorScheme.primary
                                                }
                                            )
                                            IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete production order")
                                            }
                                        }
                                        if (wo.status == "PLANNED" || wo.status == "IN_PROGRESS") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (wo.status == "PLANNED") {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            val upd = wo.copy(status = "IN_PROGRESS")
                                                            onSaveRecord(company.id, ErpRecordKind.PRODUCTION_ORDER, env.id, "${upd.orderNumber} • ${upd.finishedItemName}", upd.orderNumber, "IN_PROGRESS", erpUiJson.encodeToString(upd), Permission.MANAGE_INVENTORY)
                                                        },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) { Text("Start") }
                                                }
                                                FilledTonalButton(
                                                    onClick = {
                                                        val upd = wo.copy(status = "COMPLETED", completedQty = wo.plannedQty)
                                                        onSaveRecord(company.id, ErpRecordKind.PRODUCTION_ORDER, env.id, "${upd.orderNumber} • ${upd.finishedItemName}", upd.orderNumber, "COMPLETED", erpUiJson.encodeToString(upd), Permission.MANAGE_INVENTORY)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) { Text("Complete") }
                                                OutlinedButton(
                                                    onClick = {
                                                        val upd = wo.copy(status = "CANCELLED")
                                                        onSaveRecord(company.id, ErpRecordKind.PRODUCTION_ORDER, env.id, "${upd.orderNumber} • ${upd.finishedItemName}", upd.orderNumber, "CANCELLED", erpUiJson.encodeToString(upd), Permission.MANAGE_INVENTORY)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) { Text("Cancel") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OpsTab.PROJECTS -> {
                        if (projects.isEmpty()) {
                            item { ErpEmptyState("No projects yet", "Track budgets, actual costs, and project margins.", "Add Project") { showAdd = true } }
                        } else {
                            items(projects, key = { it.first.id }) { (env, p) ->
                                val margin = Money.scale(Money.parse(p.budgetAmount).subtract(Money.parse(p.costAmount)))
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${p.code} • ${p.name}", fontWeight = FontWeight.Bold)
                                                Text("Client: ${p.clientName.ifBlank { "Internal" }} • Status: ${p.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete project")
                                            }
                                        }
                                        Text(
                                            "Budget: ${Money.format(Money.parse(p.budgetAmount), p.currencyCode)} | Cost: ${Money.format(Money.parse(p.costAmount), p.currencyCode)} | Remaining: ${Money.format(margin, p.currencyCode)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (margin >= BigDecimal.ZERO) sem.success else MaterialTheme.colorScheme.error
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("ACTIVE", "ON_HOLD", "COMPLETED").forEach { statusOpt ->
                                                FilterChip(
                                                    selected = p.status == statusOpt,
                                                    onClick = {
                                                        if (p.status != statusOpt) {
                                                            val upd = p.copy(status = statusOpt)
                                                            onSaveRecord(company.id, ErpRecordKind.PROJECT, env.id, upd.name, upd.code, statusOpt, erpUiJson.encodeToString(upd), Permission.CREATE_VOUCHER)
                                                        }
                                                    },
                                                    label = { Text(statusOpt.replace('_', ' ')) },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                val totalHours = timesheets.fold(BigDecimal.ZERO) { s, t -> s.add(Money.parse(t.second.hours)) }
                                Text("Timesheets (${timesheets.size} • ${totalHours.stripTrailingZeros().toPlainString()}h)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                FilledTonalButton(onClick = { showTimesheetDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Log Hours")
                                }
                            }
                        }
                        items(timesheets, key = { it.first.id }) { (env, ts) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${ts.workerName} • ${ts.projectName}", fontWeight = FontWeight.Bold)
                                        Text("${ts.hours}h @ ${Money.format(Money.parse(ts.hourlyRate), cur)}/h • ${ts.dateIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    ErpBadgePill(
                                        if (ts.billable) "BILLABLE" else "INTERNAL",
                                        if (ts.billable) sem.success.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                        if (ts.billable) sem.success else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete timesheet")
                                    }
                                }
                            }
                        }
                    }

                    OpsTab.HR -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val activeEmp = employees.map { it.second }.filter { it.active }
                                    val (gross, foreignEmp) = ErpAnalyticsEngine.sumSameCurrency(
                                        activeEmp.map { Money.parse(it.baseSalaryMonthly) to it.currencyCode },
                                        cur
                                    )
                                    Text("Active Staff: ${activeEmp.size} • Monthly Base ($cur): ${Money.format(gross, cur)}", fontWeight = FontWeight.Bold)
                                    Text(
                                        "Payroll worksheets are manual calculation drafts only — verify local tax and labor rules externally before disbursing.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (foreignEmp > 0) {
                                        Text("$foreignEmp employee(s) excluded due to different currency.", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (activeEmp.isNotEmpty()) {
                                        Button(
                                            onClick = {
                                                val period = todayIsoDate().take(7)
                                                val pid = "pay_${UUID.randomUUID().toString().take(8)}"
                                                val run = PayrollRunRecord(pid, period, activeEmp.size, Money.toCanonical(gross), "0.00", Money.toCanonical(gross), cur)
                                                onSaveRecord(company.id, ErpRecordKind.PAYROLL_RUN, pid, "Payroll $period", period, "DRAFT", erpUiJson.encodeToString(run), Permission.MANAGE_USERS)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Generate Draft Payroll Run") }
                                    }
                                }
                            }
                        }
                        if (employees.isEmpty()) {
                            item { ErpEmptyState("No employees added", "Add staff profiles for leave and payroll worksheets.", "Add Employee") { showAdd = true } }
                        } else {
                            items(employees, key = { it.first.id }) { (env, e) ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${e.code} • ${e.fullName}", fontWeight = FontWeight.Bold)
                                            Text("${e.designation.ifBlank { "Staff" }} • ${Money.format(Money.parse(e.baseSalaryMonthly), e.currencyCode)}/mo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete employee")
                                        }
                                    }
                                }
                            }
                        }
                        if (payrollRuns.isNotEmpty()) {
                            item { Text("Payroll Worksheets (${payrollRuns.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                            items(payrollRuns, key = { it.first.id }) { (env, run) ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Run ${run.periodLabel} (${run.employeeCount} staff)", fontWeight = FontWeight.Bold)
                                                Text("Net Worksheet: ${Money.format(Money.parse(run.netTotal), run.currencyCode)}", style = MaterialTheme.typography.bodySmall)
                                            }
                                            ErpBadgePill(
                                                run.status,
                                                if (run.status == "PAID") sem.success.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                                                if (run.status == "PAID") sem.success else MaterialTheme.colorScheme.primary
                                            )
                                            IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete payroll worksheet")
                                            }
                                        }
                                        if (run.status == "DRAFT" || run.status == "APPROVED") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (run.status == "DRAFT") {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            val upd = run.copy(status = "APPROVED")
                                                            onSaveRecord(company.id, ErpRecordKind.PAYROLL_RUN, env.id, "Payroll ${upd.periodLabel}", upd.periodLabel, "APPROVED", erpUiJson.encodeToString(upd), Permission.MANAGE_USERS)
                                                        },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) { Text("Approve") }
                                                }
                                                FilledTonalButton(
                                                    onClick = {
                                                        val upd = run.copy(status = "PAID")
                                                        onSaveRecord(company.id, ErpRecordKind.PAYROLL_RUN, env.id, "Payroll ${upd.periodLabel}", upd.periodLabel, "PAID", erpUiJson.encodeToString(upd), Permission.MANAGE_USERS)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) { Text("Mark Disbursed") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Leave Requests (${leaveRequests.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                FilledTonalButton(onClick = { showLeaveDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Add Leave")
                                }
                            }
                        }
                        items(leaveRequests, key = { it.first.id }) { (env, lv) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${lv.employeeName} • ${lv.leaveType}", fontWeight = FontWeight.Bold)
                                            Text("${lv.days} day(s) • ${lv.startDateIso}${if (lv.reason.isNotBlank()) " • ${lv.reason}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        ErpBadgePill(
                                            lv.status,
                                            when (lv.status) {
                                                "APPROVED" -> sem.success.copy(alpha = 0.16f)
                                                "REJECTED" -> MaterialTheme.colorScheme.errorContainer
                                                else -> sem.warning.copy(alpha = 0.18f)
                                            },
                                            when (lv.status) {
                                                "APPROVED" -> sem.success
                                                "REJECTED" -> MaterialTheme.colorScheme.onErrorContainer
                                                else -> sem.warning
                                            }
                                        )
                                        IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete leave request")
                                        }
                                    }
                                    if (lv.status == "PENDING") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilledTonalButton(
                                                onClick = {
                                                    val upd = lv.copy(status = "APPROVED")
                                                    onSaveRecord(company.id, ErpRecordKind.LEAVE_REQUEST, env.id, "${upd.employeeName} (${upd.leaveType})", "${upd.days}d", "APPROVED", erpUiJson.encodeToString(upd), Permission.MANAGE_USERS)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("Approve") }
                                            OutlinedButton(
                                                onClick = {
                                                    val upd = lv.copy(status = "REJECTED")
                                                    onSaveRecord(company.id, ErpRecordKind.LEAVE_REQUEST, env.id, "${upd.employeeName} (${upd.leaveType})", "${upd.days}d", "REJECTED", erpUiJson.encodeToString(upd), Permission.MANAGE_USERS)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("Reject") }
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
private fun AddBomDialog(
    items: List<com.nexbook.business.domain.model.Item>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var code by remember { mutableStateOf("BOM-01") }
    var finished by remember { mutableStateOf("") }
    var selectedComp by remember { mutableStateOf(items.firstOrNull()) }
    var compNameManual by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("2") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Bill of Materials") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("BOM Code") }, singleLine = true)
                OutlinedTextField(value = finished, onValueChange = { finished = it }, label = { Text("Finished Product Name") }, singleLine = true)
                OutlinedTextField(value = compNameManual, onValueChange = { compNameManual = it }, label = { Text("Component Name (or pick below)") }, singleLine = true)
                if (items.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        items.forEach { it ->
                            FilterChip(
                                selected = selectedComp?.id == it.id,
                                onClick = { selectedComp = it; compNameManual = it.name },
                                label = { Text(it.name.take(14)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Component Qty per Unit") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(enabled = finished.isNotBlank() && (compNameManual.isNotBlank() || selectedComp != null), onClick = {
                val cName = compNameManual.ifBlank { selectedComp?.name.orEmpty() }
                onSave(code.trim(), finished.trim(), cName.trim(), selectedComp?.id.orEmpty(), qty.trim())
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddProjectDialog(cur: String, onDismiss: () -> Unit, onSave: (String, String, String, String, String) -> Unit) {
    var code by remember { mutableStateOf("PRJ-01") }
    var name by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Project ($cur)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project Name") }, singleLine = true)
                OutlinedTextField(value = client, onValueChange = { client = it }, label = { Text("Client") }, singleLine = true)
                OutlinedTextField(value = budget, onValueChange = { budget = it }, label = { Text("Budget") }, singleLine = true)
                OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Cost To Date") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = {
                onSave(code.trim(), name.trim(), client.trim(), Money.toCanonical(Money.parse(budget)), Money.toCanonical(Money.parse(cost)))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddEmployeeDialog(cur: String, onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var code by remember { mutableStateOf("EMP-01") }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var salary by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Employee ($cur)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Employee Code") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Designation") }, singleLine = true)
                OutlinedTextField(value = salary, onValueChange = { salary = it }, label = { Text("Monthly Base Salary") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = {
                onSave(code.trim(), name.trim(), role.trim(), Money.toCanonical(Money.parse(salary)))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddTimesheetDialog(
    projects: List<ProjectRecord>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Boolean) -> Unit
) {
    var selectedProject by remember { mutableStateOf(projects.firstOrNull()) }
    var projectName by remember { mutableStateOf(selectedProject?.name ?: "") }
    var worker by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("8") }
    var rate by remember { mutableStateOf("0") }
    var billable by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Timesheet Hours") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (projects.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        projects.forEach { pr ->
                            FilterChip(
                                selected = selectedProject?.id == pr.id,
                                onClick = { selectedProject = pr; projectName = pr.name },
                                label = { Text(pr.code.ifBlank { pr.name }) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(value = projectName, onValueChange = { projectName = it }, label = { Text("Project Name") }, singleLine = true)
                OutlinedTextField(value = worker, onValueChange = { worker = it }, label = { Text("Team Member") }, singleLine = true)
                OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Hours") }, singleLine = true)
                OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Hourly Rate") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = billable, onCheckedChange = { billable = it })
                    Text("Billable hours")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = projectName.isNotBlank() && worker.isNotBlank() && Money.parse(hours) > BigDecimal.ZERO,
                onClick = {
                    onSave(
                        selectedProject?.id.orEmpty(),
                        projectName.trim(),
                        worker.trim(),
                        hours.trim(),
                        Money.toCanonical(Money.parse(rate)),
                        billable
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddLeaveDialog(
    employees: List<EmployeeRecord>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, String) -> Unit
) {
    var selectedEmp by remember { mutableStateOf(employees.firstOrNull()) }
    var empName by remember { mutableStateOf(selectedEmp?.fullName ?: "") }
    var leaveType by remember { mutableStateOf("Annual") }
    var days by remember { mutableStateOf("1") }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Leave Request") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (employees.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        employees.forEach { e ->
                            FilterChip(
                                selected = selectedEmp?.id == e.id,
                                onClick = { selectedEmp = e; empName = e.fullName },
                                label = { Text(e.fullName.substringBefore(' ')) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(value = empName, onValueChange = { empName = it }, label = { Text("Employee Name") }, singleLine = true)
                OutlinedTextField(value = leaveType, onValueChange = { leaveType = it }, label = { Text("Leave Type (Annual/Sick/Casual)") }, singleLine = true)
                OutlinedTextField(value = days, onValueChange = { days = it }, label = { Text("Days") }, singleLine = true)
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason (Optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = empName.isNotBlank() && (days.toIntOrNull() ?: 0) > 0,
                onClick = {
                    onSave(
                        selectedEmp?.id.orEmpty(),
                        empName.trim(),
                        leaveType.trim().ifBlank { "Annual" },
                        days.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                        reason.trim()
                    )
                }
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
