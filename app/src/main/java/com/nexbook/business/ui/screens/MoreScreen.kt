package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexbook.business.ui.components.CompanyLogoAvatar
import com.nexbook.business.ui.components.NexbookTabHeader
import com.nexbook.business.ui.i18n.LocalAppLanguage
import com.nexbook.business.ui.i18n.LocalAppStrings
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors

@Composable
fun MoreScreen(
    state: NexbookUiState,
    onSyncNow: () -> Unit,
    onOpenCompanies: () -> Unit,
    onEditActiveCompany: (String) -> Unit,
    onOpenPosRegisters: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenWhatsAppTemplates: () -> Unit,
    onOpenDocumentsCsv: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAuditHistory: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenPreferences: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenTour: () -> Unit,
    onResetDemoData: () -> Unit = {},
    onSignOut: () -> Unit,
    onPlanBlocked: (String) -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenErpHub: () -> Unit = {},
    onOpenErpProfile: () -> Unit = {}
) {
    val sem = LocalNexbookColors.current
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val company = state.activeCompany
    val session = state.session
    val plan = state.activePlan
    var showSignOutConfirm by remember { mutableStateOf(false) }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out of MAXBOOK?") },
            text = { Text("Your local offline books stay stored safely, and cloud sync will resume next time you sign in.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().testTag("more_screen_list")
    ) {
        item {
            val subtitle = if (session != null) {
                "@${session.username} • ${plan.name} Plan"
            } else {
                "${plan.name} Plan • Account & System Controls"
            }
            NexbookTabHeader(
                title = strings.tabMore,
                subtitle = subtitle,
                syncState = state.syncState,
                onSyncClick = onSyncNow
            )
        }

        if (company != null) {
            item {
                Card(
                    onClick = { onEditActiveCompany(company.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        CompanyLogoAvatar(company.name, company.logoBase64, size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(company.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Role: ${state.currentUserRole.label} • ${company.currencyCode} • ${plan.name} Plan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Company", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item { SectionTitle("ERP 2.0 Modules") }
        item {
            CardGroup(sem.cardBorder) {
                MoreRowItem(
                    strings.erpWorkspaces,
                    "CRM, Procurement, Finance+, BOM, HR, Approvals & BI Q&A",
                    Icons.Filled.DashboardCustomize,
                    onClick = onOpenErpHub,
                    tag = "more_erp_hub"
                )
                HorizontalDivider()
                MoreRowItem(
                    "Industry Profile & Period Lock",
                    state.resolvedErpConfig.industryProfile.displayName,
                    Icons.Filled.Tune,
                    onClick = onOpenErpProfile,
                    tag = "more_erp_profile"
                )
            }
        }

        item { SectionTitle("Business") }
        item {
            CardGroup(sem.cardBorder) {
                MoreRowItem(
                    "Companies & Books",
                    "Limit: ${plan.formatLimit(plan.maxCompanies)} book(s) on ${plan.name}",
                    Icons.Filled.Business,
                    onClick = onOpenCompanies,
                    tag = "more_companies"
                )
                HorizontalDivider()
                MoreRowItem(
                    "POS Registers & Shifts",
                    if (plan.posEnabled) "Manage counters, floats & drawer movements" else "Locked • Requires Pro or Max plan",
                    Icons.Filled.Storefront,
                    onClick = {
                        if (plan.posEnabled) onOpenPosRegisters()
                        else onPlanBlocked("POS Terminal & Registers require Pro or Max plan. Ask MAXBOOK Admin to upgrade.")
                    },
                    tag = "more_pos_registers"
                )
                HorizontalDivider()
                MoreRowItem(
                    "Team & Roles",
                    "Limit: ${plan.formatLimit(plan.maxStaffUsers)} staff user(s) on ${plan.name}",
                    Icons.Filled.AdminPanelSettings,
                    onClick = onOpenTeam,
                    tag = "more_team"
                )
            }
        }

        item { SectionTitle("Data & Control") }
        item {
            CardGroup(sem.cardBorder) {
                MoreRowItem(
                    "WhatsApp Templates",
                    if (plan.customWhatsappTemplates) "Customize messages for all 21 reports" else "View defaults • Custom editing requires Pro/Max",
                    Icons.AutoMirrored.Filled.Chat,
                    onClick = onOpenWhatsAppTemplates,
                    tag = "more_whatsapp_templates"
                )
                HorizontalDivider()
                MoreRowItem(
                    "CSV Import & Export",
                    if (plan.csvImportExport) "Parties, Items, Accounts & Vouchers CSV" else "Locked • Requires Pro or Max plan",
                    Icons.Filled.TableView,
                    onClick = {
                        if (plan.csvImportExport) onOpenDocumentsCsv()
                        else onPlanBlocked("CSV Import & Export requires Pro or Max plan. Ask MAXBOOK Admin to upgrade.")
                    },
                    tag = "more_csv"
                )
                HorizontalDivider()
                MoreRowItem(
                    "Backup & Restore",
                    if (plan.backupRestoreEnabled) "SHA-256 verified JSON snapshots" else "Locked • Requires Max plan",
                    Icons.Filled.SettingsBackupRestore,
                    onClick = {
                        if (plan.backupRestoreEnabled) onOpenBackupRestore()
                        else onPlanBlocked("JSON Backup & Restore requires Max plan. Ask MAXBOOK Admin to upgrade.")
                    },
                    tag = "more_backup"
                )
                HorizontalDivider()
                MoreRowItem(
                    "Audit Trail",
                    if (plan.auditTrailEnabled) "Immutable activity history" else "Locked • Requires Max plan",
                    Icons.Filled.History,
                    onClick = {
                        if (plan.auditTrailEnabled) onOpenAuditHistory()
                        else onPlanBlocked("Enterprise Audit Trail requires Max plan. Ask MAXBOOK Admin to upgrade.")
                    },
                    tag = "more_audit"
                )
            }
        }

        item { SectionTitle("Security & Preferences") }
        item {
            CardGroup(sem.cardBorder) {
                MoreRowItem("App Lock & Biometrics", "Configure 4–8 digit PIN & fingerprint unlock", Icons.Filled.Lock, onClick = onOpenSecurity, tag = "more_security")
                HorizontalDivider()
                MoreRowItem(
                    strings.appearanceAndSync,
                    "${currentLanguage.flagEmoji} ${currentLanguage.nativeName} • Theme, notifications & cloud sync",
                    Icons.Filled.Palette,
                    onClick = onOpenPreferences,
                    tag = "more_preferences"
                )
            }
        }

        item { SectionTitle("Support") }
        item {
            val openTickets = state.supportTickets.count {
                it.status != com.nexbook.business.domain.model.TicketStatus.CLOSED &&
                    it.status != com.nexbook.business.domain.model.TicketStatus.RESOLVED
            }
            val unreadMsgs = state.supportTickets.sumOf { it.unreadByBusinessCount } + state.unreadSupportNotificationsCount
            val supportSubtitle = when {
                unreadMsgs > 0 -> "$unreadMsgs unread update(s) • $openTickets active ticket(s)"
                openTickets > 0 -> "$openTickets active ticket(s) • Live chat & attachments"
                else -> "Create tickets, report issues & live chat with support"
            }
            CardGroup(sem.cardBorder) {
                MoreRowItem(
                    title = "Support & Complaints",
                    subtitle = supportSubtitle,
                    icon = Icons.Filled.SupportAgent,
                    tag = "more_support_tickets",
                    badgeCount = unreadMsgs,
                    onClick = onOpenSupport
                )
                HorizontalDivider()
                MoreRowItem("Help & About", "Version, policies & capabilities", Icons.AutoMirrored.Filled.HelpOutline, onClick = onOpenHelp, tag = "more_help")
                HorizontalDivider()
                MoreRowItem(
                    "Product Tour",
                    if (state.preferences.tourCompleted) "Completed • Replay walkthrough" else "Interactive walkthrough of MAXBOOK",
                    Icons.Filled.Explore,
                    onClick = onOpenTour,
                    tag = "more_tour"
                )
            }
        }

        if (session?.isDemo == true) {
            item { SectionTitle("Interactive Demo Sandbox") }
            item {
                CardGroup(sem.cardBorder) {
                    MoreRowItem(
                        "Reset Demo Sample Data",
                        "Restore fresh sample parties, items, vouchers & POS shifts",
                        Icons.Filled.RestartAlt,
                        tag = "more_reset_demo_button",
                        onClick = onResetDemoData
                    )
                    HorizontalDivider()
                    MoreRowItem(
                        "Exit Demo Mode",
                        "Return to MAXBOOK sign-in screen",
                        Icons.AutoMirrored.Filled.Logout,
                        tag = "more_exit_demo_button",
                        onClick = onSignOut
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showSignOutConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("more_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (session?.isDemo == true) "Exit Demo Mode" else "Sign Out (@${session?.username ?: "Account"})")
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun CardGroup(borderColor: androidx.compose.ui.graphics.Color, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

@Composable
private fun MoreRowItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tag: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().testTag(tag)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (badgeCount > 0) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
