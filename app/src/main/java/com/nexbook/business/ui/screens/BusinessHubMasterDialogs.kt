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

@Stable
private class PartyGroupFormState(existing: PartyGroup?) {
    var name by mutableStateOf(existing?.name.orEmpty())
    var description by mutableStateOf(existing?.description.orEmpty())
    var discount by mutableStateOf(existing?.defaultDiscountPercent ?: "0.00")
    var creditLimit by mutableStateOf(existing?.defaultCreditLimit ?: "0.00")
    var active by mutableStateOf(existing?.active ?: true)
    var err by mutableStateOf("")
}

@Stable
private class ItemCategoryFormState(existing: ItemCategory?) {
    var name by mutableStateOf(existing?.name.orEmpty())
    var parentId by mutableStateOf(existing?.parentCategoryId.orEmpty())
    var description by mutableStateOf(existing?.description.orEmpty())
    var active by mutableStateOf(existing?.active ?: true)
    var err by mutableStateOf("")
}

@Stable
private class UnitOfMeasureFormState(existing: UnitOfMeasure?) {
    var name by mutableStateOf(existing?.name.orEmpty())
    var symbol by mutableStateOf(existing?.symbol.orEmpty())
    var baseUnitId by mutableStateOf(existing?.baseUnitId.orEmpty())
    var factor by mutableStateOf(existing?.conversionFactor ?: "1.000")
    var active by mutableStateOf(existing?.active ?: true)
    var err by mutableStateOf("")
}

@Stable
private class BrandFormState(existing: Brand?) {
    var name by mutableStateOf(existing?.name.orEmpty())
    var manufacturer by mutableStateOf(existing?.manufacturer.orEmpty())
    var description by mutableStateOf(existing?.description.orEmpty())
    var active by mutableStateOf(existing?.active ?: true)
    var err by mutableStateOf("")
}

@Stable
private class TaxRateFormState(existing: TaxRate?) {
    var name by mutableStateOf(existing?.name.orEmpty())
    var code by mutableStateOf(existing?.code ?: "GST")
    var ratePercent by mutableStateOf(existing?.ratePercent ?: "0.00")
    var taxType by mutableStateOf(existing?.taxType ?: "GST / Sales Tax")
    var inclusive by mutableStateOf(existing?.inclusive ?: false)
    var active by mutableStateOf(existing?.active ?: true)
    var err by mutableStateOf("")
}

@Stable
private class PriceListFormState(existing: PriceList?, defaultCurrency: String) {
    var name by mutableStateOf(existing?.name.orEmpty())
    var code by mutableStateOf(existing?.code ?: "CUSTOM")
    var currency by mutableStateOf(existing?.currencyCode ?: defaultCurrency)
    var adjustmentType by mutableStateOf(existing?.adjustmentType ?: PriceListAdjustmentType.PERCENTAGE)
    var percentageAdjustment by mutableStateOf(existing?.percentageAdjustment ?: "0.00")
    var description by mutableStateOf(existing?.description.orEmpty())
    var active by mutableStateOf(existing?.active ?: true)
    var err by mutableStateOf("")
}

@Stable
private class PaymentModeFormState(existing: PaymentMode?) {
    var name by mutableStateOf(existing?.name.orEmpty())
    var modeType by mutableStateOf(existing?.modeType ?: PosPaymentMethod.CASH)
    var linkedAccountId by mutableStateOf(existing?.linkedAccountId.orEmpty())
    var instructions by mutableStateOf(existing?.instructions.orEmpty())
    var active by mutableStateOf(existing?.active ?: true)
    var err by mutableStateOf("")
}

@Stable
private class VoucherSeriesFormState(existing: VoucherSeries?) {
    val initialType = existing?.voucherType ?: VoucherType.SALES_INVOICE
    var voucherType by mutableStateOf(initialType)
    var name by mutableStateOf(existing?.name ?: "${initialType.label} Series")
    var prefix by mutableStateOf(existing?.prefix ?: "${initialType.prefix}-")
    var nextNumber by mutableStateOf((existing?.nextNumber ?: 1).toString())
    var paddingLength by mutableStateOf((existing?.paddingLength ?: 4).toString())
    var suffix by mutableStateOf(existing?.suffix.orEmpty())
    var resetPolicy by mutableStateOf(existing?.resetPolicy ?: VoucherResetPolicy.YEARLY)
    var active by mutableStateOf(existing?.active ?: true)
    var err by mutableStateOf("")
}

