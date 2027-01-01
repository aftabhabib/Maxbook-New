package com.nexbook.business.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.CompanyLogoAvatar
import com.nexbook.business.ui.components.CountryPhoneField
import com.nexbook.business.ui.components.NexbookConfirmDeleteDialog
import com.nexbook.business.ui.components.NexbookDialogSectionTitle
import com.nexbook.business.ui.components.NexbookFormDialog
import com.nexbook.business.ui.components.ResponsiveTwoColumnRow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.math.BigDecimal

@Stable
private class PartyFormState(existing: Party?) {
    val defaultIso = PhoneNumberHelper.defaultCountry(existing?.country).isoCode
    var name by mutableStateOf(existing?.name.orEmpty())
    var type by mutableStateOf(existing?.type ?: PartyType.CUSTOMER)
    var groupId by mutableStateOf(existing?.groupId.orEmpty())
    var contactPerson by mutableStateOf(existing?.contactPerson.orEmpty())
    var phoneCountry by mutableStateOf(PhoneNumberHelper.detectCountryFromPhone(existing?.phoneE164, defaultIso))
    var waCountry by mutableStateOf(PhoneNumberHelper.detectCountryFromPhone(existing?.whatsappE164, defaultIso))
    var phone by mutableStateOf(existing?.phoneE164.orEmpty())
    var whatsapp by mutableStateOf(existing?.whatsappE164.orEmpty())
    var email by mutableStateOf(existing?.email.orEmpty())
    var taxId by mutableStateOf(existing?.taxId.orEmpty())
    var address by mutableStateOf(existing?.address.orEmpty())
    var shippingAddress by mutableStateOf(existing?.shippingAddress.orEmpty())
    var city by mutableStateOf(existing?.city.orEmpty())
    var stateName by mutableStateOf(existing?.state.orEmpty())
    var countryName by mutableStateOf(existing?.country.orEmpty())
    var creditLimit by mutableStateOf(existing?.creditLimit ?: "0.00")
    var terms by mutableStateOf(existing?.paymentTermsDays?.toString() ?: "0")
    var opening by mutableStateOf(existing?.openingBalance ?: "0.00")
    var openingReceivable by mutableStateOf(existing?.openingBalanceReceivable ?: true)
    var notes by mutableStateOf(existing?.notes.orEmpty())
    var archived by mutableStateOf(existing?.archived ?: false)
    var confirmDelete by mutableStateOf(false)
    var err by mutableStateOf("")
}

@Stable
private class ItemFormState(
    existing: Item?,
    warehouses: List<Warehouse>,
    existingSkus: Collection<String>
) {
    var itemType by mutableStateOf(existing?.itemType ?: ItemType.GOODS)
    var name by mutableStateOf(existing?.name.orEmpty())
    var sku by mutableStateOf(
        existing?.sku?.takeIf { it.isNotBlank() }
            ?: SkuGenerator.generateSku(
                name = "",
                category = existing?.category ?: "General",
                brand = existing?.brandName.orEmpty(),
                existingSkus = existingSkus,
                isService = (existing?.itemType ?: ItemType.GOODS) == ItemType.SERVICE
            )
    )
    var skuManuallyEdited by mutableStateOf(existing != null)
    var itemCode by mutableStateOf(existing?.itemCode.orEmpty())
    var barcode by mutableStateOf(existing?.barcode.orEmpty())
    var category by mutableStateOf(existing?.category ?: "General")
    var subcategory by mutableStateOf(existing?.subcategory.orEmpty())
    var brandId by mutableStateOf(existing?.brandId.orEmpty())
    var brandName by mutableStateOf(existing?.brandName.orEmpty())
    var unit by mutableStateOf(existing?.unit ?: "PCS")
    var salePrice by mutableStateOf(existing?.salePrice ?: "0.00")
    var costPrice by mutableStateOf(existing?.costPrice ?: "0.00")
    var wholesalePrice by mutableStateOf(existing?.wholesalePrice ?: "0.00")
    var discountPercent by mutableStateOf(existing?.discountPercent ?: "0.00")
    var taxRatePercent by mutableStateOf(existing?.taxRatePercent ?: "0.00")
    var openingQty by mutableStateOf(existing?.openingQty ?: "0.000")
    var reorderPoint by mutableStateOf(existing?.reorderPoint ?: "5.000")
    var minStockLevel by mutableStateOf(existing?.minStockLevel ?: "0.000")
    var maxStockLevel by mutableStateOf(existing?.maxStockLevel ?: "0.000")
    var valuationMethod by mutableStateOf(existing?.valuationMethod ?: ValuationMethod.WEIGHTED_AVG)
    var warehouseId by mutableStateOf(
        existing?.defaultWarehouseId?.takeIf { it.isNotBlank() }
            ?: warehouses.firstOrNull { it.defaultWarehouse }?.id
            ?: warehouses.firstOrNull()?.id.orEmpty()
    )
    var trackBatch by mutableStateOf(existing?.trackBatch ?: false)
    var imeiSupported by mutableStateOf(existing?.imeiSupported ?: false)
    var serialNumbersCsv by mutableStateOf(
        existing?.serialNumbersJson?.let {
            runCatching { Json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList())
        }.orEmpty().joinToString(", ")
    )
    var description by mutableStateOf(existing?.description.orEmpty())
    var imageBase64 by mutableStateOf(existing?.imageBase64.orEmpty())
    var archived by mutableStateOf(existing?.archived ?: false)
    var showScanner by mutableStateOf(false)
    var confirmDelete by mutableStateOf(false)
    var err by mutableStateOf("")
}

