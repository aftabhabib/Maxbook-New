package com.nexbook.business.ui.components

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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.nexbook.business.domain.model.CountryOption
import com.nexbook.business.domain.model.PhoneNumberHelper

@Composable
fun CountryPickerModalDialog(
    currentCountry: CountryOption,
    onDismiss: () -> Unit,
    onSelect: (CountryOption) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) { PhoneNumberHelper.filterCountries(query) }

    val hostSafePadding = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDir = LocalLayoutDirection.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
            }
        }

        val dialogSafePadding = WindowInsets.safeDrawing.asPaddingValues()
        val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val safeTop = maxOf(dialogSafePadding.calculateTopPadding(), hostSafePadding.calculateTopPadding())
        val safeBottom = maxOf(dialogSafePadding.calculateBottomPadding(), hostSafePadding.calculateBottomPadding())
        val safeStart = maxOf(dialogSafePadding.calculateStartPadding(layoutDir), hostSafePadding.calculateStartPadding(layoutDir))
        val safeEnd = maxOf(dialogSafePadding.calculateEndPadding(layoutDir), hostSafePadding.calculateEndPadding(layoutDir))
        val effectiveBottom = maxOf(safeBottom, imeBottom)

        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = safeStart,
                    top = safeTop,
                    end = safeEnd,
                    bottom = effectiveBottom
                )
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Card(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 500.dp)
                    .heightIn(max = maxHeight.coerceAtMost(560.dp))
            ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Select Country Code",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("country_search_input")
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
                                    text = option.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${option.isoCode} • ${option.dialCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun CountryPhoneField(
    label: String,
    valueE164OrRaw: String,
    selectedCountry: CountryOption,
    onCountryChanged: (CountryOption) -> Unit,
    onValueChange: (String) -> Unit,
    inputTestTag: String = "phone_input",
    pickerTestTag: String = "phone_country_picker"
) {
    var showPicker by remember { mutableStateOf(false) }
    var localDigits by remember(selectedCountry.isoCode, valueE164OrRaw) {
        mutableStateOf(PhoneNumberHelper.extractEditableLocalInput(valueE164OrRaw, selectedCountry))
    }

    if (showPicker) {
        CountryPickerModalDialog(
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

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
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
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = "Choose country code",
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedTextField(
                value = localDigits,
                onValueChange = { next ->
                    localDigits = next
                    val trimmed = next.trim()
                    if (trimmed.isEmpty()) {
                        onValueChange("")
                    } else if (trimmed.startsWith("+")) {
                        val detected = PhoneNumberHelper.detectCountryFromPhone(trimmed, selectedCountry.isoCode)
                        if (detected.isoCode != selectedCountry.isoCode) {
                            onCountryChanged(detected)
                        }
                        onValueChange(trimmed)
                    } else {
                        val normalized = PhoneNumberHelper.normalizeToE164(trimmed, selectedCountry.isoCode)
                        onValueChange(normalized ?: trimmed)
                    }
                },
                label = { Text(label) },
                placeholder = { Text(PhoneNumberHelper.exampleNationalNumber(selectedCountry.isoCode)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag(inputTestTag)
            )
        }
    }
}
