package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.NexbookConfirmDeleteDialog
import com.nexbook.business.ui.components.NexbookEmptyState
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors

data class MasterDisplayRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val usageCount: Int,
    val active: Boolean,
    val details: List<Pair<String, String>>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HubMastersTab(
    state: NexbookUiState,
    globalQuery: String,
    selectedSection: MasterSection,
    onSelectSection: (MasterSection) -> Unit,
    onAddForSection: (MasterSection) -> Unit,
    onEditMaster: (MasterSection, String) -> Unit,
    onDeleteMaster: (MasterSection, String) -> Unit,
    onToggleActiveMaster: (MasterSection, String, Boolean) -> Unit,
    onClearSearch: () -> Unit
) {
    val sem = LocalNexbookColors.current
    val cur = state.activeCompany?.currencyCode ?: "PKR"
    var statusFilter by remember { mutableStateOf<Boolean?>(null) } // null=All, true=Active, false=Inactive
    var inspectRow by remember { mutableStateOf<MasterDisplayRow?>(null) }
    var deleteRow by remember { mutableStateOf<MasterDisplayRow?>(null) }

    val canManageParties = RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_PARTIES)
    val canManageInventory = RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_INVENTORY)
    val canManageAccounts = RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_ACCOUNTS)

    val canEditSection = when (selectedSection) {
        MasterSection.PARTY_GROUPS, MasterSection.REGIONAL_LOCATIONS -> canManageParties
        MasterSection.PAYMENT_MODES, MasterSection.VOUCHER_SERIES -> canManageAccounts
        else -> canManageInventory
    }

    fun sectionCount(section: MasterSection): Int = when (section) {
        MasterSection.PARTY_GROUPS -> state.partyGroups.size
        MasterSection.ITEM_CATEGORIES -> state.itemCategories.size
        MasterSection.UNITS -> state.units.size
        MasterSection.BRANDS -> state.brands.size
        MasterSection.TAX_RATES -> state.taxRates.size
        MasterSection.PRICE_LISTS -> state.priceLists.size
        MasterSection.WAREHOUSES -> state.warehouses.size
        MasterSection.PAYMENT_MODES -> state.paymentModes.size
        MasterSection.VOUCHER_SERIES -> state.voucherSeries.size
        MasterSection.REGIONAL_LOCATIONS -> state.regionalLocations.size
    }

    val rows: List<MasterDisplayRow> = remember(
        selectedSection, state, globalQuery, statusFilter, cur
    ) {
        val raw = when (selectedSection) {
            MasterSection.PARTY_GROUPS -> state.partyGroups.map { g ->
                val refs = state.parties.count { it.groupId == g.id }
                MasterDisplayRow(
                    id = g.id,
                    title = g.name,
                    subtitle = g.description.ifBlank { "Credit: ${Money.format(Money.parse(g.defaultCreditLimit), cur)} • Disc: ${g.defaultDiscountPercent}%" },
                    badge = "${g.defaultDiscountPercent}% Disc",
                    usageCount = refs,
                    active = g.active,
                    details = listOf(
                        "Group Name" to g.name,
                        "Default Discount" to "${g.defaultDiscountPercent}%",
                        "Default Credit Limit" to Money.format(Money.parse(g.defaultCreditLimit), cur),
                        "Description" to g.description,
                        "Status" to if (g.active) "Active" else "Inactive"
                    )
                )
            }
            MasterSection.ITEM_CATEGORIES -> state.itemCategories.map { c ->
                val refs = state.items.count { it.category.equals(c.name, true) || it.subcategory.equals(c.name, true) }
                MasterDisplayRow(
                    id = c.id,
                    title = c.name,
                    subtitle = if (c.parentCategoryName.isNotBlank()) "Subcategory of ${c.parentCategoryName}" else c.description.ifBlank { "Top-level category" },
                    badge = if (c.parentCategoryId.isNotBlank()) "Sub" else "Parent",
                    usageCount = refs,
                    active = c.active,
                    details = listOf(
                        "Category" to c.name,
                        "Parent Category" to c.parentCategoryName.ifBlank { "Top-Level" },
                        "Description" to c.description,
                        "Status" to if (c.active) "Active" else "Inactive"
                    )
                )
            }
            MasterSection.UNITS -> state.units.map { u ->
                val refs = state.items.count { it.unit.equals(u.symbol, true) || it.unit.equals(u.name, true) }
                val baseName = state.units.firstOrNull { it.id == u.baseUnitId }?.symbol.orEmpty()
                MasterDisplayRow(
                    id = u.id,
                    title = "${u.name} (${u.symbol})",
                    subtitle = if (baseName.isNotBlank()) "1 ${u.symbol} = ${u.conversionFactor} $baseName" else "Base measurement unit",
                    badge = u.symbol,
                    usageCount = refs,
                    active = u.active,
                    details = listOf(
                        "Unit Name" to u.name,
                        "Symbol" to u.symbol,
                        "Base Unit" to baseName.ifBlank { "Standalone" },
                        "Conversion Factor" to u.conversionFactor,
                        "Status" to if (u.active) "Active" else "Inactive"
                    )
                )
            }
            MasterSection.BRANDS -> state.brands.map { b ->
                val refs = state.items.count { it.brandId == b.id || it.brandName.equals(b.name, true) }
                MasterDisplayRow(
                    id = b.id,
                    title = b.name,
                    subtitle = listOf(b.manufacturer, b.description).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Product brand" },
                    badge = b.manufacturer.ifBlank { "Brand" },
                    usageCount = refs,
                    active = b.active,
                    details = listOf(
                        "Brand Name" to b.name,
                        "Manufacturer" to b.manufacturer,
                        "Description" to b.description,
                        "Status" to if (b.active) "Active" else "Inactive"
                    )
                )
            }
            MasterSection.TAX_RATES -> state.taxRates.map { t ->
                val target = Money.parse(t.ratePercent)
                val refs = if (target > java.math.BigDecimal.ZERO) state.items.count { Money.parse(it.taxRatePercent).compareTo(target) == 0 } else 0
                MasterDisplayRow(
                    id = t.id,
                    title = "${t.name} (${t.ratePercent}%)",
                    subtitle = "${t.code} • ${t.taxType}${if (t.inclusive) " • Inclusive" else " • Exclusive"}",
                    badge = "${t.ratePercent}%",
                    usageCount = refs,
                    active = t.active,
                    details = listOf(
                        "Tax Name" to t.name,
                        "Code" to t.code,
                        "Rate" to "${t.ratePercent}%",
                        "Tax Type" to t.taxType,
                        "Mode" to if (t.inclusive) "Tax Inclusive" else "Tax Exclusive",
                        "Status" to if (t.active) "Active" else "Inactive"
                    )
                )
            }
            MasterSection.PRICE_LISTS -> state.priceLists.map { p ->
                val refs = state.vouchers.count { it.priceListId == p.id }
                MasterDisplayRow(
                    id = p.id,
                    title = "${p.name} (${p.code})",
                    subtitle = "${p.currencyCode} • Adj: ${p.percentageAdjustment}% • ${p.description.ifBlank { p.adjustmentType.label }}",
                    badge = "${p.percentageAdjustment}%",
                    usageCount = refs,
                    active = p.active,
                    details = listOf(
                        "Price List" to p.name,
                        "Code" to p.code,
                        "Currency" to p.currencyCode,
                        "Adjustment Type" to p.adjustmentType.label,
                        "Adjustment %" to "${p.percentageAdjustment}%",
                        "Description" to p.description,
                        "Status" to if (p.active) "Active" else "Inactive"
                    )
                )
            }
            MasterSection.WAREHOUSES -> state.warehouses.map { w ->
                val refs = state.stockMovements.count { it.warehouseId == w.id } +
                    state.items.count { it.defaultWarehouseId == w.id } +
                    state.vouchers.count { it.warehouseId == w.id || it.targetWarehouseId == w.id }
                MasterDisplayRow(
                    id = w.id,
                    title = "${w.name} (${w.code})",
                    subtitle = listOf(if (w.defaultWarehouse) "Default Warehouse" else "", w.address).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Storage location" },
                    badge = if (w.defaultWarehouse) "Default" else w.code,
                    usageCount = refs,
                    active = !w.archived,
                    details = listOf(
                        "Warehouse Name" to w.name,
                        "Code" to w.code,
                        "Address" to w.address,
                        "Default Warehouse" to if (w.defaultWarehouse) "Yes" else "No",
                        "Status" to if (!w.archived) "Active" else "Archived"
                    )
                )
            }
            MasterSection.PAYMENT_MODES -> state.paymentModes.map { pm ->
                val refs = state.vouchers.count { it.paymentModeId == pm.id }
                val accName = state.accounts.firstOrNull { it.id == pm.linkedAccountId }?.let { "${it.code} ${it.name}" }.orEmpty()
                MasterDisplayRow(
                    id = pm.id,
                    title = pm.name,
                    subtitle = "${pm.modeType.label}${if (accName.isNotBlank()) " • $accName" else ""}",
                    badge = pm.modeType.label,
                    usageCount = refs,
                    active = pm.active,
                    details = listOf(
                        "Mode Name" to pm.name,
                        "Channel" to pm.modeType.label,
                        "Linked Account" to accName.ifBlank { "Auto-resolve" },
                        "Instructions" to pm.instructions,
                        "Status" to if (pm.active) "Active" else "Inactive"
                    )
                )
            }
            MasterSection.VOUCHER_SERIES -> state.voucherSeries.map { vs ->
                val refs = state.vouchers.count { it.voucherType == vs.voucherType && it.voucherNumber.startsWith(vs.prefix, true) }
                val preview = "${vs.prefix}${vs.nextNumber.toString().padStart(vs.paddingLength, '0')}${vs.suffix}"
                MasterDisplayRow(
                    id = vs.id,
                    title = "${vs.name} ($preview)",
                    subtitle = "${vs.voucherType.label} • Next #${vs.nextNumber} • Reset: ${vs.resetPolicy.label}",
                    badge = vs.prefix,
                    usageCount = refs,
                    active = vs.active,
                    details = listOf(
                        "Series Name" to vs.name,
                        "Voucher Type" to vs.voucherType.label,
                        "Next Formatted #" to preview,
                        "Reset Policy" to vs.resetPolicy.label,
                        "Status" to if (vs.active) "Active Series" else "Inactive"
                    )
                )
            }
            MasterSection.REGIONAL_LOCATIONS -> state.regionalLocations.map { r ->
                val refs = state.parties.count { it.country.equals(r.countryName, true) && (r.stateName.isBlank() || it.state.equals(r.stateName, true)) }
                val title = listOf(r.countryName, r.stateName).filter { it.isNotBlank() }.joinToString(" • ")
                MasterDisplayRow(
                    id = r.id,
                    title = title,
                    subtitle = "${r.countryCode}${if (r.stateCode.isNotBlank()) "-${r.stateCode}" else ""} • ${r.currencyCode}${if (r.taxRegionCode.isNotBlank()) " • Tax: ${r.taxRegionCode}" else ""}",
                    badge = r.currencyCode,
                    usageCount = refs,
                    active = r.active,
                    details = listOf(
                        "Country" to "${r.countryName} (${r.countryCode})",
                        "State / Province" to "${r.stateName} (${r.stateCode})".trim(' ', '(', ')'),
                        "Currency" to r.currencyCode,
                        "Tax Region" to r.taxRegionCode,
                        "Status" to if (r.active) "Active" else "Inactive"
                    )
                )
            }
        }
        raw.filter { statusFilter == null || it.active == statusFilter }
            .filter {
                globalQuery.isBlank() || it.title.contains(globalQuery, true) ||
                    it.subtitle.contains(globalQuery, true) || it.badge.contains(globalQuery, true)
            }
            .sortedBy { it.title }
    }

    if (inspectRow != null) {
        val r = inspectRow!!
        MasterDetailDialog(
            title = r.title,
            subtitle = selectedSection.title,
            details = r.details,
            usageLabel = "Referenced in ${r.usageCount} record(s)",
            canEdit = canEditSection,
            onEdit = {
                inspectRow = null
                onEditMaster(selectedSection, r.id)
            },
            onDelete = {
                inspectRow = null
                onDeleteMaster(selectedSection, r.id)
            },
            onDismiss = { inspectRow = null }
        )
    }

    if (deleteRow != null) {
        val r = deleteRow!!
        NexbookConfirmDeleteDialog(
            title = "Delete ${selectedSection.singularTitle}?",
            message = if (r.usageCount > 0) {
                "\"${r.title}\" is linked to ${r.usageCount} record(s) and is protected from deletion. Try marking it inactive instead."
            } else {
                "Delete \"${r.title}\"? This action cannot be undone."
            },
            onDismiss = { deleteRow = null },
            onConfirm = {
                deleteRow = null
                onDeleteMaster(selectedSection, r.id)
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("hub_masters_list")
    ) {
        // Grouped selectable Master sections across all 6 ERP categories
        items(MasterCategoryGroup.entries, key = { it.name }) { group ->
            val groupSections = MasterSection.entries.filter { it.group == group }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = group.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        groupSections.forEach { section ->
                            val selected = selectedSection == section
                            val count = sectionCount(section)
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSection(section) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = masterSectionIcon(section),
                                        contentDescription = section.title,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text("${section.title} ($count)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 38.dp)
                                    .testTag("master_chip_${section.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Section Header + Active Filter Chips
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(selectedSection.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(selectedSection.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All (${sectionCount(selectedSection)})") })
                FilterChip(selected = statusFilter == true, onClick = { statusFilter = true }, label = { Text("Active") })
                FilterChip(selected = statusFilter == false, onClick = { statusFilter = false }, label = { Text("Inactive") })
            }
        }

        if (rows.isEmpty()) {
            item {
                val hasSearch = globalQuery.isNotBlank() || statusFilter != null
                NexbookEmptyState(
                    icon = masterSectionIcon(selectedSection),
                    title = if (hasSearch) "No matching ${selectedSection.title}" else "No ${selectedSection.title}",
                    subtitle = if (hasSearch) {
                        "No entries matched your current search or filter."
                    } else {
                        "Create your first ${selectedSection.singularTitle} to organize ${selectedSection.group.label.lowercase()}."
                    },
                    actionLabel = if (hasSearch) "Clear Filters" else if (canEditSection) "Add ${selectedSection.singularTitle}" else null,
                    onAction = if (hasSearch) {
                        {
                            statusFilter = null
                            onClearSearch()
                        }
                    } else if (canEditSection) {
                        { onAddForSection(selectedSection) }
                    } else null,
                    testTag = "masters_empty_state"
                )
            }
        } else {
            items(rows, key = { "${selectedSection.name}_${it.id}" }) { row ->
                Card(
                    onClick = { inspectRow = row },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("master_row_${row.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = row.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    color = if (row.active) sem.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.extraSmall
                                ) {
                                    Text(
                                        text = if (row.active) "Active" else "Inactive",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (row.active) sem.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = row.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Linked records: ${row.usageCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (canEditSection) {
                            Switch(
                                checked = row.active,
                                onCheckedChange = { onToggleActiveMaster(selectedSection, row.id, it) }
                            )
                            IconButton(
                                onClick = { onEditMaster(selectedSection, row.id) },
                                modifier = Modifier.size(48.dp).testTag("edit_master_${row.id}")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit ${row.title}")
                            }
                            IconButton(
                                onClick = { deleteRow = row },
                                modifier = Modifier.size(48.dp).testTag("delete_master_${row.id}")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${row.title}", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun masterSectionIcon(section: MasterSection): ImageVector = when (section) {
    MasterSection.PARTY_GROUPS -> Icons.Filled.Groups
    MasterSection.ITEM_CATEGORIES -> Icons.Filled.Category
    MasterSection.UNITS -> Icons.Filled.Straighten
    MasterSection.BRANDS -> Icons.Filled.Verified
    MasterSection.TAX_RATES -> Icons.Filled.Percent
    MasterSection.PRICE_LISTS -> Icons.Filled.PriceChange
    MasterSection.WAREHOUSES -> Icons.Filled.Warehouse
    MasterSection.PAYMENT_MODES -> Icons.Filled.Payment
    MasterSection.VOUCHER_SERIES -> Icons.Filled.ConfirmationNumber
    MasterSection.REGIONAL_LOCATIONS -> Icons.Filled.Public
}
