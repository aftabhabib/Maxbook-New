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
import androidx.compose.ui.text.font.FontWeight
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
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember(existing?.id) { mutableStateOf(existing?.type ?: PartyType.CUSTOMER) }
    var groupId by remember(existing?.id) { mutableStateOf(existing?.groupId.orEmpty()) }
    var contactPerson by remember(existing?.id) { mutableStateOf(existing?.contactPerson.orEmpty()) }
    var phoneCountry by remember(existing?.id) {
        mutableStateOf(
            PhoneNumberHelper.detectCountryFromPhone(
                existing?.phoneE164,
                PhoneNumberHelper.defaultCountry(existing?.country).isoCode
            )
        )
    }
    var waCountry by remember(existing?.id) {
        mutableStateOf(
            PhoneNumberHelper.detectCountryFromPhone(
                existing?.whatsappE164,
                PhoneNumberHelper.defaultCountry(existing?.country).isoCode
            )
        )
    }
    var phone by remember(existing?.id) { mutableStateOf(existing?.phoneE164.orEmpty()) }
    var whatsapp by remember(existing?.id) { mutableStateOf(existing?.whatsappE164.orEmpty()) }
    var email by remember(existing?.id) { mutableStateOf(existing?.email.orEmpty()) }
    var taxId by remember(existing?.id) { mutableStateOf(existing?.taxId.orEmpty()) }
    var address by remember(existing?.id) { mutableStateOf(existing?.address.orEmpty()) }
    var shippingAddress by remember(existing?.id) { mutableStateOf(existing?.shippingAddress.orEmpty()) }
    var city by remember(existing?.id) { mutableStateOf(existing?.city.orEmpty()) }
    var stateName by remember(existing?.id) { mutableStateOf(existing?.state.orEmpty()) }
    var countryName by remember(existing?.id) { mutableStateOf(existing?.country.orEmpty()) }
    var creditLimit by remember(existing?.id) { mutableStateOf(existing?.creditLimit ?: "0.00") }
    var terms by remember(existing?.id) { mutableStateOf(existing?.paymentTermsDays?.toString() ?: "0") }
    var opening by remember(existing?.id) { mutableStateOf(existing?.openingBalance ?: "0.00") }
    var openingReceivable by remember(existing?.id) { mutableStateOf(existing?.openingBalanceReceivable ?: true) }
    var notes by remember(existing?.id) { mutableStateOf(existing?.notes.orEmpty()) }
    var archived by remember(existing?.id) { mutableStateOf(existing?.archived ?: false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }

    val activeGroups = remember(partyGroups) { partyGroups.filter { it.active } }
    val activeRegions = remember(regionalLocations) { regionalLocations.filter { it.active } }

    if (confirmDelete && onDelete != null) {
        NexbookConfirmDeleteDialog(
            title = "Delete ${existing?.name ?: "Party"}?",
            message = "Parties with linked vouchers or ledger lines are protected from deletion. Toggle Inactive instead if history exists.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }

    NexbookFormDialog(
        title = if (existing == null) "New Party" else "Edit Party",
        subtitle = if (existing == null) "Customer, supplier, or dual ledger party" else existing.name,
        onDismiss = onDismiss,
        saveTestTag = "party_save_button",
        errorMessage = err,
        secondaryDestructiveLabel = if (existing != null && onDelete != null) "Delete" else null,
        onSecondaryDestructive = if (existing != null && onDelete != null) ({ confirmDelete = true }) else null,
        dialogTestTag = "party_editor_dialog",
        onSave = {
            if (name.isBlank()) {
                err = "Party name is required."
                return@NexbookFormDialog
            }
            val normPhone = if (phone.isNotBlank()) {
                PhoneNumberHelper.normalizeToE164(phone, phoneCountry.isoCode) ?: run {
                    err = "Enter a valid phone number for ${phoneCountry.name} (${phoneCountry.dialCode})."
                    return@NexbookFormDialog
                }
            } else ""
            val normWa = if (whatsapp.isNotBlank()) {
                PhoneNumberHelper.normalizeToE164(whatsapp, waCountry.isoCode) ?: run {
                    err = "Enter a valid WhatsApp number for ${waCountry.name} (${waCountry.dialCode})."
                    return@NexbookFormDialog
                }
            } else normPhone
            val base = existing ?: Party(
                id = "",
                userId = uid,
                companyId = companyId,
                name = name.trim(),
                type = type
            )
            onSave(
                base.copy(
                    name = name.trim(),
                    type = type,
                    groupId = groupId,
                    contactPerson = contactPerson.trim(),
                    phoneE164 = normPhone,
                    whatsappE164 = normWa,
                    email = email.trim(),
                    taxId = taxId.trim(),
                    address = address.trim(),
                    shippingAddress = shippingAddress.trim(),
                    city = city.trim(),
                    state = stateName.trim(),
                    country = countryName.trim(),
                    creditLimit = Money.toCanonical(Money.parse(creditLimit)),
                    paymentTermsDays = terms.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    openingBalance = Money.toCanonical(Money.parse(opening)),
                    openingBalanceReceivable = openingReceivable,
                    notes = notes.trim(),
                    archived = archived
                )
            )
        }
    ) {
        NexbookDialogSectionTitle("Identity & Classification")
        OutlinedTextField(
            value = name,
            onValueChange = { name = it; err = "" },
            label = { Text("Party / Business Name *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("party_name_input")
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PartyType.entries.forEach { t ->
                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
            }
        }

        if (activeGroups.isNotEmpty()) {
            EntitySelectorField(
                label = "Party Group",
                selectedLabel = activeGroups.firstOrNull { it.id == groupId }?.name ?: "No Group",
                options = listOf("" to "No Group") + activeGroups.map { it.id to "${it.name} (${it.defaultDiscountPercent}% disc)" },
                onSelected = { id ->
                    groupId = id
                    val grp = activeGroups.firstOrNull { it.id == id }
                    if (existing == null && grp != null && Money.parse(creditLimit).compareTo(BigDecimal.ZERO) == 0) {
                        creditLimit = grp.defaultCreditLimit
                    }
                }
            )
        }

        NexbookDialogSectionTitle("Contact Channels")
        OutlinedTextField(
            value = contactPerson,
            onValueChange = { contactPerson = it },
            label = { Text("Contact Person") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        CountryPhoneField(
            label = "Phone Number",
            valueE164OrRaw = phone,
            selectedCountry = phoneCountry,
            onCountryChanged = { chosen ->
                phoneCountry = chosen
                if (countryName.isBlank()) countryName = chosen.name
            },
            onValueChange = { phone = it; err = "" },
            inputTestTag = "party_phone_input",
            pickerTestTag = "party_phone_country_picker"
        )

        CountryPhoneField(
            label = "WhatsApp Number",
            valueE164OrRaw = whatsapp,
            selectedCountry = waCountry,
            onCountryChanged = { waCountry = it },
            onValueChange = { whatsapp = it; err = "" },
            inputTestTag = "party_whatsapp_input",
            pickerTestTag = "party_whatsapp_country_picker"
        )

        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = taxId,
                    onValueChange = { taxId = it },
                    label = { Text("Tax / NTN / VAT #") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        NexbookDialogSectionTitle("Location & Addresses")
        if (activeRegions.isNotEmpty()) {
            val matchedRegion = activeRegions.firstOrNull {
                it.countryName.equals(countryName, true) && (it.stateName.isBlank() || it.stateName.equals(stateName, true))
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
                        countryName = r.countryName
                        stateName = r.stateName
                    }
                }
            )
        }

        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = stateName,
                    onValueChange = { stateName = it },
                    label = { Text("State / Province") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        OutlinedTextField(
            value = countryName,
            onValueChange = { countryName = it },
            label = { Text("Country") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Billing Address") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = shippingAddress,
            onValueChange = { shippingAddress = it },
            label = { Text("Shipping Address") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        NexbookDialogSectionTitle("Credit Terms & Opening Balance")
        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = creditLimit,
                    onValueChange = { creditLimit = it },
                    label = { Text("Credit Limit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = terms,
                    onValueChange = { terms = it },
                    label = { Text("Terms (Days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        OutlinedTextField(
            value = opening,
            onValueChange = { opening = it },
            label = { Text("Opening Balance") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Opening Balance is Receivable", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = openingReceivable, onCheckedChange = { openingReceivable = it })
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        if (existing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Active Party", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = !archived, onCheckedChange = { archived = !it })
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
    var itemType by remember(existing?.id) { mutableStateOf(existing?.itemType ?: ItemType.GOODS) }
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var sku by remember(existing?.id) {
        mutableStateOf(
            existing?.sku?.takeIf { it.isNotBlank() }
                ?: SkuGenerator.generateSku(
                    name = "",
                    category = existing?.category ?: "General",
                    brand = existing?.brandName.orEmpty(),
                    existingSkus = existingSkus,
                    isService = (existing?.itemType ?: ItemType.GOODS) == ItemType.SERVICE
                )
        )
    }
    var skuManuallyEdited by remember(existing?.id) { mutableStateOf(existing != null) }
    var itemCode by remember(existing?.id) { mutableStateOf(existing?.itemCode.orEmpty()) }
    var barcode by remember(existing?.id) { mutableStateOf(existing?.barcode.orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "General") }
    var subcategory by remember(existing?.id) { mutableStateOf(existing?.subcategory.orEmpty()) }
    var brandId by remember(existing?.id) { mutableStateOf(existing?.brandId.orEmpty()) }
    var brandName by remember(existing?.id) { mutableStateOf(existing?.brandName.orEmpty()) }
    var unit by remember(existing?.id) { mutableStateOf(existing?.unit ?: "PCS") }
    var salePrice by remember(existing?.id) { mutableStateOf(existing?.salePrice ?: "0.00") }
    var costPrice by remember(existing?.id) { mutableStateOf(existing?.costPrice ?: "0.00") }
    var wholesalePrice by remember(existing?.id) { mutableStateOf(existing?.wholesalePrice ?: "0.00") }
    var discountPercent by remember(existing?.id) { mutableStateOf(existing?.discountPercent ?: "0.00") }
    var taxRatePercent by remember(existing?.id) { mutableStateOf(existing?.taxRatePercent ?: "0.00") }
    var openingQty by remember(existing?.id) { mutableStateOf(existing?.openingQty ?: "0.000") }
    var reorderPoint by remember(existing?.id) { mutableStateOf(existing?.reorderPoint ?: "5.000") }
    var minStockLevel by remember(existing?.id) { mutableStateOf(existing?.minStockLevel ?: "0.000") }
    var maxStockLevel by remember(existing?.id) { mutableStateOf(existing?.maxStockLevel ?: "0.000") }
    var valuationMethod by remember(existing?.id) { mutableStateOf(existing?.valuationMethod ?: ValuationMethod.WEIGHTED_AVG) }
    var warehouseId by remember(existing?.id) {
        mutableStateOf(
            existing?.defaultWarehouseId?.takeIf { it.isNotBlank() }
                ?: warehouses.firstOrNull { it.defaultWarehouse }?.id
                ?: warehouses.firstOrNull()?.id.orEmpty()
        )
    }
    var trackBatch by remember(existing?.id) { mutableStateOf(existing?.trackBatch ?: false) }
    var imeiSupported by remember(existing?.id) { mutableStateOf(existing?.imeiSupported ?: false) }
    var serialNumbersCsv by remember(existing?.id) {
        val parsed = existing?.serialNumbersJson?.let {
            runCatching { Json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList())
        }.orEmpty()
        mutableStateOf(parsed.joinToString(", "))
    }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var imageBase64 by remember(existing?.id) { mutableStateOf(existing?.imageBase64.orEmpty()) }
    var archived by remember(existing?.id) { mutableStateOf(existing?.archived ?: false) }
    var showScanner by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }

    val activeCategories = remember(categories) { categories.filter { it.active } }
    val parentCategories = remember(activeCategories) { activeCategories.filter { it.parentCategoryId.isBlank() } }
    val subCategories = remember(activeCategories, category) {
        val selectedParentId = activeCategories.firstOrNull { it.name.equals(category, true) }?.id.orEmpty()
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
                if (encoded.isNotBlank()) imageBase64 = encoded
            }
        }
    }

    if (showScanner) {
        PosBarcodeScannerDialog(
            onDismiss = { showScanner = false },
            onBarcodeDetected = { code ->
                barcode = code
                showScanner = false
            }
        )
    }

    if (confirmDelete && onDelete != null) {
        NexbookConfirmDeleteDialog(
            title = "Delete ${existing?.name ?: "Item"}?",
            message = "Items with invoice or stock history cannot be deleted. Mark the item inactive instead.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }

    NexbookFormDialog(
        title = if (existing == null) "New Item / Service" else "Edit Item",
        subtitle = existing?.sku,
        onDismiss = onDismiss,
        saveTestTag = "item_save_button",
        errorMessage = err,
        secondaryDestructiveLabel = if (existing != null && onDelete != null) "Delete" else null,
        onSecondaryDestructive = if (existing != null && onDelete != null) ({ confirmDelete = true }) else null,
        dialogTestTag = "item_editor_dialog",
        onSave = {
            if (name.isBlank() || sku.isBlank()) {
                err = "Item name and SKU are required."
                return@NexbookFormDialog
            }
            val serialList = serialNumbersCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val base = existing ?: Item(
                id = "",
                userId = uid,
                companyId = companyId,
                sku = sku.trim(),
                name = name.trim()
            )
            onSave(
                base.copy(
                    itemType = itemType,
                    name = name.trim(),
                    sku = sku.trim().uppercase(),
                    itemCode = itemCode.trim().uppercase(),
                    barcode = barcode.trim(),
                    category = category.trim().ifBlank { "General" },
                    subcategory = subcategory.trim(),
                    brandId = brandId,
                    brandName = brandName.trim(),
                    unit = unit.trim().ifBlank { "PCS" }.uppercase(),
                    salePrice = Money.toCanonical(Money.parse(salePrice)),
                    costPrice = Money.toCanonical(Money.parse(costPrice)),
                    wholesalePrice = Money.toCanonical(Money.parse(wholesalePrice)),
                    discountPercent = Money.toCanonical(Money.parse(discountPercent)),
                    taxRatePercent = Money.toCanonical(Money.parse(taxRatePercent)),
                    openingQty = if (itemType == ItemType.SERVICE) "0.000" else Money.toCanonicalQty(Money.parseQty(openingQty)),
                    reorderPoint = if (itemType == ItemType.SERVICE) "0.000" else Money.toCanonicalQty(Money.parseQty(reorderPoint)),
                    minStockLevel = if (itemType == ItemType.SERVICE) "0.000" else Money.toCanonicalQty(Money.parseQty(minStockLevel)),
                    maxStockLevel = if (itemType == ItemType.SERVICE) "0.000" else Money.toCanonicalQty(Money.parseQty(maxStockLevel)),
                    valuationMethod = valuationMethod,
                    defaultWarehouseId = if (itemType == ItemType.SERVICE) "" else warehouseId,
                    trackBatch = itemType == ItemType.GOODS && trackBatch,
                    imeiSupported = itemType == ItemType.GOODS && imeiSupported,
                    serialNumbersJson = Json.encodeToString(serialList),
                    description = description.trim(),
                    imageBase64 = imageBase64,
                    archived = archived
                )
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ItemType.entries.forEach { t ->
                FilterChip(
                    selected = itemType == t,
                    onClick = {
                        itemType = t
                        if (!skuManuallyEdited) {
                            sku = SkuGenerator.generateSku(
                                name = name,
                                category = category,
                                brand = brandName,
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
            CompanyLogoAvatar(name.ifBlank { "Item" }, imageBase64, size = 48.dp)
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (imageBase64.isBlank()) "Pick Image" else "Change Image")
            }
        }

        NexbookDialogSectionTitle("Catalog Details")
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                err = ""
                if (!skuManuallyEdited) {
                    sku = SkuGenerator.generateSku(
                        name = it,
                        category = category,
                        brand = brandName,
                        existingSkus = existingSkus,
                        isService = itemType == ItemType.SERVICE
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
                    value = sku,
                    onValueChange = {
                        sku = it
                        skuManuallyEdited = it.isNotBlank()
                        err = ""
                    },
                    label = { Text("SKU *") },
                    supportingText = { Text(appStrings.skuFormatHint) },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                sku = SkuGenerator.generateSku(
                                    name = name,
                                    category = category,
                                    brand = brandName,
                                    existingSkus = existingSkus,
                                    isService = itemType == ItemType.SERVICE
                                )
                                skuManuallyEdited = false
                                err = ""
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
                    value = itemCode,
                    onValueChange = { itemCode = it },
                    label = { Text("Item Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = barcode,
                onValueChange = { barcode = it },
                label = { Text("Barcode / EAN / QR") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showScanner = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan Barcode")
            }
        }

        if (parentCategories.isNotEmpty()) {
            EntitySelectorField(
                label = "Category",
                selectedLabel = category.ifBlank { "General" },
                options = parentCategories.map { it.name to it.name }.let { list ->
                    if (list.any { it.first.equals(category, true) } || category.isBlank()) list
                    else listOf(category to category) + list
                },
                onSelected = {
                    category = it
                    subcategory = ""
                    if (!skuManuallyEdited) {
                        sku = SkuGenerator.generateSku(
                            name = name,
                            category = it,
                            brand = brandName,
                            existingSkus = existingSkus,
                            isService = itemType == ItemType.SERVICE
                        )
                    }
                }
            )
        } else {
            OutlinedTextField(
                value = category,
                onValueChange = {
                    category = it
                    if (!skuManuallyEdited) {
                        sku = SkuGenerator.generateSku(
                            name = name,
                            category = it,
                            brand = brandName,
                            existingSkus = existingSkus,
                            isService = itemType == ItemType.SERVICE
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
                selectedLabel = subcategory.ifBlank { "None" },
                options = listOf("" to "None") + subCategories.map { it.name to it.name },
                onSelected = { subcategory = it }
            )
        }

        if (activeBrands.isNotEmpty()) {
            EntitySelectorField(
                label = "Brand",
                selectedLabel = brandName.ifBlank { "None" },
                options = listOf("" to "None") + activeBrands.map { it.id to it.name },
                onSelected = { bid ->
                    brandId = bid
                    val nextBrand = activeBrands.firstOrNull { it.id == bid }?.name.orEmpty()
                    brandName = nextBrand
                    if (!skuManuallyEdited) {
                        sku = SkuGenerator.generateSku(
                            name = name,
                            category = category,
                            brand = nextBrand,
                            existingSkus = existingSkus,
                            isService = itemType == ItemType.SERVICE
                        )
                    }
                }
            )
        }

        if (activeUnits.isNotEmpty()) {
            EntitySelectorField(
                label = "Unit of Measure",
                selectedLabel = activeUnits.firstOrNull { it.symbol.equals(unit, true) }?.let { "${it.name} (${it.symbol})" } ?: unit,
                options = activeUnits.map { it.symbol to "${it.name} (${it.symbol})" },
                onSelected = { unit = it }
            )
        } else {
            OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (e.g. PCS, KG)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }

        NexbookDialogSectionTitle("Pricing & Taxation")
        ResponsiveTwoColumnRow(
            first = {
                OutlinedTextField(
                    value = salePrice,
                    onValueChange = { salePrice = it },
                    label = { Text("Sale Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = costPrice,
                    onValueChange = { costPrice = it },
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
                    value = wholesalePrice,
                    onValueChange = { wholesalePrice = it },
                    label = { Text("Wholesale Rate") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            second = {
                OutlinedTextField(
                    value = discountPercent,
                    onValueChange = { discountPercent = it },
                    label = { Text("Discount %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        if (activeTaxes.isNotEmpty()) {
            val matchedTax = activeTaxes.firstOrNull {
                Money.parse(it.ratePercent).compareTo(Money.parse(taxRatePercent)) == 0
            }
            EntitySelectorField(
                label = "Default Tax Rate",
                selectedLabel = matchedTax?.let { "${it.name} (${it.ratePercent}%)" } ?: "Custom (${taxRatePercent}%)",
                options = activeTaxes.map { it.id to "${it.name} (${it.ratePercent}%)" },
                onSelected = { tid ->
                    activeTaxes.firstOrNull { it.id == tid }?.let { taxRatePercent = it.ratePercent }
                }
            )
        } else {
            OutlinedTextField(
                value = taxRatePercent,
                onValueChange = { taxRatePercent = it },
                label = { Text("Tax %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (itemType == ItemType.GOODS) {
            NexbookDialogSectionTitle("Inventory Controls")
            if (warehouses.isNotEmpty()) {
                EntitySelectorField(
                    label = "Default Warehouse",
                    selectedLabel = warehouses.firstOrNull { it.id == warehouseId }?.name ?: "Select Warehouse",
                    options = warehouses.map { it.id to "${it.name} (${it.code})" },
                    onSelected = { warehouseId = it }
                )
            }

            ResponsiveTwoColumnRow(
                first = {
                    OutlinedTextField(
                        value = openingQty,
                        onValueChange = { openingQty = it },
                        label = { Text("Opening Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = reorderPoint,
                        onValueChange = { reorderPoint = it },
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
                        value = minStockLevel,
                        onValueChange = { minStockLevel = it },
                        label = { Text("Min Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = maxStockLevel,
                        onValueChange = { maxStockLevel = it },
                        label = { Text("Max Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ValuationMethod.entries.forEach { vm ->
                    FilterChip(selected = valuationMethod == vm, onClick = { valuationMethod = vm }, label = { Text(vm.label) })
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Track Batch & Expiry", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = trackBatch, onCheckedChange = { trackBatch = it })
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("IMEI / Serialized Item", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = imeiSupported, onCheckedChange = { imeiSupported = it })
            }

            if (imeiSupported) {
                OutlinedTextField(
                    value = serialNumbersCsv,
                    onValueChange = { serialNumbersCsv = it },
                    label = { Text("Serial / IMEI Numbers (comma separated)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        if (existing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Active Item", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = !archived, onCheckedChange = { archived = !it })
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
    var code by remember(existing?.id) { mutableStateOf(existing?.code.orEmpty()) }
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember(existing?.id) { mutableStateOf(existing?.type ?: AccountType.EXPENSE) }
    var subType by remember(existing?.id) { mutableStateOf(existing?.subType ?: AccountSubType.GENERAL) }
    var accountGroup by remember(existing?.id) { mutableStateOf(existing?.accountGroup ?: AccountGroup.EXPENSES) }
    var parentAccountId by remember(existing?.id) { mutableStateOf(existing?.parentAccountId.orEmpty()) }
    var openingBalance by remember(existing?.id) { mutableStateOf(existing?.openingBalance ?: "0.00") }
    var archived by remember(existing?.id) { mutableStateOf(existing?.archived ?: false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }

    val candidateParents = remember(allAccounts, existing?.id, type) {
        allAccounts.filter { it.id != existing?.id && it.type == type }.sortedBy { it.code }
    }

    if (confirmDelete && onDelete != null) {
        NexbookConfirmDeleteDialog(
            title = "Delete ${existing?.code} ${existing?.name}?",
            message = "Accounts linked to journal entries, vouchers, or payment modes are protected.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }

    NexbookFormDialog(
        title = if (existing == null) "New Ledger Account" else "Edit Account",
        subtitle = existing?.let { "${it.code} • ${it.type.label}" },
        onDismiss = onDismiss,
        saveTestTag = "account_save_button",
        errorMessage = err,
        secondaryDestructiveLabel = if (existing != null && !existing.systemAccount && onDelete != null) "Delete" else null,
        onSecondaryDestructive = if (existing != null && !existing.systemAccount && onDelete != null) ({ confirmDelete = true }) else null,
        dialogTestTag = "account_editor_dialog",
        onSave = {
            if (code.isBlank() || name.isBlank()) {
                err = "Account code and name are required."
                return@NexbookFormDialog
            }
            val base = existing ?: Account(
                id = "",
                userId = uid,
                companyId = companyId,
                code = code.trim(),
                name = name.trim(),
                type = type
            )
            onSave(
                base.copy(
                    code = code.trim(),
                    name = name.trim(),
                    type = if (existing?.systemAccount == true) existing.type else type,
                    subType = if (existing?.systemAccount == true) existing.subType else subType,
                    accountGroup = if (existing?.systemAccount == true) existing.accountGroup else accountGroup,
                    parentAccountId = parentAccountId,
                    openingBalance = Money.toCanonical(Money.parse(openingBalance)),
                    archived = if (existing?.systemAccount == true) false else archived
                )
            )
        }
    ) {
        ResponsiveTwoColumnRow(
            leftWeight = 0.75f,
            rightWeight = 1.25f,
            first = {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it; err = "" },
                    label = { Text("Account Code *") },
                    enabled = existing?.systemAccount != true,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("account_code_input")
                )
            },
            second = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; err = "" },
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
                        selected = type == t,
                        onClick = {
                            type = t
                            accountGroup = when (t) {
                                AccountType.ASSET -> AccountGroup.ASSETS
                                AccountType.LIABILITY -> AccountGroup.LIABILITIES
                                AccountType.EQUITY -> AccountGroup.CAPITAL_EQUITY
                                AccountType.INCOME -> AccountGroup.INCOME
                                AccountType.EXPENSE -> AccountGroup.EXPENSES
                            }
                            parentAccountId = ""
                        },
                        label = { Text(t.label) }
                    )
                }
            }

            EntitySelectorField(
                label = "Account Group",
                selectedLabel = accountGroup.label,
                options = AccountGroup.entries.map { it.name to it.label },
                onSelected = { g ->
                    accountGroup = enumValueOrDefault(g, AccountGroup.ASSETS)
                    if (accountGroup == AccountGroup.CASH) subType = AccountSubType.CASH
                    else if (accountGroup == AccountGroup.BANK) subType = AccountSubType.BANK
                }
            )

            EntitySelectorField(
                label = "Sub-Type",
                selectedLabel = subType.label,
                options = AccountSubType.entries.map { it.name to it.label },
                onSelected = { s -> subType = enumValueOrDefault(s, AccountSubType.GENERAL) }
            )
        }

        if (candidateParents.isNotEmpty()) {
            EntitySelectorField(
                label = "Parent Account (Optional)",
                selectedLabel = candidateParents.firstOrNull { it.id == parentAccountId }?.let { "${it.code} ${it.name}" } ?: "Top-Level Account",
                options = listOf("" to "Top-Level Account") + candidateParents.map { it.id to "${it.code} ${it.name}" },
                onSelected = { parentAccountId = it }
            )
        }

        OutlinedTextField(
            value = openingBalance,
            onValueChange = { openingBalance = it },
            label = { Text("Opening Balance") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (existing != null && !existing.systemAccount) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Active Account", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = !archived, onCheckedChange = { archived = !it })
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
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var code by remember(existing?.id) { mutableStateOf(existing?.code ?: "WH-01") }
    var address by remember(existing?.id) { mutableStateOf(existing?.address.orEmpty()) }
    var isDefault by remember(existing?.id) { mutableStateOf(existing?.defaultWarehouse ?: false) }
    var archived by remember(existing?.id) { mutableStateOf(existing?.archived ?: false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }

    if (confirmDelete && onDelete != null) {
        NexbookConfirmDeleteDialog(
            title = "Delete ${existing?.name ?: "Warehouse"}?",
            message = "Warehouses referenced by stock movements, items, or POS registers are protected.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }

    NexbookFormDialog(
        title = if (existing == null) "New Warehouse / Godown" else "Edit Warehouse",
        subtitle = existing?.code,
        onDismiss = onDismiss,
        saveTestTag = "warehouse_save_button",
        errorMessage = err,
        secondaryDestructiveLabel = if (existing != null && !existing.defaultWarehouse && onDelete != null) "Delete" else null,
        onSecondaryDestructive = if (existing != null && !existing.defaultWarehouse && onDelete != null) ({ confirmDelete = true }) else null,
        dialogTestTag = "warehouse_editor_dialog",
        onSave = {
            if (name.isBlank() || code.isBlank()) {
                err = "Warehouse name and code are required."
                return@NexbookFormDialog
            }
            val base = existing ?: Warehouse(
                id = "",
                userId = uid,
                companyId = companyId,
                name = name.trim(),
                code = code.trim().uppercase()
            )
            onSave(
                base.copy(
                    name = name.trim(),
                    code = code.trim().uppercase(),
                    address = address.trim(),
                    defaultWarehouse = isDefault,
                    archived = if (isDefault) false else archived
                )
            )
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it; err = "" },
            label = { Text("Warehouse Name *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("warehouse_name_input")
        )
        OutlinedTextField(
            value = code,
            onValueChange = { code = it; err = "" },
            label = { Text("Code *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Address / Location") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Default Warehouse", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = isDefault, onCheckedChange = { isDefault = it })
        }
        if (existing != null && !existing.defaultWarehouse) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Active Warehouse", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = !archived, onCheckedChange = { archived = !it })
            }
        }
    }
}

