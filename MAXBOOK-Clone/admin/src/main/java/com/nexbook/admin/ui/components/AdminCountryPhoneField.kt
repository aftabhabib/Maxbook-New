package com.nexbook.admin.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexbook.admin.domain.AdminCountryOption
import com.nexbook.admin.domain.AdminPhoneHelper

@Composable
fun AdminCountryPickerDialog(
    currentCountry: AdminCountryOption,
    onDismiss: () -> Unit,
    onSelect: (AdminCountryOption) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) { AdminPhoneHelper.filterCountries(query) }

    AdminSafeDialog(onDismissRequest = onDismiss) { maxContentHeight, compact ->
        Card(
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .let { m -> if (compact) m.fillMaxWidth() else m.fillMaxWidth(0.92f).widthIn(max = 500.dp) }
                .heightIn(max = maxContentHeight.coerceAtMost(560.dp))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Select Country Code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close country picker")
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search country, ISO or +dial code...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_country_search_input")
                )
                HorizontalDivider()
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(filtered, key = { "${it.isoCode}_${it.dialCode}" }) { option ->
                        val isSelected = option.isoCode == currentCountry.isoCode
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onSelect(option) }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text(option.flagEmoji, style = MaterialTheme.typography.titleMedium)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    option.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${option.isoCode} • ${option.dialCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCountryPhoneField(
    label: String,
    valueE164OrRaw: String,
    selectedCountry: AdminCountryOption,
    onCountryChanged: (AdminCountryOption) -> Unit,
    onValueChange: (String) -> Unit,
    inputTestTag: String = "admin_phone_input",
    pickerTestTag: String = "admin_phone_country_picker"
) {
    var showPicker by remember { mutableStateOf(false) }
    var localDigits by remember(selectedCountry.isoCode, valueE164OrRaw) {
        mutableStateOf(AdminPhoneHelper.extractEditableLocalInput(valueE164OrRaw, selectedCountry))
    }

    if (showPicker) {
        AdminCountryPickerDialog(
            currentCountry = selectedCountry,
            onDismiss = { showPicker = false },
            onSelect = { chosen ->
                onCountryChanged(chosen)
                val cleanDigits = localDigits.filter { it.isDigit() }
                if (cleanDigits.isNotBlank()) {
                    onValueChange("${chosen.dialCode}$cleanDigits")
                }
                showPicker = false
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = { showPicker = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .testTag(pickerTestTag)
            ) {
                Text(
                    text = "${selectedCountry.flagEmoji} ${selectedCountry.dialCode}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Choose country code", modifier = Modifier.size(18.dp))
            }

            OutlinedTextField(
                value = localDigits,
                onValueChange = { next ->
                    localDigits = next
                    val trimmed = next.trim()
                    if (trimmed.isEmpty()) {
                        onValueChange("")
                    } else if (trimmed.startsWith("+")) {
                        val detected = AdminPhoneHelper.detectCountryFromPhone(trimmed, selectedCountry.isoCode)
                        if (detected.isoCode != selectedCountry.isoCode) onCountryChanged(detected)
                        onValueChange(trimmed)
                    } else {
                        val normalized = AdminPhoneHelper.normalizeToE164(trimmed, selectedCountry.isoCode)
                        onValueChange(normalized ?: trimmed)
                    }
                },
                label = { Text(label) },
                placeholder = { Text(AdminPhoneHelper.exampleNationalNumber(selectedCountry.isoCode)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag(inputTestTag)
            )
        }
    }
}
