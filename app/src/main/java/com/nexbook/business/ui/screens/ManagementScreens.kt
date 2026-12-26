package com.nexbook.business.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nexbook.business.data.tools.CsvImportExportManager
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.CompanyLogoAvatar
import com.nexbook.business.ui.components.NexbookFormDialog
import com.nexbook.business.ui.components.NexbookFullBrandLogo
import com.nexbook.business.ui.components.NexbookStatusPill
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompaniesListScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSwitchCompany: (String) -> Unit,
    onNewCompany: () -> Unit,
    onEditCompany: (String) -> Unit,
    onUpdateCompany: (Company) -> Unit
) {
    val sem = LocalNexbookColors.current
    val activeId = state.activeCompany?.id.orEmpty()
    val nonArchivedCount = state.companies.count { !it.archived }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Companies & Books") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("companies_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewCompany, modifier = Modifier.testTag("add_company_fab")) {
                Icon(Icons.Filled.AddBusiness, contentDescription = "New Business Book")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            items(state.companies, key = { it.id }) { c ->
                val isActive = c.id == activeId
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, if (isActive) MaterialTheme.colorScheme.primary else sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CompanyLogoAvatar(c.name, c.logoBase64, size = 44.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${c.currencyCode} • ${c.city.ifBlank { c.country }}" + if (c.archived) " • Archived" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isActive) {
                                NexbookStatusPill(
                                    text = "Active",
                                    containerColor = sem.successContainer,
                                    contentColor = sem.onSuccessContainer
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!isActive && !c.archived) {
                                Button(onClick = { onSwitchCompany(c.id) }) { Text("Switch") }
                            }
                            OutlinedButton(onClick = { onEditCompany(c.id) }) { Text("Edit") }
                            if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_COMPANY) &&
                                (c.archived || nonArchivedCount > 1)
                            ) {
                                TextButton(onClick = { onUpdateCompany(c.copy(archived = !c.archived)) }) {
                                    Text(if (c.archived) "Restore" else "Archive")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamAndRolesScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSaveMember: (TeamMember) -> Unit,
    onDeleteMember: (String, String) -> Unit
) {
    val company = state.activeCompany ?: return
    val sem = LocalNexbookColors.current
    var editingMember by remember { mutableStateOf<TeamMember?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        var displayName by remember(editingMember?.id) { mutableStateOf(editingMember?.displayName.orEmpty()) }
        var email by remember(editingMember?.id) { mutableStateOf(editingMember?.email.orEmpty()) }
        var role by remember(editingMember?.id) { mutableStateOf(editingMember?.role ?: UserRole.SALES) }
        var active by remember(editingMember?.id) { mutableStateOf(editingMember?.active ?: true) }

        NexbookFormDialog(
            title = if (editingMember == null) "Add Team Member" else "Edit Team Member",
            onDismiss = { showDialog = false },
            onSave = {
                val tm = (editingMember ?: TeamMember(
                    id = "", userId = state.uid, companyId = company.id,
                    displayName = displayName.trim(), email = email.trim(), role = role
                )).copy(displayName = displayName.trim(), email = email.trim(), role = role, active = active)
                onSaveMember(tm)
                showDialog = false
            },
            saveEnabled = displayName.isNotBlank() && email.contains("@"),
            secondaryDestructiveLabel = if (editingMember != null && editingMember!!.role != UserRole.OWNER) "Remove" else null,
            onSecondaryDestructive = if (editingMember != null && editingMember!!.role != UserRole.OWNER) {
                {
                    onDeleteMember(company.id, editingMember!!.id)
                    showDialog = false
                }
            } else null
        ) {
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Display Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Google Email *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            EntitySelectorField(
                label = "Role",
                selectedLabel = role.label,
                options = UserRole.entries.map { it.name to "${it.label} — ${it.summary}" },
                onSelected = { role = enumValueOrDefault(it, UserRole.SALES) }
            )
            if (editingMember != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Active Access", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Team & Roles") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("team_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_USERS)) {
                FloatingActionButton(
                    onClick = { editingMember = null; showDialog = true },
                    modifier = Modifier.testTag("add_team_member_fab")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Add Member")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            item { Text("Members (${state.teamMembers.size})", style = MaterialTheme.typography.titleMedium) }
            items(state.teamMembers, key = { it.id }) { tm ->
                Card(
                    onClick = {
                        if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_USERS)) {
                            editingMember = tm
                            showDialog = true
                        }
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(14.dp).fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tm.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${tm.email}${if (!tm.active) " • Inactive" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        NexbookStatusPill(
                            text = tm.role.label,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            item { Text("Role Permissions Matrix (6 Roles × 19 Permissions)", style = MaterialTheme.typography.titleMedium) }
            items(UserRole.entries, key = { it.name }) { r ->
                val perms = RolePermissions.permissionsFor(r)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                        Text("${r.label} (${perms.size}/19)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(r.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(perms.joinToString(" • ") { it.label }, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsAndImportExportScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onImportParties: (List<Party>) -> Unit,
    onImportItems: (List<Item>) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val company = state.activeCompany ?: return
    var pendingCsvContent by remember { mutableStateOf("") }
    var importMode by remember { mutableStateOf("PARTIES") }

    val exportCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null && pendingCsvContent.isNotBlank()) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(pendingCsvContent) }
                    }
                }
                onMessage(if (res.isSuccess) "CSV exported successfully." else "CSV export failed.")
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (raw.isNullOrBlank()) {
                    onMessage("Selected CSV file is empty.")
                } else if (importMode == "PARTIES") {
                    val (parsed, summary) = CsvImportExportManager.parsePartiesCsv(raw, state.uid, company.id, state.parties)
                    if (parsed.isNotEmpty()) onImportParties(parsed)
                    onMessage(summary.message)
                } else {
                    val defWh = state.warehouses.firstOrNull { it.defaultWarehouse }?.id ?: state.warehouses.firstOrNull()?.id.orEmpty()
                    val (parsed, summary) = CsvImportExportManager.parseItemsCsv(raw, state.uid, company.id, defWh, state.items)
                    if (parsed.isNotEmpty()) onImportItems(parsed)
                    onMessage(summary.message)
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("CSV Import & Export") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("csv_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            Text("Export Business Data as CSV", style = MaterialTheme.typography.titleMedium)
            Button(
                onClick = {
                    pendingCsvContent = CsvImportExportManager.exportPartiesCsv(state.parties)
                    exportCsvLauncher.launch("${company.name}_Parties.csv")
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Export Parties CSV (${state.parties.size})") }
            Button(
                onClick = {
                    pendingCsvContent = CsvImportExportManager.exportItemsCsv(state.items)
                    exportCsvLauncher.launch("${company.name}_Items.csv")
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Export Inventory Items CSV (${state.items.size})") }
            Button(
                onClick = {
                    pendingCsvContent = CsvImportExportManager.exportAccountsCsv(state.accounts)
                    exportCsvLauncher.launch("${company.name}_Accounts.csv")
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Export Chart of Accounts CSV (${state.accounts.size})") }
            Button(
                onClick = {
                    pendingCsvContent = CsvImportExportManager.exportVouchersCsv(state.vouchers, state.parties)
                    exportCsvLauncher.launch("${company.name}_Vouchers.csv")
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Export Vouchers CSV (${state.vouchers.size})") }
            Button(
                onClick = {
                    pendingCsvContent = CsvImportExportManager.exportErpRecordsCsv(state.erpRecords)
                    exportCsvLauncher.launch("${company.name}_ERP_Records.csv")
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_erp_csv_button")
            ) { Text("Export ERP 2.0 Records CSV (${state.erpRecords.size})") }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Import Master Records from CSV", style = MaterialTheme.typography.titleMedium)
            Text("Duplicate party names and item SKUs are automatically skipped.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FilledTonalButton(
                onClick = {
                    importMode = "PARTIES"
                    importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Import Parties CSV") }
            FilledTonalButton(
                onClick = {
                    importMode = "ITEMS"
                    importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Import Items CSV") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupAndRestoreScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onExportBackupJson: suspend (String) -> Result<String>,
    onRestoreBackupJson: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val company = state.activeCompany ?: return
    var pendingJson by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val saveBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && pendingJson.isNotBlank()) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(pendingJson) } }
                }
                onMessage(if (res.isSuccess) "SHA-256 verified backup saved." else "Failed to write backup file.")
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                val raw = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
                }
                busy = false
                if (raw.isNullOrBlank()) onMessage("Selected backup file is empty.")
                else onRestoreBackupJson(raw)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Backup & Restore") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("backup_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, LocalNexbookColors.current.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                    Text("SHA-256 Verified JSON Snapshot (Schema v4)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Exports all ${state.companies.size} business book(s), ledgers, POS shifts, WhatsApp templates, and ERP 2.0 records into a checksum-verified JSON envelope. Restoring atomically updates Room and queues cloud sync.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        onExportBackupJson(company.id)
                            .onSuccess { jsonStr ->
                                pendingJson = jsonStr
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                saveBackupLauncher.launch("MAXBOOK_Backup_$stamp.json")
                            }
                            .onFailure { onMessage(it.localizedMessage ?: "Export failed.") }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_backup_button")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Create Full JSON Backup")
            }
            OutlinedButton(
                onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("restore_backup_button")
            ) {
                Icon(Icons.Filled.Restore, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Restore from Backup File")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditHistoryScreen(
    state: NexbookUiState,
    onBack: () -> Unit
) {
    val sem = LocalNexbookColors.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(state.auditEvents, query) {
        state.auditEvents.filter {
            query.isBlank() || it.action.contains(query, true) || it.summary.contains(query, true) || it.actorName.contains(query, true)
        }
    }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Audit Trail") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("audit_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search action, actor, or summary") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { ev ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, sem.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(12.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(ev.action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(fmt.format(Date(ev.createdAtEpochMs)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(ev.summary, style = MaterialTheme.typography.bodySmall)
                            Text("Actor: ${ev.actorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecuritySettingsScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onConfigurePin: (String, Boolean, Boolean) -> Unit,
    onUpdateLock: (Boolean, Boolean) -> Unit,
    onClearPin: () -> Unit
) {
    val context = LocalContext.current
    val prefs = state.preferences
    val canBiometric = remember(context) {
        val bm = BiometricManager.from(context)
        bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS
    }
    var showPinDialog by remember { mutableStateOf(false) }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var err by remember { mutableStateOf("") }
        NexbookFormDialog(
            title = if (prefs.hasPinConfigured) "Change Security PIN" else "Set Security PIN",
            onDismiss = { showPinDialog = false },
            onSave = {
                if (pin.length !in 4..8) {
                    err = "PIN must be 4 to 8 digits."
                    return@NexbookFormDialog
                }
                if (pin != confirm) {
                    err = "PINs do not match."
                    return@NexbookFormDialog
                }
                onConfigurePin(pin, true, prefs.biometricEnabled)
                showPinDialog = false
            },
            saveLabel = "Save PIN",
            errorMessage = err
        ) {
            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) pin = it },
                label = { Text("4–8 Digit PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) confirm = it },
                label = { Text("Confirm PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("App Lock & Biometrics") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("security_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, LocalNexbookColors.current.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Require App Lock on Launch", style = MaterialTheme.typography.titleSmall)
                            Text("Protects financial books with a salted SHA-256 PIN.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.appLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !prefs.hasPinConfigured) showPinDialog = true
                                else onUpdateLock(enable, prefs.biometricEnabled)
                            }
                        )
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric / Device Unlock", style = MaterialTheme.typography.titleSmall)
                            Text(if (canBiometric) "Use fingerprint or device credential." else "Biometrics unavailable on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.biometricEnabled,
                            enabled = canBiometric && prefs.hasPinConfigured,
                            onCheckedChange = { onUpdateLock(prefs.appLockEnabled, it) }
                        )
                    }
                }
            }
            Button(onClick = { showPinDialog = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(if (prefs.hasPinConfigured) "Change Security PIN" else "Configure Security PIN")
            }
            if (prefs.hasPinConfigured) {
                OutlinedButton(
                    onClick = onClearPin,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Clear PIN & Disable Lock") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesSettingsScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onLowStockAlertsChange: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onSupportAlertsChange: (Boolean) -> Unit = {},
    onLanguageChange: (String) -> Unit = {}
) {
    val strings = com.nexbook.business.ui.i18n.LocalAppStrings.current
    val context = LocalContext.current
    var pendingPermTarget by remember { mutableStateOf("low_stock") }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (pendingPermTarget == "support") {
            onSupportAlertsChange(granted)
        } else {
            onLowStockAlertsChange(granted)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(strings.appearanceAndSync) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("prefs_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            Text("Theme Appearance", style = MaterialTheme.typography.titleMedium)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.preferences.themeMode == mode,
                        onClick = { onThemeChange(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            com.nexbook.business.ui.i18n.LanguageSelectorCard(
                selectedCode = state.preferences.languageCode,
                onLanguageSelected = onLanguageChange
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, LocalNexbookColors.current.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Low-Stock Background Alerts", style = MaterialTheme.typography.titleSmall)
                        Text("Notify when inventory falls below reorder thresholds.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = state.preferences.lowStockAlertsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                pendingPermTarget = "low_stock"
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onLowStockAlertsChange(enable)
                            }
                        }
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, LocalNexbookColors.current.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Support & Live Chat Alerts", style = MaterialTheme.typography.titleSmall)
                        Text("Notify on support replies, status updates, and ticket messages.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = state.preferences.supportAlertsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                pendingPermTarget = "support"
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSupportAlertsChange(enable)
                            }
                        },
                        modifier = Modifier.testTag("support_alerts_switch")
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, LocalNexbookColors.current.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Cloud Sync Status: ${state.syncState.status.label}", style = MaterialTheme.typography.titleSmall)
                    Text("Pending operations in offline queue: ${state.syncState.pendingCount}", style = MaterialTheme.typography.bodySmall)
                    Button(onClick = onSyncNow, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sync Books Now")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpAndAboutScreen(onBack: () -> Unit) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Help & About MAXBOOK") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("help_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Surface(
                color = Color(0xFF1A0608),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, LocalNexbookColors.current.heroAccent.copy(alpha = 0.5f)),
                shadowElevation = 6.dp
            ) {
                Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)) {
                    NexbookFullBrandLogo(height = 84.dp)
                }
            }
            Text("Next-generation business software.", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Version 2.0 • Business Accounting, POS & Inventory ERP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, LocalNexbookColors.current.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Core Capabilities", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("• Offline-first Room v7 persistence paired with tenant-isolated Cloud Firestore sync.")
                    Text("• Strict BigDecimal double-entry accounting across 12 voucher types + reversals.")
                    Text("• Full POS terminal with barcode scanning, Auto-SKU generation, multi-register shifts & 80mm/58mm receipts.")
                    Text("• 21 live reports, 12 global languages (with RTL Urdu & Arabic), customizable dashboard & WhatsApp templates.")
                }
            }
        }
    }
}
