package com.nexbook.business.ui.screens.erp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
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
import com.nexbook.business.domain.model.VoucherType
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import kotlinx.serialization.encodeToString
import java.util.UUID

private enum class AutoBiTab(val label: String) {
    BI("Executive BI"),
    INSIGHTS("Insights Q&A"),
    APPROVALS("Approvals"),
    RULES("Workflows")
}

@Composable
fun ErpAutomationBiScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSaveRecord: (String, String, String, String, String, String, String, Permission?) -> Unit,
    onDeleteRecord: (String, String, String) -> Unit
) {
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val cur = company.currencyCode
    var tab by remember { mutableStateOf(AutoBiTab.BI) }

    val rules = remember(state.erpRecords) { decodeErpRecords<WorkflowRuleRecord>(state.erpRecords, ErpRecordKind.WORKFLOW_RULE) }
    val approvals = remember(state.erpRecords) { decodeErpRecords<ApprovalRequestRecord>(state.erpRecords, ErpRecordKind.APPROVAL_REQUEST) }
    val requisitions = remember(state.erpRecords) { decodeErpRecords<PurchaseRequisitionRecord>(state.erpRecords, ErpRecordKind.PURCHASE_REQUISITION) }
    val crmLeads = remember(state.erpRecords) { decodeErpRecords<CrmLeadRecord>(state.erpRecords, ErpRecordKind.CRM_LEAD).map { it.second } }

    val ratios = remember(company, state.accounts, state.journalLines) {
        ErpAnalyticsEngine.computeExecutiveRatios(company, state.accounts, state.journalLines)
    }
    val arAging = remember(state.vouchers) {
        ErpAnalyticsEngine.computeAging(state.vouchers, setOf(VoucherType.SALES_INVOICE))
    }
    val apAging = remember(state.vouchers) {
        ErpAnalyticsEngine.computeAging(state.vouchers, setOf(VoucherType.PURCHASE_INVOICE))
    }
    val reorders = remember(state.items, state.stockMovements) {
        ErpAnalyticsEngine.computeReorderSuggestions(state.items, state.stockMovements)
    }
    val pendingApprovalCount = approvals.count { it.second.status == "PENDING" }

    var query by remember { mutableStateOf("") }
    var lastAnswer by remember { mutableStateOf<LocalInsightAnswer?>(null) }
    var showApprovalDialog by remember { mutableStateOf(false) }
    var showRuleDialog by remember { mutableStateOf(false) }

    if (showApprovalDialog) {
        NewApprovalRequestDialog(
            currencyCode = cur,
            onDismiss = { showApprovalDialog = false },
            onSave = { title, reqType, amountLabel ->
                val id = "apr_${UUID.randomUUID().toString().take(8)}"
                val rec = ApprovalRequestRecord(
                    id = id,
                    requestType = reqType,
                    referenceId = "",
                    title = title,
                    requestedBy = state.session?.displayName.orEmpty(),
                    amountLabel = amountLabel,
                    status = "PENDING",
                    reviewerNote = "",
                    createdDateIso = todayIsoDate()
                )
                onSaveRecord(company.id, ErpRecordKind.APPROVAL_REQUEST, id, rec.title, rec.requestType, "PENDING", erpUiJson.encodeToString(rec), Permission.CREATE_VOUCHER)
                showApprovalDialog = false
            }
        )
    }

    if (showRuleDialog) {
        NewWorkflowRuleDialog(
            onDismiss = { showRuleDialog = false },
            onSave = { name, trigger, condition, action ->
                val id = "wf_${UUID.randomUUID().toString().take(8)}"
                val rule = WorkflowRuleRecord(id, name, trigger, condition, action)
                onSaveRecord(company.id, ErpRecordKind.WORKFLOW_RULE, id, rule.name, rule.triggerEvent, "ACTIVE", erpUiJson.encodeToString(rule), Permission.MANAGE_COMPANY)
                showRuleDialog = false
            }
        )
    }

    Scaffold(
        topBar = { ErpTopBar("Automation & BI", "${company.name} • $cur", onBack) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ScrollableTabRow(selectedTabIndex = tab.ordinal, edgePadding = 12.dp) {
                AutoBiTab.entries.forEach { t ->
                    Tab(
                        selected = tab == t,
                        onClick = { tab = t },
                        text = { Text(t.label) },
                        modifier = Modifier.testTag("erp_autobi_tab_${t.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (tab) {
                    AutoBiTab.BI -> {
                        item {
                            Text("Key Financial Ratios ($cur)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                RatioCard("Working Capital", Money.format(ratios.workingCapital, cur), Modifier.weight(1f))
                                RatioCard("Current Ratio", ratios.currentRatio?.let { "${it}x" } ?: "N/A", Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                RatioCard("Net Profit", Money.format(ratios.netProfit, cur), Modifier.weight(1f))
                                RatioCard("Net Margin", ratios.netMarginPercent?.let { "$it%" } ?: "N/A", Modifier.weight(1f))
                            }
                        }
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
                                    Text("Receivables Aging (Posted Sales)", fontWeight = FontWeight.Bold)
                                    Text("0–30d: ${Money.format(arAging.current0To30, cur)} | 31–60d: ${Money.format(arAging.days31To60, cur)}", style = MaterialTheme.typography.bodySmall)
                                    Text("61–90d: ${Money.format(arAging.days61To90, cur)} | 90+d: ${Money.format(arAging.days90Plus, cur)}", style = MaterialTheme.typography.bodySmall)
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text("Payables Aging (Posted Purchases)", fontWeight = FontWeight.Bold)
                                    Text("0–30d: ${Money.format(apAging.current0To30, cur)} | 31–60d: ${Money.format(apAging.days31To60, cur)}", style = MaterialTheme.typography.bodySmall)
                                    Text("61–90d: ${Money.format(apAging.days61To90, cur)} | 90+d: ${Money.format(apAging.days90Plus, cur)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        item { Text("Inventory Reorder Suggestions (${reorders.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                        if (reorders.isEmpty()) {
                            item { ErpEmptyState("All items healthy", "No active goods are below their reorder threshold.") }
                        } else {
                            items(reorders, key = { it.itemId }) { r ->
                                val draftPrId = "pr_reorder_${r.itemId}"
                                val alreadyQueued = requisitions.any { it.first.id == draftPrId }
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${r.itemName} (${r.sku})", fontWeight = FontWeight.Bold)
                                            Text("On hand: ${r.onHandQty} • Reorder point: ${r.reorderPoint} • Suggested: ${r.suggestedOrderQty}", style = MaterialTheme.typography.bodySmall, color = sem.warning)
                                        }
                                        FilledTonalButton(
                                            enabled = !alreadyQueued,
                                            onClick = {
                                                val itemCost = state.items.firstOrNull { it.id == r.itemId }?.costPrice?.let { Money.parse(it) }
                                                val unitStr = itemCost?.let { Money.scale(it).toPlainString() } ?: "0.00"
                                                val totalStr = itemCost?.let { Money.scale(it.multiply(r.suggestedOrderQty)).toPlainString() } ?: "0.00"
                                                val pr = PurchaseRequisitionRecord(
                                                    id = draftPrId,
                                                    reqNumber = "PR-${r.sku.take(6).uppercase()}",
                                                    itemSummary = r.itemName,
                                                    quantity = r.suggestedOrderQty.stripTrailingZeros().toPlainString(),
                                                    estimatedUnitCost = unitStr,
                                                    estimatedTotal = totalStr,
                                                    currencyCode = cur,
                                                    requestedBy = state.session?.displayName.orEmpty(),
                                                    neededByDateIso = todayIsoDate(),
                                                    department = "Inventory",
                                                    status = "DRAFT",
                                                    notes = "Generated from BI reorder suggestion"
                                                )
                                                onSaveRecord(company.id, ErpRecordKind.PURCHASE_REQUISITION, draftPrId, pr.itemSummary, pr.reqNumber, "DRAFT", erpUiJson.encodeToString(pr), Permission.CREATE_VOUCHER)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(if (alreadyQueued) "PR Ready" else "Create PR")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AutoBiTab.INSIGHTS -> {
                        item {
                            Text("Local Business Insights Q&A", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Answers strictly from authorized local ledger, aging, stock, and CRM records. No external LLM calls or silent posting.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    placeholder = { Text("Ask: cash ratio, aging, reorder, crm...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("erp_insights_input")
                                )
                                FilledIconButton(
                                    onClick = {
                                        if (query.isNotBlank()) {
                                            lastAnswer = ErpAnalyticsEngine.answerLocalQuery(query, company, ratios, arAging, apAging, reorders, crmLeads, pendingApprovalCount)
                                        }
                                    },
                                    modifier = Modifier.size(48.dp).testTag("erp_insights_send")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                listOf("cash ratio", "aging overdue", "low stock", "crm pipeline").forEach { prompt ->
                                    AssistChip(
                                        onClick = {
                                            query = prompt
                                            lastAnswer = ErpAnalyticsEngine.answerLocalQuery(prompt, company, ratios, arAging, apAging, reorders, crmLeads, pendingApprovalCount)
                                        },
                                        label = { Text(prompt) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                        lastAnswer?.let { ans ->
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                        Text("Facts", fontWeight = FontWeight.Bold)
                                        ans.facts.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                                        if (ans.suggestions.isNotEmpty()) {
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                            Text("Suggestions (Review Before Acting)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            ans.suggestions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                        }
                                        Text(ans.scopeNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    AutoBiTab.APPROVALS -> {
                        item {
                            FilledTonalButton(
                                onClick = { showApprovalDialog = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("New Approval Request")
                            }
                        }
                        if (approvals.isEmpty()) {
                            item {
                                ErpEmptyState(
                                    title = "Approval queue is clear",
                                    body = "Submit a voucher, budget, or requisition approval request above."
                                )
                            }
                        } else {
                            items(approvals, key = { it.first.id }) { (env, req) ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(req.title, fontWeight = FontWeight.Bold)
                                                Text("${req.requestType} • ${req.amountLabel} • ${req.createdDateIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            ErpBadgePill(
                                                req.status,
                                                when (req.status) {
                                                    "APPROVED" -> sem.success.copy(alpha = 0.16f)
                                                    "REJECTED" -> MaterialTheme.colorScheme.errorContainer
                                                    else -> sem.warning.copy(alpha = 0.18f)
                                                },
                                                when (req.status) {
                                                    "APPROVED" -> sem.success
                                                    "REJECTED" -> MaterialTheme.colorScheme.onErrorContainer
                                                    else -> sem.warning
                                                }
                                            )
                                        }
                                        if (req.reviewerNote.isNotBlank()) {
                                            Text(req.reviewerNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (req.status == "PENDING") {
                                                FilledTonalButton(
                                                    onClick = {
                                                        val upd = req.copy(status = "APPROVED", reviewerNote = "Approved by ${state.currentUserRole.label} (${todayIsoDate()})")
                                                        onSaveRecord(company.id, ErpRecordKind.APPROVAL_REQUEST, env.id, upd.title, upd.requestType, "APPROVED", erpUiJson.encodeToString(upd), Permission.MANAGE_COMPANY)
                                                        if (req.referenceId.isNotBlank()) {
                                                            requisitions.firstOrNull { it.first.id == req.referenceId }?.let { (prEnv, pr) ->
                                                                val prUpd = pr.copy(status = "APPROVED")
                                                                onSaveRecord(company.id, ErpRecordKind.PURCHASE_REQUISITION, prEnv.id, prUpd.itemSummary, prUpd.reqNumber, "APPROVED", erpUiJson.encodeToString(prUpd), Permission.MANAGE_COMPANY)
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Approve")
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        val upd = req.copy(status = "REJECTED", reviewerNote = "Rejected by ${state.currentUserRole.label} (${todayIsoDate()})")
                                                        onSaveRecord(company.id, ErpRecordKind.APPROVAL_REQUEST, env.id, upd.title, upd.requestType, "REJECTED", erpUiJson.encodeToString(upd), Permission.MANAGE_COMPANY)
                                                        if (req.referenceId.isNotBlank()) {
                                                            requisitions.firstOrNull { it.first.id == req.referenceId }?.let { (prEnv, pr) ->
                                                                val prUpd = pr.copy(status = "REJECTED")
                                                                onSaveRecord(company.id, ErpRecordKind.PURCHASE_REQUISITION, prEnv.id, prUpd.itemSummary, prUpd.reqNumber, "REJECTED", erpUiJson.encodeToString(prUpd), Permission.MANAGE_COMPANY)
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Reject")
                                                }
                                            }
                                            Spacer(Modifier.weight(1f))
                                            IconButton(
                                                onClick = { onDeleteRecord(company.id, env.id, ErpRecordKind.APPROVAL_REQUEST) }
                                            ) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete approval request", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AutoBiTab.RULES -> {
                        item {
                            FilledTonalButton(
                                onClick = { showRuleDialog = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("New Workflow Rule")
                            }
                        }
                        if (rules.isEmpty()) {
                            item { ErpEmptyState("No workflow rules", "Create check rules for low stock, overdue AR, pending approvals, or negotiation deals.") }
                        } else {
                            items(rules, key = { it.first.id }) { (env, rule) ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(rule.name, fontWeight = FontWeight.Bold)
                                                Text("Trigger: ${rule.triggerEvent} • ${rule.conditionSummary}", style = MaterialTheme.typography.bodySmall)
                                                Text("Runs: ${rule.runCount} ${if (rule.lastRunSummary.isNotBlank()) "• ${rule.lastRunSummary}" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Switch(
                                                checked = rule.active,
                                                onCheckedChange = { on ->
                                                    val upd = rule.copy(active = on)
                                                    onSaveRecord(company.id, ErpRecordKind.WORKFLOW_RULE, env.id, upd.name, upd.triggerEvent, if (on) "ACTIVE" else "PAUSED", erpUiJson.encodeToString(upd), Permission.MANAGE_COMPANY)
                                                }
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilledTonalButton(
                                                onClick = {
                                                    val summary = ErpAnalyticsEngine.evaluateWorkflowTrigger(
                                                        triggerEvent = rule.triggerEvent,
                                                        currencyCode = cur,
                                                        totalItems = state.items.size,
                                                        reorders = reorders,
                                                        arAging = arAging,
                                                        pendingApprovals = pendingApprovalCount,
                                                        crmLeads = crmLeads,
                                                        todayIso = todayIsoDate()
                                                    )
                                                    val upd = rule.copy(runCount = rule.runCount + 1, lastRunSummary = summary)
                                                    onSaveRecord(company.id, ErpRecordKind.WORKFLOW_RULE, env.id, upd.name, upd.triggerEvent, if (upd.active) "ACTIVE" else "PAUSED", erpUiJson.encodeToString(upd), Permission.MANAGE_COMPANY)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Run Check Now")
                                            }
                                            Spacer(Modifier.weight(1f))
                                            IconButton(
                                                onClick = { onDeleteRecord(company.id, env.id, ErpRecordKind.WORKFLOW_RULE) }
                                            ) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete workflow rule", tint = MaterialTheme.colorScheme.error)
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
}

@Composable
private fun RatioCard(label: String, value: String, modifier: Modifier = Modifier) {
    val sem = LocalNexbookColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NewApprovalRequestDialog(
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var reqType by remember { mutableStateOf("VOUCHER_REVIEW") }
    var amount by remember { mutableStateOf("") }
    val types = listOf("VOUCHER_REVIEW", "REQUISITION", "BUDGET", "LEAVE", "PAYROLL")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Approval Request") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Request Title") }, singleLine = true)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    types.forEach { t ->
                        FilterChip(
                            selected = reqType == t,
                            onClick = { reqType = t },
                            label = { Text(t.replace('_', ' ')) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount / Summary ($currencyCode)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = { onSave(title.trim(), reqType, amount.trim().ifBlank { "Review" }) }
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun NewWorkflowRuleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val presets = listOf(
        Triple("LOW_STOCK_ALERT", "Item on-hand <= reorder point", "Flag reorder suggestions & log run"),
        Triple("OVERDUE_AR_CHECK", "Posted sales invoices aged 61+ days", "Report overdue receivables summary"),
        Triple("PENDING_APPROVALS_CHECK", "Open approval requests in queue", "Count pending items needing review"),
        Triple("HIGH_VALUE_CRM", "CRM deals currently in Negotiation", "Summarize negotiation pipeline value")
    )
    var selectedIdx by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("Low Stock Alert Check") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Workflow Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rule Name") },
                    singleLine = true
                )
                Text("Check Trigger", style = MaterialTheme.typography.labelMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    presets.forEachIndexed { idx, (trigger, _, _) ->
                        FilterChip(
                            selected = selectedIdx == idx,
                            onClick = {
                                selectedIdx = idx
                                if (name.isBlank() || presets.any { p -> name == defaultRuleName(p.first) }) {
                                    name = defaultRuleName(trigger)
                                }
                            },
                            label = { Text(trigger.replace('_', ' ')) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Text(
                    "Condition: ${presets[selectedIdx].second}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val p = presets[selectedIdx]
                    onSave(name.trim(), p.first, p.second, p.third)
                }
            ) { Text("Create Rule") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun defaultRuleName(trigger: String): String = when (trigger) {
    "OVERDUE_AR_CHECK" -> "Overdue AR (61+d) Check"
    "PENDING_APPROVALS_CHECK" -> "Pending Approvals Watch"
    "HIGH_VALUE_CRM" -> "Negotiation Deals Check"
    else -> "Low Stock Alert Check"
}
