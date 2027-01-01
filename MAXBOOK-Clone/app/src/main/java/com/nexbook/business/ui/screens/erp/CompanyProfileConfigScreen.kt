package com.nexbook.business.ui.screens.erp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.erp.*
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import java.time.LocalDate

@Composable
fun CompanyProfileConfigScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSaveConfig: (CompanyErpConfig) -> Unit
) {
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val initial = state.resolvedErpConfig.copy(companyId = company.id)

    var selectedProfile by remember(initial.companyId, initial.updatedAtEpochMs) { mutableStateOf(initial.industryProfile) }
    var enabledModules by remember(initial.companyId, initial.updatedAtEpochMs) { mutableStateOf(initial.enabledModuleIds()) }
    var accountingBasis by remember(initial.companyId, initial.updatedAtEpochMs) { mutableStateOf(initial.accountingBasis) }
    var lockDate by remember(initial.companyId, initial.updatedAtEpochMs) { mutableStateOf(initial.lockedThroughDateIso) }
    var notes by remember(initial.companyId, initial.updatedAtEpochMs) { mutableStateOf(initial.notes) }
    val lockDateValid = remember(lockDate) {
        val trimmed = lockDate.trim()
        trimmed.isEmpty() || runCatching { LocalDate.parse(trimmed) }.isSuccess
    }

    Scaffold(
        topBar = {
            ErpTopBar(
                title = "Industry Profile & Modules",
                subtitle = company.name,
                onBack = onBack,
                actions = {
                    IconButton(
                        enabled = lockDateValid,
                        onClick = {
                            onSaveConfig(
                                initial.copy(
                                    industryProfile = selectedProfile,
                                    enabledModules = enabledModules.map { it.name }.toSet(),
                                    accountingBasis = accountingBasis,
                                    lockedThroughDateIso = lockDate.trim(),
                                    notes = notes.trim(),
                                    updatedAtEpochMs = System.currentTimeMillis()
                                )
                            )
                        },
                        modifier = Modifier.testTag("erp_save_profile_config_btn")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = "Save ERP Configuration")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag("erp_profile_config_list")
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            "Selecting an industry profile recommends modules and starter reference notes only. It never silently posts opening balances, changes existing ledger entries, or claims local tax/legal compliance.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                Text("Accounting Controls & Period Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ACCRUAL" to "Accrual Basis", "CASH" to "Cash Basis").forEach { (key, label) ->
                                FilterChip(
                                    selected = accountingBasis == key,
                                    onClick = { accountingBasis = key },
                                    label = { Text(label) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = lockDate,
                            onValueChange = { lockDate = it },
                            label = { Text("Period Lock Through Date (yyyy-MM-dd)") },
                            placeholder = { Text("Leave blank to keep all dates open") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            isError = !lockDateValid,
                            singleLine = true,
                            supportingText = {
                                Text(
                                    if (lockDateValid) "Blocks posting or reversing vouchers dated on or before this date."
                                    else "Enter a valid calendar date in yyyy-MM-dd format (e.g. 2026-11-30)."
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("erp_period_lock_input")
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Configuration Notes") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Text("Industry Profiles (16 Presets)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(IndustryProfileId.entries, key = { it.name }) { profile ->
                val isSelected = selectedProfile == profile
                Card(
                    onClick = {
                        selectedProfile = profile
                        enabledModules = profile.recommendedModules + setOf(ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE)
                    },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else sem.cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("industry_profile_${profile.name.lowercase()}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (isSelected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Text(profile.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (isSelected) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                "Suggested units: ${profile.suggestedUnits.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Starter CoA cues: ${profile.suggestedAccountsSummary.joinToString(" • ")}",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                profile.suggestedTermsNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text("Enabled Modules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(ErpModuleId.entries, key = { "mod_${it.name}" }) { module ->
                val planAllowed = ErpEntitlementEvaluator.isPlanAllowed(module, state.activePlan)
                val checked = module.isCore || module in enabledModules
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(module.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                if (module.isCore) {
                                    ErpBadgePill("Core", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                                } else if (!planAllowed) {
                                    ErpBadgePill("Upgrade Plan", sem.warning.copy(alpha = 0.2f), sem.warning)
                                }
                            }
                            Text(module.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = checked,
                            enabled = !module.isCore,
                            onCheckedChange = { on ->
                                enabledModules = if (on) enabledModules + module else enabledModules - module
                            },
                            modifier = Modifier.testTag("toggle_module_${module.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                Button(
                    enabled = lockDateValid,
                    onClick = {
                        onSaveConfig(
                            initial.copy(
                                industryProfile = selectedProfile,
                                enabledModules = enabledModules.map { it.name }.toSet(),
                                accountingBasis = accountingBasis,
                                lockedThroughDateIso = lockDate.trim(),
                                notes = notes.trim(),
                                updatedAtEpochMs = System.currentTimeMillis()
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("erp_apply_profile_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Profile & Module Configuration")
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
