package com.nexbook.business.ui.screens.erp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import java.math.RoundingMode
import java.util.UUID

private enum class SalesProcureTab(val label: String) {
    CRM("CRM Pipeline"),
    REQUISITIONS("Requisitions"),
    RFQ("RFQ Quotes")
}

@Composable
fun ErpSalesProcurementScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSaveRecord: (String, String, String, String, String, String, String, Permission?) -> Unit,
    onDeleteRecord: (String, String, String) -> Unit
) {
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val cur = company.currencyCode
    var tab by remember { mutableStateOf(SalesProcureTab.CRM) }
    var showAdd by remember { mutableStateOf(false) }

    val leads = remember(state.erpRecords) { decodeErpRecords<CrmLeadRecord>(state.erpRecords, ErpRecordKind.CRM_LEAD) }
    val reqs = remember(state.erpRecords) { decodeErpRecords<PurchaseRequisitionRecord>(state.erpRecords, ErpRecordKind.PURCHASE_REQUISITION) }
    val rfqs = remember(state.erpRecords) { decodeErpRecords<RfqQuoteRecord>(state.erpRecords, ErpRecordKind.RFQ_QUOTE) }
    val queuedApprovalIds = remember(state.erpRecords) {
        state.erpRecords.filter { it.recordKind == ErpRecordKind.APPROVAL_REQUEST }.map { it.id }.toSet()
    }

    val (pipelineTotal, foreignDeals) = remember(leads, cur) {
        ErpAnalyticsEngine.sumSameCurrency(
            leads.map { it.second }.filter { it.stage != CrmStage.WON && it.stage != CrmStage.LOST }
                .map { Money.parse(it.estimatedValue) to it.currencyCode },
            cur
        )
    }
    val weightedTotal = remember(leads, cur) {
        leads.map { it.second }
            .filter { it.stage != CrmStage.WON && it.stage != CrmStage.LOST && it.currencyCode.equals(cur, true) }
            .fold(BigDecimal.ZERO) { s, l ->
                s.add(Money.parse(l.estimatedValue).multiply(BigDecimal(l.probabilityPercent)).divide(BigDecimal(100), 2, RoundingMode.HALF_UP))
            }
    }

    if (showAdd) {
        when (tab) {
            SalesProcureTab.CRM -> AddLeadDialog(cur, onDismiss = { showAdd = false }) { title, contact, value, stage ->
                val id = "crm_${UUID.randomUUID().toString().take(8)}"
                val rec = CrmLeadRecord(id, title, contact, "", "", value, cur, stage, stage.defaultProbabilityPercent)
                onSaveRecord(company.id, ErpRecordKind.CRM_LEAD, id, title, stage.name, stage.name, erpUiJson.encodeToString(rec), Permission.MANAGE_PARTIES)
                showAdd = false
            }
            SalesProcureTab.REQUISITIONS -> AddRequisitionDialog(cur, onDismiss = { showAdd = false }) { itemSummary, qty, unitCost, dept ->
                val id = "pr_${UUID.randomUUID().toString().take(8)}"
                val num = "PR-${(reqs.size + 1).toString().padStart(4, '0')}"
                val total = Money.toCanonical(Money.parseQty(qty).multiply(Money.parse(unitCost)))
                val rec = PurchaseRequisitionRecord(id, num, itemSummary, qty, unitCost, total, cur, state.session?.displayName.orEmpty(), todayIsoDate(), dept, "SUBMITTED")
                onSaveRecord(company.id, ErpRecordKind.PURCHASE_REQUISITION, id, itemSummary, num, "SUBMITTED", erpUiJson.encodeToString(rec), Permission.CREATE_VOUCHER)
                showAdd = false
            }
            SalesProcureTab.RFQ -> AddRfqDialog(cur, onDismiss = { showAdd = false }) { rfqCode, supplier, item, price, leadDays ->
                val id = "rfq_${UUID.randomUUID().toString().take(8)}"
                val rec = RfqQuoteRecord(id, rfqCode.uppercase(), "", supplier, item, price, cur, leadDays)
                onSaveRecord(company.id, ErpRecordKind.RFQ_QUOTE, id, "$supplier • $item", rfqCode.uppercase(), "OPEN", erpUiJson.encodeToString(rec), Permission.CREATE_VOUCHER)
                showAdd = false
            }
        }
    }

    Scaffold(
        topBar = { ErpTopBar("CRM & Procurement", "${company.name} • $cur", onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add") },
                modifier = Modifier.testTag("erp_sales_procure_add_fab")
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab.ordinal) {
                SalesProcureTab.entries.forEach { t ->
                    Tab(
                        selected = tab == t,
                        onClick = { tab = t },
                        text = { Text(t.label) },
                        modifier = Modifier.testTag("erp_sales_tab_${t.name.lowercase()}")
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (tab) {
                    SalesProcureTab.CRM -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Open Pipeline ($cur): ${Money.format(pipelineTotal, cur)}", fontWeight = FontWeight.Bold)
                                    Text("Probability-Weighted: ${Money.format(weightedTotal, cur)}", style = MaterialTheme.typography.bodySmall)
                                    if (foreignDeals > 0) {
                                        Text("$foreignDeals foreign-currency deal(s) excluded from $cur sum.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        if (leads.isEmpty()) {
                            item { ErpEmptyState("No CRM leads yet", "Track prospects, deal values, and stages.", "Add Lead") { showAdd = true } }
                        } else {
                            items(leads, key = { it.first.id }) { (env, lead) ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(lead.title, fontWeight = FontWeight.Bold)
                                                Text("${lead.contactName} • ${Money.format(Money.parse(lead.estimatedValue), lead.currencyCode)} (${lead.probabilityPercent}%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            ErpBadgePill(
                                                lead.stage.label,
                                                when (lead.stage) {
                                                    CrmStage.WON -> sem.success.copy(alpha = 0.16f)
                                                    CrmStage.LOST -> MaterialTheme.colorScheme.errorContainer
                                                    else -> MaterialTheme.colorScheme.primaryContainer
                                                },
                                                when (lead.stage) {
                                                    CrmStage.WON -> sem.success
                                                    CrmStage.LOST -> MaterialTheme.colorScheme.onErrorContainer
                                                    else -> MaterialTheme.colorScheme.primary
                                                }
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            val nextStage = when (lead.stage) {
                                                CrmStage.LEAD -> CrmStage.QUALIFIED
                                                CrmStage.QUALIFIED -> CrmStage.PROPOSAL
                                                CrmStage.PROPOSAL -> CrmStage.NEGOTIATION
                                                CrmStage.NEGOTIATION -> CrmStage.WON
                                                else -> null
                                            }
                                            if (nextStage != null) {
                                                FilledTonalButton(
                                                    onClick = {
                                                        val updated = lead.copy(stage = nextStage, probabilityPercent = nextStage.defaultProbabilityPercent)
                                                        onSaveRecord(company.id, ErpRecordKind.CRM_LEAD, env.id, updated.title, nextStage.name, nextStage.name, erpUiJson.encodeToString(updated), Permission.MANAGE_PARTIES)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) { Text("Move → ${nextStage.label}") }
                                                OutlinedButton(
                                                    onClick = {
                                                        val updated = lead.copy(stage = CrmStage.LOST, probabilityPercent = 0)
                                                        onSaveRecord(company.id, ErpRecordKind.CRM_LEAD, env.id, updated.title, CrmStage.LOST.name, CrmStage.LOST.name, erpUiJson.encodeToString(updated), Permission.MANAGE_PARTIES)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) { Text("Lost") }
                                            }
                                            Spacer(Modifier.weight(1f))
                                            IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete lead")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SalesProcureTab.REQUISITIONS -> {
                        if (reqs.isEmpty()) {
                            item { ErpEmptyState("No purchase requisitions", "Submit internal material requests for approval.", "Add Requisition") { showAdd = true } }
                        } else {
                            items(reqs, key = { it.first.id }) { (env, req) ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${req.reqNumber} • ${req.itemSummary}", fontWeight = FontWeight.Bold)
                                                Text("Qty ${req.quantity} • Est. ${Money.format(Money.parse(req.estimatedTotal), req.currencyCode)} • ${req.department.ifBlank { "General" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                        if (req.status == "SUBMITTED" || req.status == "DRAFT") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                FilledTonalButton(
                                                    onClick = {
                                                        val upd = req.copy(status = "APPROVED")
                                                        onSaveRecord(company.id, ErpRecordKind.PURCHASE_REQUISITION, env.id, upd.itemSummary, upd.reqNumber, "APPROVED", erpUiJson.encodeToString(upd), Permission.CREATE_VOUCHER)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Approve")
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        val upd = req.copy(status = "REJECTED")
                                                        onSaveRecord(company.id, ErpRecordKind.PURCHASE_REQUISITION, env.id, upd.itemSummary, upd.reqNumber, "REJECTED", erpUiJson.encodeToString(upd), Permission.CREATE_VOUCHER)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Reject")
                                                }
                                                Spacer(Modifier.weight(1f))
                                                IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete requisition")
                                                }
                                            }
                                            val aprId = "apr_pr_${env.id}"
                                            val alreadyQueued = aprId in queuedApprovalIds
                                            TextButton(
                                                enabled = !alreadyQueued,
                                                onClick = {
                                                    val apr = ApprovalRequestRecord(
                                                        id = aprId,
                                                        requestType = "REQUISITION",
                                                        referenceId = env.id,
                                                        title = "${req.reqNumber}: ${req.itemSummary}",
                                                        requestedBy = state.session?.displayName.orEmpty(),
                                                        amountLabel = Money.format(Money.parse(req.estimatedTotal), req.currencyCode),
                                                        status = "PENDING",
                                                        reviewerNote = "",
                                                        createdDateIso = todayIsoDate()
                                                    )
                                                    onSaveRecord(company.id, ErpRecordKind.APPROVAL_REQUEST, aprId, apr.title, apr.requestType, "PENDING", erpUiJson.encodeToString(apr), Permission.CREATE_VOUCHER)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text(if (alreadyQueued) "Queued in Approvals" else "Queue in Approvals") }
                                        } else {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete requisition")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SalesProcureTab.RFQ -> {
                        if (rfqs.isEmpty()) {
                            item { ErpEmptyState("No RFQ supplier quotes", "Compare vendor prices and lead times side by side.", "Add Quote") { showAdd = true } }
                        } else {
                            val grouped = rfqs.groupBy { it.second.rfqCode }
                            grouped.forEach { (code, quotes) ->
                                val lowest = quotes.minByOrNull { Money.parse(it.second.quotedPrice) }?.first?.id
                                item(key = "hdr_$code") {
                                    Text("RFQ Group: $code (${quotes.size} quote(s))", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                items(quotes, key = { it.first.id }) { (env, q) ->
                                    val isLowest = env.id == lowest
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(if (q.selected || isLowest) 1.5.dp else 1.dp, if (q.selected) MaterialTheme.colorScheme.primary else if (isLowest) sem.success else sem.cardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Text(q.supplierName, fontWeight = FontWeight.Bold)
                                                        if (isLowest) ErpBadgePill("Lowest", sem.success.copy(alpha = 0.16f), sem.success)
                                                        if (q.selected) ErpBadgePill("Awarded", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                                                    }
                                                    Text("${q.itemSummary} • ${Money.format(Money.parse(q.quotedPrice), q.currencyCode)} • ${q.leadTimeDays}d lead", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                IconButton(onClick = { onDeleteRecord(company.id, env.id, env.recordKind) }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete quote")
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FilledTonalButton(
                                                    onClick = {
                                                        val upd = q.copy(selected = !q.selected)
                                                        val status = if (upd.selected) "AWARDED" else "OPEN"
                                                        onSaveRecord(company.id, ErpRecordKind.RFQ_QUOTE, env.id, "${upd.supplierName} • ${upd.itemSummary}", upd.rfqCode, status, erpUiJson.encodeToString(upd), Permission.CREATE_VOUCHER)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) { Text(if (q.selected) "Unselect Quote" else "Award Quote") }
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
private fun AddLeadDialog(cur: String, onDismiss: () -> Unit, onSave: (String, String, String, CrmStage) -> Unit) {
    var title by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf(CrmStage.LEAD) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New CRM Opportunity ($cur)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Deal Title") }, singleLine = true)
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact / Company") }, singleLine = true)
                OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Estimated Value") }, singleLine = true)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(CrmStage.LEAD, CrmStage.QUALIFIED, CrmStage.PROPOSAL, CrmStage.NEGOTIATION).forEach { s ->
                        FilterChip(
                            selected = stage == s,
                            onClick = { stage = s },
                            label = { Text(s.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = title.isNotBlank() && contact.isNotBlank(), onClick = {
                onSave(title.trim(), contact.trim(), Money.toCanonical(Money.parse(value)), stage)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddRequisitionDialog(cur: String, onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var summary by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("10") }
    var unitCost by remember { mutableStateOf("") }
    var dept by remember { mutableStateOf("Operations") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Purchase Requisition ($cur)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Item / Material Needed") }, singleLine = true)
                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity") }, singleLine = true)
                OutlinedTextField(value = unitCost, onValueChange = { unitCost = it }, label = { Text("Estimated Unit Cost") }, singleLine = true)
                OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(enabled = summary.isNotBlank() && Money.parseQty(qty) > BigDecimal.ZERO, onClick = {
                onSave(summary.trim(), qty.trim(), Money.toCanonical(Money.parse(unitCost)), dept.trim())
            }) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddRfqDialog(cur: String, onDismiss: () -> Unit, onSave: (String, String, String, String, Int) -> Unit) {
    var rfqCode by remember { mutableStateOf("RFQ-01") }
    var supplier by remember { mutableStateOf("") }
    var item by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var leadDays by remember { mutableStateOf("7") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Supplier RFQ Quote ($cur)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = rfqCode, onValueChange = { rfqCode = it }, label = { Text("RFQ Group Code") }, singleLine = true)
                OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text("Supplier Name") }, singleLine = true)
                OutlinedTextField(value = item, onValueChange = { item = it }, label = { Text("Item Summary") }, singleLine = true)
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Quoted Total Price") }, singleLine = true)
                OutlinedTextField(value = leadDays, onValueChange = { leadDays = it }, label = { Text("Lead Time (Days)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(enabled = supplier.isNotBlank() && item.isNotBlank() && Money.parse(price) > BigDecimal.ZERO, onClick = {
                onSave(rfqCode.trim(), supplier.trim(), item.trim(), Money.toCanonical(Money.parse(price)), leadDays.toIntOrNull()?.coerceAtLeast(1) ?: 7)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
