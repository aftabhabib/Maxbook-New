package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.FittedMoneyText
import com.nexbook.business.ui.components.NexbookDatePickerDialog
import com.nexbook.business.ui.components.NexbookFormDialog
import com.nexbook.business.ui.components.ResponsiveTwoColumnRow
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.serialization.json.Json

fun resolveItemPriceForList(
    item: Item,
    priceList: PriceList?,
    category: ItemCategory? = null
): String {
    if (priceList == null) return item.salePrice
    val overrides = runCatching {
        if (priceList.itemOverridesJson.isBlank() || priceList.itemOverridesJson == "{}") emptyMap()
        else Json.decodeFromString<Map<String, String>>(priceList.itemOverridesJson)
    }.getOrDefault(emptyMap())
    val direct = overrides[item.id] ?: overrides[item.sku]
    if (!direct.isNullOrBlank()) {
        return Money.toCanonical(Money.parse(direct))
    }
    if (priceList.code.equals("WHOLESALE", ignoreCase = true)) {
        val wholesale = Money.parse(item.wholesalePrice)
        if (wholesale > BigDecimal.ZERO) {
            return Money.toCanonical(wholesale)
        }
    }
    val baseSale = Money.parse(item.salePrice)
    if (priceList.adjustmentType == PriceListAdjustmentType.PERCENTAGE) {
        val pct = priceList.percentageAdjustment.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
        if (pct.compareTo(BigDecimal.ZERO) != 0 && baseSale > BigDecimal.ZERO) {
            val multiplier = BigDecimal(100).add(pct).divide(BigDecimal(100), 6, RoundingMode.HALF_UP)
            val adjusted = Money.scale(baseSale.multiply(multiplier).max(BigDecimal.ZERO))
            return Money.toCanonical(adjusted)
        }
    }
    return Money.toCanonical(baseSale)
}

private data class EditableLine(
    val id: String = "",
    val itemId: String = "",
    val accountId: String = "",
    val description: String = "",
    val quantity: String = "1",
    val unitPrice: String = "0.00",
    val discountAmount: String = "0.00",
    val taxRatePercent: String = "0.00",
    val debitAmount: String = "0.00",
    val creditAmount: String = "0.00",
    val batchCode: String = "",
    val expiryIso: String = ""
)

@Stable
private class VoucherEditorFormState(
    existingVoucher: Voucher?,
    existingLines: List<VoucherLine>,
    initialType: VoucherType,
    today: String,
    accounts: List<Account>,
    warehouses: List<Warehouse>,
    priceLists: List<PriceList>
) {
    var voucherType by mutableStateOf(existingVoucher?.voucherType ?: initialType)
    var voucherNumber by mutableStateOf(existingVoucher?.voucherNumber.orEmpty())
    var dateIso by mutableStateOf(existingVoucher?.dateIso ?: today)
    var dueDateIso by mutableStateOf(existingVoucher?.dueDateIso.orEmpty())
    var partyId by mutableStateOf(existingVoucher?.partyId.orEmpty())
    var accountId by mutableStateOf(
        existingVoucher?.accountId?.takeIf { it.isNotBlank() }
            ?: accounts.firstOrNull { it.subType == AccountSubType.CASH }?.id.orEmpty()
    )
    var targetAccountId by mutableStateOf(
        existingVoucher?.targetAccountId?.takeIf { it.isNotBlank() }
            ?: accounts.firstOrNull { it.subType == AccountSubType.BANK }?.id.orEmpty()
    )
    var warehouseId by mutableStateOf(
        existingVoucher?.warehouseId?.takeIf { it.isNotBlank() }
            ?: warehouses.firstOrNull { it.defaultWarehouse }?.id
            ?: warehouses.firstOrNull()?.id.orEmpty()
    )
    var targetWarehouseId by mutableStateOf(existingVoucher?.targetWarehouseId.orEmpty())
    var priceListId by mutableStateOf(
        existingVoucher?.priceListId?.takeIf { it.isNotBlank() }
            ?: priceLists.firstOrNull { it.active }?.id.orEmpty()
    )
    var paymentModeId by mutableStateOf(existingVoucher?.paymentModeId.orEmpty())
    var simpleAmount by mutableStateOf(existingVoucher?.totalAmount ?: "0.00")
    var referenceNo by mutableStateOf(existingVoucher?.referenceNo.orEmpty())
    var notes by mutableStateOf(existingVoucher?.notes.orEmpty())
    var lines by mutableStateOf(
        if (existingLines.isNotEmpty()) {
            existingLines.map {
                EditableLine(
                    id = it.id,
                    itemId = it.itemId,
                    accountId = it.accountId,
                    description = it.description,
                    quantity = it.quantity,
                    unitPrice = it.unitPrice,
                    discountAmount = it.discountAmount,
                    taxRatePercent = it.taxRatePercent,
                    debitAmount = it.debitAmount,
                    creditAmount = it.creditAmount,
                    batchCode = it.batchCode,
                    expiryIso = it.expiryIso
                )
            }
        } else emptyList()
    )
    var pickDate by mutableStateOf(false)
    var pickDueDate by mutableStateOf(false)
    var showLineDialog by mutableStateOf(false)
    var editingLineIndex by mutableStateOf<Int?>(null)
    var validationError by mutableStateOf("")
}

