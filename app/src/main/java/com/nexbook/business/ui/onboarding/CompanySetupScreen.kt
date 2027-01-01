package com.nexbook.business.ui.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.CompanyLogoAvatar
import com.nexbook.business.ui.components.CountryPhoneField
import com.nexbook.business.ui.components.CountryPickerModalDialog
import com.nexbook.business.ui.components.NexbookDatePickerDialog
import com.nexbook.business.ui.components.NexbookFullBrandLogo
import com.nexbook.business.ui.components.ResponsiveTwoColumnRow
import com.nexbook.business.ui.theme.LocalNexbookColors
import kotlinx.coroutines.launch

@Stable
private class CompanySetupFormState(existingCompany: Company?) {
    var name by mutableStateOf(existingCompany?.name.orEmpty())
    var legalName by mutableStateOf(existingCompany?.legalName.orEmpty())
    var businessType by mutableStateOf(existingCompany?.businessType ?: "General Trading")
    var taxId by mutableStateOf(existingCompany?.taxId.orEmpty())
    var regNo by mutableStateOf(existingCompany?.registrationNo.orEmpty())
    var selectedCountry by mutableStateOf(
        PhoneNumberHelper.detectCountryFromPhone(
            existingCompany?.phoneE164,
            PhoneNumberHelper.defaultCountry(existingCompany?.country).isoCode
        )
    )
    var phoneInput by mutableStateOf(existingCompany?.phoneE164.orEmpty())
    var email by mutableStateOf(existingCompany?.email.orEmpty())
    var website by mutableStateOf(existingCompany?.website.orEmpty())
    var city by mutableStateOf(existingCompany?.city.orEmpty())
    var address by mutableStateOf(existingCompany?.address.orEmpty())
    var currencyCode by mutableStateOf(existingCompany?.currencyCode ?: "PKR")
    var timezone by mutableStateOf(existingCompany?.timezone ?: "Asia/Karachi")
    var fyStart by mutableStateOf(existingCompany?.fyStartDate ?: "2026-07-01")
    var fyEnd by mutableStateOf(existingCompany?.fyEndDate ?: "2027-06-30")
    var logoBase64 by mutableStateOf(existingCompany?.logoBase64.orEmpty())
    var showCurrencyMenu by mutableStateOf(false)
    var showCountryMenu by mutableStateOf(false)
    var pickFyStart by mutableStateOf(false)
    var pickFyEnd by mutableStateOf(false)
    var errorMsg by mutableStateOf("")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanySetupScreen(
    uid: String,
    existingCompany: Company?,
    isFirstCompany: Boolean,
    onEncodeLogo: suspend (android.net.Uri) -> String,
    onSaveCompany: (Company) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val sem = LocalNexbookColors.current
    val companyKey = existingCompany?.id
    val form = remember(companyKey) { CompanySetupFormState(existingCompany) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = onEncodeLogo(uri)
                if (encoded.isNotBlank()) form.logoBase64 = encoded
            }
        }
    }

    if (form.pickFyStart) {
        NexbookDatePickerDialog(
            initialIso = form.fyStart,
            onDismiss = { form.pickFyStart = false },
            onDateSelected = {
                form.fyStart = it
                form.pickFyStart = false
            }
        )
    }
    if (form.pickFyEnd) {
        NexbookDatePickerDialog(
            initialIso = form.fyEnd,
            onDismiss = { form.pickFyEnd = false },
            onDateSelected = {
                form.fyEnd = it
                form.pickFyEnd = false
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            existingCompany != null -> "Edit Business Book"
                            isFirstCompany -> "Set Up Your First Business"
                            else -> "New Business Book"
                        }
                    )
                },
                navigationIcon = {
                    if (onBack != null && !isFirstCompany) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("company_setup_back")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp)
            ) {
                if (isFirstCompany) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, sem.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Surface(
                                color = Color(0xFF1A0608),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, sem.heroAccent.copy(alpha = 0.45f))
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    NexbookFullBrandLogo(height = 42.dp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Welcome to MAXBOOK", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Creating your business seeds 10 double-entry accounts, Main Warehouse, POS Counter, and 21 WhatsApp templates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Company Logo Picker Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        CompanyLogoAvatar(
                            companyName = form.name.ifBlank { "MAXBOOK" },
                            logoBase64 = form.logoBase64,
                            size = 64.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Business Logo (PDF & Receipts)", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.testTag("pick_company_logo_button")
                                ) {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (form.logoBase64.isBlank()) "Choose Logo" else "Change Logo")
                                }
                                if (form.logoBase64.isNotBlank()) {
                                    TextButton(onClick = { form.logoBase64 = "" }) {
                                        Text("Remove")
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = form.name,
                    onValueChange = { form.name = it },
                    label = { Text("Business / Display Name *") },
                    placeholder = { Text("e.g., Al-Rehman Traders") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("company_name_input")
                )

                ResponsiveTwoColumnRow(
                    first = {
                        OutlinedTextField(
                            value = form.legalName,
                            onValueChange = { form.legalName = it },
                            label = { Text("Legal Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    second = {
                        OutlinedTextField(
                            value = form.businessType,
                            onValueChange = { form.businessType = it },
                            label = { Text("Industry / Type") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )

                ResponsiveTwoColumnRow(
                    first = {
                        OutlinedTextField(
                            value = form.taxId,
                            onValueChange = { form.taxId = it },
                            label = { Text("NTN / Tax ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    second = {
                        OutlinedTextField(
                            value = form.regNo,
                            onValueChange = { form.regNo = it },
                            label = { Text("Registration #") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )

                if (form.showCountryMenu) {
                    CountryPickerModalDialog(
                        currentCountry = form.selectedCountry,
                        onDismiss = { form.showCountryMenu = false },
                        onSelect = { chosen ->
                            form.selectedCountry = chosen
                            form.showCountryMenu = false
                        }
                    )
                }

                // Country & Currency
                ResponsiveTwoColumnRow(
                    leftWeight = 1.2f,
                    rightWeight = 0.8f,
                    first = {
                        OutlinedButton(
                            onClick = { form.showCountryMenu = true },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("company_country_picker")
                        ) {
                            Text("${form.selectedCountry.flagEmoji} ${form.selectedCountry.name} (${form.selectedCountry.dialCode})", maxLines = 1)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pick country")
                        }
                    },
                    second = {
                        ExposedDropdownMenuBox(
                            expanded = form.showCurrencyMenu,
                            onExpandedChange = { form.showCurrencyMenu = it }
                        ) {
                            OutlinedTextField(
                                value = form.currencyCode,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Currency") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = form.showCurrencyMenu) },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth().testTag("company_currency_field")
                            )
                            ExposedDropdownMenu(
                                expanded = form.showCurrencyMenu,
                                onDismissRequest = { form.showCurrencyMenu = false },
                                modifier = Modifier.heightIn(max = 300.dp)
                            ) {
                                Money.SUPPORTED_CURRENCIES.forEach { cur ->
                                    DropdownMenuItem(
                                        text = { Text("$cur (${Money.currencySymbol(cur)})") },
                                        onClick = {
                                            form.currencyCode = cur
                                            form.showCurrencyMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                )

                CountryPhoneField(
                    label = "Business Phone",
                    valueE164OrRaw = form.phoneInput,
                    selectedCountry = form.selectedCountry,
                    onCountryChanged = { form.selectedCountry = it },
                    onValueChange = { form.phoneInput = it },
                    inputTestTag = "company_phone_input",
                    pickerTestTag = "company_phone_country_picker"
                )

                ResponsiveTwoColumnRow(
                    first = {
                        OutlinedTextField(
                            value = form.email,
                            onValueChange = { form.email = it },
                            label = { Text("Business Email") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    second = {
                        OutlinedTextField(
                            value = form.website,
                            onValueChange = { form.website = it },
                            label = { Text("Website") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )

                ResponsiveTwoColumnRow(
                    leftWeight = 0.8f,
                    rightWeight = 1.2f,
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
                            value = form.address,
                            onValueChange = { form.address = it },
                            label = { Text("Street Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )

                // Financial Year Material 3 Date Pickers
                Text("Financial Year Period", style = MaterialTheme.typography.titleSmall)
                ResponsiveTwoColumnRow(
                    first = {
                        OutlinedButton(
                            onClick = { form.pickFyStart = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("fy_start_picker_button")
                        ) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Start: ${form.fyStart}")
                        }
                    },
                    second = {
                        OutlinedButton(
                            onClick = { form.pickFyEnd = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("fy_end_picker_button")
                        ) {
                            Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("End: ${form.fyEnd}")
                        }
                    }
                )

                if (form.errorMsg.isNotBlank()) {
                    Text(form.errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        val trimmedName = form.name.trim()
                        if (trimmedName.isBlank()) {
                            form.errorMsg = "Business name is required."
                            return@Button
                        }
                        val finalPhone = if (form.phoneInput.isNotBlank()) {
                            PhoneNumberHelper.normalizeToE164(form.phoneInput, form.selectedCountry.isoCode) ?: run {
                                form.errorMsg = "Please enter a valid phone number for ${form.selectedCountry.name}."
                                return@Button
                            }
                        } else ""
                        form.errorMsg = ""
                        val payload = (existingCompany ?: Company(id = "", userId = uid, name = trimmedName)).copy(
                            name = trimmedName,
                            legalName = form.legalName.trim(),
                            businessType = form.businessType.trim().ifBlank { "General Trading" },
                            taxId = form.taxId.trim(),
                            registrationNo = form.regNo.trim(),
                            phoneE164 = finalPhone,
                            email = form.email.trim(),
                            website = form.website.trim(),
                            city = form.city.trim(),
                            address = form.address.trim(),
                            country = form.selectedCountry.name,
                            currencyCode = form.currencyCode,
                            timezone = form.timezone.trim().ifBlank { "Asia/Karachi" },
                            fyStartDate = form.fyStart,
                            fyEndDate = form.fyEnd,
                            logoBase64 = form.logoBase64
                        )
                        onSaveCompany(payload)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_company_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (existingCompany != null) "Save Business Details" else "Create Business Book")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