@Stable
private class RegionalLocationFormState(existing: RegionalLocation?, defaultCurrency: String) {
    var countryName by mutableStateOf(existing?.countryName.orEmpty())
    var countryCode by mutableStateOf(existing?.countryCode ?: "PK")
    var stateName by mutableStateOf(existing?.stateName.orEmpty())
    var stateCode by mutableStateOf(existing?.stateCode.orEmpty())
    var currencyCode by mutableStateOf(existing?.currencyCode ?: defaultCurrency)
    var taxRegionCode by mutableStateOf(existing?.taxRegionCode.orEmpty())
    var active by mutableStateOf(existing?.active ?: true)
    var err by mutableStateOf("")
}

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
    val keyId = existing?.id
    val form = remember(keyId) { PartyGroupFormState(existing) }

    NexbookFormDialog(
        title = if (existing == null) "New Party Group" else "Edit Party Group",
        onDismiss = onDismiss,
        errorMessage = form.err,
        onSave = {
            if (form.name.isBlank()) {
                form.err = "Group name is required."
                return@NexbookFormDialog
            }
            val base = existing ?: PartyGroup("", uid, companyId, form.name.trim())
            onSave(
                base.copy(
                    name = form.name.trim(),
                    description = form.description.trim(),
                    defaultDiscountPercent = Money.toCanonical(Money.parse(form.discount)),
                    defaultCreditLimit = Money.toCanonical(Money.parse(form.creditLimit)),
                    active = form.active
                )
            )
        }
    ) {
        OutlinedTextField(value = form.name, onValueChange = { form.name = it; form.err = "" }, label = { Text("Group Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = form.discount,
                    onValueChange = { form.discount = it },
                    label = { Text("Default Disc %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = form.creditLimit,
                    onValueChange = { form.creditLimit = it },
                    label = { Text("Credit Limit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
        OutlinedTextField(value = form.description, onValueChange = { form.description = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.active, onCheckedChange = { form.active = it })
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
    val keyId = existing?.id
    val form = remember(keyId) { ItemCategoryFormState(existing) }

    val parents = remember(allCategories, keyId) {
        allCategories.filter { it.id != keyId && it.parentCategoryId.isBlank() }
    }

    NexbookFormDialog(
        title = if (existing == null) "New Item Category" else "Edit Category",
        onDismiss = onDismiss,
        errorMessage = form.err,
        onSave = {
            if (form.name.isBlank()) {
                form.err = "Category name is required."
                return@NexbookFormDialog
            }
            val parentName = parents.firstOrNull { it.id == form.parentId }?.name.orEmpty()
            val base = existing ?: ItemCategory("", uid, companyId, form.name.trim())
            onSave(
                base.copy(
                    name = form.name.trim(),
                    parentCategoryId = form.parentId,
                    parentCategoryName = parentName,
                    description = form.description.trim(),
                    active = form.active
                )
            )
        }
    ) {
        OutlinedTextField(value = form.name, onValueChange = { form.name = it; form.err = "" }, label = { Text("Category Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (parents.isNotEmpty()) {
            EntitySelectorField(
                label = "Parent Category (Optional)",
                selectedLabel = parents.firstOrNull { it.id == form.parentId }?.name ?: "Top-Level Category",
                options = listOf("" to "Top-Level Category") + parents.map { it.id to it.name },
                onSelected = { form.parentId = it }
            )
        }
        OutlinedTextField(value = form.description, onValueChange = { form.description = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.active, onCheckedChange = { form.active = it })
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
    val keyId = existing?.id
    val form = remember(keyId) { UnitOfMeasureFormState(existing) }

    val baseCandidates = remember(allUnits, keyId) {
        allUnits.filter { it.id != keyId && it.baseUnitId.isBlank() }
    }

    NexbookFormDialog(
        title = if (existing == null) "New Unit of Measure" else "Edit Unit",
        onDismiss = onDismiss,
        errorMessage = form.err,
        onSave = {
            if (form.name.isBlank() || form.symbol.isBlank()) {
                form.err = "Unit name and symbol are required."
                return@NexbookFormDialog
            }
            val base = existing ?: UnitOfMeasure("", uid, companyId, form.name.trim(), form.symbol.trim().uppercase())
            onSave(
                base.copy(
                    name = form.name.trim(),
                    symbol = form.symbol.trim().uppercase(),
                    baseUnitId = form.baseUnitId,
                    conversionFactor = if (form.baseUnitId.isBlank()) "1.000" else Money.toCanonicalQty(Money.parseQty(form.factor).coerceAtLeast(java.math.BigDecimal.ONE)),
                    active = form.active
                )
            )
        }
    ) {
        ResponsiveTwoColumnRow(
            leftWeight = 1.3f,
            rightWeight = 0.7f,
            first = { OutlinedTextField(value = form.name, onValueChange = { form.name = it; form.err = "" }, label = { Text("Unit Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = form.symbol, onValueChange = { form.symbol = it; form.err = "" }, label = { Text("Symbol *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        if (baseCandidates.isNotEmpty()) {
            EntitySelectorField(
                label = "Base Unit (for Packaging / Conversion)",
                selectedLabel = baseCandidates.firstOrNull { it.id == form.baseUnitId }?.let { "${it.name} (${it.symbol})" } ?: "Standalone Base Unit",
                options = listOf("" to "Standalone Base Unit") + baseCandidates.map { it.id to "${it.name} (${it.symbol})" },
                onSelected = { form.baseUnitId = it }
            )
        }
        if (form.baseUnitId.isNotBlank()) {
            OutlinedTextField(
                value = form.factor,
                onValueChange = { form.factor = it },
                label = { Text("Units per 1 ${form.symbol.ifBlank { "Unit" }}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.active, onCheckedChange = { form.active = it })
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
    val keyId = existing?.id
    val form = remember(keyId) { BrandFormState(existing) }

    NexbookFormDialog(
        title = if (existing == null) "New Brand" else "Edit Brand",
        onDismiss = onDismiss,
        errorMessage = form.err,
        onSave = {
            if (form.name.isBlank()) {
                form.err = "Brand name is required."
                return@NexbookFormDialog
            }
            val base = existing ?: Brand("", uid, companyId, form.name.trim())
            onSave(base.copy(name = form.name.trim(), manufacturer = form.manufacturer.trim(), description = form.description.trim(), active = form.active))
        }
    ) {
        OutlinedTextField(value = form.name, onValueChange = { form.name = it; form.err = "" }, label = { Text("Brand Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = form.manufacturer, onValueChange = { form.manufacturer = it }, label = { Text("Manufacturer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = form.description, onValueChange = { form.description = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.active, onCheckedChange = { form.active = it })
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
    val keyId = existing?.id
    val form = remember(keyId) { TaxRateFormState(existing) }

    NexbookFormDialog(
        title = if (existing == null) "New Tax Rate" else "Edit Tax Rate",
        onDismiss = onDismiss,
        errorMessage = form.err,
        onSave = {
            if (form.name.isBlank()) {
                form.err = "Tax rate name is required."
                return@NexbookFormDialog
            }
            val base = existing ?: TaxRate("", uid, companyId, form.name.trim())
            onSave(
                base.copy(
                    name = form.name.trim(),
                    code = form.code.trim().uppercase().ifBlank { "TAX" },
                    ratePercent = Money.toCanonical(Money.parse(form.ratePercent)),
                    taxType = form.taxType.trim().ifBlank { "GST / Sales Tax" },
                    inclusive = form.inclusive,
                    active = form.active
                )
            )
        }
    ) {
        OutlinedTextField(value = form.name, onValueChange = { form.name = it; form.err = "" }, label = { Text("Tax Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ResponsiveTwoColumnRow(
            first = { OutlinedTextField(value = form.code, onValueChange = { form.code = it }, label = { Text("Tax Code") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = {
                OutlinedTextField(
                    value = form.ratePercent,
                    onValueChange = { form.ratePercent = it },
                    label = { Text("Rate %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
        OutlinedTextField(value = form.taxType, onValueChange = { form.taxType = it }, label = { Text("Tax Regime / Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Price-Inclusive Tax", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.inclusive, onCheckedChange = { form.inclusive = it })
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.active, onCheckedChange = { form.active = it })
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
    val keyId = existing?.id
    val form = remember(keyId) { PriceListFormState(existing, defaultCurrency) }

    NexbookFormDialog(
        title = if (existing == null) "New Price List" else "Edit Price List",
        onDismiss = onDismiss,
        errorMessage = form.err,
        onSave = {
            if (form.name.isBlank() || form.code.isBlank()) {
                form.err = "Price list name and code are required."
                return@NexbookFormDialog
            }
            val pct = form.percentageAdjustment.trim().toBigDecimalOrNull() ?: java.math.BigDecimal.ZERO
            val base = existing ?: PriceList("", uid, companyId, form.name.trim(), form.code.trim().uppercase(), form.currency.trim().ifBlank { defaultCurrency })
            onSave(
                base.copy(
                    name = form.name.trim(),
                    code = form.code.trim().uppercase(),
                    currencyCode = form.currency.trim().uppercase().ifBlank { defaultCurrency },
                    adjustmentType = form.adjustmentType,
                    percentageAdjustment = Money.toCanonical(pct),
                    description = form.description.trim(),
                    active = form.active
                )
            )
        }
    ) {
        OutlinedTextField(value = form.name, onValueChange = { form.name = it; form.err = "" }, label = { Text("Price List Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ResponsiveTwoColumnRow(
            first = { OutlinedTextField(value = form.code, onValueChange = { form.code = it; form.err = "" }, label = { Text("Code *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = form.currency, onValueChange = { form.currency = it }, label = { Text("Currency") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PriceListAdjustmentType.entries.forEach { adj ->
                FilterChip(selected = form.adjustmentType == adj, onClick = { form.adjustmentType = adj }, label = { Text(adj.label) })
            }
        }
        OutlinedTextField(
            value = form.percentageAdjustment,
            onValueChange = { form.percentageAdjustment = it },
            label = { Text("Adjustment % (e.g. -10.00 or +15.00)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(value = form.description, onValueChange = { form.description = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.active, onCheckedChange = { form.active = it })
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
    val keyId = existing?.id
    val form = remember(keyId) { PaymentModeFormState(existing) }

    val settlementAccounts = remember(accounts) {
        accounts.filter { !it.archived && (it.subType == AccountSubType.CASH || it.subType == AccountSubType.BANK || it.type == AccountType.ASSET) }
            .sortedBy { it.code }
    }

    NexbookFormDialog(
        title = if (existing == null) "New Payment Mode" else "Edit Payment Mode",
        onDismiss = onDismiss,
        errorMessage = form.err,
        onSave = {
            if (form.name.isBlank()) {
                form.err = "Payment mode name is required."
                return@NexbookFormDialog
            }
            val base = existing ?: PaymentMode("", uid, companyId, form.name.trim())
            onSave(
                base.copy(
                    name = form.name.trim(),
                    modeType = form.modeType,
                    linkedAccountId = form.linkedAccountId,
                    instructions = form.instructions.trim(),
                    active = form.active
                )
            )
        }
    ) {
        OutlinedTextField(value = form.name, onValueChange = { form.name = it; form.err = "" }, label = { Text("Mode Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PosPaymentMethod.entries.forEach { pm ->
                FilterChip(selected = form.modeType == pm, onClick = { form.modeType = pm }, label = { Text(pm.label) })
            }
        }
        if (settlementAccounts.isNotEmpty()) {
            EntitySelectorField(
                label = "Linked Settlement Account",
                selectedLabel = settlementAccounts.firstOrNull { it.id == form.linkedAccountId }?.let { "${it.code} ${it.name}" } ?: "Auto-resolve",
                options = listOf("" to "Auto-resolve") + settlementAccounts.map { it.id to "${it.code} ${it.name}" },
                onSelected = { form.linkedAccountId = it }
            )
        }
        OutlinedTextField(value = form.instructions, onValueChange = { form.instructions = it }, label = { Text("Instructions / Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.active, onCheckedChange = { form.active = it })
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
    val keyId = existing?.id
    val form = remember(keyId) { VoucherSeriesFormState(existing) }

    val previewNext = run {
        val n = (form.nextNumber.toIntOrNull() ?: 1).coerceAtLeast(1)
        val p = (form.paddingLength.toIntOrNull() ?: 4).coerceIn(1, 10)
        "${form.prefix}${n.toString().padStart(p, '0')}${form.suffix}"
    }

    NexbookFormDialog(
        title = if (existing == null) "New Voucher Series" else "Edit Voucher Series",
        onDismiss = onDismiss,
        errorMessage = form.err,
        onSave = {
            if (form.name.isBlank() || form.prefix.isBlank()) {
                form.err = "Series name and prefix are required."
                return@NexbookFormDialog
            }
            val n = form.nextNumber.toIntOrNull() ?: 0
            val p = form.paddingLength.toIntOrNull() ?: 0
            if (n < 1 || p !in 1..10) {
                form.err = "Next number must be >= 1 and padding between 1 and 10."
                return@NexbookFormDialog
            }
            val base = existing ?: VoucherSeries("", uid, companyId, form.voucherType, form.name.trim(), form.prefix.trim())
            onSave(
                base.copy(
                    voucherType = form.voucherType,
                    name = form.name.trim(),
                    prefix = form.prefix.trim(),
                    nextNumber = n,
                    paddingLength = p,
                    suffix = form.suffix.trim(),
                    resetPolicy = form.resetPolicy,
                    active = form.active
                )
            )
        }
    ) {
        EntitySelectorField(
            label = "Voucher Type",
            selectedLabel = form.voucherType.label,
            options = VoucherType.entries.map { it.name to it.label },
            onSelected = { vtName ->
                val vt = enumValueOrDefault(vtName, VoucherType.SALES_INVOICE)
                form.voucherType = vt
                if (existing == null) {
                    form.name = "${vt.label} Series"
                    form.prefix = "${vt.prefix}-"
                }
            }
        )
        OutlinedTextField(value = form.name, onValueChange = { form.name = it; form.err = "" }, label = { Text("Series Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ResponsiveTwoColumnRow(
            first = { OutlinedTextField(value = form.prefix, onValueChange = { form.prefix = it; form.err = "" }, label = { Text("Prefix *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = form.suffix, onValueChange = { form.suffix = it }, label = { Text("Suffix") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = form.nextNumber,
                    onValueChange = { form.nextNumber = it; form.err = "" },
                    label = { Text("Next #") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = form.paddingLength,
                    onValueChange = { form.paddingLength = it; form.err = "" },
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
                FilterChip(selected = form.resetPolicy == rp, onClick = { form.resetPolicy = rp }, label = { Text(rp.label) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active Default Series", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.active, onCheckedChange = { form.active = it })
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
    val keyId = existing?.id
    val form = remember(keyId) { RegionalLocationFormState(existing, defaultCurrency) }

    NexbookFormDialog(
        title = if (existing == null) "New State / Country" else "Edit Region",
        onDismiss = onDismiss,
        errorMessage = form.err,
        onSave = {
            if (form.countryName.isBlank()) {
                form.err = "Country name is required."
                return@NexbookFormDialog
            }
            val base = existing ?: RegionalLocation("", uid, companyId, form.countryName.trim(), form.countryCode.trim().uppercase())
            onSave(
                base.copy(
                    countryName = form.countryName.trim(),
                    countryCode = form.countryCode.trim().uppercase().ifBlank { form.countryName.trim().take(2).uppercase() },
                    stateName = form.stateName.trim(),
                    stateCode = form.stateCode.trim().uppercase(),
                    currencyCode = form.currencyCode.trim().uppercase().ifBlank { defaultCurrency },
                    taxRegionCode = form.taxRegionCode.trim().uppercase(),
                    active = form.active
                )
            )
        }
    ) {
        ResponsiveTwoColumnRow(
            leftWeight = 1.4f,
            rightWeight = 0.6f,
            first = { OutlinedTextField(value = form.countryName, onValueChange = { form.countryName = it; form.err = "" }, label = { Text("Country *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = form.countryCode, onValueChange = { form.countryCode = it }, label = { Text("ISO") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        ResponsiveTwoColumnRow(
            leftWeight = 1.4f,
            rightWeight = 0.6f,
            first = { OutlinedTextField(value = form.stateName, onValueChange = { form.stateName = it }, label = { Text("State / Province") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = form.stateCode, onValueChange = { form.stateCode = it }, label = { Text("Code") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        ResponsiveTwoColumnRow(
            first = { OutlinedTextField(value = form.currencyCode, onValueChange = { form.currencyCode = it }, label = { Text("Currency") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            second = { OutlinedTextField(value = form.taxRegionCode, onValueChange = { form.taxRegionCode = it }, label = { Text("Tax Authority") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Active", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.active, onCheckedChange = { form.active = it })
        }
    }
}
