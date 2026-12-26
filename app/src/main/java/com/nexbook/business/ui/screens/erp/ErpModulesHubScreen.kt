package com.nexbook.business.ui.screens.erp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.erp.*
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors

@Composable
fun ErpModulesHubScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onOpenProfileConfig: () -> Unit,
    onOpenFinance: () -> Unit,
    onOpenSalesProcurement: () -> Unit,
    onOpenOperations: () -> Unit,
    onOpenAutomationBi: () -> Unit,
    onOpenPosTerminal: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenReports: () -> Unit,
    onSwitchBranch: (String) -> Unit,
    onBlockedMessage: (String) -> Unit
) {
    val sem = LocalNexbookColors.current
    val company = state.activeCompany ?: return
    val cfg = state.resolvedErpConfig
    val enabledSet = remember(cfg) { cfg.enabledModuleIds() }
    var search by remember { mutableStateOf("") }
    var showBranchMenu by remember { mutableStateOf(false) }

    val branches = remember(state.erpRecords) {
        decodeErpRecords<BranchRecord>(state.erpRecords, ErpRecordKind.BRANCH)
            .map { it.second }.filter { it.active }
    }
    val activeBranchName = branches.firstOrNull { it.id == cfg.activeBranchId }?.name ?: "All Branches"

    val recordCounts = remember(state.erpRecords) {
        state.erpRecords.groupingBy { it.recordKind }.eachCount()
    }

    val modules = remember(search) {
        val q = search.trim().lowercase()
        ErpModuleId.entries.filter { m ->
            q.isBlank() || m.title.lowercase().contains(q) || m.description.lowercase().contains(q)
        }
    }

    Scaffold(
        topBar = {
            ErpTopBar(
                title = "ERP 2.0 Workspaces",
                subtitle = "${company.name} • ${cfg.industryProfile.displayName}",
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = onOpenProfileConfig,
                        modifier = Modifier.testTag("erp_open_profile_config")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = "Configure Profile & Modules")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag("erp_modules_hub_list")
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    cfg.industryProfile.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Plan: ${state.activePlan.name} • Role: ${state.currentUserRole.label} • Period: ${if (cfg.lockedThroughDateIso.isBlank()) "Open" else "Locked ≤ ${cfg.lockedThroughDateIso}"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenProfileConfig,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("erp_change_profile_btn")
                            ) {
                                Text("Profile")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Box {
                                AssistChip(
                                    onClick = { showBranchMenu = true },
                                    label = { Text("Branch: $activeBranchName") },
                                    leadingIcon = { Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                DropdownMenu(expanded = showBranchMenu, onDismissRequest = { showBranchMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("All Branches") },
                                        onClick = {
                                            showBranchMenu = false
                                            onSwitchBranch("")
                                        }
                                    )
                                    branches.forEach { b ->
                                        DropdownMenuItem(
                                            text = { Text("${b.code} • ${b.name}") },
                                            onClick = {
                                                showBranchMenu = false
                                                onSwitchBranch(b.id)
                                            }
                                        )
                                    }
                                }
                            }
                            val nonConfigCount = state.erpRecords.count { it.recordKind != ErpRecordKind.COMPANY_CONFIG }
                            AssistChip(
                                onClick = onOpenFinance,
                                label = { Text("$nonConfigCount ERP record(s)") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search ERP modules...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("erp_module_search_input")
                )
            }

            items(modules, key = { it.name }) { module ->
                val access = ErpEntitlementEvaluator.evaluate(module, enabledSet, state.activePlan, state.currentUserRole)
                val icon = moduleIcon(module)
                val badgeText: String
                val badgeBg: androidx.compose.ui.graphics.Color
                val badgeFg: androidx.compose.ui.graphics.Color
                when (access) {
                    is ModuleAccessResult.Enabled -> {
                        badgeText = if (module.isCore) "Core" else "Active"
                        badgeBg = sem.success.copy(alpha = 0.16f)
                        badgeFg = sem.success
                    }
                    is ModuleAccessResult.DisabledByCompany -> {
                        badgeText = "Off in Profile"
                        badgeBg = MaterialTheme.colorScheme.surfaceVariant
                        badgeFg = MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    is ModuleAccessResult.LockedByPlan -> {
                        badgeText = "Upgrade Plan"
                        badgeBg = sem.warning.copy(alpha = 0.18f)
                        badgeFg = sem.warning
                    }
                    is ModuleAccessResult.DeniedByRole -> {
                        badgeText = "Role Locked"
                        badgeBg = MaterialTheme.colorScheme.errorContainer
                        badgeFg = MaterialTheme.colorScheme.onErrorContainer
                    }
                    is ModuleAccessResult.MissingDependency -> {
                        badgeText = "Needs ${access.missing.shortTitle}"
                        badgeBg = sem.warning.copy(alpha = 0.18f)
                        badgeFg = sem.warning
                    }
                }

                val countLabel = when (module) {
                    ErpModuleId.CORE_ACCOUNTING -> "${state.vouchers.size} vouchers"
                    ErpModuleId.INVENTORY_WAREHOUSE -> "${state.items.size} items"
                    ErpModuleId.POS_RETAIL -> "${state.posRegisters.size} register(s)"
                    ErpModuleId.ADVANCED_FINANCE -> "${
                        (recordCounts[ErpRecordKind.BRANCH] ?: 0) +
                            (recordCounts[ErpRecordKind.COST_CENTER] ?: 0) +
                            (recordCounts[ErpRecordKind.BUDGET] ?: 0) +
                            (recordCounts[ErpRecordKind.FIXED_ASSET] ?: 0) +
                            (recordCounts[ErpRecordKind.LOAN] ?: 0) +
                            (recordCounts[ErpRecordKind.RECURRING_RULE] ?: 0)
                    } records"
                    ErpModuleId.MULTI_CURRENCY -> "${recordCounts[ErpRecordKind.EXCHANGE_RATE] ?: 0} FX rate(s)"
                    ErpModuleId.CRM_PIPELINE -> "${recordCounts[ErpRecordKind.CRM_LEAD] ?: 0} deals"
                    ErpModuleId.PROCUREMENT_RFQ -> "${(recordCounts[ErpRecordKind.PURCHASE_REQUISITION] ?: 0) + (recordCounts[ErpRecordKind.RFQ_QUOTE] ?: 0)} req/RFQ"
                    ErpModuleId.MANUFACTURING_BOM -> "${(recordCounts[ErpRecordKind.BOM] ?: 0) + (recordCounts[ErpRecordKind.PRODUCTION_ORDER] ?: 0)} BOM/WO"
                    ErpModuleId.PROJECTS_SERVICES -> "${(recordCounts[ErpRecordKind.PROJECT] ?: 0) + (recordCounts[ErpRecordKind.TIMESHEET] ?: 0)} proj/ts"
                    ErpModuleId.HR_PAYROLL -> "${(recordCounts[ErpRecordKind.EMPLOYEE] ?: 0) + (recordCounts[ErpRecordKind.LEAVE_REQUEST] ?: 0) + (recordCounts[ErpRecordKind.PAYROLL_RUN] ?: 0)} staff/run"
                    ErpModuleId.AUTOMATION_APPROVALS -> "${(recordCounts[ErpRecordKind.WORKFLOW_RULE] ?: 0) + (recordCounts[ErpRecordKind.APPROVAL_REQUEST] ?: 0)} rules/q"
                    ErpModuleId.BI_INSIGHTS -> "Live KPIs"
                }

                Card(
                    onClick = {
                        when (access) {
                            is ModuleAccessResult.Enabled -> when (module) {
                                ErpModuleId.CORE_ACCOUNTING -> onOpenReports()
                                ErpModuleId.INVENTORY_WAREHOUSE -> onOpenInventory()
                                ErpModuleId.POS_RETAIL -> onOpenPosTerminal()
                                ErpModuleId.ADVANCED_FINANCE, ErpModuleId.MULTI_CURRENCY -> onOpenFinance()
                                ErpModuleId.CRM_PIPELINE, ErpModuleId.PROCUREMENT_RFQ -> onOpenSalesProcurement()
                                ErpModuleId.MANUFACTURING_BOM, ErpModuleId.PROJECTS_SERVICES, ErpModuleId.HR_PAYROLL -> onOpenOperations()
                                ErpModuleId.AUTOMATION_APPROVALS, ErpModuleId.BI_INSIGHTS -> onOpenAutomationBi()
                            }
                            is ModuleAccessResult.DisabledByCompany -> {
                                onBlockedMessage("${module.title} is disabled for this company. Enable it in Profile & Modules.")
                                onOpenProfileConfig()
                            }
                            is ModuleAccessResult.LockedByPlan ->
                                onBlockedMessage("${module.title} is locked on ${access.planName} plan. Ask MAXBOOK Console Admin to upgrade.")
                            is ModuleAccessResult.DeniedByRole ->
                                onBlockedMessage("Your role (${access.role.label}) does not have access to ${module.title}.")
                            is ModuleAccessResult.MissingDependency ->
                                onBlockedMessage("Enable ${access.missing.title} first to use ${module.title}.")
                        }
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("erp_module_card_${module.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    module.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                ErpBadgePill(badgeText, badgeBg, badgeFg)
                            }
                            Text(
                                module.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                countLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun moduleIcon(module: ErpModuleId): ImageVector = when (module) {
    ErpModuleId.CORE_ACCOUNTING -> Icons.Filled.AccountBalance
    ErpModuleId.INVENTORY_WAREHOUSE -> Icons.Filled.Inventory2
    ErpModuleId.POS_RETAIL -> Icons.Filled.PointOfSale
    ErpModuleId.ADVANCED_FINANCE -> Icons.Filled.Savings
    ErpModuleId.MULTI_CURRENCY -> Icons.Filled.CurrencyExchange
    ErpModuleId.CRM_PIPELINE -> Icons.Filled.Handshake
    ErpModuleId.PROCUREMENT_RFQ -> Icons.Filled.ShoppingCartCheckout
    ErpModuleId.MANUFACTURING_BOM -> Icons.Filled.PrecisionManufacturing
    ErpModuleId.PROJECTS_SERVICES -> Icons.Filled.WorkOutline
    ErpModuleId.HR_PAYROLL -> Icons.Filled.Badge
    ErpModuleId.AUTOMATION_APPROVALS -> Icons.AutoMirrored.Filled.FactCheck
    ErpModuleId.BI_INSIGHTS -> Icons.Filled.Insights
}
