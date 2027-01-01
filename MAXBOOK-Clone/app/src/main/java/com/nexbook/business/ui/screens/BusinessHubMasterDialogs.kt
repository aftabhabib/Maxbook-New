package com.nexbook.business.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.NexbookConfirmDeleteDialog
import com.nexbook.business.ui.components.NexbookFormDialog
import com.nexbook.business.ui.components.ResponsiveTwoColumnRow

@Composable
fun MasterDetailDialog(
    title: String,
    subtitle: String,
    details: List<Pair<String, String>>,
    usageLabel: String,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        NexbookConfirmDeleteDialog(
            title = "Delete $title?",
            message = "$usageLabel. Records referenced in active transactions or masters are protected from deletion.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }

    NexbookFormDialog(
        title = title,
        subtitle = subtitle,
        onDismiss = onDismiss,
        onSave = if (canEdit) onEdit else null,
        saveLabel = "Edit",
        cancelLabel = "Close",
        secondaryDestructiveLabel = if (canEdit) "Delete" else null,
        onSecondaryDestructive = if (canEdit) ({ confirmDelete = true }) else null
    ) {
        details.filter { it.second.isNotBlank() }.forEach { (k, v) ->
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.9f))
                Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.1f))
            }
        }
        HorizontalDivider()
        Text(usageLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun PartyGroupEditorDialog(
    uid: String,
    companyId: String,
    existing: PartyGroup?,
    onDismiss: () -> Unit,
    onSave: (PartyGroup) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var discount by remember(existing?.id) { mutableStateOf(existing?.defaultDiscountPercent ?: "0.00") }
    var creditLimit by remember(existing?.id) { mutableStateOf(existing?.defaultCreditLimit ?: "0.00") }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
    var err by remember { mutableStateOf("") }

    NexbookFormDialog(
        title = if (existing == null) "New Party Group" else "Edit Party Group",
        onDismiss = onDismiss,
        errorMessage = err,
        onSave = {
            if (name.isBlank()) {
                err = "Group name is required."
                return@NexbookFormDialog
            }
            val base = existing ?: PartyGroup("", uid, companyId, name.trim())
            onSave(
                base.copy(
                    name = name.trim(),
                    description = description.trim(),
                    defaultDiscountPercent = Money.toCanonical(Money.parse(discount)),
                    defaultCreditLimit = Money.toCanonical(Money.parse(creditLimit)),
                    active = active
                )
            )
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it; err = "" }, label = { Text("Group Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = discount,
                    onValueChange = { discount = it },
                    label = { Text("Default Disc %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = creditLimit,
                    onValueChange = { creditLimit = it },
                    label = { Text("Credit Limit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = active, onCheckedChange = { active = it })
        }
    }
}

@Composable
fun ItemCategoryEditorDialog(
    uid: String,
    companyId: String,
    allCategories: List<ItemCategory>,
    existing: ItemCategory?,
    onDismiss: () -> Unit,
    onSave: (ItemCategory) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var parentId by remember(existing?.id) { mutableStateOf(existing?.parentCategoryId.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
    var err by remember { mutableStateOf("") }

    val parents = remember(allCategories, existing?.id) {
        allCategories.filter { it.id != existing?.id && it.parentCategoryId.isBlank() }
    }

    NexbookFormDialog(
        title = if (existing == null) "New Item Category" else "Edit Category",
        onDismiss = onDismiss,
        errorMessage = err,
        onSave = {
            if (name.isBlank()) {
                err = "Category name is required."
                return@NexbookFormDialog
            }
            val parentName = parents.firstOrNull { it.id == parentId }?.name.orEmpty()
            val base = existing ?: ItemCategory("", uid, companyId, name.trim())
            onSave(
                base.copy(
                    name = name.trim(),
                    parentCategoryId = parentId,
                    parentCategoryName = parentName,
                    description = description.trim(),
                    active = active
                )
            )
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it; err = "" }, label = { Text("Category Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (parents.isNotEmpty()) {
            EntitySelectorField(
                label = "Parent Category (Optional)",
                selectedLabel = parents.firstOrNull { it.id == parentId }?.name ?: "Top-Level Category",
                options = listOf("" to "Top-Level Category") + parents.map { it.id to it.name },
                onSelected = { parentId = it }
            )
        }
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = active, onCheckedChange = { active = it })
        }
    }
}

@Composable
fun UnitOfMeasureEditorDialog(
    uid: String,
    companyId: String,
    allUnits: List<UnitOfMeasure>,
    existing: UnitOfMeasure?,
    onDismiss: () -> Unit,
    onSave: (UnitOfMeasure) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var symbol by remember(existing?.id) { mutableStateOf(existing?.symbol.orEmpty()) }
    var baseUnitId by remember(existing?.id) { mutableStateOf(existing?.baseUnitId.orEmpty()) }
    var factor by remember(existing?.id) { mutableStateOf(existing?.conversionFactor ?: "1.000") }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
    var err by remember { mutableStateOf("") }

    val baseCandidates = remember(allUnits, existing?.id) {
        allUnits.filter { it.id != existing?.id && it.baseUnitId.isBlank() }
    }

    NexbookFormDialog(
        title = if (existing == null) "New Unit of Measure" else "Edit Unit",
        onDismiss = onDismiss,
        errorMessage = err,
        onSave = {
            if (name.isBlank() || symbol.isBlank()) {
                err = "Unit name and symbol are required."
                return@NexbookFormDialog
            }
            val base = existing ?: UnitOfMeasure("", uid, companyId, name.trim(), symbol.trim().uppercase())
            onSave(
                base.copy(
                    name = name.trim(),
                    symbol = symbol.trim().uppercase(),
                    baseUnitId = baseUnitId,
                    conversionFactor = if (baseUnitId.isBlank()) "1.000" else Money.toCanonicalQty(Money.parseQty(factor).coerceAtLeast(java.math.BigDecimal.ONE)),
                    active = active
                )
            )
        }
    ) {
        ResponsiveTwoColumnRow(
            leftWeight = 1.3f,
            rightWeight = 0.7f,
            first = { OutlinedTextField(value = name, onValueChange = { name = it; err = "" }, label = { Text("Unit Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = symbol, onValueChange = { symbol = it; err = "" }, label = { Text("Symbol *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        if (baseCandidates.isNotEmpty()) {
            EntitySelectorField(
                label = "Base Unit (for Packaging / Conversion)",
                selectedLabel = baseCandidates.firstOrNull { it.id == baseUnitId }?.let { "${it.name} (${it.symbol})" } ?: "Standalone Base Unit",
                options = listOf("" to "Standalone Base Unit") + baseCandidates.map { it.id to "${it.name} (${it.symbol})" },
                onSelected = { baseUnitId = it }
            )
        }
        if (baseUnitId.isNotBlank()) {
            OutlinedTextField(
                value = factor,
                onValueChange = { factor = it },
                label = { Text("Units per 1 ${symbol.ifBlank { "Unit" }}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = active, onCheckedChange = { active = it })
        }
    }
}

@Composable
fun BrandEditorDialog(
    uid: String,
    companyId: String,
    existing: Brand?,
    onDismiss: () -> Unit,
    onSave: (Brand) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var manufacturer by remember(existing?.id) { mutableStateOf(existing?.manufacturer.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
    var err by remember { mutableStateOf("") }

    NexbookFormDialog(
        title = if (existing == null) "New Brand" else "Edit Brand",
        onDismiss = onDismiss,
        errorMessage = err,
        onSave = {
            if (name.isBlank()) {
                err = "Brand name is required."
                return@NexbookFormDialog
            }
            val base = existing ?: Brand("", uid, companyId, name.trim())
            onSave(base.copy(name = name.trim(), manufacturer = manufacturer.trim(), description = description.trim(), active = active))
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it; err = "" }, label = { Text("Brand Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = manufacturer, onValueChange = { manufacturer = it }, label = { Text("Manufacturer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = active, onCheckedChange = { active = it })
        }
    }
}

@Composable
fun TaxRateEditorDialog(
    uid: String,
    companyId: String,
    existing: TaxRate?,
    onDismiss: () -> Unit,
    onSave: (TaxRate) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var code by remember(existing?.id) { mutableStateOf(existing?.code ?: "GST") }
    var ratePercent by remember(existing?.id) { mutableStateOf(existing?.ratePercent ?: "0.00") }
    var taxType by remember(existing?.id) { mutableStateOf(existing?.taxType ?: "GST / Sales Tax") }
    var inclusive by remember(existing?.id) { mutableStateOf(existing?.inclusive ?: false) }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
    var err by remember { mutableStateOf("") }

    NexbookFormDialog(
        title = if (existing == null) "New Tax Rate" else "Edit Tax Rate",
        onDismiss = onDismiss,
        errorMessage = err,
        onSave = {
            if (name.isBlank()) {
                err = "Tax rate name is required."
                return@NexbookFormDialog
            }
            val base = existing ?: TaxRate("", uid, companyId, name.trim())
            onSave(
                base.copy(
                    name = name.trim(),
                    code = code.trim().uppercase().ifBlank { "TAX" },
                    ratePercent = Money.toCanonical(Money.parse(ratePercent)),
                    taxType = taxType.trim().ifBlank { "GST / Sales Tax" },
                    inclusive = inclusive,
                    active = active
                )
            )
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it; err = "" }, label = { Text("Tax Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ResponsiveTwoColumnRow(
            first = { OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Tax Code") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = {
                OutlinedTextField(
                    value = ratePercent,
                    onValueChange = { ratePercent = it },
                    label = { Text("Rate %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
        OutlinedTextField(value = taxType, onValueChange = { taxType = it }, label = { Text("Tax Regime / Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Price-Inclusive Tax", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = inclusive, onCheckedChange = { inclusive = it })
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = active, onCheckedChange = { active = it })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PriceListEditorDialog(
    uid: String,
    companyId: String,
    defaultCurrency: String,
    existing: PriceList?,
    onDismiss: () -> Unit,
    onSave: (PriceList) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var code by remember(existing?.id) { mutableStateOf(existing?.code ?: "CUSTOM") }
    var currency by remember(existing?.id) { mutableStateOf(existing?.currencyCode ?: defaultCurrency) }
    var adjustmentType by remember(existing?.id) { mutableStateOf(existing?.adjustmentType ?: PriceListAdjustmentType.PERCENTAGE) }
    var percentageAdjustment by remember(existing?.id) { mutableStateOf(existing?.percentageAdjustment ?: "0.00") }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
    var err by remember { mutableStateOf("") }

    NexbookFormDialog(
        title = if (existing == null) "New Price List" else "Edit Price List",
        onDismiss = onDismiss,
        errorMessage = err,
        onSave = {
            if (name.isBlank() || code.isBlank()) {
                err = "Price list name and code are required."
                return@NexbookFormDialog
            }
            val pct = percentageAdjustment.trim().toBigDecimalOrNull() ?: java.math.BigDecimal.ZERO
            val base = existing ?: PriceList("", uid, companyId, name.trim(), code.trim().uppercase(), currency.trim().ifBlank { defaultCurrency })
            onSave(
                base.copy(
                    name = name.trim(),
                    code = code.trim().uppercase(),
                    currencyCode = currency.trim().uppercase().ifBlank { defaultCurrency },
                    adjustmentType = adjustmentType,
                    percentageAdjustment = Money.toCanonical(pct),
                    description = description.trim(),
                    active = active
                )
            )
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it; err = "" }, label = { Text("Price List Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ResponsiveTwoColumnRow(
            first = { OutlinedTextField(value = code, onValueChange = { code = it; err = "" }, label = { Text("Code *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("Currency") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PriceListAdjustmentType.entries.forEach { adj ->
                FilterChip(selected = adjustmentType == adj, onClick = { adjustmentType = adj }, label = { Text(adj.label) })
            }
        }
        OutlinedTextField(
            value = percentageAdjustment,
            onValueChange = { percentageAdjustment = it },
            label = { Text("Adjustment % (e.g. -10.00 or +15.00)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = active, onCheckedChange = { active = it })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentModeEditorDialog(
    uid: String,
    companyId: String,
    accounts: List<Account>,
    existing: PaymentMode?,
    onDismiss: () -> Unit,
    onSave: (PaymentMode) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var modeType by remember(existing?.id) { mutableStateOf(existing?.modeType ?: PosPaymentMethod.CASH) }
    var linkedAccountId by remember(existing?.id) { mutableStateOf(existing?.linkedAccountId.orEmpty()) }
    var instructions by remember(existing?.id) { mutableStateOf(existing?.instructions.orEmpty()) }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
    var err by remember { mutableStateOf("") }

    val settlementAccounts = remember(accounts) {
        accounts.filter { !it.archived && (it.subType == AccountSubType.CASH || it.subType == AccountSubType.BANK || it.type == AccountType.ASSET) }
            .sortedBy { it.code }
    }

    NexbookFormDialog(
        title = if (existing == null) "New Payment Mode" else "Edit Payment Mode",
        onDismiss = onDismiss,
        errorMessage = err,
        onSave = {
            if (name.isBlank()) {
                err = "Payment mode name is required."
                return@NexbookFormDialog
            }
            val base = existing ?: PaymentMode("", uid, companyId, name.trim())
            onSave(
                base.copy(
                    name = name.trim(),
                    modeType = modeType,
                    linkedAccountId = linkedAccountId,
                    instructions = instructions.trim(),
                    active = active
                )
            )
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it; err = "" }, label = { Text("Mode Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PosPaymentMethod.entries.forEach { pm ->
                FilterChip(selected = modeType == pm, onClick = { modeType = pm }, label = { Text(pm.label) })
            }
        }
        if (settlementAccounts.isNotEmpty()) {
            EntitySelectorField(
                label = "Linked Settlement Account",
                selectedLabel = settlementAccounts.firstOrNull { it.id == linkedAccountId }?.let { "${it.code} ${it.name}" } ?: "Auto-resolve",
                options = listOf("" to "Auto-resolve") + settlementAccounts.map { it.id to "${it.code} ${it.name}" },
                onSelected = { linkedAccountId = it }
            )
        }
        OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions / Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = active, onCheckedChange = { active = it })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoucherSeriesEditorDialog(
    uid: String,
    companyId: String,
    existing: VoucherSeries?,
    onDismiss: () -> Unit,
    onSave: (VoucherSeries) -> Unit
) {
    var voucherType by remember(existing?.id) { mutableStateOf(existing?.voucherType ?: VoucherType.SALES_INVOICE) }
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "${voucherType.label} Series") }
    var prefix by remember(existing?.id) { mutableStateOf(existing?.prefix ?: "${voucherType.prefix}-") }
    var nextNumber by remember(existing?.id) { mutableStateOf((existing?.nextNumber ?: 1).toString()) }
    var paddingLength by remember(existing?.id) { mutableStateOf((existing?.paddingLength ?: 4).toString()) }
    var suffix by remember(existing?.id) { mutableStateOf(existing?.suffix.orEmpty()) }
    var resetPolicy by remember(existing?.id) { mutableStateOf(existing?.resetPolicy ?: VoucherResetPolicy.YEARLY) }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
    var err by remember { mutableStateOf("") }

    val previewNext = run {
        val n = (nextNumber.toIntOrNull() ?: 1).coerceAtLeast(1)
        val p = (paddingLength.toIntOrNull() ?: 4).coerceIn(1, 10)
        "${prefix}${n.toString().padStart(p, '0')}${suffix}"
    }

    NexbookFormDialog(
        title = if (existing == null) "New Voucher Series" else "Edit Voucher Series",
        onDismiss = onDismiss,
        errorMessage = err,
        onSave = {
            if (name.isBlank() || prefix.isBlank()) {
                err = "Series name and prefix are required."
                return@NexbookFormDialog
            }
            val n = nextNumber.toIntOrNull() ?: 0
            val p = paddingLength.toIntOrNull() ?: 0
            if (n < 1 || p !in 1..10) {
                err = "Next number must be >= 1 and padding between 1 and 10."
                return@NexbookFormDialog
            }
            val base = existing ?: VoucherSeries("", uid, companyId, voucherType, name.trim(), prefix.trim())
            onSave(
                base.copy(
                    voucherType = voucherType,
                    name = name.trim(),
                    prefix = prefix.trim(),
                    nextNumber = n,
                    paddingLength = p,
                    suffix = suffix.trim(),
                    resetPolicy = resetPolicy,
                    active = active
                )
            )
        }
    ) {
        EntitySelectorField(
            label = "Voucher Type",
            selectedLabel = voucherType.label,
            options = VoucherType.entries.map { it.name to it.label },
            onSelected = { vtName ->
                val vt = enumValueOrDefault(vtName, VoucherType.SALES_INVOICE)
                voucherType = vt
                if (existing == null) {
                    name = "${vt.label} Series"
                    prefix = "${vt.prefix}-"
                }
            }
        )
        OutlinedTextField(value = name, onValueChange = { name = it; err = "" }, label = { Text("Series Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ResponsiveTwoColumnRow(
            first = { OutlinedTextField(value = prefix, onValueChange = { prefix = it; err = "" }, label = { Text("Prefix *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = suffix, onValueChange = { suffix = it }, label = { Text("Suffix") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = nextNumber,
                    onValueChange = { nextNumber = it; err = "" },
                    label = { Text("Next #") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = paddingLength,
                    onValueChange = { paddingLength = it; err = "" },
                    label = { Text("Zero Pad") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
        Text("Preview Next #: $previewNext", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            VoucherResetPolicy.entries.forEach { rp ->
                FilterChip(selected = resetPolicy == rp, onClick = { resetPolicy = rp }, label = { Text(rp.label) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active Default Series", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = active, onCheckedChange = { active = it })
        }
    }
}

@Composable
fun RegionalLocationEditorDialog(
    uid: String,
    companyId: String,
    defaultCurrency: String,
    existing: RegionalLocation?,
    onDismiss: () -> Unit,
    onSave: (RegionalLocation) -> Unit
) {
    var countryName by remember(existing?.id) { mutableStateOf(existing?.countryName.orEmpty()) }
    var countryCode by remember(existing?.id) { mutableStateOf(existing?.countryCode ?: "PK") }
    var stateName by remember(existing?.id) { mutableStateOf(existing?.stateName.orEmpty()) }
    var stateCode by remember(existing?.id) { mutableStateOf(existing?.stateCode.orEmpty()) }
    var currencyCode by remember(existing?.id) { mutableStateOf(existing?.currencyCode ?: defaultCurrency) }
    var taxRegionCode by remember(existing?.id) { mutableStateOf(existing?.taxRegionCode.orEmpty()) }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
    var err by remember { mutableStateOf("") }

    NexbookFormDialog(
        title = if (existing == null) "New State / Country" else "Edit Region",
        onDismiss = onDismiss,
        errorMessage = err,
        onSave = {
            if (countryName.isBlank()) {
                err = "Country name is required."
                return@NexbookFormDialog
            }
            val base = existing ?: RegionalLocation("", uid, companyId, countryName.trim(), countryCode.trim().uppercase())
            onSave(
                base.copy(
                    countryName = countryName.trim(),
                    countryCode = countryCode.trim().uppercase().ifBlank { countryName.trim().take(2).uppercase() },
                    stateName = stateName.trim(),
                    stateCode = stateCode.trim().uppercase(),
                    currencyCode = currencyCode.trim().uppercase().ifBlank { defaultCurrency },
                    taxRegionCode = taxRegionCode.trim().uppercase(),
                    active = active
                )
            )
        }
    ) {
        ResponsiveTwoColumnRow(
            leftWeight = 1.4f,
            rightWeight = 0.6f,
            first = { OutlinedTextField(value = countryName, onValueChange = { countryName = it; err = "" }, label = { Text("Country *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = countryCode, onValueChange = { countryCode = it }, label = { Text("ISO") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        ResponsiveTwoColumnRow(
            leftWeight = 1.4f,
            rightWeight = 0.6f,
            first = { OutlinedTextField(value = stateName, onValueChange = { stateName = it }, label = { Text("State / Province") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = stateCode, onValueChange = { stateCode = it }, label = { Text("Code") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        ResponsiveTwoColumnRow(
            first = { OutlinedTextField(value = currencyCode, onValueChange = { currencyCode = it }, label = { Text("Currency") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = taxRegionCode, onValueChange = { taxRegionCode = it }, label = { Text("Tax Authority") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = active, onCheckedChange = { active = it })
        }
    }
}

