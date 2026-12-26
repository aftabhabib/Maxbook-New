package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.CompanyLogoAvatar
import com.nexbook.business.ui.components.FittedMoneyText
import com.nexbook.business.ui.components.NexbookConfirmDeleteDialog
import com.nexbook.business.ui.components.NexbookEmptyState
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import java.math.BigDecimal

@Composable
fun HubPartiesTab(
    state: NexbookUiState,
    globalQuery: String,
    canManage: Boolean,
    onAddParty: () -> Unit,
    onEditParty: (Party) -> Unit,
    onDeleteParty: (Party) -> Unit,
    onOpenPartyDetail: (String) -> Unit,
    onClearSearch: () -> Unit,
    onWhatsAppParty: (Party) -> Unit = {}
) {
    val company = state.activeCompany ?: return
    val sem = LocalNexbookColors.current
    val cur = company.currencyCode
    var typeFilter by remember { mutableStateOf<PartyType?>(null) }
    var includeInactive by remember { mutableStateOf(false) }
    var sortByBalance by remember { mutableStateOf(false) }
    var pageLimit by remember { mutableIntStateOf(25) }
    var confirmDeleteParty by remember { mutableStateOf<Party?>(null) }

    val groupsById = remember(state.partyGroups) { state.partyGroups.associateBy { it.id } }

    val filtered = remember(state.parties, globalQuery, typeFilter, includeInactive, sortByBalance, state.accounts, state.journalLines) {
        val base = state.parties
            .filter { includeInactive || !it.archived }
            .filter { typeFilter == null || it.type == typeFilter || it.type == PartyType.BOTH }
            .filter { p ->
                globalQuery.isBlank() ||
                    p.name.contains(globalQuery, true) ||
                    p.phoneE164.contains(globalQuery, true) ||
                    p.whatsappE164.contains(globalQuery, true) ||
                    p.contactPerson.contains(globalQuery, true) ||
                    p.city.contains(globalQuery, true) ||
                    p.email.contains(globalQuery, true) ||
                    p.taxId.contains(globalQuery, true)
            }
        if (sortByBalance) {
            base.sortedByDescending { ReportCalculator.computePartyBalance(it, state.accounts, state.journalLines).abs() }
        } else {
            base.sortedBy { it.name.lowercase() }
        }
    }
    val visible = remember(filtered, pageLimit) { filtered.take(pageLimit) }

    if (confirmDeleteParty != null) {
        val target = confirmDeleteParty!!
        NexbookConfirmDeleteDialog(
            title = "Delete ${target.name}?",
            message = "Parties with existing vouchers or ledger entries are protected and must be marked Inactive instead.",
            onDismiss = { confirmDeleteParty = null },
            onConfirm = {
                confirmDeleteParty = null
                onDeleteParty(target)
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("hub_parties_list")
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("All") })
                FilterChip(selected = typeFilter == PartyType.CUSTOMER, onClick = { typeFilter = PartyType.CUSTOMER }, label = { Text("Customers") })
                FilterChip(selected = typeFilter == PartyType.SUPPLIER, onClick = { typeFilter = PartyType.SUPPLIER }, label = { Text("Suppliers") })
                FilterChip(selected = includeInactive, onClick = { includeInactive = !includeInactive }, label = { Text("Inactive") })
                FilterChip(selected = sortByBalance, onClick = { sortByBalance = !sortByBalance }, label = { Text(if (sortByBalance) "Sort: Balance" else "Sort: A-Z") })
            }
        }

        if (visible.isEmpty()) {
            item {
                val hasFilter = globalQuery.isNotBlank() || typeFilter != null
                NexbookEmptyState(
                    icon = Icons.Filled.People,
                    title = if (hasFilter) "No Matching Parties" else "No Parties",
                    subtitle = if (hasFilter) "No customers or suppliers match \"$globalQuery\"." else "Add customers and suppliers to manage credit limits, WhatsApp reminders, and ledgers.",
                    actionLabel = if (hasFilter) "Clear Search" else if (canManage) "Add Party" else null,
                    onAction = {
                        if (hasFilter) {
                            typeFilter = null
                            onClearSearch()
                        } else onAddParty()
                    },
                    testTag = "hub_parties_empty"
                )
            }
        } else {
            items(visible, key = { it.id }) { party ->
                val bal = ReportCalculator.computePartyBalance(party, state.accounts, state.journalLines)
                val balColor = when {
                    bal > BigDecimal.ZERO -> sem.success
                    bal < BigDecimal.ZERO -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val groupName = groupsById[party.groupId]?.name.orEmpty()
                Card(
                    onClick = { onOpenPartyDetail(party.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("hub_party_card_${party.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(party.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (party.archived) {
                                        Text("INACTIVE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Text(
                                    listOf(
                                        party.type.label,
                                        groupName,
                                        PhoneNumberHelper.formatForDisplay(party.phoneE164).ifBlank { "No phone" },
                                        party.city
                                    ).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                FittedMoneyText(text = Money.format(bal.abs(), cur), color = balColor)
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
                        }
                        Row(
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(onClick = { onOpenPartyDetail(party.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ledger")
                            }
                            TextButton(
                                onClick = { onWhatsAppParty(party) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("hub_party_whatsapp_${party.id}")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp), tint = sem.success)
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp")
                            }
                            if (canManage) {
                                IconButton(onClick = { onEditParty(party) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit ${party.name}")
                                }
                                IconButton(onClick = { confirmDeleteParty = party }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${party.name}", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
            if (filtered.size > visible.size) {
                item {
                    OutlinedButton(onClick = { pageLimit += 25 }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Load More (${filtered.size - visible.size} remaining)")
                    }
                }
            }
        }
    }
}

@Composable
fun HubItemsTab(
    state: NexbookUiState,
    globalQuery: String,
    canManage: Boolean,
    onAddItem: () -> Unit,
    onEditItem: (Item) -> Unit,
    onDeleteItem: (Item) -> Unit,
    onOpenInventoryModule: () -> Unit,
    onClearSearch: () -> Unit
) {
    val company = state.activeCompany ?: return
    val sem = LocalNexbookColors.current
    val cur = company.currencyCode
    var typeFilter by remember { mutableStateOf<ItemType?>(null) }
    var lowStockOnly by remember { mutableStateOf(false) }
    var includeInactive by remember { mutableStateOf(false) }
    var pageLimit by remember { mutableIntStateOf(25) }
    var confirmDeleteItem by remember { mutableStateOf<Item?>(null) }

    val movesByItem = remember(state.stockMovements) { state.stockMovements.groupBy { it.itemId } }
    val whById = remember(state.warehouses) { state.warehouses.associateBy { it.id } }

    val filtered = remember(state.items, globalQuery, typeFilter, lowStockOnly, includeInactive, movesByItem) {
        state.items
            .filter { includeInactive || !it.archived }
            .filter { typeFilter == null || it.itemType == typeFilter }
            .filter { item ->
                if (!lowStockOnly) true
                else item.itemType == ItemType.GOODS &&
                    ReportCalculator.computeItemQuantity(item, movesByItem[item.id].orEmpty()) <= Money.parseQty(item.reorderPoint)
            }
            .filter { item ->
                globalQuery.isBlank() ||
                    item.name.contains(globalQuery, true) ||
                    item.sku.contains(globalQuery, true) ||
                    item.itemCode.contains(globalQuery, true) ||
                    item.barcode.contains(globalQuery, true) ||
                    item.category.contains(globalQuery, true) ||
                    item.brandName.contains(globalQuery, true)
            }
            .sortedBy { it.name.lowercase() }
    }
    val visible = remember(filtered, pageLimit) { filtered.take(pageLimit) }

    if (confirmDeleteItem != null) {
        val target = confirmDeleteItem!!
        NexbookConfirmDeleteDialog(
            title = "Delete ${target.name}?",
            message = "Items linked to invoices or stock movements are protected and can be marked Inactive instead.",
            onDismiss = { confirmDeleteItem = null },
            onConfirm = {
                confirmDeleteItem = null
                onDeleteItem(target)
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("hub_items_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Stock Valuation", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FittedMoneyText(text = Money.format(state.dashboardMetrics.stockValue, cur), color = MaterialTheme.colorScheme.primary)
                    }
                    FilledTonalButton(onClick = onOpenInventoryModule, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Movements")
                    }
                }
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                FilterChip(selected = typeFilter == null && !lowStockOnly, onClick = { typeFilter = null; lowStockOnly = false }, label = { Text("All") })
                FilterChip(selected = typeFilter == ItemType.GOODS, onClick = { typeFilter = if (typeFilter == ItemType.GOODS) null else ItemType.GOODS }, label = { Text("Goods") })
                FilterChip(selected = typeFilter == ItemType.SERVICE, onClick = { typeFilter = if (typeFilter == ItemType.SERVICE) null else ItemType.SERVICE }, label = { Text("Services") })
                FilterChip(selected = lowStockOnly, onClick = { lowStockOnly = !lowStockOnly }, label = { Text("Low Stock (${state.dashboardMetrics.lowStockCount})") })
                FilterChip(selected = includeInactive, onClick = { includeInactive = !includeInactive }, label = { Text("Inactive") })
            }
        }

        if (visible.isEmpty()) {
            item {
                val hasFilter = globalQuery.isNotBlank() || typeFilter != null || lowStockOnly
                NexbookEmptyState(
                    icon = Icons.Filled.Inventory2,
                    title = if (hasFilter) "No Matching Items" else "No Items",
                    subtitle = if (hasFilter) "No products or services match your search filters." else "Add physical goods or service items with SKU, barcode, pricing, tax, and brand details.",
                    actionLabel = if (hasFilter) "Clear Filters" else if (canManage) "Add Item" else null,
                    onAction = {
                        if (hasFilter) {
                            typeFilter = null
                            lowStockOnly = false
                            onClearSearch()
                        } else onAddItem()
                    },
                    testTag = "hub_items_empty"
                )
            }
        } else {
            items(visible, key = { it.id }) { item ->
                val qty = ReportCalculator.computeItemQuantity(item, movesByItem[item.id].orEmpty())
                val isLow = item.itemType == ItemType.GOODS && qty <= Money.parseQty(item.reorderPoint)
                val whName = whById[item.defaultWarehouseId]?.name.orEmpty()
                Card(
                    onClick = { if (canManage) onEditItem(item) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (isLow) sem.warning else sem.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("hub_item_card_${item.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        CompanyLogoAvatar(item.name, item.imageBase64, size = 44.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                Surface(
                                    color = if (item.itemType == ItemType.SERVICE) sem.infoContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.extraSmall
                                ) {
                                    Text(
                                        text = item.itemType.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.itemType == ItemType.SERVICE) sem.onInfoContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                listOfNotNull(
                                    "SKU: ${item.sku}",
                                    item.category,
                                    item.brandName.takeIf { it.isNotBlank() },
                                    whName.takeIf { it.isNotBlank() && item.itemType == ItemType.GOODS }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Sale ${Money.format(Money.parse(item.salePrice), cur)} • Tax ${item.taxRatePercent}%",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (item.itemType == ItemType.GOODS) {
                                Text(
                                    "${Money.formatQty(qty)} ${item.unit}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLow) sem.warning else sem.success
                                )
                                if (isLow) Text("LOW", style = MaterialTheme.typography.labelSmall, color = sem.warning)
                            }
                            if (canManage) {
                                Row {
                                    IconButton(onClick = { onEditItem(item) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit ${item.name}", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { confirmDeleteItem = item }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${item.name}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (filtered.size > visible.size) {
                item {
                    OutlinedButton(onClick = { pageLimit += 25 }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Load More (${filtered.size - visible.size} remaining)")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubAccountsTab(
    state: NexbookUiState,
    globalQuery: String,
    canManage: Boolean,
    onAddAccount: () -> Unit,
    onEditAccount: (Account) -> Unit,
    onDeleteAccount: (Account) -> Unit,
    onOpenFullAccounts: () -> Unit,
    onClearSearch: () -> Unit
) {
    val company = state.activeCompany ?: return
    val sem = LocalNexbookColors.current
    val cur = company.currencyCode
    var typeFilter by remember { mutableStateOf<AccountType?>(null) }
    var includeInactive by remember { mutableStateOf(false) }
    var confirmDeleteAcc by remember { mutableStateOf<Account?>(null) }
    var ledgerAcc by remember { mutableStateOf<Account?>(null) }

    val accountsById = remember(state.accounts) { state.accounts.associateBy { it.id } }

    val filtered = remember(state.accounts, globalQuery, typeFilter, includeInactive) {
        state.accounts
            .filter { includeInactive || !it.archived }
            .filter { typeFilter == null || it.type == typeFilter }
            .filter { acc ->
                globalQuery.isBlank() ||
                    acc.name.contains(globalQuery, true) ||
                    acc.code.contains(globalQuery, true) ||
                    acc.accountGroup.label.contains(globalQuery, true) ||
                    acc.subType.label.contains(globalQuery, true)
            }
            .sortedBy { it.code }
    }

    if (confirmDeleteAcc != null) {
        val target = confirmDeleteAcc!!
        NexbookConfirmDeleteDialog(
            title = "Delete ${target.code} ${target.name}?",
            message = "Accounts linked to vouchers, ledger entries, or payment modes are protected.",
            onDismiss = { confirmDeleteAcc = null },
            onConfirm = {
                confirmDeleteAcc = null
                onDeleteAccount(target)
            }
        )
    }

    if (ledgerAcc != null) {
        val acc = ledgerAcc!!
        val lines = remember(state.journalLines, acc.id) {
            state.journalLines.filter { it.accountId == acc.id }.sortedByDescending { it.dateIso }
        }
        ModalBottomSheet(onDismissRequest = { ledgerAcc = null }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp)
            ) {
                Text("${acc.code} • ${acc.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${acc.accountGroup.label} • ${acc.type.label} (${acc.subType.label})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (lines.isEmpty()) {
                    Text("No journal postings on this account yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    lines.take(15).forEach { jl ->
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("${jl.dateIso} • ${jl.memo}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text("Dr ${jl.debitAmount} / Cr ${jl.creditAmount}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { ledgerAcc = null; onOpenFullAccounts() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Statements & PDF") }
                    if (canManage) {
                        Button(
                            onClick = { ledgerAcc = null; onEditAccount(acc) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Edit Account") }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("hub_accounts_list")
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("All") })
                AccountType.entries.forEach { t ->
                    FilterChip(selected = typeFilter == t, onClick = { typeFilter = if (typeFilter == t) null else t }, label = { Text(t.label) })
                }
                FilterChip(selected = includeInactive, onClick = { includeInactive = !includeInactive }, label = { Text("Inactive") })
            }
        }

        if (filtered.isEmpty()) {
            item {
                val hasFilter = globalQuery.isNotBlank() || typeFilter != null
                NexbookEmptyState(
                    icon = Icons.Filled.AccountBalance,
                    title = if (hasFilter) "No Matching Accounts" else "No Accounts",
                    subtitle = if (hasFilter) "No accounts match \"$globalQuery\"." else "Create general ledger accounts for double-entry accounting.",
                    actionLabel = if (hasFilter) "Clear Search" else if (canManage) "Add Account" else null,
                    onAction = {
                        if (hasFilter) {
                            typeFilter = null
                            onClearSearch()
                        } else onAddAccount()
                    },
                    testTag = "hub_accounts_empty"
                )
            }
        } else {
            items(filtered, key = { it.id }) { acc ->
                val bal = ReportCalculator.computeAccountBalance(acc, state.journalLines)
                val parentLabel = accountsById[acc.parentAccountId]?.let { "↳ ${it.code} ${it.name}" }.orEmpty()
                Card(
                    onClick = { ledgerAcc = acc },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("hub_account_card_${acc.code}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                            if (parentLabel.isNotBlank()) {
                                Text(parentLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        FittedMoneyText(text = Money.format(bal, cur))
                        if (canManage) {
                            IconButton(onClick = { onEditAccount(acc) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit ${acc.name}", modifier = Modifier.size(18.dp))
                            }
                            if (!acc.systemAccount) {
                                IconButton(onClick = { confirmDeleteAcc = acc }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${acc.name}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
