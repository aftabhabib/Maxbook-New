package com.nexbook.admin.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nexbook.admin.data.remote.AdminFirestoreCollections
import com.nexbook.admin.domain.AdminThemeMode
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.state.AdminViewModel
import com.nexbook.admin.ui.theme.LocalAdminColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminSettingsScreen(
    state: AdminUiState,
    viewModel: AdminViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalAdminColors.current
    val strings = com.nexbook.admin.ui.i18n.LocalAdminStrings.current
    val df = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    var showAddAdminDialog by remember { mutableStateOf(false) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setSupportAlerts(granted)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Operator Profile", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.adminDisplayName.ifBlank { "Console Operator" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(state.adminEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.syncNow() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("admin_sync_now_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = strings.syncCloud, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.syncCloud)
                        }
                        Button(
                            onClick = onSignOut,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("admin_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.signOut, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.signOut)
                        }
                    }
                }
            }
        }

        item {
            com.nexbook.admin.ui.i18n.AdminLanguageSelectorCard(
                selectedCode = state.preferences.languageCode,
                onLanguageSelected = viewModel::setLanguageCode
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Appearance & Directory Export", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.preferences.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.label.substringBefore(" ")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_theme_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Support Ticket & Chat Alerts", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Notify when Business users open tickets or send new replies.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.preferences.supportAlertsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.setSupportAlerts(enable)
                                }
                            },
                            modifier = Modifier.testTag("admin_support_alerts_switch")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    viewModel.exportBusinessUsersCsv()
                                        .onSuccess { uri ->
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/csv"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Export Directory CSV"))
                                        }
                                        .onFailure { viewModel.postBanner(it.localizedMessage ?: "Export failed.") }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_business_users_csv_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CSV")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val rows = listOf(
                                        listOf("Username", "Owner", "Business", "Plan", "Status", "Phone", "Email", "Expires")
                                    ) + state.businessUsers.map { u ->
                                        listOf(
                                            u.username,
                                            u.displayName,
                                            u.businessName,
                                            u.planId,
                                            u.status.label,
                                            u.contactPhone,
                                            u.contactEmail,
                                            if (u.expiresAtEpochMs > 0) df.format(Date(u.expiresAtEpochMs)) else "No Expiry"
                                        )
                                    }
                                    viewModel.exportExcelWorkbook("maxbook_tenants", listOf("Tenants" to rows))
                                        .onSuccess { uri ->
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Export Directory Excel"))
                                        }
                                        .onFailure { viewModel.postBanner(it.localizedMessage ?: "Excel export failed.") }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_business_users_xlsx_button")
                        ) {
                            Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Excel (.xlsx)")
                        }
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("MAXBOOK CONSOLE Co-Admins", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Authorize operators by verified Google email — UID resolves securely on sign-in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddAdminDialog = true },
                    modifier = Modifier.testTag("add_platform_admin_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Authorize")
                }
            }
        }

        if (state.platformAdminInvites.isNotEmpty()) {
            item {
                Text("Authorized Google Emails (${state.platformAdminInvites.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            items(state.platformAdminInvites, key = { it.emailLower }) { invite ->
                val isRegistered = state.platformAdmins.any { it.email.equals(invite.email, ignoreCase = true) }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(invite.displayName.ifBlank { invite.email }, style = MaterialTheme.typography.labelLarge)
                            Text(invite.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${invite.roleLabel} • ${if (isRegistered) "Activated" else "Pending First Google Sign-In"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isRegistered) sem.success else sem.warning
                            )
                        }
                        if (!invite.email.equals(AdminFirestoreCollections.PRIMARY_ADMIN_EMAIL, ignoreCase = true)) {
                            IconButton(
                                onClick = { viewModel.revokePlatformAdminInvite(invite) },
                                modifier = Modifier.size(48.dp).testTag("revoke_invite_${invite.emailLower}")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Revoke invite", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Registered Console Operators (${state.platformAdmins.size})", style = MaterialTheme.typography.labelLarge)
        }

        items(state.platformAdmins, key = { it.uid }) { admin ->
            val isPrimary = admin.email.equals(AdminFirestoreCollections.PRIMARY_ADMIN_EMAIL, ignoreCase = true)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(admin.displayName.ifBlank { admin.email }, style = MaterialTheme.typography.labelLarge)
                        Text(admin.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${admin.roleLabel} • Verified Operator", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!isPrimary && admin.uid != state.adminUid) {
                        IconButton(
                            onClick = { viewModel.removePlatformAdmin(admin) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("remove_admin_${admin.uid}")
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove admin", tint = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isPrimary) "Primary" else "You",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddAdminDialog) {
        var emailInput by remember { mutableStateOf("") }
        var nameInput by remember { mutableStateOf("") }
        var roleInput by remember { mutableStateOf("Co-Admin") }
        var err by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddAdminDialog = false },
            title = { Text("Authorize Platform Co-Admin") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter the Co-Admin's Google email address. Their Firebase identity is verified and linked automatically on sign-in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it; err = "" },
                        label = { Text("Google Email *") },
                        placeholder = { Text("coadmin@company.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("co_admin_email_input")
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("co_admin_name_input")
                    )
                    OutlinedTextField(
                        value = roleInput,
                        onValueChange = { roleInput = it },
                        label = { Text("Role Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("co_admin_role_input")
                    )
                    if (err.isNotBlank()) {
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = emailInput.trim()
                        if (!trimmed.contains("@") || !trimmed.contains(".")) {
                            err = "Enter a valid Google email address."
                            return@Button
                        }
                        viewModel.invitePlatformAdminByEmail(
                            email = trimmed,
                            displayName = nameInput.trim(),
                            roleLabel = roleInput.trim()
                        ) { showAddAdminDialog = false }
                    },
                    modifier = Modifier.testTag("confirm_add_admin_button")
                ) { Text("Authorize") }
            },
            dismissButton = {
                TextButton(onClick = { showAddAdminDialog = false }) { Text("Cancel") }
            }
        )
    }
}