@Stable
private class VoucherLineFormState(
    private val voucherType: VoucherType,
    private val existingLine: EditableLine?,
    items: List<Item>,
    accounts: List<Account>,
    priceList: PriceList?
) {
    val initialItemId = existingLine?.itemId ?: items.firstOrNull()?.id.orEmpty()
    val initialItem = items.firstOrNull { it.id == initialItemId }

    var selectedItemId by mutableStateOf(initialItemId)
    var selectedAccountId by mutableStateOf(
        existingLine?.accountId?.takeIf { it.isNotBlank() } ?: accounts.firstOrNull()?.id.orEmpty()
    )
    var description by mutableStateOf(existingLine?.description.orEmpty())
    var qty by mutableStateOf(existingLine?.quantity ?: "1")
    var selectedUnitSymbol by mutableStateOf(initialItem?.unit ?: "PCS")
    var price by mutableStateOf(resolveInitialPrice(initialItemId, initialItem, priceList))
    var discount by mutableStateOf(existingLine?.discountAmount ?: "0.00")
    var taxRate by mutableStateOf(resolveInitialTaxRate(initialItemId, initialItem))
    var taxInclusive by mutableStateOf(false)
    var debit by mutableStateOf(existingLine?.debitAmount ?: "0.00")
    var credit by mutableStateOf(existingLine?.creditAmount ?: "0.00")
    var batchCode by mutableStateOf(existingLine?.batchCode.orEmpty())
    var expiryIso by mutableStateOf(existingLine?.expiryIso.orEmpty())

    private fun resolveInitialPrice(itemId: String, item: Item?, priceList: PriceList?): String {
        if (existingLine != null && existingLine.itemId == itemId) return existingLine.unitPrice
        return when {
            item == null -> "0.00"
            voucherType.category == VoucherCategory.PURCHASES || voucherType == VoucherType.STOCK_ADJUSTMENT -> item.costPrice
            else -> resolveItemPriceForList(item, priceList)
        }
    }

    private fun resolveInitialTaxRate(itemId: String, item: Item?): String {
        if (existingLine != null && existingLine.itemId == itemId) return existingLine.taxRatePercent
        return item?.taxRatePercent ?: "0.00"
    }

    fun selectItem(itemId: String, items: List<Item>, priceList: PriceList?) {
        selectedItemId = itemId
        val item = items.firstOrNull { it.id == itemId }
        selectedUnitSymbol = item?.unit ?: "PCS"
        price = resolveInitialPrice(itemId, item, priceList)
        taxRate = resolveInitialTaxRate(itemId, item)
    }

    fun updateForPriceList(items: List<Item>, priceList: PriceList?) {
        val item = items.firstOrNull { it.id == selectedItemId }
        price = resolveInitialPrice(selectedItemId, item, priceList)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherEditorScreen(
    state: NexbookUiState,
    voucherId: String?,
    initialType: VoucherType,
    onBack: () -> Unit,
    onSave: (Voucher, List<VoucherLine>) -> Unit
) {
    val company = state.activeCompany ?: return
    val sem = LocalNexbookColors.current
    val cur = company.currencyCode
    val existingVoucher = remember(voucherId, state.vouchers) {
        voucherId?.let { id -> state.vouchers.firstOrNull { it.id == id } }
    }
    val existingLines = remember(voucherId, state.voucherLines) {
        if (voucherId == null) emptyList()
        else state.voucherLines.filter { it.voucherId == voucherId }.sortedBy { it.lineIndex }
    }

    val isReadOnlyPosted = existingVoucher?.status == VoucherStatus.POSTED || existingVoucher?.status == VoucherStatus.REVERSED
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val voucherKey = existingVoucher?.id
    val form = remember(voucherKey) {
        VoucherEditorFormState(
            existingVoucher = existingVoucher,
            existingLines = existingLines,
            initialType = initialType,
            today = today,
            accounts = state.accounts,
            warehouses = state.warehouses,
            priceLists = state.priceLists
        )
    }

    val isAmountOnly = form.voucherType in setOf(
        VoucherType.RECEIPT, VoucherType.PAYMENT, VoucherType.CASH_TRANSFER, VoucherType.BANK_TRANSFER
    )
    val isJournal = form.voucherType == VoucherType.JOURNAL
    val isStockTransfer = form.voucherType == VoucherType.STOCK_TRANSFER
    val needsParty = form.voucherType in setOf(
        VoucherType.SALES_INVOICE, VoucherType.SALES_RETURN, VoucherType.QUOTATION,
        VoucherType.PURCHASE_INVOICE, VoucherType.PURCHASE_RETURN, VoucherType.RECEIPT, VoucherType.PAYMENT
    )

    val computedSubtotal = remember(form.lines, form.simpleAmount, isAmountOnly, isJournal) {
        when {
            isAmountOnly -> Money.parse(form.simpleAmount)
            isJournal -> form.lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
            else -> form.lines.fold(BigDecimal.ZERO) { s, l ->
                s.add(Money.scale(Money.parseQty(l.quantity).multiply(Money.parse(l.unitPrice))))
            }
        }
    }
    val computedDiscount = remember(form.lines, isAmountOnly, isJournal) {
        if (isAmountOnly || isJournal) BigDecimal.ZERO
        else form.lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.discountAmount)) }
    }
    val computedTax = remember(form.lines, isAmountOnly, isJournal) {
        if (isAmountOnly || isJournal) BigDecimal.ZERO
        else form.lines.fold(BigDecimal.ZERO) { s, l ->
            val base = Money.scale(Money.parseQty(l.quantity).multiply(Money.parse(l.unitPrice)).subtract(Money.parse(l.discountAmount)).max(BigDecimal.ZERO))
            s.add(Money.scale(base.multiply(Money.parse(l.taxRatePercent)).divide(BigDecimal(100), 6, RoundingMode.HALF_UP)))
        }
    }
    val computedTotal = remember(computedSubtotal, computedDiscount, computedTax, isAmountOnly, isJournal) {
        if (isAmountOnly || isJournal) Money.scale(computedSubtotal)
        else Money.scale(computedSubtotal.subtract(computedDiscount).add(computedTax).max(BigDecimal.ZERO))
    }

    if (form.pickDate) {
        NexbookDatePickerDialog(initialIso = form.dateIso, onDismiss = { form.pickDate = false }) {
            form.dateIso = it
            form.pickDate = false
        }
    }
    if (form.pickDueDate) {
        NexbookDatePickerDialog(initialIso = form.dueDateIso.ifBlank { form.dateIso }, onDismiss = { form.pickDueDate = false }) {
            form.dueDateIso = it
            form.pickDueDate = false
        }
    }

    val activeSeries = remember(state.voucherSeries, form.voucherType) {
        state.voucherSeries.firstOrNull { it.active && it.voucherType == form.voucherType }
    }
    val seriesPreview = remember(activeSeries, form.voucherType) {
        if (activeSeries != null) {
            val padded = activeSeries.nextNumber.toString().padStart(activeSeries.paddingLength, '0')
            "${activeSeries.prefix}$padded${activeSeries.suffix}"
        } else {
            "${form.voucherType.prefix}-0001"
        }
    }
    val activePriceList = remember(state.priceLists, form.priceListId) {
        state.priceLists.firstOrNull { it.id == form.priceListId }
    }

    if (form.showLineDialog) {
        val targetIndex = form.editingLineIndex
        val existingLine = targetIndex?.let { form.lines.getOrNull(it) }
        VoucherLineEditorDialog(
            voucherType = form.voucherType,
            items = state.items.filter { !it.archived },
            accounts = state.accounts.filter { !it.archived },
            units = state.units.filter { it.active },
            taxRates = state.taxRates.filter { it.active },
            priceList = activePriceList,
            existingLine = existingLine,
            onDismiss = {
                form.showLineDialog = false
                form.editingLineIndex = null
            },
            onSave = { savedLine ->
                form.lines = if (targetIndex != null && targetIndex in form.lines.indices) {
                    form.lines.mapIndexed { idx, line -> if (idx == targetIndex) savedLine else line }
                } else {
                    form.lines + savedLine
                }
                form.showLineDialog = false
                form.editingLineIndex = null
            },
            onDelete = if (targetIndex != null) {
                {
                    form.lines = form.lines.filterIndexed { idx, _ -> idx != targetIndex }
                    form.showLineDialog = false
                    form.editingLineIndex = null
                }
            } else null
        )
    }

    fun submit(targetStatus: VoucherStatus) {
        form.validationError = ""
        if (isReadOnlyPosted) {
            form.validationError = "Posted or reversed vouchers cannot be edited in place. Use Reverse on the voucher detail screen."
            return
        }
        if (isAmountOnly && computedTotal <= BigDecimal.ZERO) {
            form.validationError = "Amount must be greater than zero."
            return
        }
        if (isStockTransfer) {
            if (form.warehouseId.isBlank() || form.targetWarehouseId.isBlank() || form.warehouseId == form.targetWarehouseId) {
                form.validationError = "Select two different source and destination warehouses."
                return
            }
        }
        if (isJournal) {
            val dr = form.lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
            val cr = form.lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)) }
            if (dr <= BigDecimal.ZERO || Money.scale(dr).compareTo(Money.scale(cr)) != 0) {
                form.validationError = "Journal Debits (${Money.formatPlain(dr)}) must equal Credits (${Money.formatPlain(cr)}) and exceed 0."
                return
            }
        } else if (!isAmountOnly && form.lines.isEmpty()) {
            form.validationError = "Add at least one line item."
            return
        }

        val finalVoucher = Voucher(
            id = existingVoucher?.id.orEmpty(),
            userId = state.uid,
            companyId = company.id,
            voucherNumber = form.voucherNumber.trim(),
            voucherType = form.voucherType,
            status = targetStatus,
            dateIso = form.dateIso,
            dueDateIso = form.dueDateIso,
            partyId = form.partyId,
            accountId = form.accountId,
            targetAccountId = form.targetAccountId,
            warehouseId = form.warehouseId,
            targetWarehouseId = form.targetWarehouseId,
            subtotalAmount = Money.toCanonical(computedSubtotal),
            discountAmount = Money.toCanonical(computedDiscount),
            taxAmount = Money.toCanonical(computedTax),
            totalAmount = Money.toCanonical(computedTotal),
            notes = form.notes.trim(),
            referenceNo = form.referenceNo.trim(),
            paymentModeId = form.paymentModeId,
            priceListId = form.priceListId
        )
        val builtLines = form.lines.mapIndexed { idx, l ->
            val qty = Money.parseQty(l.quantity)
            val price = Money.parse(l.unitPrice)
            val disc = Money.parse(l.discountAmount)
            val rate = Money.parse(l.taxRatePercent)
            val base = Money.scale(qty.multiply(price).subtract(disc).max(BigDecimal.ZERO))
            val tax = Money.scale(base.multiply(rate).divide(BigDecimal(100), 6, RoundingMode.HALF_UP))
            val lineTotal = Money.scale(base.add(tax))
            VoucherLine(
                id = l.id,
                userId = state.uid,
                companyId = company.id,
                voucherId = finalVoucher.id,
                lineIndex = idx,
                itemId = l.itemId,
                accountId = l.accountId,
                description = l.description,
                quantity = Money.toCanonicalQty(qty),
                unitPrice = Money.toCanonical(price),
                discountAmount = Money.toCanonical(disc),
                taxRatePercent = Money.toCanonical(rate),
                taxAmount = Money.toCanonical(tax),
                lineTotal = Money.toCanonical(lineTotal),
                debitAmount = Money.toCanonical(Money.parse(l.debitAmount)),
                creditAmount = Money.toCanonical(Money.parse(l.creditAmount)),
                batchCode = l.batchCode,
                expiryIso = l.expiryIso
            )
        }
        onSave(finalVoucher, builtLines)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (existingVoucher == null) "New ${form.voucherType.label}" else "Edit ${existingVoucher.voucherNumber}") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("voucher_editor_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp)
            ) {
                if (isReadOnlyPosted) {
                    Card(colors = CardDefaults.cardColors(containerColor = sem.warningContainer), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "This voucher is ${existingVoucher.status.label}. Reverse it to make corrections.",
                            style = MaterialTheme.typography.bodySmall,
                            color = sem.onWarningContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                ResponsiveTwoColumnRow(
                    first = {
                        OutlinedTextField(
                            value = form.voucherNumber,
                            onValueChange = { form.voucherNumber = it },
                            label = { Text("Voucher # (Auto if blank)") },
                            placeholder = { Text(seriesPreview) },
                            supportingText = if (form.voucherNumber.isBlank()) ({ Text("Next series #: $seriesPreview") }) else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    second = {
                        OutlinedButton(
                            onClick = { form.pickDate = true },
                            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("voucher_date_picker_button")
                        ) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(form.dateIso)
                        }
                    }
                )

                if (needsParty) {
                    EntitySelectorField(
                        label = if (form.voucherType.category == VoucherCategory.PURCHASES || form.voucherType == VoucherType.PAYMENT) "Supplier / Party" else "Customer / Party",
                        selectedLabel = state.parties.firstOrNull { it.id == form.partyId }?.name ?: "Walk-in / None Selected",
                        options = listOf("" to "Walk-in / None") + state.parties.filter { !it.archived }.map { it.id to "${it.name} (${it.type.label})" },
                        onSelected = { form.partyId = it }
                    )
                }

                if (form.voucherType in setOf(VoucherType.SALES_INVOICE, VoucherType.SALES_RETURN, VoucherType.QUOTATION) && state.priceLists.any { it.active }) {
                    val activeLists = state.priceLists.filter { it.active }
                    EntitySelectorField(
                        label = "Price List",
                        selectedLabel = activePriceList?.let { "${it.name} (${it.code})" } ?: "Standard Catalog Price",
                        options = listOf("" to "Standard Catalog Price") + activeLists.map { it.id to "${it.name} (${it.percentageAdjustment}%)" },
                        onSelected = { newPlId ->
                            form.priceListId = newPlId
                            val pl = activeLists.firstOrNull { it.id == newPlId }
                            val itemsById = state.items.associateBy { it.id }
                            form.lines = form.lines.map { line ->
                                val item = itemsById[line.itemId]
                                if (item != null) {
                                    line.copy(unitPrice = resolveItemPriceForList(item, pl))
                                } else line
                            }
                        }
                    )
                }

                if (form.voucherType in setOf(VoucherType.SALES_INVOICE, VoucherType.PURCHASE_INVOICE, VoucherType.QUOTATION)) {
                    OutlinedButton(
                        onClick = { form.pickDueDate = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (form.dueDateIso.isBlank()) "Set Due / Valid Until Date (Optional)" else "Due Date: ${form.dueDateIso}")
                    }
                }

                if ((isAmountOnly || form.voucherType in setOf(VoucherType.SALES_INVOICE, VoucherType.PURCHASE_INVOICE)) && state.paymentModes.any { it.active }) {
                    val activeModes = state.paymentModes.filter { it.active }
                    EntitySelectorField(
                        label = "Payment Mode (Optional)",
                        selectedLabel = activeModes.firstOrNull { it.id == form.paymentModeId }?.let { "${it.name} (${it.modeType.label})" } ?: "Default / Manual Account",
                        options = listOf("" to "Default / Manual Account") + activeModes.map { it.id to "${it.name} (${it.modeType.label})" },
                        onSelected = { pmId ->
                            form.paymentModeId = pmId
                            val mode = activeModes.firstOrNull { it.id == pmId }
                            if (mode != null && mode.linkedAccountId.isNotBlank()) {
                                form.accountId = mode.linkedAccountId
                            }
                        }
                    )
                }

                // Accounts & Warehouses
                if (isAmountOnly || form.voucherType in setOf(VoucherType.SALES_INVOICE, VoucherType.SALES_RETURN, VoucherType.PURCHASE_INVOICE, VoucherType.PURCHASE_RETURN)) {
                    EntitySelectorField(
                        label = when (form.voucherType) {
                            VoucherType.RECEIPT -> "Deposit Into (Cash / Bank)"
                            VoucherType.PAYMENT -> "Pay From (Cash / Bank)"
                            VoucherType.CASH_TRANSFER, VoucherType.BANK_TRANSFER -> "Source Account"
                            else -> "Settlement / Party Account (Optional override)"
                        },
                        selectedLabel = state.accounts.firstOrNull { it.id == form.accountId }?.let { "${it.code} ${it.name}" } ?: "Default (AR / AP / Cash)",
                        options = listOf("" to "Default (AR / AP / Cash)") + state.accounts.filter { !it.archived }.map { it.id to "${it.code} ${it.name}" },
                        onSelected = { form.accountId = it }
                    )
                }

                if (isAmountOnly) {
                    EntitySelectorField(
                        label = when (form.voucherType) {
                            VoucherType.RECEIPT -> "Received From Account (AR / Income)"
                            VoucherType.PAYMENT -> "Paid For Account (AP / Expense)"
                            else -> "Destination Account"
                        },
                        selectedLabel = state.accounts.firstOrNull { it.id == form.targetAccountId }?.let { "${it.code} ${it.name}" } ?: "Auto-resolve from Party/Expense",
                        options = listOf("" to "Auto-resolve") + state.accounts.filter { !it.archived }.map { it.id to "${it.code} ${it.name}" },
                        onSelected = { form.targetAccountId = it }
                    )
                    OutlinedTextField(
                        value = form.simpleAmount,
                        onValueChange = { form.simpleAmount = it },
                        label = { Text("Amount ($cur) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("voucher_simple_amount_input")
                    )
                }

                if (form.voucherType in setOf(
                        VoucherType.SALES_INVOICE, VoucherType.SALES_RETURN, VoucherType.PURCHASE_INVOICE,
                        VoucherType.PURCHASE_RETURN, VoucherType.STOCK_ADJUSTMENT, VoucherType.STOCK_TRANSFER
                    )
                ) {
                    EntitySelectorField(
                        label = if (isStockTransfer) "Source Warehouse *" else "Warehouse",
                        selectedLabel = state.warehouses.firstOrNull { it.id == form.warehouseId }?.name ?: "Select Warehouse",
                        options = state.warehouses.filter { !it.archived }.map { it.id to "${it.name} (${it.code})" },
                        onSelected = { form.warehouseId = it }
                    )
                }

                if (isStockTransfer) {
                    EntitySelectorField(
                        label = "Destination Warehouse *",
                        selectedLabel = state.warehouses.firstOrNull { it.id == form.targetWarehouseId }?.name ?: "Select Destination Warehouse",
                        options = state.warehouses.filter { !it.archived && it.id != form.warehouseId }.map { it.id to "${it.name} (${it.code})" },
                        onSelected = { form.targetWarehouseId = it }
                    )
                }

                if (!isAmountOnly) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isJournal) "Journal Lines (DR / CR)" else "Line Items", style = MaterialTheme.typography.titleMedium)
                        FilledTonalButton(
                            onClick = {
                                form.editingLineIndex = null
                                form.showLineDialog = true
                            },
                            enabled = !isReadOnlyPosted,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("add_voucher_line_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isJournal) "Add Entry Line" else "Add Line")
                        }
                    }

                    if (form.lines.isEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "No lines added yet. Tap \"Add Line\" to add products or accounts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        form.lines.forEachIndexed { idx, l ->
                            Card(
                                onClick = {
                                    if (!isReadOnlyPosted) {
                                        form.editingLineIndex = idx
                                        form.showLineDialog = true
                                    }
                                },
                                enabled = !isReadOnlyPosted,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth().testTag("voucher_line_card_$idx")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        if (isJournal) {
                                            val accLabel = state.accounts.firstOrNull { it.id == l.accountId }?.let { "${it.code} ${it.name}" } ?: l.accountId
                                            Text(accLabel, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Dr: ${l.debitAmount} | Cr: ${l.creditAmount} ${if (l.description.isNotBlank()) "• ${l.description}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            val itemLabel = state.items.firstOrNull { it.id == l.itemId }?.name ?: l.description.ifBlank { "Custom Line" }
                                            Text(itemLabel, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Qty ${l.quantity} × ${l.unitPrice} • Tax ${l.taxRatePercent}% • Disc ${l.discountAmount}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (l.batchCode.isNotBlank()) {
                                                Text("Batch: ${l.batchCode} ${l.expiryIso}", style = MaterialTheme.typography.labelSmall, color = sem.info)
                                            }
                                        }
                                    }
                                    if (!isReadOnlyPosted) {
                                        IconButton(
                                            onClick = {
                                                form.editingLineIndex = idx
                                                form.showLineDialog = true
                                            },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit Line")
                                        }
                                        IconButton(
                                            onClick = { form.lines = form.lines.filterIndexed { i, _ -> i != idx } },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove Line", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ResponsiveTwoColumnRow(
                    leftWeight = 1f,
                    rightWeight = 1.4f,
                    first = {
                        OutlinedTextField(
                            value = form.referenceNo,
                            onValueChange = { form.referenceNo = it },
                            label = { Text("Reference / PO #") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    second = {
                        OutlinedTextField(
                            value = form.notes,
                            onValueChange = { form.notes = it },
                            label = { Text("Notes / Narration") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )

                // Totals Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
                        if (!isAmountOnly && !isJournal) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Subtotal", style = MaterialTheme.typography.bodySmall)
                                Text(Money.format(computedSubtotal, cur), style = MaterialTheme.typography.bodySmall)
                            }
                            if (computedDiscount > BigDecimal.ZERO) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Discount", style = MaterialTheme.typography.bodySmall)
                                    Text("-${Money.format(computedDiscount, cur)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (computedTax > BigDecimal.ZERO) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Tax", style = MaterialTheme.typography.bodySmall)
                                    Text(Money.format(computedTax, cur), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isJournal) "Total Balanced Entry" else "Grand Total", style = MaterialTheme.typography.titleMedium)
                            FittedMoneyText(text = Money.format(computedTotal, cur), color = MaterialTheme.colorScheme.primary, maxFontSize = 18.sp)
                        }
                    }
                }

                if (form.validationError.isNotBlank()) {
                    Text(form.validationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                if (!isReadOnlyPosted) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (form.voucherType != VoucherType.QUOTATION) {
                            OutlinedButton(
                                onClick = { submit(VoucherStatus.DRAFT) },
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("save_draft_voucher_button")
                            ) {
                                Text("Save Draft")
                            }
                        }
                        Button(
                            onClick = { submit(VoucherStatus.POSTED) },
                            modifier = Modifier.weight(1.4f).heightIn(min = 50.dp).testTag("post_voucher_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (form.voucherType == VoucherType.QUOTATION) "Save Quotation" else "Post Voucher")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntitySelectorField(
    label: String,
    selectedLabel: String,
    options: List<Pair<String, String>>,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .let { base -> if (testTag != null) base.testTag(testTag) else base }
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            options.forEach { (id, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        onSelected(id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoucherLineEditorDialog(
    voucherType: VoucherType,
    items: List<Item>,
    accounts: List<Account>,
    units: List<UnitOfMeasure>,
    taxRates: List<TaxRate>,
    priceList: PriceList?,
    existingLine: EditableLine? = null,
    onDismiss: () -> Unit,
    onSave: (EditableLine) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val isJournal = voucherType == VoucherType.JOURNAL
    val form = remember(existingLine) {
        VoucherLineFormState(voucherType, existingLine, items, accounts, priceList)
    }

    val priceListKey = priceList?.id
    LaunchedEffect(priceListKey) {
        form.updateForPriceList(items, priceList)
    }

    val selectedItem = remember(form.selectedItemId, items) {
        items.firstOrNull { it.id == form.selectedItemId }
    }
    val activeUnit = remember(form.selectedUnitSymbol, units) {
        units.firstOrNull { it.symbol.equals(form.selectedUnitSymbol, true) }
    }
    val itemBaseUnit = remember(selectedItem?.unit, units) {
        units.firstOrNull { it.symbol.equals(selectedItem?.unit.orEmpty(), true) }
    }
    val conversionFactor = remember(activeUnit, itemBaseUnit, selectedItem) {
        if (selectedItem == null || activeUnit == null || activeUnit.symbol.equals(selectedItem.unit, true)) {
            BigDecimal.ONE
        } else if (itemBaseUnit != null && activeUnit.baseUnitId == itemBaseUnit.id) {
            Money.parseQty(activeUnit.conversionFactor).max(BigDecimal.ONE)
        } else {
            BigDecimal.ONE
        }
    }
    val convertedBaseQty = remember(form.qty, conversionFactor) {
        Money.scaleQty(Money.parseQty(form.qty).multiply(conversionFactor))
    }

    NexbookFormDialog(
        title = when {
            isJournal && existingLine != null -> "Edit Journal Line"
            isJournal -> "Add Journal Line"
            existingLine != null -> "Edit Line Item"
            else -> "Add Line Item"
        },
        onDismiss = onDismiss,
        onSave = {
            val baseName = form.description.ifBlank { selectedItem?.name.orEmpty() }
            val finalDesc = if (!isJournal && conversionFactor.compareTo(BigDecimal.ONE) != 0 && selectedItem != null) {
                "$baseName (${form.qty} ${form.selectedUnitSymbol})"
            } else baseName

            val enteredPrice = Money.parse(form.price)
            val rate = Money.parse(form.taxRate)
            val finalUnitPrice = if (!isJournal && form.taxInclusive && rate > BigDecimal.ZERO) {
                val divisor = BigDecimal.ONE.add(rate.divide(BigDecimal(100), 6, RoundingMode.HALF_UP))
                Money.toCanonical(Money.scale(enteredPrice.divide(divisor, 6, RoundingMode.HALF_UP)))
            } else {
                Money.toCanonical(enteredPrice)
            }

            onSave(
                EditableLine(
                    id = existingLine?.id.orEmpty(),
                    itemId = if (isJournal) "" else form.selectedItemId,
                    accountId = if (isJournal) form.selectedAccountId else "",
                    description = finalDesc,
                    quantity = if (isJournal) form.qty else Money.toCanonicalQty(convertedBaseQty),
                    unitPrice = finalUnitPrice,
                    discountAmount = form.discount,
                    taxRatePercent = form.taxRate,
                    debitAmount = form.debit,
                    creditAmount = form.credit,
                    batchCode = form.batchCode,
                    expiryIso = form.expiryIso
                )
            )
        },
        saveLabel = if (existingLine == null) "Add Line" else "Update Line",
        saveTestTag = "voucher_line_save_button",
        secondaryDestructiveLabel = if (existingLine != null && onDelete != null) "Remove" else null,
        onSecondaryDestructive = onDelete
    ) {
        if (isJournal) {
            EntitySelectorField(
                label = "Account",
                selectedLabel = accounts.firstOrNull { it.id == form.selectedAccountId }?.let { "${it.code} ${it.name}" } ?: "Select Account",
                options = accounts.map { it.id to "${it.code} ${it.name}" },
                onSelected = { form.selectedAccountId = it }
            )
            OutlinedTextField(
                value = form.description,
                onValueChange = { form.description = it },
                label = { Text("Memo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ResponsiveTwoColumnRow(
                first = {
                    OutlinedTextField(
                        value = form.debit,
                        onValueChange = { form.debit = it },
                        label = { Text("Debit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = form.credit,
                        onValueChange = { form.credit = it },
                        label = { Text("Credit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        } else {
            if (items.isNotEmpty()) {
                EntitySelectorField(
                    label = "Item (or Custom Description)",
                    selectedLabel = selectedItem?.let { "${it.sku} • ${it.name}" } ?: "Custom / Service Line",
                    options = (listOf("" to "Custom / Service Line") + items.map { it.id to "${it.sku} • ${it.name}" }),
                    onSelected = { form.selectItem(it, items, priceList) }
                )
            }
            OutlinedTextField(
                value = form.description,
                onValueChange = { form.description = it },
                label = { Text("Description (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (units.isNotEmpty() && selectedItem != null) {
                val compatibleUnits = units.filter {
                    it.symbol.equals(selectedItem.unit, true) ||
                        (itemBaseUnit != null && it.baseUnitId == itemBaseUnit.id)
                }.ifEmpty { units }
                EntitySelectorField(
                    label = "Unit",
                    selectedLabel = compatibleUnits.firstOrNull { it.symbol.equals(form.selectedUnitSymbol, true) }?.let { "${it.name} (${it.symbol})" }
                        ?: form.selectedUnitSymbol,
                    options = compatibleUnits.map { u ->
                        val factorTxt = if (u.baseUnitId.isNotBlank() && u.baseUnitId == itemBaseUnit?.id) " (×${u.conversionFactor})" else ""
                        u.symbol to "${u.name} (${u.symbol})$factorTxt"
                    },
                    onSelected = { form.selectedUnitSymbol = it }
                )
            }
            ResponsiveTwoColumnRow(
                first = {
                    OutlinedTextField(
                        value = form.qty,
                        onValueChange = { form.qty = it },
                        label = { Text(if (voucherType == VoucherType.STOCK_ADJUSTMENT) "Qty Delta (+/-)" else "Quantity (${form.selectedUnitSymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = form.price,
                        onValueChange = { form.price = it },
                        label = { Text("Rate / ${selectedItem?.unit ?: form.selectedUnitSymbol}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
            if (conversionFactor.compareTo(BigDecimal.ONE) != 0 && selectedItem != null) {
                Text(
                    text = "Converts to ${Money.formatQty(convertedBaseQty)} ${selectedItem.unit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (taxRates.isNotEmpty()) {
                val matchedTax = taxRates.firstOrNull { Money.parse(it.ratePercent).compareTo(Money.parse(form.taxRate)) == 0 }
                EntitySelectorField(
                    label = "Tax Rate Preset",
                    selectedLabel = matchedTax?.let { "${it.name} (${it.ratePercent}%${if (it.inclusive) " Incl." else ""})" } ?: "Custom (${form.taxRate}%)",
                    options = taxRates.map { it.id to "${it.name} (${it.ratePercent}%${if (it.inclusive) " Incl." else ""})" },
                    onSelected = { tid ->
                        taxRates.firstOrNull { it.id == tid }?.let {
                            form.taxRate = it.ratePercent
                            form.taxInclusive = it.inclusive
                        }
                    }
                )
            }
            ResponsiveTwoColumnRow(
                first = {
                    OutlinedTextField(
                        value = form.discount,
                        onValueChange = { form.discount = it },
                        label = { Text("Discount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = form.taxRate,
                        onValueChange = { form.taxRate = it },
                        label = { Text("Tax %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Rate Includes Tax", style = MaterialTheme.typography.bodySmall)
                Switch(checked = form.taxInclusive, onCheckedChange = { form.taxInclusive = it })
            }
            if (selectedItem?.trackBatch == true && selectedItem.itemType == ItemType.GOODS) {
                ResponsiveTwoColumnRow(
                    first = {
                        OutlinedTextField(
                            value = form.batchCode,
                            onValueChange = { form.batchCode = it },
                            label = { Text("Batch / Lot #") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    second = {
                        OutlinedTextField(
                            value = form.expiryIso,
                            onValueChange = { form.expiryIso = it },
                            label = { Text("Expiry (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )
            }
        }
    }
}
