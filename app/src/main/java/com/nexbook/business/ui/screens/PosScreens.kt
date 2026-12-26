package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexbook.business.data.tools.PdfDocumentGenerator
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.CompanyLogoAvatar
import com.nexbook.business.ui.components.FittedMoneyText
import com.nexbook.business.ui.components.NexbookFormDialog
import com.nexbook.business.ui.components.PdfPreviewDialog
import com.nexbook.business.ui.components.ResponsiveTwoColumnRow
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosTerminalScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onOpenRegisters: () -> Unit,
    onOpenShift: (String, String, String) -> Unit,
    onCompleteSale: (
        companyId: String,
        register: PosRegister,
        shift: PosShift?,
        partyId: String,
        cartItems: List<SuspendedCartItem>,
        invoiceDiscount: BigDecimal,
        paymentSplits: List<PosPaymentSplit>,
        tenderedTotal: BigDecimal,
        notes: String,
        onSuccess: (Voucher) -> Unit
    ) -> Unit,
    onCompleteReturn: (
        sourceVoucher: Voucher,
        returnLines: List<VoucherLine>,
        refundMethod: PosPaymentMethod,
        register: PosRegister?,
        shift: PosShift?,
        onSuccess: (Voucher) -> Unit
    ) -> Unit,
    onIncrementReprint: (Voucher, (Voucher) -> Unit) -> Unit,
    onHoldCart: (String, String, String, String, List<SuspendedCartItem>, String, String) -> Unit,
    onDeleteHeldCart: (String, String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val cur = company.currencyCode

    val registers = remember(state.posRegisters) { state.posRegisters.filter { it.active } }
    var selectedRegisterId by remember(registers) { mutableStateOf(registers.firstOrNull()?.id.orEmpty()) }
    val activeRegister = registers.firstOrNull { it.id == selectedRegisterId } ?: registers.firstOrNull()
    val openShift = remember(state.posShifts, activeRegister?.id) {
        state.posShifts.firstOrNull { it.registerId == activeRegister?.id && it.status == PosShiftStatus.OPEN }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val activePriceLists = remember(state.priceLists) { state.priceLists.filter { it.active } }
    var selectedPriceListId by remember(activePriceLists) { mutableStateOf(activePriceLists.firstOrNull()?.id.orEmpty()) }
    val activePriceList = remember(activePriceLists, selectedPriceListId) {
        activePriceLists.firstOrNull { it.id == selectedPriceListId }
    }
    var cartItems by remember { mutableStateOf<List<SuspendedCartItem>>(emptyList()) }
    var selectedPartyId by remember { mutableStateOf("") }
    var invoiceDiscountStr by remember { mutableStateOf("0.00") }
    var saleNotes by remember { mutableStateOf("") }

    var showScanner by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var showHeldCartsSheet by remember { mutableStateOf(false) }
    var showHoldDialog by remember { mutableStateOf(false) }
    var showReceiptsHistory by remember { mutableStateOf(false) }
    var showOpenShiftDialog by remember { mutableStateOf(false) }

    var completedReceiptVoucher by remember { mutableStateOf<Voucher?>(null) }
    var previewPdfFile by remember { mutableStateOf<File?>(null) }

    val movesByItem = remember(state.stockMovements) { state.stockMovements.groupBy { it.itemId } }
    val categories = remember(state.items) {
        listOf("All") + state.items.filter { !it.archived }.map { it.category }.distinct().sorted()
    }
    val catalogItems = remember(state.items, searchQuery, selectedCategory) {
        state.items.filter { !it.archived }
            .filter { selectedCategory == "All" || it.category == selectedCategory }
            .filter {
                searchQuery.isBlank() || it.name.contains(searchQuery, true) ||
                    it.sku.contains(searchQuery, true) || it.barcode.contains(searchQuery, true)
            }
            .sortedBy { it.name }
    }

    fun addItemToCart(item: Item) {
        val resolvedPrice = resolveItemPriceForList(item, activePriceList)
        val existingIdx = cartItems.indexOfFirst { it.itemId == item.id }
        cartItems = if (existingIdx >= 0) {
            cartItems.mapIndexed { idx, ci ->
                if (idx == existingIdx) {
                    val newQty = Money.parseQty(ci.quantity).add(BigDecimal.ONE)
                    ci.copy(quantity = Money.toCanonicalQty(newQty), unitPrice = resolvedPrice)
                } else ci
            }
        } else {
            cartItems + SuspendedCartItem(
                itemId = item.id,
                itemName = item.name,
                sku = item.sku,
                unit = item.unit,
                quantity = "1.000",
                unitPrice = resolvedPrice,
                discountAmount = "0.00",
                taxRatePercent = item.taxRatePercent
            )
        }
    }

    val cartSubtotal = remember(cartItems) {
        cartItems.fold(BigDecimal.ZERO) { s, c ->
            s.add(Money.scale(Money.parseQty(c.quantity).multiply(Money.parse(c.unitPrice))))
        }
    }
    val cartLineDiscounts = remember(cartItems) {
        cartItems.fold(BigDecimal.ZERO) { s, c -> s.add(Money.parse(c.discountAmount)) }
    }
    val cartTax = remember(cartItems) {
        cartItems.fold(BigDecimal.ZERO) { s, c ->
            val base = Money.scale(Money.parseQty(c.quantity).multiply(Money.parse(c.unitPrice)).subtract(Money.parse(c.discountAmount)).max(BigDecimal.ZERO))
            s.add(Money.scale(base.multiply(Money.parse(c.taxRatePercent)).divide(BigDecimal(100))))
        }
    }
    val invDiscount = Money.parse(invoiceDiscountStr)
    val cartTotal = remember(cartSubtotal, cartLineDiscounts, cartTax, invDiscount) {
        Money.scale(cartSubtotal.subtract(cartLineDiscounts).subtract(invDiscount).add(cartTax).max(BigDecimal.ZERO))
    }

    fun launchReceiptPdf(v: Voucher, format: ReceiptPrintFormat, isReprint: Boolean = false) {
        scope.launch {
            val targetVoucher = if (isReprint) {
                onIncrementReprint(v) {}
                v.copy(reprintCount = v.reprintCount + 1)
            } else v
            val lines = state.voucherLines.filter { it.voucherId == v.id }
            val party = state.parties.firstOrNull { it.id == v.partyId }
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    PdfDocumentGenerator.generateVoucherPdf(
                        context, company, targetVoucher, lines, party, state.items, state.accounts, format
                    )
                }.getOrNull()
            }
            if (file != null && PdfDocumentGenerator.isValidPdfFile(file)) previewPdfFile = file
            else onMessage("Failed to generate POS receipt.")
        }
    }

    if (showScanner) {
        PosBarcodeScannerDialog(
            onDismiss = { showScanner = false },
            onBarcodeDetected = { code ->
                showScanner = false
                val match = state.items.firstOrNull {
                    !it.archived && (it.barcode.equals(code, true) || it.sku.equals(code, true))
                }
                if (match != null) {
                    addItemToCart(match)
                    onMessage("Added ${match.name} to cart.")
                } else {
                    onMessage("No active item found matching \"$code\".")
                }
            }
        )
    }

    if (showOpenShiftDialog && activeRegister != null) {
        var floatAmt by remember { mutableStateOf("0.00") }
        NexbookFormDialog(
            title = "Open Shift • ${activeRegister.name}",
            onDismiss = { showOpenShiftDialog = false },
            onSave = {
                onOpenShift(company.id, activeRegister.id, floatAmt)
                showOpenShiftDialog = false
            },
            saveLabel = "Open Shift",
            saveTestTag = "pos_confirm_open_shift_button"
        ) {
            OutlinedTextField(
                value = floatAmt,
                onValueChange = { floatAmt = it },
                label = { Text("Opening Cash Float ($cur)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("pos_open_shift_float_input")
            )
        }
    }

    if (showHoldDialog && activeRegister != null) {
        var label by remember { mutableStateOf("Walk-in Hold #${state.suspendedCarts.size + 1}") }
        NexbookFormDialog(
            title = "Hold Current Cart",
            onDismiss = { showHoldDialog = false },
            onSave = {
                onHoldCart(company.id, activeRegister.id, label.trim(), selectedPartyId, cartItems, invoiceDiscountStr, saleNotes)
                cartItems = emptyList()
                invoiceDiscountStr = "0.00"
                saleNotes = ""
                showHoldDialog = false
                showCartSheet = false
            },
            saveLabel = "Hold Cart"
        ) {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Cart Label / Customer Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showHeldCartsSheet) {
        ModalBottomSheet(onDismissRequest = { showHeldCartsSheet = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Text("Held / Suspended Carts (${state.suspendedCarts.size})", style = MaterialTheme.typography.titleLarge)
                if (state.suspendedCarts.isEmpty()) {
                    Text("No held carts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.suspendedCarts.forEach { hc ->
                        Card(
                            onClick = {
                                val parsed = runCatching { Json.decodeFromString<List<SuspendedCartItem>>(hc.itemsJson) }.getOrDefault(emptyList())
                                cartItems = parsed
                                selectedPartyId = hc.partyId
                                invoiceDiscountStr = hc.invoiceDiscount
                                saleNotes = hc.notes
                                onDeleteHeldCart(company.id, hc.id)
                                showHeldCartsSheet = false
                                onMessage("Resumed \"${hc.label}\".")
                            },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, sem.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                                Column {
                                    Text(hc.label, style = MaterialTheme.typography.titleSmall)
                                    Text("Tap to resume cart", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = { onDeleteHeldCart(company.id, hc.id) },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Discard Held Cart")
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCheckoutDialog && activeRegister != null) {
        PosSplitCheckoutDialog(
            total = cartTotal,
            currency = cur,
            parties = state.parties.filter { !it.archived },
            paymentModes = state.paymentModes.filter { it.active },
            selectedPartyId = selectedPartyId,
            allowCredit = RolePermissions.hasPermission(state.currentUserRole, Permission.POS_PARTIAL_PAYMENT),
            onPartyChange = { selectedPartyId = it },
            onDismiss = { showCheckoutDialog = false },
            onConfirm = { splits, tendered ->
                onCompleteSale(
                    company.id,
                    activeRegister,
                    openShift,
                    selectedPartyId,
                    cartItems,
                    invDiscount,
                    splits,
                    tendered,
                    saleNotes
                ) { createdVoucher ->
                    cartItems = emptyList()
                    invoiceDiscountStr = "0.00"
                    saleNotes = ""
                    showCheckoutDialog = false
                    showCartSheet = false
                    completedReceiptVoucher = createdVoucher
                }
            }
        )
    }

    if (completedReceiptVoucher != null) {
        val rv = completedReceiptVoucher!!
        AlertDialog(
            onDismissRequest = { completedReceiptVoucher = null },
            title = { Text("Sale Completed • ${rv.voucherNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Total: ${Money.format(Money.parse(rv.totalAmount), cur)}", fontWeight = FontWeight.Bold)
                    Text("Paid: ${Money.format(Money.parse(rv.paidAmount), cur)}")
                    if (Money.parse(rv.changeAmount) > BigDecimal.ZERO) {
                        Text("Change Due: ${Money.format(Money.parse(rv.changeAmount), cur)}", color = sem.success, fontWeight = FontWeight.Bold)
                    }
                    Text("Choose receipt print format:", style = MaterialTheme.typography.labelMedium)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(onClick = { launchReceiptPdf(rv, ReceiptPrintFormat.THERMAL_80MM) }) { Text("80mm") }
                    FilledTonalButton(onClick = { launchReceiptPdf(rv, ReceiptPrintFormat.THERMAL_58MM) }) { Text("58mm") }
                    Button(onClick = { launchReceiptPdf(rv, ReceiptPrintFormat.A4_INVOICE) }) { Text("A4 PDF") }
                }
            },
            dismissButton = {
                TextButton(onClick = { completedReceiptVoucher = null }) { Text("Done") }
            }
        )
    }

    if (showReceiptsHistory) {
        PosReceiptsAndReturnsSheet(
            state = state,
            activeRegister = activeRegister,
            openShift = openShift,
            onDismiss = { showReceiptsHistory = false },
            onReprint = { v, fmt -> launchReceiptPdf(v, fmt, isReprint = true) },
            onProcessReturn = { src, retLines, method ->
                onCompleteReturn(src, retLines, method, activeRegister, openShift) { retV ->
                    showReceiptsHistory = false
                    completedReceiptVoucher = retV
                }
            }
        )
    }

    if (previewPdfFile != null) {
        PdfPreviewDialog(
            pdfFile = previewPdfFile!!,
            title = "POS Receipt",
            onDismiss = { previewPdfFile = null },
            onMessage = onMessage
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("POS Terminal")
                        Text(
                            activeRegister?.name?.let { "$it • ${if (openShift != null) "Shift Open" else "No Open Shift"}" } ?: "No Register",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pos_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showScanner = true }, modifier = Modifier.testTag("pos_scan_button")) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan Barcode")
                    }
                    IconButton(onClick = { showHeldCartsSheet = true }, modifier = Modifier.testTag("pos_held_carts_button")) {
                        BadgedBox(badge = { if (state.suspendedCarts.isNotEmpty()) Badge { Text("${state.suspendedCarts.size}") } }) {
                            Icon(Icons.Filled.PauseCircleOutline, contentDescription = "Held Carts")
                        }
                    }
                    IconButton(onClick = { showReceiptsHistory = true }, modifier = Modifier.testTag("pos_returns_history_button")) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Receipts & Returns")
                    }
                    IconButton(onClick = onOpenRegisters, modifier = Modifier.testTag("pos_registers_button")) {
                        Icon(Icons.Filled.Storefront, contentDescription = "Registers")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isSplitPane = maxWidth >= 720.dp

            @Composable
            fun CatalogSection(modifier: Modifier) {
                Column(modifier = modifier.fillMaxHeight().padding(horizontal = 14.dp, vertical = 8.dp)) {
                    if (openShift == null && activeRegister != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = sem.warningContainer),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(10.dp).fillMaxWidth()
                            ) {
                                Text("Open a shift on ${activeRegister.name} to track cash drawer variance.", style = MaterialTheme.typography.bodySmall, color = sem.onWarningContainer, modifier = Modifier.weight(1f))
                                TextButton(onClick = { showOpenShiftDialog = true }, modifier = Modifier.testTag("pos_banner_open_shift_button")) {
                                    Text("Open Shift")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search product, SKU, or scan barcode") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pos_catalog_search")
                    )
                    if (activePriceLists.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            activePriceLists.forEach { pl ->
                                FilterChip(
                                    selected = activePriceList?.id == pl.id,
                                    onClick = {
                                        selectedPriceListId = pl.id
                                        val itemsById = state.items.associateBy { it.id }
                                        cartItems = cartItems.map { ci ->
                                            val item = itemsById[ci.itemId]
                                            if (item != null) ci.copy(unitPrice = resolveItemPriceForList(item, pl)) else ci
                                        }
                                    },
                                    leadingIcon = { Icon(Icons.Filled.PriceChange, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(pl.name) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        categories.forEach { cat ->
                            FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = if (isSplitPane) 16.dp else 90.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(catalogItems, key = { it.id }) { item ->
                            val qtyAvail = ReportCalculator.computeItemQuantity(item, movesByItem[item.id].orEmpty())
                            val displayPrice = resolveItemPriceForList(item, activePriceList)
                            Card(
                                onClick = { addItemToCart(item) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth().testTag("pos_item_${item.sku}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    CompanyLogoAvatar(item.name, item.imageBase64, size = 42.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            if (item.itemType == ItemType.SERVICE) "${item.sku} • Service • Unlimited"
                                            else "${item.sku} • Stock: ${Money.formatQty(qtyAvail)} ${item.unit}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FittedMoneyText(text = Money.format(Money.parse(displayPrice), cur))
                                }
                            }
                        }
                    }
                }
            }

            @Composable
            fun CartPaneContent(modifier: Modifier) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Active Cart (${cartItems.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (cartItems.isNotEmpty()) {
                            TextButton(onClick = { showHoldDialog = true }) { Text("Hold Cart") }
                        }
                    }
                    if (cartItems.isEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f, fill = false).fillMaxWidth().padding(vertical = 28.dp)) {
                            Text("Tap items or scan barcodes to add to cart.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false).heightIn(max = 320.dp)
                        ) {
                            items(cartItems, key = { it.itemId }) { ci ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ci.itemName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${ci.unitPrice} × ${ci.quantity}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = {
                                            val curQ = Money.parseQty(ci.quantity)
                                            val next = curQ.subtract(BigDecimal.ONE)
                                            cartItems = if (next <= BigDecimal.ZERO) cartItems.filterNot { it.itemId == ci.itemId }
                                            else cartItems.map { if (it.itemId == ci.itemId) it.copy(quantity = Money.toCanonicalQty(next)) else it }
                                        }) {
                                            Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Decrease Qty")
                                        }
                                        Text(Money.formatQty(Money.parseQty(ci.quantity)), fontWeight = FontWeight.Bold)
                                        IconButton(onClick = {
                                            val next = Money.parseQty(ci.quantity).add(BigDecimal.ONE)
                                            cartItems = cartItems.map { if (it.itemId == ci.itemId) it.copy(quantity = Money.toCanonicalQty(next)) else it }
                                        }) {
                                            Icon(Icons.Filled.AddCircleOutline, contentDescription = "Increase Qty")
                                        }
                                    }
                                }
                            }
                        }

                        if (RolePermissions.hasPermission(state.currentUserRole, Permission.POS_DISCOUNT)) {
                            OutlinedTextField(
                                value = invoiceDiscountStr,
                                onValueChange = { invoiceDiscountStr = it },
                                label = { Text("Invoice Discount ($cur)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Payable Total", style = MaterialTheme.typography.titleMedium)
                        FittedMoneyText(text = Money.format(cartTotal, cur), color = MaterialTheme.colorScheme.primary, maxFontSize = 20.sp)
                    }

                    Button(
                        onClick = { showCheckoutDialog = true },
                        enabled = cartItems.isNotEmpty() && activeRegister != null,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pos_checkout_button")
                    ) {
                        Icon(Icons.Filled.Payments, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Charge ${Money.format(cartTotal, cur)}")
                    }
                }
            }

            if (isSplitPane) {
                Row(modifier = Modifier.fillMaxSize()) {
                    CatalogSection(modifier = Modifier.weight(1.25f))
                    VerticalDivider()
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(0.95f).fillMaxHeight()
                    ) {
                        CartPaneContent(modifier = Modifier.fillMaxSize())
                    }
                }
            } else {
                CatalogSection(modifier = Modifier.fillMaxSize())
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp).fillMaxWidth()
                    ) {
                        Column {
                            Text("${cartItems.size} item(s) in cart", style = MaterialTheme.typography.labelMedium)
                            FittedMoneyText(text = Money.format(cartTotal, cur), color = MaterialTheme.colorScheme.primary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showCartSheet = true },
                                enabled = cartItems.isNotEmpty(),
                                modifier = Modifier.height(48.dp).testTag("pos_view_cart_button")
                            ) { Text("Cart") }
                            Button(
                                onClick = { showCheckoutDialog = true },
                                enabled = cartItems.isNotEmpty() && activeRegister != null,
                                modifier = Modifier.height(48.dp).testTag("pos_charge_button")
                            ) { Text("Charge") }
                        }
                    }
                }
                if (showCartSheet) {
                    ModalBottomSheet(onDismissRequest = { showCartSheet = false }) {
                        CartPaneContent(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosSplitCheckoutDialog(
    total: BigDecimal,
    currency: String,
    parties: List<Party>,
    paymentModes: List<PaymentMode>,
    selectedPartyId: String,
    allowCredit: Boolean,
    onPartyChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (List<PosPaymentSplit>, BigDecimal) -> Unit
) {
    var selectedModeId by remember { mutableStateOf(paymentModes.firstOrNull { it.modeType == PosPaymentMethod.CASH }?.id.orEmpty()) }
    var cashStr by remember { mutableStateOf(Money.toCanonical(total)) }
    var bankStr by remember { mutableStateOf("0.00") }
    var cardStr by remember { mutableStateOf("0.00") }
    var creditStr by remember { mutableStateOf("0.00") }

    val cash = Money.parse(cashStr)
    val bank = Money.parse(bankStr)
    val card = Money.parse(cardStr)
    val credit = if (allowCredit) Money.parse(creditStr) else BigDecimal.ZERO
    val nonCreditSum = cash.add(bank).add(card)
    val totalCovered = nonCreditSum.add(credit)
    val changeDue = nonCreditSum.subtract(total).max(BigDecimal.ZERO)

    val cashAccountId = remember(paymentModes, selectedModeId) {
        paymentModes.firstOrNull { it.id == selectedModeId && it.modeType == PosPaymentMethod.CASH }?.linkedAccountId
            ?: paymentModes.firstOrNull { it.modeType == PosPaymentMethod.CASH }?.linkedAccountId.orEmpty()
    }
    val bankAccountId = remember(paymentModes, selectedModeId) {
        paymentModes.firstOrNull { it.id == selectedModeId && it.modeType == PosPaymentMethod.BANK }?.linkedAccountId
            ?: paymentModes.firstOrNull { it.modeType == PosPaymentMethod.BANK }?.linkedAccountId.orEmpty()
    }
    val cardAccountId = remember(paymentModes, selectedModeId) {
        paymentModes.firstOrNull { it.id == selectedModeId && it.modeType == PosPaymentMethod.CARD }?.linkedAccountId
            ?: paymentModes.firstOrNull { it.modeType == PosPaymentMethod.CARD }?.linkedAccountId.orEmpty()
    }

    NexbookFormDialog(
        title = "POS Tender & Checkout",
        subtitle = "Bill Total: ${Money.format(total, currency)}",
        onDismiss = onDismiss,
        onSave = {
            val splits = buildList {
                val effectiveCash = (cash.subtract(changeDue)).max(BigDecimal.ZERO)
                if (effectiveCash > BigDecimal.ZERO) add(PosPaymentSplit(PosPaymentMethod.CASH, Money.toCanonical(effectiveCash), cashAccountId))
                if (bank > BigDecimal.ZERO) add(PosPaymentSplit(PosPaymentMethod.BANK, Money.toCanonical(bank), bankAccountId))
                if (card > BigDecimal.ZERO) add(PosPaymentSplit(PosPaymentMethod.CARD, Money.toCanonical(card), cardAccountId))
                if (credit > BigDecimal.ZERO) add(PosPaymentSplit(PosPaymentMethod.CREDIT, Money.toCanonical(credit)))
            }
            onConfirm(splits, nonCreditSum)
        },
        saveLabel = "Complete Sale",
        saveEnabled = total > BigDecimal.ZERO && totalCovered >= total,
        saveTestTag = "pos_confirm_checkout_button"
    ) {
        if (paymentModes.isNotEmpty()) {
            Text("Quick Tender Mode", style = MaterialTheme.typography.labelMedium)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                paymentModes.forEach { pm ->
                    FilterChip(
                        selected = selectedModeId == pm.id,
                        onClick = {
                            selectedModeId = pm.id
                            val full = Money.toCanonical(total)
                            cashStr = if (pm.modeType == PosPaymentMethod.CASH) full else "0.00"
                            bankStr = if (pm.modeType == PosPaymentMethod.BANK) full else "0.00"
                            cardStr = if (pm.modeType == PosPaymentMethod.CARD) full else "0.00"
                            creditStr = if (pm.modeType == PosPaymentMethod.CREDIT && allowCredit) full else "0.00"
                        },
                        label = { Text(pm.name) }
                    )
                }
            }
        }
        EntitySelectorField(
            label = "Customer (Optional / Credit)",
            selectedLabel = parties.firstOrNull { it.id == selectedPartyId }?.name ?: "Walk-in Customer",
            options = listOf("" to "Walk-in Customer") + parties.map { it.id to it.name },
            onSelected = onPartyChange
        )
        OutlinedTextField(
            value = cashStr,
            onValueChange = { cashStr = it },
            label = { Text("Cash Tendered ($currency)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = bankStr,
                    onValueChange = { bankStr = it },
                    label = { Text("Bank") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = cardStr,
                    onValueChange = { cardStr = it },
                    label = { Text("Card") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
        if (allowCredit) {
            OutlinedTextField(
                value = creditStr,
                onValueChange = { creditStr = it },
                label = { Text("Customer Credit / Balance") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (changeDue > BigDecimal.ZERO) {
            Text("Change to Return: ${Money.format(changeDue, currency)}", style = MaterialTheme.typography.titleSmall, color = LocalNexbookColors.current.success)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PosReceiptsAndReturnsSheet(
    state: NexbookUiState,
    activeRegister: PosRegister?,
    openShift: PosShift?,
    onDismiss: () -> Unit,
    onReprint: (Voucher, ReceiptPrintFormat) -> Unit,
    onProcessReturn: (Voucher, List<VoucherLine>, PosPaymentMethod) -> Unit
) {
    val cur = state.activeCompany?.currencyCode ?: "PKR"
    val posReceipts = remember(state.vouchers) {
        state.vouchers.filter { it.posTransaction && it.voucherType == VoucherType.SALES_INVOICE && it.status == VoucherStatus.POSTED }
            .sortedByDescending { it.createdAtEpochMs }
    }
    var returnTarget by remember { mutableStateOf<Voucher?>(null) }

    if (returnTarget != null) {
        val src = returnTarget!!
        val lines = state.voucherLines.filter { it.voucherId == src.id }
        AlertDialog(
            onDismissRequest = { returnTarget = null },
            title = { Text("Full POS Return • ${src.voucherNumber}") },
            text = { Text("Refund ${Money.format(Money.parse(src.totalAmount), cur)} in Cash and restore ${lines.size} line(s) back to inventory?") },
            confirmButton = {
                Button(onClick = {
                    val cloned = lines.map { it.copy(id = "", voucherId = "") }
                    returnTarget = null
                    onProcessReturn(src, cloned, PosPaymentMethod.CASH)
                }) { Text("Confirm Refund") }
            },
            dismissButton = { TextButton(onClick = { returnTarget = null }) { Text("Cancel") } }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Text("POS Receipts & Returns", style = MaterialTheme.typography.titleLarge)
            if (posReceipts.isEmpty()) {
                Text("No POS sales recorded yet.", style = MaterialTheme.typography.bodySmall)
            } else {
                posReceipts.take(15).forEach { v ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, LocalNexbookColors.current.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp).fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.voucherNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${v.dateIso} • ${Money.format(Money.parse(v.totalAmount), cur)} • Reprints: ${v.reprintCount}", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { onReprint(v, ReceiptPrintFormat.THERMAL_80MM) }) { Text("80mm") }
                                if (RolePermissions.hasPermission(state.currentUserRole, Permission.POS_REFUND)) {
                                    TextButton(onClick = { returnTarget = v }) { Text("Return") }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosRegistersScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSaveRegister: (PosRegister, () -> Unit) -> Unit,
    onOpenShift: (String, String, String) -> Unit,
    onCloseShift: (String, String, String) -> Unit,
    onRecordCashMovement: (String, String, String, RegisterCashMovementType, String, String) -> Unit
) {
    val company = state.activeCompany ?: return
    val cur = company.currencyCode
    val sem = LocalNexbookColors.current

    var editingRegister by remember { mutableStateOf<PosRegister?>(null) }
    var showRegDialog by remember { mutableStateOf(false) }
    var closeShiftTarget by remember { mutableStateOf<PosShift?>(null) }
    var cashMoveTarget by remember { mutableStateOf<Pair<PosRegister, PosShift>?>(null) }
    var openFloatRegister by remember { mutableStateOf<PosRegister?>(null) }

    if (showRegDialog) {
        var name by remember { mutableStateOf(editingRegister?.name.orEmpty()) }
        var code by remember { mutableStateOf(editingRegister?.code ?: "REG-0${state.posRegisters.size + 1}") }
        NexbookFormDialog(
            title = if (editingRegister == null) "New POS Register" else "Edit Register",
            onDismiss = { showRegDialog = false },
            onSave = {
                val cashId = state.accounts.firstOrNull { it.subType == AccountSubType.CASH }?.id.orEmpty()
                val bankId = state.accounts.firstOrNull { it.subType == AccountSubType.BANK }?.id.orEmpty()
                val whId = state.warehouses.firstOrNull { it.defaultWarehouse }?.id ?: state.warehouses.firstOrNull()?.id.orEmpty()
                val reg = (editingRegister ?: PosRegister(
                    id = "", userId = state.uid, companyId = company.id, name = name.trim(),
                    code = code.trim(), warehouseId = whId, cashAccountId = cashId, bankAccountId = bankId
                )).copy(name = name.trim(), code = code.trim())
                onSaveRegister(reg) { showRegDialog = false }
            },
            saveEnabled = name.isNotBlank() && code.isNotBlank()
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Register Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }

    if (openFloatRegister != null) {
        val reg = openFloatRegister!!
        var floatStr by remember { mutableStateOf("0.00") }
        NexbookFormDialog(
            title = "Open Shift • ${reg.name}",
            onDismiss = { openFloatRegister = null },
            onSave = {
                onOpenShift(company.id, reg.id, floatStr)
                openFloatRegister = null
            },
            saveLabel = "Open"
        ) {
            OutlinedTextField(
                value = floatStr,
                onValueChange = { floatStr = it },
                label = { Text("Opening Cash Float ($cur)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (closeShiftTarget != null) {
        val sh = closeShiftTarget!!
        var counted by remember { mutableStateOf(sh.expectedCash) }
        var notes by remember { mutableStateOf("") }
        NexbookFormDialog(
            title = "Close POS Shift",
            subtitle = "Expected Drawer Cash: ${Money.format(Money.parse(sh.expectedCash), cur)}",
            onDismiss = { closeShiftTarget = null },
            onSave = {
                onCloseShift(sh.id, counted, notes)
                closeShiftTarget = null
            },
            saveLabel = "Close Shift"
        ) {
            OutlinedTextField(
                value = counted,
                onValueChange = { counted = it },
                label = { Text("Actual Cash Counted ($cur)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Closing Notes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (cashMoveTarget != null) {
        val (reg, sh) = cashMoveTarget!!
        var type by remember { mutableStateOf(RegisterCashMovementType.CASH_IN) }
        var amount by remember { mutableStateOf("0.00") }
        var reason by remember { mutableStateOf("") }
        NexbookFormDialog(
            title = "Drawer Cash In / Out",
            onDismiss = { cashMoveTarget = null },
            onSave = {
                onRecordCashMovement(company.id, reg.id, sh.id, type, amount, reason)
                cashMoveTarget = null
            },
            saveLabel = "Record"
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RegisterCashMovementType.entries.forEach { t ->
                    FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                }
            }
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Amount ($cur)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Reason") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("POS Registers & Shifts") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pos_registers_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_REGISTERS)) {
                FloatingActionButton(
                    onClick = {
                        editingRegister = null
                        showRegDialog = true
                    },
                    modifier = Modifier.testTag("add_pos_register_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Register")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            items(state.posRegisters, key = { it.id }) { reg ->
                val openShift = state.posShifts.firstOrNull { it.registerId == reg.id && it.status == PosShiftStatus.OPEN }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("pos_register_card_${reg.code}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Text("${reg.name} (${reg.code})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(if (openShift != null) "Shift Open • Cashier: ${openShift.cashierName}" else "Shift Closed", style = MaterialTheme.typography.bodySmall, color = if (openShift != null) sem.success else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_REGISTERS)) {
                                IconButton(onClick = { editingRegister = reg; showRegDialog = true }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Register")
                                }
                            }
                        }
                        if (openShift != null) {
                            Text("Expected Drawer Cash: ${Money.format(Money.parse(openShift.expectedCash), cur)}", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "Cash Sales: ${Money.format(Money.parse(openShift.cashSalesTotal), cur)} | Card/Bank: ${Money.format(Money.parse(openShift.cardSalesTotal).add(Money.parse(openShift.bankSalesTotal)), cur)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(onClick = { cashMoveTarget = reg to openShift }) { Text("Cash In / Out") }
                                Button(onClick = { closeShiftTarget = openShift }) { Text("Close Shift") }
                            }
                        } else {
                            Button(onClick = { openFloatRegister = reg }, modifier = Modifier.testTag("open_shift_button_${reg.code}")) {
                                Text("Open Shift")
                            }
                        }
                    }
                }
            }

            val closedShifts = state.posShifts.filter { it.status == PosShiftStatus.CLOSED }.sortedByDescending { it.closedAtEpochMs }
            if (closedShifts.isNotEmpty()) {
                item { Text("Recent Closed Shifts", style = MaterialTheme.typography.titleMedium) }
                items(closedShifts.take(10), key = { it.id }) { sh ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, sem.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                            Text("${sh.cashierName} • Variance: ${Money.format(Money.parse(sh.cashVariance), cur)}", style = MaterialTheme.typography.titleSmall)
                            Text("Expected: ${Money.format(Money.parse(sh.expectedCash), cur)} | Counted: ${Money.format(Money.parse(sh.actualCashCounted), cur)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
