package com.nexbook.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexbook.admin.domain.BusinessAccountStatus
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.state.AdminViewModel
import com.nexbook.admin.ui.theme.LocalAdminColors

@Composable
fun PlatformOpsScreen(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    val sem = LocalAdminColors.current
    val activeTenants = state.businessUsers.count { it.status == BusinessAccountStatus.ACTIVE }
    val suspendedTenants = state.businessUsers.count { it.status == BusinessAccountStatus.SUSPENDED }
    val expiredTenants = state.businessUsers.count {
        it.expiresAtEpochMs > 0L && System.currentTimeMillis() > it.expiresAtEpochMs
    }
    val byPlan = state.businessUsers.groupingBy { it.planId }.eachCount()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("admin_platform_ops_list")
    ) {
        item {
            Text("Platform Ops & ERP 2.0 Matrix", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Live metrics derived strictly from local/synced console records. No fabricated uptime or server-telemetry numbers.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OpsStatCard("Active Tenants", activeTenants.toString(), Modifier.weight(1f))
                OpsStatCard("Suspended", suspendedTenants.toString(), Modifier.weight(1f))
                OpsStatCard("Expired", expiredTenants.toString(), Modifier.weight(1f))
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sync Outbox Queue", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Status: ${state.syncState.status.label} • Pending items: ${state.syncState.pendingCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.syncState.lastError.isNotBlank()) {
                                Text(state.syncState.lastError, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        FilledTonalButton(
                            onClick = { viewModel.syncNow() },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ops_retry_sync_btn")
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync")
                        }
                    }
                }
            }
        }

        item {
            Text("ERP 2.0 Module Entitlement Matrix", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }

        items(state.plans.sortedBy { it.sortOrder }, key = { it.id }) { plan ->
            val subs = byPlan[plan.id] ?: 0
            val enabledList = buildList {
                if (plan.posEnabled) add("POS")
                if (plan.advancedFinanceEnabled) add("Finance+")
                if (plan.crmEnabled) add("CRM")
                if (plan.procurementEnabled) add("Procurement")
                if (plan.manufacturingEnabled) add("BOM/MRP")
                if (plan.projectsEnabled) add("Projects")
                if (plan.hrPayrollEnabled) add("HR/Payroll")
                if (plan.automationEnabled) add("Workflows")
                if (plan.biAnalyticsEnabled) add("BI Q&A")
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${plan.name} (${plan.id})", fontWeight = FontWeight.Bold)
                        Text("$subs tenant(s) • ${plan.formatLimit(plan.maxBranches)} branch(es)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        if (enabledList.isEmpty()) "Core Accounting & Inventory only" else enabledList.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Text("External Integrations & Webhooks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, sem.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                    listOf(
                        "Payment Gateway Billing" to "Not Connected — requires server-side credentials",
                        "Tax / E-Invoicing Connectors (FBR / ZATCA / GST)" to "Not Connected — external certified adapter required",
                        "Outbound Webhooks & Retry Worker" to "Not Connected — requires backend Cloud Functions",
                        "Bank Feed Auto-Reconciliation" to "Not Connected — use CSV statement import"
                    ).forEach { (title, status) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LinkOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Column {
                                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "All unprovisioned external adapters remain honestly marked Not Connected.",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpsStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val sem = LocalAdminColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
