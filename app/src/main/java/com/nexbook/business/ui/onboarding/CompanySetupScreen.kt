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
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalNexbookColors.current

    var name by remember(existingCompany?.id) { mutableStateOf(existingCompany?.name.orEmpty()) }
    var legalName by remember(existingCompany?.id) { mutableStateOf(existingCompany?.legalName.orEmpty()) }
    var businessType by remember(existingCompany?.id) { mutableStateOf(existingCompany?.businessType ?: "General Trading") }
    var taxId by remember(existingCompany?.id) { mutableStateOf(existingCompany?.taxId.orEmpty()) }
    var regNo by remember(existingCompany?.id) { mutableStateOf(existingCompany?.registrationNo.orEmpty()) }
    var selectedCountry by remember(existingCompany?.id) {
        mutableStateOf(
            PhoneNumberHelper.detectCountryFromPhone(
                existingCompany?.phoneE164,
                PhoneNumberHelper.defaultCountry(existingCompany?.country).isoCode
            )
        )
    }
    var phoneInput by remember(existingCompany?.id) { mutableStateOf(existingCompany?.phoneE164.orEmpty()) }
    var email by remember(existingCompany?.id) { mutableStateOf(existingCompany?.email.orEmpty()) }
    var website by remember(existingCompany?.id) { mutableStateOf(existingCompany?.website.orEmpty()) }
    var city by remember(existingCompany?.id) { mutableStateOf(existingCompany?.city.orEmpty()) }
    var address by remember(existingCompany?.id) { mutableStateOf(existingCompany?.address.orEmpty()) }
    var currencyCode by remember(existingCompany?.id) { mutableStateOf(existingCompany?.currencyCode ?: "PKR") }
    var timezone by remember(existingCompany?.id) { mutableStateOf(existingCompany?.timezone ?: "Asia/Karachi") }
    var fyStart by remember(existingCompany?.id) { mutableStateOf(existingCompany?.fyStartDate ?: "2026-07-01") }
    var fyEnd by remember(existingCompany?.id) { mutableStateOf(existingCompany?.fyEndDate ?: "2027-06-30") }
    var logoBase64 by remember(existingCompany?.id) { mutableStateOf(existingCompany?.logoBase64.orEmpty()) }

    var showCurrencyMenu by remember { mutableStateOf(false) }
    var showCountryMenu by remember { mutableStateOf(false) }
    var pickFyStart by remember { mutableStateOf(false) }
    var pickFyEnd by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = onEncodeLogo(uri)
                if (encoded.isNotBlank()) logoBase64 = encoded
            }
        }
    }

    if (pickFyStart) {
        NexbookDatePickerDialog(
            initialIso = fyStart,
            onDismiss = { pickFyStart = false },
            onDateSelected = {
                fyStart = it
                pickFyStart = false
            }
        )
    }
    if (pickFyEnd) {
        NexbookDatePickerDialog(
            initialIso = fyEnd,
            onDismiss = { pickFyEnd = false },
            onDateSelected = {
                fyEnd = it
                pickFyEnd = false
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
                        companyName = name.ifBlank { "MAXBOOK" },
                        logoBase64 = logoBase64,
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
                                Text(if (logoBase64.isBlank()) "Choose Logo" else "Change Logo")
                            }
                            if (logoBase64.isNotBlank()) {
                                TextButton(onClick = { logoBase64 = "" }) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Business / Display Name *") },
                placeholder = { Text("e.g., Al-Rehman Traders") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("company_name_input")
            )

            ResponsiveTwoColumnRow(
                first = {
                    OutlinedTextField(
                        value = legalName,
                        onValueChange = { legalName = it },
                        label = { Text("Legal Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = businessType,
                        onValueChange = { businessType = it },
                        label = { Text("Industry / Type") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )

            ResponsiveTwoColumnRow(
                first = {
                    OutlinedTextField(
                        value = taxId,
                        onValueChange = { taxId = it },
                        label = { Text("NTN / Tax ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = regNo,
                        onValueChange = { regNo = it },
                        label = { Text("Registration #") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )

            if (showCountryMenu) {
                CountryPickerModalDialog(
                    currentCountry = selectedCountry,
                    onDismiss = { showCountryMenu = false },
                    onSelect = { chosen ->
                        selectedCountry = chosen
                        showCountryMenu = false
                    }
                )
            }

            // Country & Currency
            ResponsiveTwoColumnRow(
                leftWeight = 1.2f,
                rightWeight = 0.8f,
                first = {
                    OutlinedButton(
                        onClick = { showCountryMenu = true },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("company_country_picker")
                    ) {
                        Text("${selectedCountry.flagEmoji} ${selectedCountry.name} (${selectedCountry.dialCode})", maxLines = 1)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pick country")
                    }
                },
                second = {
                    ExposedDropdownMenuBox(
                        expanded = showCurrencyMenu,
                        onExpandedChange = { showCurrencyMenu = it }
                    ) {
                        OutlinedTextField(
                            value = currencyCode,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Currency") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCurrencyMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth().testTag("company_currency_field")
                        )
                        ExposedDropdownMenu(
                            expanded = showCurrencyMenu,
                            onDismissRequest = { showCurrencyMenu = false },
                            modifier = Modifier.heightIn(max = 300.dp)
                        ) {
                            Money.SUPPORTED_CURRENCIES.forEach { cur ->
                                DropdownMenuItem(
                                    text = { Text("$cur (${Money.currencySymbol(cur)})") },
                                    onClick = {
                                        currencyCode = cur
                                        showCurrencyMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            )

            CountryPhoneField(
                label = "Business Phone",
                valueE164OrRaw = phoneInput,
                selectedCountry = selectedCountry,
                onCountryChanged = { selectedCountry = it },
                onValueChange = { phoneInput = it },
                inputTestTag = "company_phone_input",
                pickerTestTag = "company_phone_country_picker"
            )

            ResponsiveTwoColumnRow(
                first = {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Business Email") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = website,
                        onValueChange = { website = it },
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
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                second = {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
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
                        onClick = { pickFyStart = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("fy_start_picker_button")
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Start: $fyStart")
                    }
                },
                second = {
                    OutlinedButton(
                        onClick = { pickFyEnd = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("fy_end_picker_button")
                    ) {
                        Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("End: $fyEnd")
                    }
                }
            )

            if (errorMsg.isNotBlank()) {
                Text(errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isBlank()) {
                        errorMsg = "Business name is required."
                        return@Button
                    }
                    val finalPhone = if (phoneInput.isNotBlank()) {
                        PhoneNumberHelper.normalizeToE164(phoneInput, selectedCountry.isoCode) ?: run {
                            errorMsg = "Please enter a valid phone number for ${selectedCountry.name}."
                            return@Button
                        }
                    } else ""
                    errorMsg = ""
                    val payload = (existingCompany ?: Company(id = "", userId = uid, name = trimmedName)).copy(
                        name = trimmedName,
                        legalName = legalName.trim(),
                        businessType = businessType.trim().ifBlank { "General Trading" },
                        taxId = taxId.trim(),
                        registrationNo = regNo.trim(),
                        phoneE164 = finalPhone,
                        email = email.trim(),
                        website = website.trim(),
                        city = city.trim(),
                        address = address.trim(),
                        country = selectedCountry.name,
                        currencyCode = currencyCode,
                        timezone = timezone.trim().ifBlank { "Asia/Karachi" },
                        fyStartDate = fyStart,
                        fyEndDate = fyEnd,
                        logoBase64 = logoBase64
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
