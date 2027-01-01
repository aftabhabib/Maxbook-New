package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.FittedMoneyText
import com.nexbook.business.ui.components.NexbookTabHeader
import com.nexbook.business.ui.i18n.LocalAppStrings
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VouchersScreen(
    state: NexbookUiState,
    onSyncNow: () -> Unit,
    onNewVoucher: (VoucherType) -> Unit,
    onOpenVoucher: (String) -> Unit
) {
    val company = state.activeCompany ?: return
    val cur = company.currencyCode
    val sem = LocalNexbookColors.current

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<VoucherCategory?>(null) }
    var selectedStatus by remember { mutableStateOf<VoucherStatus?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }

    val partiesById = remember(state.parties) { state.parties.associateBy { it.id } }

    val filtered = remember(state.vouchers, query, selectedCategory, selectedStatus, partiesById) {
        state.vouchers.filter { v ->
            val matchCat = selectedCategory == null || v.voucherType.category == selectedCategory
            val matchStatus = selectedStatus == null || v.status == selectedStatus
            val q = query.trim()
            val matchQ = q.isBlank() ||
                v.voucherNumber.contains(q, ignoreCase = true) ||
                v.voucherType.label.contains(q, ignoreCase = true) ||
                v.notes.contains(q, ignoreCase = true) ||
                (partiesById[v.partyId]?.name?.contains(q, ignoreCase = true) == true)
            matchCat && matchStatus && matchQ
        }.sortedWith(compareByDescending<Voucher> { it.dateIso }.thenByDescending { it.createdAtEpochMs })
    }

    val postedTotal = remember(filtered) {
        filtered.filter { it.status == VoucherStatus.POSTED }
            .fold(BigDecimal.ZERO) { acc, v -> acc.add(Money.parse(v.totalAmount)) }
    }

    if (showCreateSheet) {
        ModalBottomSheet(onDismissRequest = { showCreateSheet = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text("Create New Voucher", style = MaterialTheme.typography.titleLarge)
                VoucherCategory.entries.forEach { cat ->
                    val types = VoucherType.entries.filter { it.category == cat }
                    Text(cat.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        types.forEach { vt ->
                            FilledTonalButton(
                                onClick = {
                                    showCreateSheet = false
                                    onNewVoucher(vt)
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("create_voucher_${vt.name}")
                            ) {
                                Text(vt.label)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            if (RolePermissions.hasPermission(state.currentUserRole, Permission.CREATE_VOUCHER)) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateSheet = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = "New Voucher") },
                    text = { Text("New Voucher") },
                    modifier = Modifier.testTag("vouchers_fab")
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().testTag("vouchers_list")
        ) {
            item {
                val vouchersStrings = LocalAppStrings.current
                NexbookTabHeader(
                    title = vouchersStrings.tabVouchers,
                    subtitle = "${filtered.size} record(s) • ${company.name}",
                    syncState = state.syncState,
                    onSyncClick = onSyncNow
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp).fillMaxWidth()
                    ) {
                        Column {
                            Text("Filtered Posted Volume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FittedMoneyText(text = Money.format(postedTotal, cur))
                        }
                        Text("${filtered.count { it.status == VoucherStatus.POSTED }} Posted", style = MaterialTheme.typography.labelLarge, color = sem.success)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search voucher #, party, type, or notes") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vouchers_search_input")
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All Types") }
                    )
                    VoucherCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("All Status") }
                    )
                    VoucherStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = if (selectedStatus == st) null else st },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, sem.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().padding(28.dp)
                        ) {
                            Icon(Icons.Filled.Receipt, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("No matching vouchers", style = MaterialTheme.typography.titleSmall)
                            Text("Adjust your filters or tap + New Voucher.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { v ->
                    VoucherSummaryRowCard(
                        voucher = v,
                        partyName = partiesById[v.partyId]?.name ?: if (v.posTransaction) "Walk-in Customer" else "Internal / Account",
                        currency = cur,
                        onClick = { onOpenVoucher(v.id) }
                    )
                }
            }
        }
    }
}
