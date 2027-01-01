package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.nexbook.business.ui.components.CompanyLogoAvatar
import com.nexbook.business.ui.components.NexbookEmptyState
import com.nexbook.business.ui.components.NexbookStatusPill
import com.nexbook.business.ui.components.PdfPreviewDialog
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSaveItem: (Item, () -> Unit) -> Unit,
    onSaveWarehouse: (Warehouse, () -> Unit) -> Unit,
    onEncodeImage: suspend (android.net.Uri) -> String,
    onMessage: (String) -> Unit,
    onDeleteItem: (Item, () -> Unit) -> Unit = { _, _ -> },
    onDeleteWarehouse: (Warehouse, () -> Unit) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val cur = company.currencyCode

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Items, 1=Warehouses, 2=Movements, 3=Low Stock
    var query by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<Item?>(null) }
    var showItemDialog by remember { mutableStateOf(false) }
    var editingWarehouse by remember { mutableStateOf<Warehouse?>(null) }
    var showWhDialog by remember { mutableStateOf(false) }
    var previewPdf by remember { mutableStateOf<File?>(null) }
    var busyPdf by remember { mutableStateOf(false) }

    val movesByItem = remember(state.stockMovements) { state.stockMovements.groupBy { it.itemId } }
    val itemsById = remember(state.items) { state.items.associateBy { it.id } }
    val whById = remember(state.warehouses) { state.warehouses.associateBy { it.id } }

    if (showItemDialog) {
        ItemEditorDialog(
            uid = state.uid,
            companyId = company.id,
            warehouses = state.warehouses.filter { !it.archived },
            categories = state.itemCategories,
            units = state.units,
            brands = state.brands,
            taxRates = state.taxRates,
            existing = editingItem,
            onEncodeImage = onEncodeImage,
            onDismiss = { showItemDialog = false },
            onSave = { item -> onSaveItem(item) { showItemDialog = false } },
            onDelete = editingItem?.let { target ->
                { onDeleteItem(target) { showItemDialog = false } }
            },
            existingSkus = state.items.filter { it.id != editingItem?.id }.map { it.sku }
        )
    }

    if (showWhDialog) {
        WarehouseEditorDialog(
            uid = state.uid,
            companyId = company.id,
            existing = editingWarehouse,
            onDismiss = { showWhDialog = false },
            onSave = { wh -> onSaveWarehouse(wh) { showWhDialog = false } },
            onDelete = editingWarehouse?.takeIf { !it.defaultWarehouse }?.let { target ->
                { onDeleteWarehouse(target) { showWhDialog = false } }
            }
        )
    }

    if (previewPdf != null) {
        PdfPreviewDialog(
            pdfFile = previewPdf!!,
            title = if (selectedTab == 3) "Low Stock Reorder Report" else "Inventory Stock Summary",
            onDismiss = { previewPdf = null },
            onMessage = onMessage
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Inventory & Warehouses") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("inventory_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (busyPdf) return@IconButton
                            scope.launch {
                                busyPdf = true
                                val rt = if (selectedTab == 3) ReportType.LOW_STOCK else ReportType.STOCK_SUMMARY
                                val rep = ReportCalculator.buildReport(
                                    type = rt,
                                    company = company,
                                    accounts = state.accounts,
                                    parties = state.parties,
                                    warehouses = state.warehouses,
                                    items = state.items,
                                    vouchers = state.vouchers,
                                    voucherLines = state.voucherLines,
                                    journalLines = state.journalLines,
                                    stockMovements = state.stockMovements,
                                    filter = state.dateFilter
                                )
                                val file = withContext(Dispatchers.IO) {
                                    runCatching { PdfDocumentGenerator.generateReportPdf(context, company, rep, state.dateFilter) }.getOrNull()
                                }
                                busyPdf = false
                                if (file != null && PdfDocumentGenerator.isValidPdfFile(file)) previewPdf = file
                                else onMessage("Unable to generate Inventory PDF.")
                            }
                        },
                        modifier = Modifier.testTag("export_inventory_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export Stock PDF")
                    }
                }
            )
        },
        floatingActionButton = {
            if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_INVENTORY)) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 1) {
                            editingWarehouse = null
                            showWhDialog = true
                        } else {
                            editingItem = null
                            showItemDialog = true
                        }
                    },
                    modifier = Modifier.testTag("inventory_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = if (selectedTab == 1) "Add Warehouse" else "Add Item")
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (busyPdf) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            TabRow(selectedTabIndex = selectedTab) {
                listOf("Items", "Warehouses", "Movements", "Low Stock").forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, maxLines = 1) }
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search SKU, code, barcode, brand, warehouse") },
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

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (selectedTab) {
                    0, 3 -> {
                        val list = state.items.filter { !it.archived }.filter { it ->
                            val qty = ReportCalculator.computeItemQuantity(it, movesByItem[it.id].orEmpty())
                            val matchLow = selectedTab != 3 || (it.itemType == ItemType.GOODS && qty <= Money.parseQty(it.reorderPoint))
                            val matchQ = query.isBlank() || it.name.contains(query, true) || it.sku.contains(query, true) ||
                                it.barcode.contains(query, true) || it.itemCode.contains(query, true) || it.brandName.contains(query, true)
                            matchLow && matchQ
                        }.sortedBy { it.name.lowercase() }

                        if (list.isEmpty()) {
                            item {
                                NexbookEmptyState(
                                    icon = Icons.Filled.Inventory2,
                                    title = if (selectedTab == 3) "No Low Stock Items" else "No Items",
                                    subtitle = if (selectedTab == 3) "All tracked goods are above their reorder threshold." else "Add goods or service items to manage stock, pricing, and POS.",
                                    actionLabel = if (selectedTab == 0 && RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_INVENTORY)) "Add Item" else null,
                                    onAction = if (selectedTab == 0) {
                                        { editingItem = null; showItemDialog = true }
                                    } else null
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { item ->
                                val onHand = ReportCalculator.computeItemQuantity(item, movesByItem[item.id].orEmpty())
                                val isLow = item.itemType == ItemType.GOODS && onHand <= Money.parseQty(item.reorderPoint)
                                Card(
                                    onClick = {
                                        editingItem = item
                                        showItemDialog = true
                                    },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, if (isLow) sem.warning else sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth().testTag("item_card_${item.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        CompanyLogoAvatar(item.name, item.imageBase64, size = 44.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                listOfNotNull(
                                                    item.itemType.label,
                                                    "SKU: ${item.sku}",
                                                    item.category,
                                                    item.brandName.takeIf { it.isNotBlank() }
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                "Sale: ${Money.format(Money.parse(item.salePrice), cur)} | Cost: ${Money.format(Money.parse(item.costPrice), cur)}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            if (item.itemType == ItemType.GOODS) {
                                                Text("${Money.formatQty(onHand)} ${item.unit}", style = MaterialTheme.typography.titleSmall, color = if (isLow) sem.warning else sem.success, fontWeight = FontWeight.Bold)
                                                if (isLow) Text("LOW", style = MaterialTheme.typography.labelSmall, color = sem.warning)
                                            } else {
                                                NexbookStatusPill(
                                                    text = "Service",
                                                    containerColor = sem.infoContainer,
                                                    contentColor = sem.onInfoContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        val list = state.warehouses.filter { query.isBlank() || it.name.contains(query, true) || it.code.contains(query, true) }
                        items(list, key = { it.id }) { wh ->
                            Card(
                                onClick = {
                                    editingWarehouse = wh
                                    showWhDialog = true
                                },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(14.dp).fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${wh.name} (${wh.code})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(wh.address.ifBlank { "No address" } + if (wh.archived) " • Inactive" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (wh.defaultWarehouse) {
                                        NexbookStatusPill(
                                            text = "Default",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        val list = state.stockMovements.filter {
                            val itemName = itemsById[it.itemId]?.name.orEmpty()
                            query.isBlank() || itemName.contains(query, true) || it.voucherNumber.contains(query, true)
                        }.sortedByDescending { it.dateIso }
                        if (list.isEmpty()) {
                            item {
                                NexbookEmptyState(
                                    icon = Icons.Filled.SwapVert,
                                    title = "No Stock Movements",
                                    subtitle = "Inventory inflows, sales, adjustments, and transfers appear here."
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { m ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(12.dp).fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(itemsById[m.itemId]?.name ?: m.itemId, style = MaterialTheme.typography.titleSmall)
                                            Text("${m.dateIso} • ${m.voucherNumber} • ${whById[m.warehouseId]?.name ?: "Main"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(m.quantityDelta, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(m.movementType.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
