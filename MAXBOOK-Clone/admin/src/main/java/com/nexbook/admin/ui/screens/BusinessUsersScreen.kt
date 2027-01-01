package com.nexbook.admin.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexbook.admin.domain.*
import com.nexbook.admin.ui.components.AdminCountryPhoneField
import com.nexbook.admin.ui.components.AdminFormDialog
import com.nexbook.admin.ui.components.AdminSafeDialog
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.state.AdminViewModel
import com.nexbook.admin.ui.theme.LocalAdminColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun BusinessUsersScreen(
    state: AdminUiState,
    viewModel: AdminViewModel,
    openCreateSignal: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sem = LocalAdminColors.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedPlanFilter by remember { mutableStateOf<String?>(null) }
    var selectedStatusFilter by remember { mutableStateOf<BusinessAccountStatus?>(null) }

    var showEditor by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<BusinessUserAccount?>(null) }
    var historyTarget by remember { mutableStateOf<BusinessUserAccount?>(null) }
    var resetTarget by remember { mutableStateOf<BusinessUserAccount?>(null) }
    var deleteTarget by remember { mutableStateOf<BusinessUserAccount?>(null) }
    var credentialSummary by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    LaunchedEffect(openCreateSignal) {
        if (openCreateSignal > 0) {
            editingUser = null
            showEditor = true
        }
    }

    val filtered = remember(state.businessUsers, searchQuery, selectedPlanFilter, selectedStatusFilter) {
        val q = searchQuery.trim().lowercase()
        state.businessUsers.filter { user ->
            val matchesQ = q.isEmpty() ||
                user.username.lowercase().contains(q) ||
                user.businessName.lowercase().contains(q) ||
                user.displayName.lowercase().contains(q) ||
                user.contactEmail.lowercase().contains(q)
            val matchesPlan = selectedPlanFilter == null || user.planId.equals(selectedPlanFilter, ignoreCase = true)
            val matchesStatus = selectedStatusFilter == null || user.status == selectedStatusFilter
            matchesQ && matchesPlan && matchesStatus
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search username, email, owner, or business...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search users") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("business_users_search_field")
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = selectedPlanFilter == null,
                        onClick = { selectedPlanFilter = null },
                        label = { Text("All Plans") },
                        modifier = Modifier.testTag("filter_plan_all")
                    )
                    state.plans.forEach { plan ->
                        FilterChip(
                            selected = selectedPlanFilter.equals(plan.id, ignoreCase = true),
                            onClick = {
                                selectedPlanFilter = if (selectedPlanFilter.equals(plan.id, true)) null else plan.id
                            },
                            label = { Text(plan.name) },
                            modifier = Modifier.testTag("filter_plan_${plan.id.lowercase()}")
                        )
                    }
                    FilterChip(
                        selected = selectedStatusFilter == BusinessAccountStatus.ACTIVE,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == BusinessAccountStatus.ACTIVE) null else BusinessAccountStatus.ACTIVE
                        },
                        label = { Text("Active") },
                        modifier = Modifier.testTag("filter_status_active")
                    )
                    FilterChip(
                        selected = selectedStatusFilter == BusinessAccountStatus.SUSPENDED,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == BusinessAccountStatus.SUSPENDED) null else BusinessAccountStatus.SUSPENDED
                        },
                        label = { Text("Suspended") },
                        modifier = Modifier.testTag("filter_status_suspended")
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, sem.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(28.dp)
                        ) {
                            Icon(Icons.Filled.ManageAccounts, contentDescription = null, modifier = Modifier.size(36.dp))
                            Text("No Business accounts match", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap 'New Account' to provision a tenant on any system or custom plan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { user ->
                    val planObj = state.plans.firstOrNull { it.id.equals(user.planId, ignoreCase = true) }
                    BusinessUserCard(
                        user = user,
                        planName = planObj?.name ?: user.planId,
                        onEdit = {
                            editingUser = user
                            showEditor = true
                        },
                        onResetPassword = { resetTarget = user },
                        onHistory = { historyTarget = user },
                        onToggleStatus = { viewModel.toggleUserStatus(user) },
                        onDelete = { deleteTarget = user }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingUser = null
                showEditor = true
            },
            icon = { Icon(Icons.Filled.PersonAdd, contentDescription = "Create Business Account") },
            text = { Text("New Account") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_business_user_fab")
        )
    }

    if (showEditor) {
        BusinessUserEditorDialog(
            initial = editingUser,
            availablePlans = state.plans.filter { it.active || it.id.equals(editingUser?.planId, ignoreCase = true) },
            onDismiss = { showEditor = false },
            onSave = { draft, plainPass ->
                viewModel.saveBusinessUser(draft, plainPass) { saved ->
                    showEditor = false
                    if (!plainPass.isNullOrBlank()) {
                        credentialSummary = Triple(saved.username, plainPass, saved.planId)
                    }
                }
            }
        )
    }

    historyTarget?.let { target ->
        val items = state.subscriptionHistory.filter { it.tenantUid == target.tenantUid || it.usernameLower == target.id }
        SubscriptionHistoryDialog(
            businessName = target.businessName,
            username = target.username,
            records = items,
            onDismiss = { historyTarget = null }
        )
    }

    resetTarget?.let { target ->
        ResetPasswordDialog(
            user = target,
            onDismiss = { resetTarget = null },
            onConfirm = { newPass ->
                viewModel.resetPassword(target, newPass) {
                    resetTarget = null
                    credentialSummary = Triple(target.username, newPass, target.planId)
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete '${target.username}'?") },
            text = { Text("This permanently revokes MAXBOOK Business login credentials for ${target.businessName}.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteUser(target)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_user_button")
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    credentialSummary?.let { (uname, pass, planId) ->
        val shareText = buildString {
            appendLine("MAXBOOK Business Account Credentials")
            appendLine("Username: $uname")
            appendLine("Password: $pass")
            appendLine("Subscription Plan: $planId")
            append("Open MAXBOOK Business and sign in using these credentials.")
        }
        AlertDialog(
            onDismissRequest = { credentialSummary = null },
            icon = { Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = sem.success) },
            title = { Text("Credentials Ready") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Share these login credentials securely with the business owner:")
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                            Text("Username: $uname", style = MaterialTheme.typography.labelLarge)
                            Text("Password: $pass", style = MaterialTheme.typography.labelLarge)
                            Text("Plan: $planId", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share MAXBOOK Business Login"))
                    },
                    modifier = Modifier.testTag("share_credentials_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(shareText))
                            viewModel.postBanner("Copied login credentials to clipboard.")
                        },
                        modifier = Modifier.testTag("copy_credentials_button")
                    ) { Text("Copy") }
                    TextButton(onClick = { credentialSummary = null }) { Text("Done") }
                }
            }
        )
    }
}

@Composable
private fun BusinessUserCard(
    user: BusinessUserAccount,
    planName: String,
    onEdit: () -> Unit,
    onResetPassword: () -> Unit,
    onHistory: () -> Unit,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    val sem = LocalAdminColors.current
    val planColor = when (user.planId) {
        SubscriptionPlanTier.LITE.id -> sem.liteColor
        SubscriptionPlanTier.PRO.id -> sem.proColor
        SubscriptionPlanTier.MAX.id -> sem.maxColor
        else -> MaterialTheme.colorScheme.primary
    }
    val isActive = user.status == BusinessAccountStatus.ACTIVE
    val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.businessName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "@${user.username} • ${user.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user.contactEmail.isNotBlank() || user.contactPhone.isNotBlank()) {
                        Text(
                            listOf(
                                AdminPhoneHelper.formatForDisplay(user.contactPhone).takeIf { it.isNotBlank() },
                                user.contactEmail.takeIf { it.isNotBlank() }
                            ).filterNotNull().joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = planColor.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = planName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = planColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(color = if (isActive) sem.successBg else sem.dangerBg, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = user.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) sem.success else sem.danger,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Tenant: ${user.tenantUid}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (user.expiresAtEpochMs > 0L) {
                    Text("Expires ${df.format(Date(user.expiresAtEpochMs))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            HorizontalDivider(color = sem.cardBorder)

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp).testTag("edit_user_${user.id}")) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                OutlinedButton(onClick = onHistory, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("History")
                }
                OutlinedButton(onClick = onResetPassword, modifier = Modifier.heightIn(min = 48.dp).testTag("reset_password_${user.id}")) {
                    Icon(Icons.Filled.Password, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Password")
                }
                OutlinedButton(onClick = onToggleStatus, modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_status_${user.id}")) {
                    Icon(if (isActive) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isActive) "Suspend" else "Activate")
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp).testTag("delete_user_${user.id}")) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete account", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BusinessUserEditorDialog(
    initial: BusinessUserAccount?,
    availablePlans: List<PlanDefinition>,
    onDismiss: () -> Unit,
    onSave: (BusinessUserAccount, String?) -> Unit
) {
    val isEdit = initial != null
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var displayName by remember { mutableStateOf(initial?.displayName ?: "") }
    var businessName by remember { mutableStateOf(initial?.businessName ?: "") }
    var phoneCountry by remember { mutableStateOf(AdminPhoneHelper.detectCountryFromPhone(initial?.contactPhone, "PK")) }
    var phone by remember { mutableStateOf(initial?.contactPhone ?: "") }
    var email by remember { mutableStateOf(initial?.contactEmail ?: "") }
    var selectedPlanId by remember {
        mutableStateOf(initial?.planId ?: availablePlans.firstOrNull()?.id ?: SubscriptionPlanTier.LITE.id)
    }
    var status by remember { mutableStateOf(initial?.status ?: BusinessAccountStatus.ACTIVE) }
    var expiresAt by remember { mutableStateOf(initial?.expiresAtEpochMs ?: 0L) }
    var password by remember { mutableStateOf(if (isEdit) "" else PasswordSecurity.generateStrongPassword()) }
    var showPassword by remember { mutableStateOf(!isEdit) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorMsg by remember { mutableStateOf("") }

    AdminFormDialog(
        title = if (isEdit) "Edit Business Account" else "Provision Business Account",
        subtitle = "Configure login credentials, subscription plan, and access",
        onDismiss = onDismiss,
        onSave = {
            if (!PasswordSecurity.isValidUsername(username)) {
                errorMsg = "Username must be 3–40 chars using letters, numbers, '-' or '_'."
                return@AdminFormDialog
            }
            if (businessName.isBlank() || displayName.isBlank()) {
                errorMsg = "Business name and owner name are required."
                return@AdminFormDialog
            }
            val normPhone = if (phone.isNotBlank()) {
                AdminPhoneHelper.normalizeToE164(phone, phoneCountry.isoCode) ?: run {
                    errorMsg = "Enter a valid phone number for ${phoneCountry.name}."
                    return@AdminFormDialog
                }
            } else ""
            if (!isEdit && password.length < 6) {
                errorMsg = "Password must be at least 6 characters."
                return@AdminFormDialog
            }
            val draft = (initial ?: BusinessUserAccount(
                id = PasswordSecurity.normalizeUsernameKey(username),
                username = username.trim(),
                displayName = displayName.trim(),
                businessName = businessName.trim(),
                tenantUid = PasswordSecurity.generateTenantUid(),
                passwordSalt = "",
                passwordHash = ""
            )).copy(
                username = username.trim(),
                displayName = displayName.trim(),
                businessName = businessName.trim(),
                contactPhone = normPhone,
                contactEmail = email.trim(),
                planId = selectedPlanId,
                status = status,
                expiresAtEpochMs = expiresAt,
                notes = notes.trim()
            )
            onSave(draft, password.takeIf { it.isNotBlank() })
        },
        saveLabel = if (isEdit) "Save Changes" else "Create Account",
        saveTestTag = "user_dialog_save_button",
        errorMessage = errorMsg
    ) {

                OutlinedTextField(
                    value = username,
                    onValueChange = { if (!isEdit) username = it },
                    enabled = !isEdit,
                    label = { Text("Login Username *") },
                    supportingText = { Text("Letters, numbers, '-' or '_', 3–40 chars") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("user_dialog_username_input")
                )

                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text("Business / Store Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("user_dialog_business_input")
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Owner Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("user_dialog_display_name_input")
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Owner / Login Email (enables Email sign-in)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("user_dialog_email_input")
                )

                AdminCountryPhoneField(
                    label = "Contact Phone",
                    valueE164OrRaw = phone,
                    selectedCountry = phoneCountry,
                    onCountryChanged = { phoneCountry = it },
                    onValueChange = { phone = it; errorMsg = "" },
                    inputTestTag = "user_dialog_phone_input"
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (isEdit) "New Password (optional)" else "Login Password *") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        Row {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle password")
                            }
                            IconButton(
                                onClick = {
                                    password = PasswordSecurity.generateStrongPassword()
                                    showPassword = true
                                },
                                modifier = Modifier.testTag("user_dialog_generate_password_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = "Generate password")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("user_dialog_password_input")
                )

                Text("Assign Subscription Plan (${availablePlans.size} available)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    availablePlans.forEach { plan ->
                        FilterChip(
                            selected = selectedPlanId.equals(plan.id, ignoreCase = true),
                            onClick = {
                                selectedPlanId = plan.id
                                if (!isEdit && plan.durationDays > 0) {
                                    expiresAt = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(plan.durationDays.toLong())
                                }
                            },
                            label = { Text("${plan.name} (${plan.effectivePriceLabel})") },
                            modifier = Modifier.testTag("user_dialog_plan_${plan.id.lowercase()}")
                        )
                    }
                }

                Text("Account Status & Expiry", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = status == BusinessAccountStatus.ACTIVE, onClick = { status = BusinessAccountStatus.ACTIVE }, label = { Text("Active") })
                    FilterChip(selected = status == BusinessAccountStatus.SUSPENDED, onClick = { status = BusinessAccountStatus.SUSPENDED }, label = { Text("Suspended") })
                    FilterChip(selected = expiresAt == 0L, onClick = { expiresAt = 0L }, label = { Text("No Expiry") })
                    FilterChip(
                        selected = expiresAt in 1L..(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(35)),
                        onClick = { expiresAt = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30) },
                        label = { Text("30 Days") }
                    )
                    FilterChip(
                        selected = expiresAt > System.currentTimeMillis() + TimeUnit.DAYS.toMillis(35),
                        onClick = { expiresAt = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(365) },
                        label = { Text("1 Year") }
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Admin Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
    }
}

@Composable
private fun SubscriptionHistoryDialog(
    businessName: String,
    username: String,
    records: List<SubscriptionHistoryRecord>,
    onDismiss: () -> Unit
) {
    val df = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    AdminSafeDialog(onDismissRequest = onDismiss) { maxContentHeight, compact ->
        Card(
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .let { m -> if (compact) m.fillMaxWidth() else m.fillMaxWidth(0.92f).widthIn(max = 520.dp) }
                .heightIn(max = maxContentHeight.coerceAtMost(600.dp))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(18.dp)) {
                Text("Subscription History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("$businessName (@$username)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider()
                if (records.isEmpty()) {
                    Text("No subscription transitions recorded yet.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 16.dp))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f, fill = false)) {
                        items(records, key = { it.id }) { r ->
                            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(r.action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text("${r.currencyCode} ${r.amountCharged}", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Text(
                                        if (r.previousPlanId.isNotBlank() && r.previousPlanId != r.newPlanId) {
                                            "Plan: ${r.previousPlanId} → ${r.newPlanId}"
                                        } else {
                                            "Plan: ${r.newPlanId}"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (r.notes.isNotBlank()) {
                                        Text(r.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        "${r.actorEmail} • ${df.format(Date(r.createdAtEpochMs))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Close") }
            }
        }
    }
}

@Composable
private fun ResetPasswordDialog(
    user: BusinessUserAccount,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var newPass by remember { mutableStateOf(PasswordSecurity.generateStrongPassword()) }
    var err by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Password for @${user.username}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Generate or enter a new password (min 6 characters):")
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; err = "" },
                    label = { Text("New Password") },
                    trailingIcon = {
                        IconButton(onClick = { newPass = PasswordSecurity.generateStrongPassword() }) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Regenerate")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("reset_password_dialog_input")
                )
                if (err.isNotBlank()) {
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPass.length < 6) err = "Password must be at least 6 characters."
                    else onConfirm(newPass)
                },
                modifier = Modifier.testTag("reset_password_confirm_button")
            ) { Text("Update Password") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
