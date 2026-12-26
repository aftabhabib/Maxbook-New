package com.nexbook.admin.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.nexbook.admin.domain.AdminSupportNotification
import com.nexbook.admin.domain.AdminSyncStatus
import com.nexbook.admin.ui.screens.*
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.state.AdminViewModel
import com.nexbook.admin.ui.theme.LocalAdminColors
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data object AdminOverviewRoute

@Serializable
data object BusinessUsersRoute

@Serializable
data object AdminBillingRoute

@Serializable
data object AdminAccountingRoute

@Serializable
data object AdminMoreHubRoute

@Serializable
data object PlansDesignerRoute

@Serializable
data object AdminReportsRoute

@Serializable
data object SubscriptionHistoryRoute

@Serializable
data object AdminSettingsRoute

@Serializable
data object AdminSupportTicketsRoute

@Serializable
data class AdminSupportTicketDetailRoute(val ticketId: String)

@Serializable
data object PlatformOpsRoute

private data class AdminNavTab(
    val route: Any,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAppShell(
    state: AdminUiState,
    viewModel: AdminViewModel,
    deepLinkTicketId: String? = null,
    onConsumeDeepLinkTicket: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val sem = LocalAdminColors.current
    var createUserSignal by remember { mutableIntStateOf(0) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(deepLinkTicketId) {
        if (!deepLinkTicketId.isNullOrBlank()) {
            navController.navigate(AdminSupportTicketDetailRoute(deepLinkTicketId)) {
                launchSingleTop = true
            }
            onConsumeDeepLinkTicket()
        }
    }

    if (showNotificationsSheet) {
        AdminNotificationsModalSheet(
            notifications = state.supportNotifications,
            unreadCount = state.unreadSupportNotificationsCount,
            onDismiss = { showNotificationsSheet = false },
            onMarkRead = viewModel::markSupportNotificationRead,
            onMarkAllRead = viewModel::markAllSupportNotificationsRead,
            onOpenTicket = { ticketId ->
                navController.navigate(AdminSupportTicketDetailRoute(ticketId))
            },
            onOpenSupportCenter = {
                navController.navigate(AdminSupportTicketsRoute)
            }
        )
    }

    val adminStrings = com.nexbook.admin.ui.i18n.LocalAdminStrings.current
    val tabs = remember(adminStrings) {
        listOf(
            AdminNavTab(AdminOverviewRoute, adminStrings.tabOverview, Icons.Filled.Dashboard, "nav_admin_overview"),
            AdminNavTab(BusinessUsersRoute, adminStrings.tabTenants, Icons.Filled.ManageAccounts, "nav_admin_users"),
            AdminNavTab(AdminBillingRoute, adminStrings.tabBilling, Icons.AutoMirrored.Filled.ReceiptLong, "nav_admin_billing"),
            AdminNavTab(AdminAccountingRoute, adminStrings.tabAccounts, Icons.Filled.AccountBalance, "nav_admin_accounting"),
            AdminNavTab(AdminMoreHubRoute, adminStrings.tabConsole, Icons.Filled.Apps, "nav_admin_more")
        )
    }

    val isSubDestination = backStack?.destination?.let { dest ->
        dest.hasRoute(PlansDesignerRoute::class) ||
            dest.hasRoute(AdminReportsRoute::class) ||
            dest.hasRoute(SubscriptionHistoryRoute::class) ||
            dest.hasRoute(AdminSettingsRoute::class) ||
            dest.hasRoute(AdminSupportTicketsRoute::class) ||
            dest.hasRoute(AdminSupportTicketDetailRoute::class) ||
            dest.hasRoute(PlatformOpsRoute::class)
    } == true

    fun navigateTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        if (isSubDestination) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = adminStrings.consoleTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${state.activeUsersCount} active tenant(s) • ${state.plans.size} plan(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        val syncIcon = when (state.syncState.status) {
                            AdminSyncStatus.SYNCED -> Icons.Filled.CloudDone
                            AdminSyncStatus.SYNCING, AdminSyncStatus.PENDING -> Icons.Filled.CloudUpload
                            AdminSyncStatus.OFFLINE, AdminSyncStatus.ERROR -> Icons.Filled.CloudOff
                        }
                        val syncTint = when (state.syncState.status) {
                            AdminSyncStatus.SYNCED -> sem.success
                            AdminSyncStatus.SYNCING, AdminSyncStatus.PENDING -> sem.warning
                            AdminSyncStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                            AdminSyncStatus.ERROR -> sem.danger
                        }
                        val syncText = when (state.syncState.status) {
                            AdminSyncStatus.SYNCED -> if (state.syncState.pendingCount > 0) "Sync (${state.syncState.pendingCount})" else "Synced"
                            AdminSyncStatus.SYNCING -> "Syncing"
                            AdminSyncStatus.PENDING -> "Pending (${state.syncState.pendingCount})"
                            AdminSyncStatus.OFFLINE -> "Offline"
                            AdminSyncStatus.ERROR -> "Retry"
                        }
                        Surface(
                            onClick = { viewModel.syncNow() },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_topbar_sync_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(syncIcon, contentDescription = state.syncState.status.label, tint = syncTint, modifier = Modifier.size(16.dp))
                                Text(text = syncText, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }

                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier.testTag("admin_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (state.unreadSupportNotificationsCount > 0) {
                                        Badge(
                                            containerColor = sem.crimsonAccent,
                                            contentColor = androidx.compose.ui.graphics.Color.White,
                                            modifier = Modifier.testTag("admin_notifications_badge")
                                        ) {
                                            val count = state.unreadSupportNotificationsCount
                                            Text(if (count > 99) "99+" else count.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Support Notifications (${state.unreadSupportNotificationsCount} unread)"
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail && !isSubDestination) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = backStack?.destination?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = backStack?.destination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AdminOverviewRoute,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 900.dp)
                    ) {
                        composable<AdminOverviewRoute> {
                            AdminOverviewScreen(
                                state = state,
                                onCreateBusinessUser = {
                                    createUserSignal++
                                    navigateTab(BusinessUsersRoute)
                                },
                                onOpenPlans = { navController.navigate(PlansDesignerRoute) },
                                onOpenUsers = { navigateTab(BusinessUsersRoute) },
                                onOpenBilling = { navigateTab(AdminBillingRoute) },
                                onOpenReports = { navController.navigate(AdminReportsRoute) },
                                onOpenSupport = { navController.navigate(AdminSupportTicketsRoute) },
                                onUpdateDashboardLayout = viewModel::setDashboardLayout
                            )
                        }
                        composable<BusinessUsersRoute> {
                            BusinessUsersScreen(
                                state = state,
                                viewModel = viewModel,
                                openCreateSignal = createUserSignal
                            )
                        }
                        composable<AdminBillingRoute> {
                            AdminBillingScreen(state = state, viewModel = viewModel)
                        }
                        composable<AdminAccountingRoute> {
                            AdminAccountingScreen(state = state, viewModel = viewModel)
                        }
                        composable<AdminMoreHubRoute> {
                            AdminConsoleHubScreen(
                                state = state,
                                onOpenSupport = { navController.navigate(AdminSupportTicketsRoute) },
                                onOpenPlans = { navController.navigate(PlansDesignerRoute) },
                                onOpenReports = { navController.navigate(AdminReportsRoute) },
                                onOpenHistory = { navController.navigate(SubscriptionHistoryRoute) },
                                onOpenSettings = { navController.navigate(AdminSettingsRoute) },
                                onOpenPlatformOps = { navController.navigate(PlatformOpsRoute) }
                            )
                        }
                        composable<PlatformOpsRoute> {
                            PlatformOpsScreen(state = state, viewModel = viewModel)
                        }
                        composable<PlansDesignerRoute> {
                            PlansDesignerScreen(state = state, viewModel = viewModel)
                        }
                        composable<AdminReportsRoute> {
                            AdminReportsScreen(state = state, viewModel = viewModel)
                        }
                        composable<SubscriptionHistoryRoute> {
                            SubscriptionHistoryScreen(state = state)
                        }
                        composable<AdminSettingsRoute> {
                            AdminSettingsScreen(state = state, viewModel = viewModel, onSignOut = onSignOut)
                        }
                        composable<AdminSupportTicketsRoute> {
                            AdminSupportTicketsScreen(
                                state = state,
                                onOpenTicket = { ticketId ->
                                    navController.navigate(AdminSupportTicketDetailRoute(ticketId))
                                }
                            )
                        }
                        composable<AdminSupportTicketDetailRoute> { entry ->
                            val route = entry.toRoute<AdminSupportTicketDetailRoute>()
                            AdminSupportTicketDetailScreen(
                                state = state,
                                ticketId = route.ticketId,
                                onEnterTicket = viewModel::openSupportTicket,
                                onLeaveTicket = { viewModel.openSupportTicket(null) },
                                onStageAttachments = viewModel::stageSupportAttachments,
                                onRemoveStagedAttachment = viewModel::removeStagedSupportAttachment,
                                onSendCustomerReply = viewModel::sendCustomerSupportReply,
                                onRetryMessage = viewModel::retrySupportReply,
                                onAddInternalNote = viewModel::addSupportInternalNote,
                                onAssignTicket = viewModel::assignSupportTicket,
                                onTransitionStatus = viewModel::transitionSupportTicketStatus,
                                onRenderPdfPreview = { att -> viewModel.renderPdfPreview(att) },
                                onOpenAttachmentExternally = viewModel::openAttachmentExternally
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminConsoleHubScreen(
    state: AdminUiState,
    onOpenSupport: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlatformOps: () -> Unit = {}
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("MAXBOOK CONSOLE Tools", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Support Desk, Plans Designer, ERP 2.0 Ops, Reports & Co-Admins", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            ConsoleHubTile(
                icon = Icons.Filled.DashboardCustomize,
                title = "Platform Ops & ERP 2.0 Matrix",
                subtitle = "Live tenant counts, sync queue, module entitlements & integrations",
                testTag = "hub_open_platform_ops",
                onClick = onOpenPlatformOps
            )
        }
        item {
            ConsoleHubTile(
                icon = Icons.Filled.SupportAgent,
                title = "Support & Complaint Tickets",
                subtitle = "${state.openSupportTicketsCount} active ticket(s) • ${state.unreadSupportNotificationsCount} unread update(s)",
                testTag = "hub_open_support",
                onClick = onOpenSupport
            )
        }
        item {
            ConsoleHubTile(
                icon = Icons.Filled.Layers,
                title = "Custom Plans Designer",
                subtitle = "${state.plans.size} plan(s) • Create, duplicate, edit quotas & feature matrix",
                testTag = "hub_open_plans",
                onClick = onOpenPlans
            )
        }
        item {
            ConsoleHubTile(
                icon = Icons.Filled.Assessment,
                title = "Financial Reports & Exports",
                subtitle = "Revenue, Trial Balance, P&L, Balance Sheet • Branded PDF, Print, Excel (.xlsx), CSV",
                testTag = "hub_open_reports",
                onClick = onOpenReports
            )
        }
        item {
            ConsoleHubTile(
                icon = Icons.Filled.History,
                title = "Subscription History Timeline",
                subtitle = "${state.subscriptionHistory.size} recorded provisioning, upgrade & renewal event(s)",
                testTag = "hub_open_history",
                onClick = onOpenHistory
            )
        }
        item {
            val activeLang = com.nexbook.admin.ui.i18n.AdminLanguage.fromCode(state.preferences.languageCode)
            val hubStrings = com.nexbook.admin.ui.i18n.LocalAdminStrings.current
            ConsoleHubTile(
                icon = Icons.Filled.AdminPanelSettings,
                title = "Console Settings & Co-Admins",
                subtitle = "${activeLang.flagEmoji} ${activeLang.nativeName} (${hubStrings.languageTitle}) • Co-Admins, theme & export",
                testTag = "hub_open_settings",
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun ConsoleHubTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val sem = LocalAdminColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SubscriptionHistoryScreen(state: AdminUiState) {
    val sem = LocalAdminColors.current
    val df = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Platform Subscription History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${state.subscriptionHistory.size} event(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.subscriptionHistory.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(24.dp)
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("No subscription history recorded yet.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            items(state.subscriptionHistory, key = { it.id }) { h ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("${h.businessName} (@${h.usernameLower})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(h.action, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            if (h.previousPlanId.isNotBlank() && h.previousPlanId != h.newPlanId) {
                                "${h.previousPlanId} → ${h.newPlanId} • ${h.currencyCode} ${h.amountCharged}"
                            } else {
                                "Plan: ${h.newPlanId} • ${h.currencyCode} ${h.amountCharged}"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("${h.actorEmail} • ${df.format(Date(h.createdAtEpochMs))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminNotificationsModalSheet(
    notifications: List<AdminSupportNotification>,
    unreadCount: Int,
    onDismiss: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenTicket: (String) -> Unit,
    onOpenSupportCenter: () -> Unit
) {
    val sem = LocalAdminColors.current
    val timeFmt = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.US) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("admin_notifications_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("Support Alerts", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("$unreadCount unread alert(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (unreadCount > 0) {
                        TextButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("admin_notifications_mark_all_read")
                        ) {
                            Text("Mark All Read")
                        }
                    }
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenSupportCenter()
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_notifications_all_tickets")
                    ) {
                        Text("All Tickets")
                    }
                }
            }

            if (notifications.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().padding(24.dp)
                    ) {
                        Icon(Icons.Filled.NotificationsNone, contentDescription = null, modifier = Modifier.size(32.dp))
                        Text("No support alerts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("New business tickets and replies appear here in real time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                notifications.take(25).forEach { n ->
                    Card(
                        onClick = {
                            if (!n.read) onMarkRead(n.id)
                            onDismiss()
                            onOpenTicket(n.ticketId)
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = if (!n.read) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            width = if (!n.read) 1.4.dp else 1.dp,
                            color = if (!n.read) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else sem.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_notif_card_${n.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (!n.read) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                                AdminPill(
                                    text = n.ticketNumber,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                AdminSupportStatusPill(n.ticketStatus)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = timeFmt.format(Date(n.createdAtEpochMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${n.eventType.label}: ${n.subject}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (!n.read) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (n.messagePreview.isNotBlank()) {
                                Text(
                                    text = n.messagePreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