@Stable
private class AccountFormState(existing: Account?) {
    var code by mutableStateOf(existing?.code.orEmpty())
    var name by mutableStateOf(existing?.name.orEmpty())
    var type by mutableStateOf(existing?.type ?: AccountType.EXPENSE)
    var subType by mutableStateOf(existing?.subType ?: AccountSubType.GENERAL)
    var accountGroup by mutableStateOf(existing?.accountGroup ?: AccountGroup.EXPENSES)
    var parentAccountId by mutableStateOf(existing?.parentAccountId.orEmpty())
    var openingBalance by mutableStateOf(existing?.openingBalance ?: "0.00")
    var archived by mutableStateOf(existing?.archived ?: false)
    var confirmDelete by mutableStateOf(false)
    var err by mutableStateOf("")
}

@Stable
private class WarehouseFormState(existing: Warehouse?) {
    var name by mutableStateOf(existing?.name.orEmpty())
    var code by mutableStateOf(existing?.code ?: "WH-01")
    var address by mutableStateOf(existing?.address.orEmpty())
    var isDefault by mutableStateOf(existing?.defaultWarehouse ?: false)
    var archived by mutableStateOf(existing?.archived ?: false)
    var confirmDelete by mutableStateOf(false)
    var err by mutableStateOf("")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartyEditorDialog(
    uid: String,
    companyId: String,
    existing: Party?,
    partyGroups: List<PartyGroup> = emptyList(),
    regionalLocations: List<RegionalLocation> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Party) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val keyId = existing?.id
    val form = remember(keyId) { PartyFormState(existing) }

    val activeGroups = remember(partyGroups) { partyGroups.filter { it.active } }
    val activeRegions = remember(regionalLocations) { regionalLocations.filter { it.active } }

    if (form.confirmDelete && onDelete != null) {
        NexbookConfirmDeleteDialog(
            title = "Delete ${existing?.name ?: "Party"}?",
            message = "Parties with linked vouchers or ledger lines are protected from deletion. Toggle Inactive instead if history exists.",
            onDismiss = { form.confirmDelete = false },
            onConfirm = {
                form.confirmDelete = false
                onDelete()
            }
        )
    }

