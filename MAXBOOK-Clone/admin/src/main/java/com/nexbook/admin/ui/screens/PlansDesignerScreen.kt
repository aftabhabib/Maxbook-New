package com.nexbook.admin.ui.screens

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
import com.nexbook.admin.domain.PlanBillingCycle
import com.nexbook.admin.domain.PlanDefinition
import com.nexbook.admin.domain.SubscriptionPlanTier
import com.nexbook.admin.ui.components.AdminFormDialog
import com.nexbook.admin.ui.components.AdminSafeDialog
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.state.AdminViewModel
import com.nexbook.admin.ui.theme.LocalAdminColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PlansDesignerScreen(
    state: AdminUiState,
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    val sem = LocalAdminColors.current
    var editingPlan by remember { mutableStateOf<PlanDefinition?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var previewPlan by remember { mutableStateOf<PlanDefinition?>(null) }
    var deleteCandidate by remember { mutableStateOf<PlanDefinition?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Custom Plans Designer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Create unlimited custom plans, billing cycles, quotas & live Business capabilities.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_default_plans_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = "Reset defaults", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Defaults")
                    }
                }
            }

            items(state.plans, key = { it.id }) { plan ->
                val subscriberCount = state.businessUsers.count { it.planId.equals(plan.id, ignoreCase = true) }
                PlanDesignerCard(
                    plan = plan,
                    subscriberCount = subscriberCount,
                    onEdit = {
                        isCreatingNew = false
                        editingPlan = plan
                    },
                    onDuplicate = {
                        val copyId = PlanDefinition.normalizePlanId("${plan.id}_COPY").take(28)
                        isCreatingNew = true
                        editingPlan = plan.copy(
                            id = copyId,
                            name = "${plan.name} Copy",
                            isSystemPlan = false,
                            sortOrder = (state.plans.maxOfOrNull { it.sortOrder } ?: 10) + 1
                        )
                    },
                    onPreview = { previewPlan = plan },
                    onToggleActive = {
                        viewModel.savePlan(plan.copy(active = !plan.active))
                    },
                    onDelete = if (!plan.isSystemPlan) ({ deleteCandidate = plan }) else null
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                isCreatingNew = true
                editingPlan = PlanDefinition(
                    id = "CUSTOM_${state.plans.size + 1}",
                    tier = SubscriptionPlanTier.PRO,
                    name = "Growth Custom",
                    tagline = "Tailored subscription package",
                    monthlyPricePkr = 9500,
                    monthlyPriceUsd = 35,
                    maxCompanies = 3,
                    maxStaffUsers = 8,
                    maxItems = 5000,
                    maxMonthlyVouchers = -1,
                    maxWarehouses = 5,
                    maxPosRegisters = 3,
                    posEnabled = true,
                    thermalPrintingEnabled = true,
                    customWhatsappTemplates = true,
                    csvImportExport = true,
                    backupRestoreEnabled = true,
                    auditTrailEnabled = false,
                    multiBranchSync = true,
                    active = true,
                    billingCycle = PlanBillingCycle.MONTHLY,
                    durationDays = 30,
                    currencyCode = "PKR",
                    priceAmount = 9500,
                    trialDays = 14,
                    isSystemPlan = false,
                    sortOrder = (state.plans.maxOfOrNull { it.sortOrder } ?: 10) + 1
                )
            },
            icon = { Icon(Icons.Filled.Add, contentDescription = "Create Custom Plan") },
            text = { Text("New Plan") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("create_custom_plan_fab")
        )
    }

    editingPlan?.let { target ->
        PlanEditorDialog(
            plan = target,
            isNewPlan = isCreatingNew,
            existingIds = state.plans.map { it.id }.toSet(),
            onDismiss = { editingPlan = null },
            onPreview = { previewPlan = it },
            onSave = { updated ->
                viewModel.savePlan(updated) { editingPlan = null }
            }
        )
    }

    previewPlan?.let { plan ->
        PlanLivePreviewDialog(plan = plan, onDismiss = { previewPlan = null })
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete '${target.name}'?") },
            text = { Text("Custom plan '${target.id}' will be permanently removed. System plans LITE, PRO, MAX remain protected.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCustomPlan(target) { deleteCandidate = null }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_plan_button")
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Restore Plan Defaults?") },
            text = { Text("Resets Lite, Pro, and Max pricing, quotas, and capability toggles to their recommended defaults without removing custom plans.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetPlansToDefaults()
                        showResetConfirm = false
                    },
                    modifier = Modifier.testTag("confirm_reset_plans_button")
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PlanDesignerCard(
    plan: PlanDefinition,
    subscriberCount: Int,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onPreview: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val sem = LocalAdminColors.current
    val formattedPrice = NumberFormat.getIntegerInstance(Locale.US).format(plan.priceAmount)
    val accent = when (plan.id) {
        SubscriptionPlanTier.LITE.id -> sem.liteColor
        SubscriptionPlanTier.PRO.id -> sem.proColor
        SubscriptionPlanTier.MAX.id -> sem.maxColor
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, if (plan.active) accent.copy(alpha = 0.55f) else sem.cardBorder),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(color = accent, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = plan.id,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(plan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (!plan.isSystemPlan) {
                                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(6.dp)) {
                                    Text("CUSTOM", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            if (!plan.active) {
                                Surface(color = sem.warningBg, shape = RoundedCornerShape(6.dp)) {
                                    Text("INACTIVE", style = MaterialTheme.typography.labelSmall, color = sem.warning, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                        }
                        Text(
                            "$subscriberCount tenant(s) • ${plan.billingCycle.label} (${plan.durationDays}d)${if (plan.trialDays > 0) " • ${plan.trialDays}d trial" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${plan.currencyCode} $formattedPrice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
                    Text("USD $${plan.monthlyPriceUsd}/mo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (plan.tagline.isNotBlank()) {
                Text(plan.tagline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            HorizontalDivider(color = sem.cardBorder)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                QuotaMiniBox("Companies", plan.formatLimit(plan.maxCompanies), Modifier.weight(1f))
                QuotaMiniBox("Staff", plan.formatLimit(plan.maxStaffUsers), Modifier.weight(1f))
                QuotaMiniBox("Items", plan.formatLimit(plan.maxItems), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                QuotaMiniBox("Vouchers/mo", plan.formatLimit(plan.maxMonthlyVouchers), Modifier.weight(1f))
                QuotaMiniBox("Warehouses", plan.formatLimit(plan.maxWarehouses), Modifier.weight(1f))
                QuotaMiniBox("POS Reg.", plan.formatLimit(plan.maxPosRegisters), Modifier.weight(1f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CapabilityRow("POS Terminal & Shifts", plan.posEnabled)
                CapabilityRow("Thermal Receipts (58mm/80mm)", plan.thermalPrintingEnabled)
                CapabilityRow("Custom WhatsApp Templates", plan.customWhatsappTemplates)
                CapabilityRow("CSV Import / Export", plan.csvImportExport)
                CapabilityRow("JSON Backup & Restore", plan.backupRestoreEnabled)
                CapabilityRow("Enterprise Audit Trail", plan.auditTrailEnabled)
                CapabilityRow("Multi-Branch Warehouse Sync", plan.multiBranchSync)
                CapabilityRow("Advanced Finance+ (${plan.formatLimit(plan.maxBranches)} branches)", plan.advancedFinanceEnabled)
                CapabilityRow("CRM & Sales Pipeline", plan.crmEnabled)
                CapabilityRow("Procurement & RFQs", plan.procurementEnabled)
                CapabilityRow("Manufacturing & BOM / MRP", plan.manufacturingEnabled)
                CapabilityRow("Projects & Timesheets", plan.projectsEnabled)
                CapabilityRow("HR & Payroll Worksheets", plan.hrPayrollEnabled)
                CapabilityRow("Workflows & Approvals", plan.automationEnabled)
                CapabilityRow("BI & Local Insights Q&A", plan.biAnalyticsEnabled)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("edit_plan_${plan.id.lowercase()}")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }
                OutlinedButton(
                    onClick = onPreview,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("preview_plan_${plan.id.lowercase()}")
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview")
                }
                OutlinedButton(
                    onClick = onDuplicate,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("duplicate_plan_${plan.id.lowercase()}")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Duplicate")
                }
                OutlinedButton(
                    onClick = onToggleActive,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (plan.active) "Deactivate" else "Activate")
                }
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp).testTag("delete_plan_${plan.id.lowercase()}")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Plan", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuotaMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CapabilityRow(label: String, enabled: Boolean) {
    val sem = LocalAdminColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            if (enabled) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
            contentDescription = null,
            tint = if (enabled) sem.success else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanEditorDialog(
    plan: PlanDefinition,
    isNewPlan: Boolean,
    existingIds: Set<String>,
    onDismiss: () -> Unit,
    onPreview: (PlanDefinition) -> Unit,
    onSave: (PlanDefinition) -> Unit
) {
    var planId by remember { mutableStateOf(plan.id) }
    var name by remember { mutableStateOf(plan.name) }
    var tagline by remember { mutableStateOf(plan.tagline) }
    var billingCycle by remember { mutableStateOf(plan.billingCycle) }
    var durationDays by remember { mutableStateOf(plan.durationDays.toString()) }
    var currencyCode by remember { mutableStateOf(plan.currencyCode) }
    var priceAmount by remember { mutableStateOf(plan.priceAmount.toString()) }
    var usdText by remember { mutableStateOf(plan.monthlyPriceUsd.toString()) }
    var trialDays by remember { mutableStateOf(plan.trialDays.toString()) }
    var baseTier by remember { mutableStateOf(plan.tier) }
    var active by remember { mutableStateOf(plan.active) }

    var maxCompanies by remember { mutableStateOf(plan.maxCompanies.toString()) }
    var maxStaff by remember { mutableStateOf(plan.maxStaffUsers.toString()) }
    var maxItems by remember { mutableStateOf(plan.maxItems.toString()) }
    var maxVouchers by remember { mutableStateOf(plan.maxMonthlyVouchers.toString()) }
    var maxWarehouses by remember { mutableStateOf(plan.maxWarehouses.toString()) }
    var maxPos by remember { mutableStateOf(plan.maxPosRegisters.toString()) }
    var maxBranches by remember { mutableStateOf(plan.maxBranches.toString()) }

    var posEnabled by remember { mutableStateOf(plan.posEnabled) }
    var thermalEnabled by remember { mutableStateOf(plan.thermalPrintingEnabled) }
    var customWhatsapp by remember { mutableStateOf(plan.customWhatsappTemplates) }
    var csvEnabled by remember { mutableStateOf(plan.csvImportExport) }
    var backupEnabled by remember { mutableStateOf(plan.backupRestoreEnabled) }
    var auditEnabled by remember { mutableStateOf(plan.auditTrailEnabled) }
    var multiBranch by remember { mutableStateOf(plan.multiBranchSync) }
    var crmEnabled by remember { mutableStateOf(plan.crmEnabled) }
    var procurementEnabled by remember { mutableStateOf(plan.procurementEnabled) }
    var manufacturingEnabled by remember { mutableStateOf(plan.manufacturingEnabled) }
    var hrPayrollEnabled by remember { mutableStateOf(plan.hrPayrollEnabled) }
    var projectsEnabled by remember { mutableStateOf(plan.projectsEnabled) }
    var advancedFinanceEnabled by remember { mutableStateOf(plan.advancedFinanceEnabled) }
    var biAnalyticsEnabled by remember { mutableStateOf(plan.biAnalyticsEnabled) }
    var automationEnabled by remember { mutableStateOf(plan.automationEnabled) }
    var errorMsg by remember { mutableStateOf("") }

    fun buildCandidate(): PlanDefinition {
        val normId = if (isNewPlan) PlanDefinition.normalizePlanId(planId) else plan.id
        val parsedPrice = priceAmount.toIntOrNull()?.coerceAtLeast(0) ?: plan.priceAmount
        return plan.copy(
            id = normId,
            tier = baseTier,
            name = name.trim().ifBlank { normId },
            tagline = tagline.trim(),
            billingCycle = billingCycle,
            durationDays = durationDays.toIntOrNull()?.coerceAtLeast(1) ?: billingCycle.defaultDays,
            currencyCode = currencyCode,
            priceAmount = parsedPrice,
            monthlyPricePkr = if (currencyCode == "PKR") parsedPrice else plan.monthlyPricePkr,
            monthlyPriceUsd = usdText.toIntOrNull()?.coerceAtLeast(0) ?: plan.monthlyPriceUsd,
            trialDays = trialDays.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            maxCompanies = maxCompanies.toIntOrNull() ?: plan.maxCompanies,
            maxStaffUsers = maxStaff.toIntOrNull() ?: plan.maxStaffUsers,
            maxItems = maxItems.toIntOrNull() ?: plan.maxItems,
            maxMonthlyVouchers = maxVouchers.toIntOrNull() ?: plan.maxMonthlyVouchers,
            maxWarehouses = maxWarehouses.toIntOrNull() ?: plan.maxWarehouses,
            maxPosRegisters = maxPos.toIntOrNull() ?: plan.maxPosRegisters,
            maxBranches = maxBranches.toIntOrNull() ?: plan.maxBranches,
            posEnabled = posEnabled,
            thermalPrintingEnabled = thermalEnabled,
            customWhatsappTemplates = customWhatsapp,
            csvImportExport = csvEnabled,
            backupRestoreEnabled = backupEnabled,
            auditTrailEnabled = auditEnabled,
            multiBranchSync = multiBranch,
            crmEnabled = crmEnabled,
            procurementEnabled = procurementEnabled,
            manufacturingEnabled = manufacturingEnabled,
            hrPayrollEnabled = hrPayrollEnabled,
            projectsEnabled = projectsEnabled,
            advancedFinanceEnabled = advancedFinanceEnabled,
            biAnalyticsEnabled = biAnalyticsEnabled,
            automationEnabled = automationEnabled,
            active = active
        )
    }

    AdminFormDialog(
        title = if (isNewPlan) "Create Custom Plan" else "Customize ${plan.name} (${plan.id})",
        subtitle = "Use -1 for unlimited quotas.",
        onDismiss = onDismiss,
        onSave = {
            val candidate = buildCandidate()
            if (!PlanDefinition.isValidPlanId(candidate.id)) {
                errorMsg = "Invalid Plan ID. Use 2-32 chars A-Z, 0-9, '_'."
                return@AdminFormDialog
            }
            if (isNewPlan && candidate.id in existingIds) {
                errorMsg = "Plan ID '${candidate.id}' already exists."
                return@AdminFormDialog
            }
            if (name.isBlank()) {
                errorMsg = "Plan display name is required."
                return@AdminFormDialog
            }
            onSave(candidate)
        },
        saveLabel = "Save Plan",
        saveTestTag = "plan_dialog_save_button",
        errorMessage = errorMsg,
        secondaryActionLabel = "Live Preview",
        onSecondaryAction = { onPreview(buildCandidate()) }
    ) {

                OutlinedTextField(
                    value = planId,
                    onValueChange = { if (isNewPlan) { planId = it.uppercase(); errorMsg = "" } },
                    enabled = isNewPlan,
                    label = { Text("Plan Slug / ID *") },
                    supportingText = { Text("Uppercase A-Z, 0-9, '_' (e.g. ENTERPRISE_PLUS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("plan_dialog_id_input")
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = "" },
                    label = { Text("Display Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("plan_dialog_name_input")
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Tagline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Billing Cycle & Currency", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlanBillingCycle.entries.forEach { cycle ->
                        FilterChip(
                            selected = billingCycle == cycle,
                            onClick = {
                                billingCycle = cycle
                                if (cycle != PlanBillingCycle.CUSTOM) {
                                    durationDays = cycle.defaultDays.toString()
                                }
                            },
                            label = { Text(cycle.label) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlanDefinition.SUPPORTED_PLAN_CURRENCIES.forEach { cur ->
                        FilterChip(
                            selected = currencyCode == cur,
                            onClick = { currencyCode = cur },
                            label = { Text(cur) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NumField("Price ($currencyCode)", priceAmount, { priceAmount = it }, Modifier.weight(1f))
                    NumField("USD Eqv./mo", usdText, { usdText = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NumField("Duration (Days)", durationDays, { durationDays = it }, Modifier.weight(1f))
                    NumField("Trial Days", trialDays, { trialDays = it }, Modifier.weight(1f))
                }

                Text("Compatibility Entitlement Tier", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubscriptionPlanTier.entries.forEach { t ->
                        FilterChip(
                            selected = baseTier == t,
                            onClick = { baseTier = t },
                            label = { Text(t.label) }
                        )
                    }
                }

                HorizontalDivider()
                Text("Quotas (-1 = Unlimited)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NumField("Max Companies", maxCompanies, { maxCompanies = it }, Modifier.weight(1f))
                    NumField("Max Staff", maxStaff, { maxStaff = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NumField("Max Items", maxItems, { maxItems = it }, Modifier.weight(1f))
                    NumField("Vouchers / Mo", maxVouchers, { maxVouchers = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NumField("Warehouses", maxWarehouses, { maxWarehouses = it }, Modifier.weight(1f))
                    NumField("POS Registers", maxPos, { maxPos = it }, Modifier.weight(1f))
                }
                NumField("Max Branches (-1 Unlimited)", maxBranches, { maxBranches = it }, Modifier.fillMaxWidth())

                HorizontalDivider()
                Text("Feature Gates", style = MaterialTheme.typography.labelLarge)
                PlanSwitchRow("Active Plan", active) { active = it }
                PlanSwitchRow("POS Terminal & Shifts", posEnabled) { posEnabled = it }
                PlanSwitchRow("Thermal Receipt Printing", thermalEnabled) { thermalEnabled = it }
                PlanSwitchRow("Custom WhatsApp Templates", customWhatsapp) { customWhatsapp = it }
                PlanSwitchRow("CSV Import / Export", csvEnabled) { csvEnabled = it }
                PlanSwitchRow("JSON Backup & Restore", backupEnabled) { backupEnabled = it }
                PlanSwitchRow("Audit Trail Access", auditEnabled) { auditEnabled = it }
                PlanSwitchRow("Multi-Branch Sync", multiBranch) { multiBranch = it }
                HorizontalDivider()
                Text("ERP 2.0 Module Entitlements", style = MaterialTheme.typography.labelLarge)
                PlanSwitchRow("Advanced Finance+ (Assets/Budgets/FX)", advancedFinanceEnabled) { advancedFinanceEnabled = it }
                PlanSwitchRow("CRM & Sales Pipeline", crmEnabled) { crmEnabled = it }
                PlanSwitchRow("Procurement & RFQs", procurementEnabled) { procurementEnabled = it }
                PlanSwitchRow("Manufacturing & BOM / MRP", manufacturingEnabled) { manufacturingEnabled = it }
                PlanSwitchRow("Projects & Timesheets", projectsEnabled) { projectsEnabled = it }
                PlanSwitchRow("HR & Payroll Worksheets", hrPayrollEnabled) { hrPayrollEnabled = it }
                PlanSwitchRow("Workflows & Approval Queue", automationEnabled) { automationEnabled = it }
                PlanSwitchRow("BI & Local Insights Q&A", biAnalyticsEnabled) { biAnalyticsEnabled = it }
    }
}

@Composable
private fun PlanLivePreviewDialog(plan: PlanDefinition, onDismiss: () -> Unit) {
    val sem = LocalAdminColors.current
    AdminSafeDialog(onDismissRequest = onDismiss) { maxContentHeight, compact ->
        Card(
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .let { m -> if (compact) m.fillMaxWidth() else m.fillMaxWidth(0.92f).widthIn(max = 460.dp) }
                .heightIn(max = maxContentHeight)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp)) {
                            Text(plan.id, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        Text("TENANT PREVIEW", style = MaterialTheme.typography.labelSmall, color = sem.crimsonAccent, fontWeight = FontWeight.Bold)
                    }
                    Text(plan.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(plan.tagline.ifBlank { "Flexible business plan" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(plan.effectivePriceLabel, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(
                                "${plan.billingCycle.label} • ${plan.durationDays} days cycle${if (plan.trialDays > 0) " • ${plan.trialDays} days free trial" else ""}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Text("Included Quotas", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "Companies: ${plan.formatLimit(plan.maxCompanies)} • Branches: ${plan.formatLimit(plan.maxBranches)} • Staff: ${plan.formatLimit(plan.maxStaffUsers)} • Items: ${plan.formatLimit(plan.maxItems)} • Warehouses: ${plan.formatLimit(plan.maxWarehouses)} • POS Registers: ${plan.formatLimit(plan.maxPosRegisters)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    HorizontalDivider()
                    CapabilityRow("POS Terminal & Shifts", plan.posEnabled)
                    CapabilityRow("Thermal Receipt Printing", plan.thermalPrintingEnabled)
                    CapabilityRow("Custom WhatsApp Templates", plan.customWhatsappTemplates)
                    CapabilityRow("CSV Import / Export", plan.csvImportExport)
                    CapabilityRow("JSON Backup & Restore", plan.backupRestoreEnabled)
                    CapabilityRow("Enterprise Audit Trail", plan.auditTrailEnabled)
                    CapabilityRow("Multi-Branch Sync", plan.multiBranchSync)
                    HorizontalDivider()
                    Text("ERP 2.0 Modules", style = MaterialTheme.typography.labelLarge)
                    CapabilityRow("Advanced Finance+ (Assets/Budgets/FX)", plan.advancedFinanceEnabled)
                    CapabilityRow("CRM & Sales Pipeline", plan.crmEnabled)
                    CapabilityRow("Procurement & RFQs", plan.procurementEnabled)
                    CapabilityRow("Manufacturing & BOM / MRP", plan.manufacturingEnabled)
                    CapabilityRow("Projects & Timesheets", plan.projectsEnabled)
                    CapabilityRow("HR & Payroll Worksheets", plan.hrPayrollEnabled)
                    CapabilityRow("Workflows & Approval Queue", plan.automationEnabled)
                    CapabilityRow("BI & Local Insights Q&A", plan.biAnalyticsEnabled)
                }
                HorizontalDivider()
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Close Preview")
                    }
                }
            }
        }
    }
}

@Composable
private fun NumField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

@Composable
private fun PlanSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