    NexbookFormDialog(
        title = if (existing == null) "New Party" else "Edit Party",
        subtitle = if (existing == null) "Customer, supplier, or dual ledger party" else existing.name,
        onDismiss = onDismiss,
        saveTestTag = "party_save_button",
        errorMessage = form.err,
        secondaryDestructiveLabel = if (existing != null && onDelete != null) "Delete" else null,
        onSecondaryDestructive = if (existing != null && onDelete != null) ({ form.confirmDelete = true }) else null,
        dialogTestTag = "party_editor_dialog",
        onSave = {
            if (form.name.isBlank()) {
                form.err = "Party name is required."
                return@NexbookFormDialog
            }
            val normPhone = if (form.phone.isNotBlank()) {
                PhoneNumberHelper.normalizeToE164(form.phone, form.phoneCountry.isoCode) ?: run {
                    form.err = "Enter a valid phone number for ${form.phoneCountry.name} (${form.phoneCountry.dialCode})."
                    return@NexbookFormDialog
                }
            } else ""
            val normWa = if (form.whatsapp.isNotBlank()) {
                PhoneNumberHelper.normalizeToE164(form.whatsapp, form.waCountry.isoCode) ?: run {
                    form.err = "Enter a valid WhatsApp number for ${form.waCountry.name} (${form.waCountry.dialCode})."
                    return@NexbookFormDialog
                }
            } else normPhone
            val base = existing ?: Party(
                id = "",
                userId = uid,
                companyId = companyId,
                name = form.name.trim(),
                type = form.type
            )
            onSave(
                base.copy(
                    name = form.name.trim(),
                    type = form.type,
                    groupId = form.groupId,
                    contactPerson = form.contactPerson.trim(),
                    phoneE164 = normPhone,
                    whatsappE164 = normWa,
                    email = form.email.trim(),
                    taxId = form.taxId.trim(),
                    address = form.address.trim(),
                    shippingAddress = form.shippingAddress.trim(),
                    city = form.city.trim(),
                    state = form.stateName.trim(),
                    country = form.countryName.trim(),
                    creditLimit = Money.toCanonical(Money.parse(form.creditLimit)),
                    paymentTermsDays = form.terms.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    openingBalance = Money.toCanonical(Money.parse(form.opening)),
                    openingBalanceReceivable = form.openingReceivable,
                    notes = form.notes.trim(),
                    archived = form.archived
                )
            )
        }
    ) {
        NexbookDialogSectionTitle("Identity & Classification")
        OutlinedTextField(
            value = form.name,
            onValueChange = { form.name = it; form.err = "" },
            label = { Text("Party / Business Name *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("party_name_input")
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PartyType.entries.forEach { t ->
                FilterChip(selected = form.type == t, onClick = { form.type = t }, label = { Text(t.label) })
            }
        }

        if (activeGroups.isNotEmpty()) {
            EntitySelectorField(
                label = "Party Group",
                selectedLabel = activeGroups.firstOrNull { it.id == form.groupId }?.name ?: "No Group",
                options = listOf("" to "No Group") + activeGroups.map { it.id to "${it.name} (${it.defaultDiscountPercent}% disc)" },
                onSelected = { id ->
                    form.groupId = id
                    val grp = activeGroups.firstOrNull { it.id == id }
                    if (existing == null && grp != null && Money.parse(form.creditLimit).compareTo(BigDecimal.ZERO) == 0) {
                        form.creditLimit = grp.defaultCreditLimit
                    }
                }
            )
        }

        NexbookDialogSectionTitle("Contact Channels")
        OutlinedTextField(
            value = form.contactPerson,
            onValueChange = { form.contactPerson = it },
            label = { Text("Contact Person") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        CountryPhoneField(
            label = "Phone Number",
            valueE164OrRaw = form.phone,
            selectedCountry = form.phoneCountry,
            onCountryChanged = { chosen ->
                form.phoneCountry = chosen
                if (form.countryName.isBlank()) form.countryName = chosen.name
            },
            onValueChange = { form.phone = it; form.err = "" },
            inputTestTag = "party_phone_input",
            pickerTestTag = "party_phone_country_picker"
        )

        CountryPhoneField(
            label = "WhatsApp Number",
            valueE164OrRaw = form.whatsapp,
            selectedCountry = form.waCountry,
            onCountryChanged = { form.waCountry = it },
            onValueChange = { form.whatsapp = it; form.err = "" },
            inputTestTag = "party_whatsapp_input",
            pickerTestTag = "party_whatsapp_country_picker"
        )

        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = form.email,
                    onValueChange = { form.email = it },
                    label = { Text("Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = form.taxId,
                    onValueChange = { form.taxId = it },
                    label = { Text("Tax / NTN / VAT #") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        NexbookDialogSectionTitle("Location & Addresses")
        if (activeRegions.isNotEmpty()) {
            val matchedRegion = activeRegions.firstOrNull {
                it.countryName.equals(form.countryName, true) && (it.stateName.isBlank() || it.stateName.equals(form.stateName, true))
            }
            EntitySelectorField(
                label = "Region / State Preset",
                selectedLabel = matchedRegion?.let { listOf(it.countryName, it.stateName).filter { s -> s.isNotBlank() }.joinToString(" • ") }
                    ?: "Custom / Select Region",
                options = listOf("" to "Custom Location") + activeRegions.map { r ->
                    r.id to listOf(r.countryName, r.stateName).filter { it.isNotBlank() }.joinToString(" • ")
                },
                onSelected = { rid ->
                    val r = activeRegions.firstOrNull { it.id == rid }
                    if (r != null) {
                        form.countryName = r.countryName
                        form.stateName = r.stateName
                    }
                }
            )
        }

        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = form.city,
                    onValueChange = { form.city = it },
                    label = { Text("City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = form.stateName,
                    onValueChange = { form.stateName = it },
                    label = { Text("State / Province") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        OutlinedTextField(
            value = form.countryName,
            onValueChange = { form.countryName = it },
            label = { Text("Country") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.address,
            onValueChange = { form.address = it },
            label = { Text("Billing Address") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.shippingAddress,
            onValueChange = { form.shippingAddress = it },
            label = { Text("Shipping Address") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        NexbookDialogSectionTitle("Credit Terms & Opening Balance")
        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = form.creditLimit,
                    onValueChange = { form.creditLimit = it },
                    label = { Text("Credit Limit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = form.terms,
                    onValueChange = { form.terms = it },
                    label = { Text("Terms (Days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        OutlinedTextField(
            value = form.opening,
            onValueChange = { form.opening = it },
            label = { Text("Opening Balance") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Opening Balance is Receivable", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.openingReceivable, onCheckedChange = { form.openingReceivable = it })
        }

        OutlinedTextField(
            value = form.notes,
            onValueChange = { form.notes = it },
            label = { Text("Notes") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        if (existing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Active Party", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = !form.archived, onCheckedChange = { form.archived = !it })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemEditorDialog(
    uid: String,
    companyId: String,
    warehouses: List<Warehouse>,
    categories: List<ItemCategory> = emptyList(),
    units: List<UnitOfMeasure> = emptyList(),
    brands: List<Brand> = emptyList(),
    taxRates: List<TaxRate> = emptyList(),
    existing: Item?,
    onEncodeImage: suspend (Uri) -> String,
    onDismiss: () -> Unit,
    onSave: (Item) -> Unit,
    onDelete: (() -> Unit)? = null,
    existingSkus: Collection<String> = emptyList()
) {
    val scope = rememberCoroutineScope()
    val keyId = existing?.id
    val form = remember(keyId) { ItemFormState(existing, warehouses, existingSkus) }

    val activeCategories = remember(categories) { categories.filter { it.active } }
    val parentCategories = remember(activeCategories) { activeCategories.filter { it.parentCategoryId.isBlank() } }
    val subCategories = remember(activeCategories, form.category) {
        val selectedParentId = activeCategories.firstOrNull { it.name.equals(form.category, true) }?.id.orEmpty()
        activeCategories.filter { it.parentCategoryId.isNotBlank() && (selectedParentId.isBlank() || it.parentCategoryId == selectedParentId) }
    }
    val activeUnits = remember(units) { units.filter { it.active } }
    val activeBrands = remember(brands) { brands.filter { it.active } }
    val activeTaxes = remember(taxRates) { taxRates.filter { it.active } }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = onEncodeImage(uri)
                if (encoded.isNotBlank()) form.imageBase64 = encoded
            }
        }
    }

    if (form.showScanner) {
        PosBarcodeScannerDialog(
            onDismiss = { form.showScanner = false },
            onBarcodeDetected = { code ->
                form.barcode = code
                form.showScanner = false
            }
        )
    }

    if (form.confirmDelete && onDelete != null) {
        NexbookConfirmDeleteDialog(
            title = "Delete ${existing?.name ?: "Item"}?",
            message = "Items with invoice or stock history cannot be deleted. Mark the item inactive instead.",
            onDismiss = { form.confirmDelete = false },
            onConfirm = {
                form.confirmDelete = false
                onDelete()
            }
        )
    }

    NexbookFormDialog(
        title = if (existing == null) "New Item / Service" else "Edit Item",
        subtitle = existing?.sku,
        onDismiss = onDismiss,
        saveTestTag = "item_save_button",
        errorMessage = form.err,
        secondaryDestructiveLabel = if (existing != null && onDelete != null) "Delete" else null,
        onSecondaryDestructive = if (existing != null && onDelete != null) ({ form.confirmDelete = true }) else null,
        dialogTestTag = "item_editor_dialog",
        onSave = {
            if (form.name.isBlank() || form.sku.isBlank()) {
                form.err = "Item name and SKU are required."
                return@NexbookFormDialog
            }
            val serialList = form.serialNumbersCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val base = existing ?: Item(
                id = "",
                userId = uid,
                companyId = companyId,
                sku = form.sku.trim(),
                name = form.name.trim()
            )
            onSave(
                base.copy(
                    itemType = form.itemType,
                    name = form.name.trim(),
                    sku = form.sku.trim().uppercase(),
                    itemCode = form.itemCode.trim().uppercase(),
                    barcode = form.barcode.trim(),
                    category = form.category.trim().ifBlank { "General" },
                    subcategory = form.subcategory.trim(),
                    brandId = form.brandId,
                    brandName = form.brandName.trim(),
                    unit = form.unit.trim().ifBlank { "PCS" }.uppercase(),
                    salePrice = Money.toCanonical(Money.parse(form.salePrice)),
                    costPrice = Money.toCanonical(Money.parse(form.costPrice)),
                    wholesalePrice = Money.toCanonical(Money.parse(form.wholesalePrice)),
                    discountPercent = Money.toCanonical(Money.parse(form.discountPercent)),
                    taxRatePercent = Money.toCanonical(Money.parse(form.taxRatePercent)),
                    openingQty = if (form.itemType == ItemType.SERVICE) "0.000" else Money.toCanonicalQty(Money.parseQty(form.openingQty)),
                    reorderPoint = if (form.itemType == ItemType.SERVICE) "0.000" else Money.toCanonicalQty(Money.parseQty(form.reorderPoint)),
                    minStockLevel = if (form.itemType == ItemType.SERVICE) "0.000" else Money.toCanonicalQty(Money.parseQty(form.minStockLevel)),
                    maxStockLevel = if (form.itemType == ItemType.SERVICE) "0.000" else Money.toCanonicalQty(Money.parseQty(form.maxStockLevel)),
                    valuationMethod = form.valuationMethod,
                    defaultWarehouseId = if (form.itemType == ItemType.SERVICE) "" else form.warehouseId,
                    trackBatch = form.itemType == ItemType.GOODS && form.trackBatch,
                    imeiSupported = form.itemType == ItemType.GOODS && form.imeiSupported,
                    serialNumbersJson = Json.encodeToString(serialList),
                    description = form.description.trim(),
                    imageBase64 = form.imageBase64,
                    archived = form.archived
                )
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ItemType.entries.forEach { t ->
                FilterChip(
                    selected = form.itemType == t,
                    onClick = {
                        form.itemType = t
                        if (!form.skuManuallyEdited) {
                            form.sku = SkuGenerator.generateSku(
                                name = form.name,
                                category = form.category,
                                brand = form.brandName,
                                existingSkus = existingSkus,
                                isService = t == ItemType.SERVICE
                            )
                        }
                    },
                    label = { Text(t.label) },
                    modifier = Modifier.testTag("item_type_${t.name.lowercase()}")
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CompanyLogoAvatar(form.name.ifBlank { "Item" }, form.imageBase64, size = 48.dp)
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (form.imageBase64.isBlank()) "Pick Image" else "Change Image")
            }
        }

        NexbookDialogSectionTitle("Catalog Details")
        OutlinedTextField(
            value = form.name,
            onValueChange = {
                form.name = it
                form.err = ""
                if (!form.skuManuallyEdited) {
                    form.sku = SkuGenerator.generateSku(
                        name = it,
                        category = form.category,
                        brand = form.brandName,
                        existingSkus = existingSkus,
                        isService = form.itemType == ItemType.SERVICE
                    )
                }
            },
            label = { Text("Item / Service Name *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("item_name_input")
        )

        val appStrings = com.nexbook.business.ui.i18n.LocalAppStrings.current
        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = form.sku,
                    onValueChange = {
                        form.sku = it
                        form.skuManuallyEdited = it.isNotBlank()
                        form.err = ""
                    },
                    label = { Text("SKU *") },
                    supportingText = { Text(appStrings.skuFormatHint) },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                form.sku = SkuGenerator.generateSku(
                                    name = form.name,
                                    category = form.category,
                                    brand = form.brandName,
                                    existingSkus = existingSkus,
                                    isService = form.itemType == ItemType.SERVICE
                                )
                                form.skuManuallyEdited = false
                                form.err = ""
                            },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("item_auto_sku_button")
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = appStrings.autoSku,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("item_sku_input")
                )
            },
            second = {
                OutlinedTextField(
                    value = form.itemCode,
                    onValueChange = { form.itemCode = it },
                    label = { Text("Item Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = form.barcode,
                onValueChange = { form.barcode = it },
                label = { Text("Barcode / EAN / QR") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { form.showScanner = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan Barcode")
            }
        }

        if (parentCategories.isNotEmpty()) {
            EntitySelectorField(
                label = "Category",
                selectedLabel = form.category.ifBlank { "General" },
                options = parentCategories.map { it.name to it.name }.let { list ->
                    if (list.any { it.first.equals(form.category, true) } || form.category.isBlank()) list
                    else listOf(form.category to form.category) + list
                },
                onSelected = {
                    form.category = it
                    form.subcategory = ""
                    if (!form.skuManuallyEdited) {
                        form.sku = SkuGenerator.generateSku(
                            name = form.name,
                            category = it,
                            brand = form.brandName,
                            existingSkus = existingSkus,
                            isService = form.itemType == ItemType.SERVICE
                        )
                    }
                }
            )
        } else {
            OutlinedTextField(
                value = form.category,
                onValueChange = {
                    form.category = it
                    if (!form.skuManuallyEdited) {
                        form.sku = SkuGenerator.generateSku(
                            name = form.name,
                            category = it,
                            brand = form.brandName,
                            existingSkus = existingSkus,
                            isService = form.itemType == ItemType.SERVICE
                        )
                    }
                },
                label = { Text("Category") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (subCategories.isNotEmpty()) {
            EntitySelectorField(
                label = "Subcategory",
                selectedLabel = form.subcategory.ifBlank { "None" },
                options = listOf("" to "None") + subCategories.map { it.name to it.name },
                onSelected = { form.subcategory = it }
            )
        }

        if (activeBrands.isNotEmpty()) {
            EntitySelectorField(
                label = "Brand",
                selectedLabel = form.brandName.ifBlank { "None" },
                options = listOf("" to "None") + activeBrands.map { it.id to it.name },
                onSelected = { bid ->
                    form.brandId = bid
                    val nextBrand = activeBrands.firstOrNull { it.id == bid }?.name.orEmpty()
                    form.brandName = nextBrand
                    if (!form.skuManuallyEdited) {
                        form.sku = SkuGenerator.generateSku(
                            name = form.name,
                            category = form.category,
                            brand = nextBrand,
                            existingSkus = existingSkus,
                            isService = form.itemType == ItemType.SERVICE
                        )
                    }
                }
            )
        }

        if (activeUnits.isNotEmpty()) {
            EntitySelectorField(
                label = "Unit of Measure",
                selectedLabel = activeUnits.firstOrNull { it.symbol.equals(form.unit, true) }?.let { "${it.name} (${it.symbol})" } ?: form.unit,
                options = activeUnits.map { it.symbol to "${it.name} (${it.symbol})" },
                onSelected = { form.unit = it }
            )
        } else {
            OutlinedTextField(value = form.unit, onValueChange = { form.unit = it }, label = { Text("Unit (e.g. PCS, KG)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }

        NexbookDialogSectionTitle("Pricing & Taxation")
        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = form.salePrice,
                    onValueChange = { form.salePrice = it },
                    label = { Text("Sale Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = form.costPrice,
                    onValueChange = { form.costPrice = it },
                    label = { Text("Cost Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = form.wholesalePrice,
                    onValueChange = { form.wholesalePrice = it },
                    label = { Text("Wholesale Rate") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = form.discountPercent,
                    onValueChange = { form.discountPercent = it },
                    label = { Text("Discount %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        if (activeTaxes.isNotEmpty()) {
            val matchedTax = activeTaxes.firstOrNull {
                Money.parse(it.ratePercent).compareTo(Money.parse(form.taxRatePercent)) == 0
            }
            EntitySelectorField(
                label = "Default Tax Rate",
                selectedLabel = matchedTax?.let { "${it.name} (${it.ratePercent}%)" } ?: "Custom (${form.taxRatePercent}%)",
                options = activeTaxes.map { it.id to "${it.name} (${it.ratePercent}%)" },
                onSelected = { tid ->
                    activeTaxes.firstOrNull { it.id == tid }?.let { form.taxRatePercent = it.ratePercent }
                }
            )
        } else {
            OutlinedTextField(
                value = form.taxRatePercent,
                onValueChange = { form.taxRatePercent = it },
                label = { Text("Tax %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (form.itemType == ItemType.GOODS) {
            NexbookDialogSectionTitle("Inventory Controls")
            if (warehouses.isNotEmpty()) {
                EntitySelectorField(
                    label = "Default Warehouse",
                    selectedLabel = warehouses.firstOrNull { it.id == form.warehouseId }?.name ?: "Select Warehouse",
                    options = warehouses.map { it.id to "${it.name} (${it.code})" },
                    onSelected = { form.warehouseId = it }
                )
            }

            ResponsiveTwoColumnRow(
                first = {
                    OutlinedTextField(
                        value = form.openingQty,
                        onValueChange = { form.openingQty = it },
                        label = { Text("Opening Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = form.reorderPoint,
                        onValueChange = { form.reorderPoint = it },
                        label = { Text("Reorder Alert") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )

            ResponsiveTwoColumnRow(
                first = {
                    OutlinedTextField(
                        value = form.minStockLevel,
                        onValueChange = { form.minStockLevel = it },
                        label = { Text("Min Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = form.maxStockLevel,
                        onValueChange = { form.maxStockLevel = it },
                        label = { Text("Max Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ValuationMethod.entries.forEach { vm ->
                    FilterChip(selected = form.valuationMethod == vm, onClick = { form.valuationMethod = vm }, label = { Text(vm.label) })
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Track Batch & Expiry", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = form.trackBatch, onCheckedChange = { form.trackBatch = it })
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("IMEI / Serialized Item", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = form.imeiSupported, onCheckedChange = { form.imeiSupported = it })
            }

            if (form.imeiSupported) {
                OutlinedTextField(
                    value = form.serialNumbersCsv,
                    onValueChange = { form.serialNumbersCsv = it },
                    label = { Text("Serial / IMEI Numbers (comma separated)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        OutlinedTextField(
            value = form.description,
            onValueChange = { form.description = it },
            label = { Text("Description") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        if (existing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Active Item", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = !form.archived, onCheckedChange = { form.archived = !it })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountEditorDialog(
    uid: String,
    companyId: String,
    allAccounts: List<Account> = emptyList(),
    existing: Account?,
    onDismiss: () -> Unit,
    onSave: (Account) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val keyId = existing?.id
    val form = remember(keyId) { AccountFormState(existing) }

    val candidateParents = remember(allAccounts, keyId, form.type) {
        allAccounts.filter { it.id != keyId && it.type == form.type }.sortedBy { it.code }
    }

    if (form.confirmDelete && onDelete != null) {
        NexbookConfirmDeleteDialog(
            title = "Delete ${existing?.code} ${existing?.name}?",
            message = "Accounts linked to journal entries, vouchers, or payment modes are protected.",
            onDismiss = { form.confirmDelete = false },
            onConfirm = {
                form.confirmDelete = false
                onDelete()
            }
        )
    }

    NexbookFormDialog(
        title = if (existing == null) "New Ledger Account" else "Edit Account",
        subtitle = existing?.let { "${it.code} • ${it.type.label}" },
        onDismiss = onDismiss,
        saveTestTag = "account_save_button",
        errorMessage = form.err,
        secondaryDestructiveLabel = if (existing != null && !existing.systemAccount && onDelete != null) "Delete" else null,
        onSecondaryDestructive = if (existing != null && !existing.systemAccount && onDelete != null) ({ form.confirmDelete = true }) else null,
        dialogTestTag = "account_editor_dialog",
        onSave = {
            if (form.code.isBlank() || form.name.isBlank()) {
                form.err = "Account code and name are required."
                return@NexbookFormDialog
            }
            val base = existing ?: Account(
                id = "",
                userId = uid,
                companyId = companyId,
                code = form.code.trim(),
                name = form.name.trim(),
                type = form.type
            )
            onSave(
                base.copy(
                    code = form.code.trim(),
                    name = form.name.trim(),
                    type = if (existing?.systemAccount == true) existing.type else form.type,
                    subType = if (existing?.systemAccount == true) existing.subType else form.subType,
                    accountGroup = if (existing?.systemAccount == true) existing.accountGroup else form.accountGroup,
                    parentAccountId = form.parentAccountId,
                    openingBalance = Money.toCanonical(Money.parse(form.openingBalance)),
                    archived = if (existing?.systemAccount == true) false else form.archived
                )
            )
        }
    ) {
        ResponsiveTwoColumnRow(
            leftWeight = 0.75f,
            rightWeight = 1.25f,
            first = {
                OutlinedTextField(
                    value = form.code,
                    onValueChange = { form.code = it; form.err = "" },
                    label = { Text("Account Code *") },
                    enabled = existing?.systemAccount != true,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("account_code_input")
                )
            },
            second = {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = { form.name = it; form.err = "" },
                    label = { Text("Account Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("account_name_input")
                )
            }
        )

        if (existing?.systemAccount != true) {
            NexbookDialogSectionTitle("Account Classification")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AccountType.entries.forEach { t ->
                    FilterChip(
                        selected = form.type == t,
                        onClick = {
                            form.type = t
                            form.accountGroup = when (t) {
                                AccountType.ASSET -> AccountGroup.ASSETS
                                AccountType.LIABILITY -> AccountGroup.LIABILITIES
                                AccountType.EQUITY -> AccountGroup.CAPITAL_EQUITY
                                AccountType.INCOME -> AccountGroup.INCOME
                                AccountType.EXPENSE -> AccountGroup.EXPENSES
                            }
                            form.parentAccountId = ""
                        },
                        label = { Text(t.label) }
                    )
                }
            }

            EntitySelectorField(
                label = "Account Group",
                selectedLabel = form.accountGroup.label,
                options = AccountGroup.entries.map { it.name to it.label },
                onSelected = { g ->
                    form.accountGroup = enumValueOrDefault(g, AccountGroup.ASSETS)
                    if (form.accountGroup == AccountGroup.CASH) form.subType = AccountSubType.CASH
                    else if (form.accountGroup == AccountGroup.BANK) form.subType = AccountSubType.BANK
                }
            )

            EntitySelectorField(
                label = "Sub-Type",
                selectedLabel = form.subType.label,
                options = AccountSubType.entries.map { it.name to it.label },
                onSelected = { s -> form.subType = enumValueOrDefault(s, AccountSubType.GENERAL) }
            )
        }

        if (candidateParents.isNotEmpty()) {
            EntitySelectorField(
                label = "Parent Account (Optional)",
                selectedLabel = candidateParents.firstOrNull { it.id == form.parentAccountId }?.let { "${it.code} ${it.name}" } ?: "Top-Level Account",
                options = listOf("" to "Top-Level Account") + candidateParents.map { it.id to "${it.code} ${it.name}" },
                onSelected = { form.parentAccountId = it }
            )
        }

        OutlinedTextField(
            value = form.openingBalance,
            onValueChange = { form.openingBalance = it },
            label = { Text("Opening Balance") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (existing != null && !existing.systemAccount) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Active Account", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = !form.archived, onCheckedChange = { form.archived = !it })
            }
        }
    }
}

@Composable
fun WarehouseEditorDialog(
    uid: String,
    companyId: String,
    existing: Warehouse?,
    onDismiss: () -> Unit,
    onSave: (Warehouse) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val keyId = existing?.id
    val form = remember(keyId) { WarehouseFormState(existing) }

    if (form.confirmDelete && onDelete != null) {
        NexbookConfirmDeleteDialog(
            title = "Delete ${existing?.name ?: "Warehouse"}?",
            message = "Warehouses referenced by stock movements, items, or POS registers are protected.",
            onDismiss = { form.confirmDelete = false },
            onConfirm = {
                form.confirmDelete = false
                onDelete()
            }
        )
    }

    NexbookFormDialog(
        title = if (existing == null) "New Warehouse / Godown" else "Edit Warehouse",
        subtitle = existing?.code,
        onDismiss = onDismiss,
        saveTestTag = "warehouse_save_button",
        errorMessage = form.err,
        secondaryDestructiveLabel = if (existing != null && !existing.defaultWarehouse && onDelete != null) "Delete" else null,
        onSecondaryDestructive = if (existing != null && !existing.defaultWarehouse && onDelete != null) ({ form.confirmDelete = true }) else null,
        dialogTestTag = "warehouse_editor_dialog",
        onSave = {
            if (form.name.isBlank() || form.code.isBlank()) {
                form.err = "Warehouse name and code are required."
                return@NexbookFormDialog
            }
            val base = existing ?: Warehouse(
                id = "",
                userId = uid,
                companyId = companyId,
                name = form.name.trim(),
                code = form.code.trim().uppercase()
            )
            onSave(
                base.copy(
                    name = form.name.trim(),
                    code = form.code.trim().uppercase(),
                    address = form.address.trim(),
                    defaultWarehouse = form.isDefault,
                    archived = if (form.isDefault) false else form.archived
                )
            )
        }
    ) {
        OutlinedTextField(
            value = form.name,
            onValueChange = { form.name = it; form.err = "" },
            label = { Text("Warehouse Name *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("warehouse_name_input")
        )
        OutlinedTextField(
            value = form.code,
            onValueChange = { form.code = it; form.err = "" },
            label = { Text("Code *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.address,
            onValueChange = { form.address = it },
            label = { Text("Address / Location") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Default Warehouse", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = form.isDefault, onCheckedChange = { form.isDefault = it })
        }
        if (existing != null && !existing.defaultWarehouse) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Active Warehouse", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = !form.archived, onCheckedChange = { form.archived = !it })
            }
        }
    }
}
