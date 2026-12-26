package com.nexbook.business.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.*
import com.nexbook.business.ui.i18n.AppStrings
import com.nexbook.business.ui.i18n.LocalAppStrings
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    state: NexbookUiState,
    onSyncNow: () -> Unit,
    onSwitchCompany: (String) -> Unit,
    onNewCompany: () -> Unit,
    onDateFilterChange: (DateRangeFilter) -> Unit,
    onQuickVoucher: (VoucherType) -> Unit,
    onOpenVoucher: (String) -> Unit,
    onOpenInventory: () -> Unit,
    onOpenVouchersTab: () -> Unit,
    onOpenReportsTab: () -> Unit,
    onOpenPosTerminal: () -> Unit,
    onOpenHubTab: () -> Unit = {},
    onOpenReport: (ReportType) -> Unit = { onOpenReportsTab() },
    onOpenAccounts: () -> Unit = { onOpenReportsTab() },
    onOpenParties: () -> Unit = onOpenHubTab,
    onOpenPosRegisters: () -> Unit = onOpenPosTerminal,
    onPlanBlocked: (String) -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenSupportTicket: (String) -> Unit = {},
    onMarkSupportNotificationRead: (String) -> Unit = {},
    onMarkAllSupportNotificationsRead: () -> Unit = {},
    onOpenErpHub: () -> Unit = {},
    onUpdateDashboardLayout: (List<DashboardWidgetId>, Set<DashboardWidgetId>) -> Unit = { _, _ -> }
) {
    val sem = LocalNexbookColors.current
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val company = state.activeCompany ?: return
    val cur = company.currencyCode
    val m = state.dashboardMetrics
    val session = state.session

    var showCompanySheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showAllActionsSheet by remember { mutableStateOf(false) }
    var dismissedNotifIds by remember { mutableStateOf(setOf<String>()) }
    var editLayoutMode by remember { mutableStateOf(false) }
    var draggingWidget by remember { mutableStateOf<DashboardWidgetId?>(null) }
    var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }

    val persistedOrder = remember(state.preferences.dashboardWidgetOrderCsv) {
        DashboardWidgetId.parseOrder(state.preferences.dashboardWidgetOrderCsv)
    }
    val persistedHidden = remember(state.preferences.hiddenDashboardWidgetsCsv) {
        DashboardWidgetId.parseHidden(state.preferences.hiddenDashboardWidgetsCsv)
    }
    var widgetOrder by remember(persistedOrder) { mutableStateOf(persistedOrder) }
    var hiddenWidgets by remember(persistedHidden) { mutableStateOf(persistedHidden) }

    val displayedWidgets = remember(widgetOrder, hiddenWidgets, editLayoutMode) {
        if (editLayoutMode) widgetOrder else widgetOrder.filterNot { it in hiddenWidgets }
    }

    fun moveWidget(from: Int, to: Int) {
        val next = DashboardWidgetId.moveItem(widgetOrder, from, to)
        if (next != widgetOrder) {
            widgetOrder = next
            onUpdateDashboardLayout(next, hiddenWidgets)
        }
    }

    fun toggleWidgetVisibility(id: DashboardWidgetId) {
        val nextHidden = if (id in hiddenWidgets) hiddenWidgets - id else hiddenWidgets + id
        hiddenWidgets = nextHidden
        onUpdateDashboardLayout(widgetOrder, nextHidden)
    }

    fun resetDashboardLayout() {
        widgetOrder = DashboardWidgetId.DEFAULT_ORDER
        hiddenWidgets = emptySet()
        onUpdateDashboardLayout(widgetOrder, hiddenWidgets)
    }

    val canCreateVoucher = RolePermissions.hasPermission(state.currentUserRole, Permission.CREATE_VOUCHER)
    val canUsePos = RolePermissions.hasPermission(state.currentUserRole, Permission.USE_POS)
    val canViewReports = RolePermissions.hasPermission(state.currentUserRole, Permission.VIEW_REPORTS)

    val recentVouchers = remember(state.vouchers) {
        state.vouchers.sortedWith(compareByDescending<Voucher> { it.dateIso }.thenByDescending { it.createdAtEpochMs }).take(6)
    }
    val partiesMap = remember(state.parties) { state.parties.associateBy { it.id } }
    val stockMovesByItem = remember(state.stockMovements) { state.stockMovements.groupBy { it.itemId } }
    val lowStockItems = remember(state.items, stockMovesByItem) {
        state.items
            .filter { !it.archived && it.itemType == ItemType.GOODS }
            .map { item ->
                val onHand = ReportCalculator.computeItemQuantity(item, stockMovesByItem[item.id].orEmpty())
                val reorder = Money.parseQty(item.reorderPoint)
                Triple(item, onHand, reorder)
            }
            .filter { (_, onHand, reorder) -> onHand <= reorder }
            .sortedBy { (_, onHand, reorder) -> onHand.subtract(reorder) }
    }
    val effectiveLowStockCount = maxOf(lowStockItems.size, m.lowStockCount)

    val notifications = remember(
        effectiveLowStockCount,
        m.draftVoucherCount,
        state.syncState.status,
        state.syncState.pendingCount,
        session?.expiresAtEpochMs
    ) {
        buildList {
            if (effectiveLowStockCount > 0) {
                add(
                    DashboardAlertNotification(
                        id = "low_stock_$effectiveLowStockCount",
                        title = "Low-Stock Inventory ($effectiveLowStockCount)",
                        body = "$effectiveLowStockCount item(s) reached reorder threshold.",
                        icon = Icons.Filled.WarningAmber,
                        isWarning = true,
                        actionLabel = "Inventory",
                        onAction = onOpenInventory
                    )
                )
            }
            if (m.draftVoucherCount > 0) {
                add(
                    DashboardAlertNotification(
                        id = "drafts_${m.draftVoucherCount}",
                        title = "Pending Draft Vouchers (${m.draftVoucherCount})",
                        body = "Review and post pending drafts to update ledgers.",
                        icon = Icons.Filled.EditNote,
                        isWarning = false,
                        actionLabel = "Vouchers",
                        onAction = onOpenVouchersTab
                    )
                )
            }
            if (state.syncState.status == SyncStatus.ERROR || state.syncState.pendingCount > 0) {
                add(
                    DashboardAlertNotification(
                        id = "sync_${state.syncState.status}_${state.syncState.pendingCount}",
                        title = if (state.syncState.status == SyncStatus.ERROR) "Cloud Sync Retry Needed" else "Pending Cloud Sync (${state.syncState.pendingCount})",
                        body = state.syncState.lastError.ifBlank { "Tap to push local changes to cloud backup." },
                        icon = Icons.Filled.CloudSync,
                        isWarning = state.syncState.status == SyncStatus.ERROR,
                        actionLabel = "Sync Now",
                        onAction = onSyncNow
                    )
                )
            }
        }
    }
    val unreadNotifications = remember(notifications, dismissedNotifIds) {
        notifications.filter { it.id !in dismissedNotifIds }
    }
    val totalUnreadCount = unreadNotifications.size + state.unreadSupportNotificationsCount

    if (showCompanySheet) {
        ModalBottomSheet(onDismissRequest = { showCompanySheet = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text("Switch Business Book", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                state.companies.filter { !it.archived }.forEach { c ->
                    val selected = c.id == company.id
                    Card(
                        onClick = {
                            onSwitchCompany(c.id)
                            showCompanySheet = false
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, sem.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            CompanyLogoAvatar(c.name, c.logoBase64, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${c.currencyCode} • ${c.city.ifBlank { c.country }}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (selected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        showCompanySheet = false
                        onNewCompany()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.AddBusiness, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create Another Business Book")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showNotificationsSheet) {
        NotificationsModalSheet(
            notifications = notifications,
            onDismiss = { showNotificationsSheet = false },
            onMarkAllRead = {
                dismissedNotifIds = notifications.map { it.id }.toSet()
                onMarkAllSupportNotificationsRead()
            },
            supportNotifications = state.supportNotifications,
            onOpenSupportTicket = onOpenSupportTicket,
            onMarkSupportNotificationRead = onMarkSupportNotificationRead,
            onOpenSupportCenter = onOpenSupport
        )
    }

    if (showAllActionsSheet) {
        QuickActionsAllSheet(
            state = state,
            onQuickVoucher = onQuickVoucher,
            onOpenPosTerminal = onOpenPosTerminal,
            onOpenPosRegisters = onOpenPosRegisters,
            onOpenInventory = onOpenInventory,
            onOpenParties = onOpenParties,
            onOpenAccounts = onOpenAccounts,
            onOpenReports = onOpenReportsTab,
            onPermissionOrPlanBlocked = onPlanBlocked,
            onDismiss = { showAllActionsSheet = false }
        )
    }

    val openFinReport: (ReportType) -> Unit = { rt ->
        if (canViewReports) onOpenReport(rt)
        else onPlanBlocked("Your role (${state.currentUserRole.label}) cannot open financial reports.")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        MaxbookTopAppBar(
            company = company,
            accountHandle = session?.username?.let { "@$it" } ?: "@owner",
            roleLabel = state.currentUserRole.label,
            syncState = state.syncState,
            unreadCount = totalUnreadCount,
            onSyncClick = onSyncNow,
            onNotificationsClick = { showNotificationsSheet = true },
            onMenuGridClick = onOpenHubTab,
            onSwitchBusinessClick = { showCompanySheet = true }
        )

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val wide = maxWidth >= 720.dp
            val finStockColor = MaterialTheme.colorScheme.tertiary
            val finSalesColor = MaterialTheme.colorScheme.primary

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_dashboard_list")
            ) {
                // Sleek Dashboard Layout Customization Toolbar
                item(key = "dashboard_toolbar") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (hiddenWidgets.isNotEmpty() && !editLayoutMode) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "${strings.hiddenWidgets}: ${hiddenWidgets.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (editLayoutMode) {
                                    TextButton(
                                        onClick = { resetDashboardLayout() },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dashboard_reset_layout_button")
                                    ) {
                                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.resetLayout)
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { editLayoutMode = !editLayoutMode },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (editLayoutMode) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = if (editLayoutMode) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dashboard_customize_button")
                                ) {
                                    Icon(
                                        if (editLayoutMode) Icons.Filled.Check else Icons.Filled.DashboardCustomize,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (editLayoutMode) strings.doneEditing else strings.customizeLayout)
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = editLayoutMode,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Filled.OpenWith, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = strings.dragHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = displayedWidgets,
                    key = { _, widget -> widget.name }
                ) { index, widget ->
                    val actualIndex = widgetOrder.indexOf(widget)
                    val isHidden = widget in hiddenWidgets
                    val isDragging = draggingWidget == widget

                    val cardModifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .zIndex(if (isDragging) 1f else 0f)
                        .alpha(if (isHidden) 0.45f else 1f)

                    DashboardWidgetFrame(
                        title = widgetLabel(widget, strings),
                        editMode = editLayoutMode,
                        isHidden = isHidden,
                        isDragging = isDragging,
                        canMoveUp = actualIndex > 0,
                        canMoveDown = actualIndex < widgetOrder.lastIndex,
                        strings = strings,
                        onMoveUp = { moveWidget(actualIndex, actualIndex - 1) },
                        onMoveDown = { moveWidget(actualIndex, actualIndex + 1) },
                        onToggleVisibility = { toggleWidgetVisibility(widget) },
                        dragModifier = Modifier.pointerInput(widget, widgetOrder) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingWidget = widget
                                    dragAccumulatedPx = 0f
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragCancel = {
                                    draggingWidget = null
                                    dragAccumulatedPx = 0f
                                },
                                onDragEnd = {
                                    draggingWidget = null
                                    dragAccumulatedPx = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccumulatedPx += dragAmount.y
                                    val threshold = 110f
                                    val curIdx = widgetOrder.indexOf(widget)
                                    if (dragAccumulatedPx > threshold && curIdx in 0 until widgetOrder.lastIndex) {
                                        moveWidget(curIdx, curIdx + 1)
                                        dragAccumulatedPx = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else if (dragAccumulatedPx < -threshold && curIdx > 0) {
                                        moveWidget(curIdx, curIdx - 1)
                                        dragAccumulatedPx = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            )
                        },
                        testTag = "widget_${widget.name.lowercase()}",
                        modifier = cardModifier
                    ) {
                        when (widget) {
                            DashboardWidgetId.WELCOME_BANNER -> {
                                MaxbookWelcomeBanner(
                                    company = company,
                                    userName = session?.displayName ?: "Owner",
                                    userRole = state.currentUserRole,
                                    planName = state.activePlan.name,
                                    onSwitchCompany = { showCompanySheet = true }
                                )
                            }

                            DashboardWidgetId.TODAY_OVERVIEW -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.todaysOverview,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = m.todayDateIso.ifBlank { ReportCalculator.currentDateIso() },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        TodaySummaryCard(
                                            title = strings.todaysSales,
                                            amountFormatted = Money.format(m.todaySales, cur),
                                            transactionCount = m.todaySalesCount,
                                            summaryText = if (m.todaySalesCount > 0) "Net invoiced today" else "No sales posted today",
                                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                                            accentColor = sem.success,
                                            onClick = { onOpenReport(ReportType.SALES_REGISTER) },
                                            testTag = "today_sales_card",
                                            modifier = Modifier.weight(1f)
                                        )
                                        TodaySummaryCard(
                                            title = strings.todaysPurchases,
                                            amountFormatted = Money.format(m.todayPurchases, cur),
                                            transactionCount = m.todayPurchasesCount,
                                            summaryText = if (m.todayPurchasesCount > 0) "Net bills today" else "No bills posted today",
                                            icon = Icons.Filled.ShoppingBag,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            onClick = { onOpenReport(ReportType.PURCHASE_REGISTER) },
                                            testTag = "today_purchases_card",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            DashboardWidgetId.QUICK_ACTIONS -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.quickActions,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(
                                            onClick = { showAllActionsSheet = true },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("quick_actions_view_all_button")
                                        ) {
                                            Text(strings.viewAll, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        QuickActionTwoColCard(
                                            title = strings.sales,
                                            subtitle = "Create invoice",
                                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            locked = !canCreateVoucher,
                                            onClick = {
                                                if (canCreateVoucher) onQuickVoucher(VoucherType.SALES_INVOICE)
                                                else onPlanBlocked("Your role (${state.currentUserRole.label}) cannot create sales vouchers.")
                                            },
                                            testTag = "quick_sale_button",
                                            modifier = Modifier.weight(1f)
                                        )
                                        QuickActionTwoColCard(
                                            title = strings.purchase,
                                            subtitle = "Supplier bill",
                                            icon = Icons.Filled.ShoppingCart,
                                            accentColor = MaterialTheme.colorScheme.secondary,
                                            locked = !canCreateVoucher,
                                            onClick = {
                                                if (canCreateVoucher) onQuickVoucher(VoucherType.PURCHASE_INVOICE)
                                                else onPlanBlocked("Your role (${state.currentUserRole.label}) cannot create purchase vouchers.")
                                            },
                                            testTag = "quick_purchase_button",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        QuickActionTwoColCard(
                                            title = strings.receipt,
                                            subtitle = "Cash / Bank in",
                                            icon = Icons.Filled.ArrowDownward,
                                            accentColor = sem.success,
                                            locked = !canCreateVoucher,
                                            onClick = {
                                                if (canCreateVoucher) onQuickVoucher(VoucherType.RECEIPT)
                                                else onPlanBlocked("Your role (${state.currentUserRole.label}) cannot create receipts.")
                                            },
                                            testTag = "quick_receipt_button",
                                            modifier = Modifier.weight(1f)
                                        )
                                        QuickActionTwoColCard(
                                            title = strings.payment,
                                            subtitle = "Vendor / Expense",
                                            icon = Icons.Filled.ArrowUpward,
                                            accentColor = sem.warning,
                                            locked = !canCreateVoucher,
                                            onClick = {
                                                if (canCreateVoucher) onQuickVoucher(VoucherType.PAYMENT)
                                                else onPlanBlocked("Your role (${state.currentUserRole.label}) cannot create payments.")
                                            },
                                            testTag = "quick_payment_button",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        val posAllowed = state.activePlan.posEnabled && canUsePos
                                        QuickActionTwoColCard(
                                            title = strings.posTerminal,
                                            subtitle = if (state.activePlan.posEnabled) "Fast checkout" else "Pro / Max Plan",
                                            icon = Icons.Filled.PointOfSale,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            locked = !posAllowed,
                                            onClick = {
                                                when {
                                                    !state.activePlan.posEnabled -> onPlanBlocked("POS Terminal requires Pro or Max plan. Ask MAXBOOK Admin to upgrade.")
                                                    !canUsePos -> onPlanBlocked("Your role (${state.currentUserRole.label}) does not have POS permission.")
                                                    else -> onOpenPosTerminal()
                                                }
                                            },
                                            testTag = "home_open_pos_button",
                                            modifier = Modifier.weight(1f)
                                        )
                                        QuickActionTwoColCard(
                                            title = strings.stockManagement,
                                            subtitle = "${state.items.count { !it.archived }} items",
                                            icon = Icons.Filled.Inventory2,
                                            accentColor = MaterialTheme.colorScheme.tertiary,
                                            onClick = onOpenInventory,
                                            testTag = "quick_stock_button",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            DashboardWidgetId.ERP_WORKSPACES -> {
                                Card(
                                    onClick = onOpenErpHub,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("home_open_erp_hub_card")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.size(42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Filled.DashboardCustomize,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(strings.erpWorkspaces, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${state.resolvedErpConfig.industryProfile.displayName} • CRM, Finance+, BOM, HR, BI",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open ERP 2.0", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }

                            DashboardWidgetId.FINANCIAL_OVERVIEW -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.financialOverview,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = state.dateFilter.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    DateRangeFilterBar(
                                        activeFilter = state.dateFilter,
                                        onFilterSelected = onDateFilterChange
                                    )
                                    val finItems = listOf(
                                        Triple(strings.cashAndBank, m.cashAndBankBalance, Triple(Icons.Filled.AccountBalance, sem.info, "fin_card_cash_bank")),
                                        Triple(strings.netProfit, m.netProfit, Triple(Icons.Filled.AccountBalanceWallet, sem.success, "fin_card_net_profit")),
                                        Triple(strings.receivables, m.receivablesTotal, Triple(Icons.AutoMirrored.Filled.CallReceived, sem.info, "fin_card_receivables")),
                                        Triple(strings.payables, m.payablesTotal, Triple(Icons.AutoMirrored.Filled.CallMade, sem.warning, "fin_card_payables")),
                                        Triple(strings.stockValue, m.stockValue, Triple(Icons.Filled.Inventory2, finStockColor, "fin_card_stock_value")),
                                        Triple(strings.totalSales, m.totalSales, Triple(Icons.AutoMirrored.Filled.TrendingUp, finSalesColor, "fin_card_total_sales"))
                                    )
                                    val cols = if (wide) 3 else 2
                                    finItems.chunked(cols).forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            row.forEach { (label, amt, meta) ->
                                                val (icon, tint, tag) = meta
                                                val isPayable = tag == "fin_card_payables"
                                                val onTap: () -> Unit = when (tag) {
                                                    "fin_card_cash_bank" -> onOpenAccounts
                                                    "fin_card_net_profit" -> { { openFinReport(ReportType.PROFIT_AND_LOSS) } }
                                                    "fin_card_receivables" -> { { openFinReport(ReportType.RECEIVABLES) } }
                                                    "fin_card_payables" -> { { openFinReport(ReportType.PAYABLES) } }
                                                    "fin_card_stock_value" -> { { openFinReport(ReportType.STOCK_SUMMARY) } }
                                                    else -> { { openFinReport(ReportType.SALES_REGISTER) } }
                                                }
                                                FinancialOverviewCard(
                                                    title = label,
                                                    amount = amt,
                                                    currency = cur,
                                                    icon = icon,
                                                    accentColor = tint,
                                                    isLiabilityMetric = isPayable,
                                                    onClick = onTap,
                                                    testTag = tag,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (row.size < cols) {
                                                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                }
                            }

                            DashboardWidgetId.ALERTS_CARD -> {
                                if (effectiveLowStockCount > 0 || m.draftVoucherCount > 0) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (effectiveLowStockCount > 0) {
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = sem.warningContainer),
                                                border = BorderStroke(1.dp, sem.warning.copy(alpha = 0.4f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("home_low_stock_alert_card")
                                            ) {
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.padding(14.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = sem.onWarningContainer)
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                "Low-Stock Inventory Alert ($effectiveLowStockCount)",
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = sem.onWarningContainer
                                                            )
                                                            Text(
                                                                "Items at or below reorder threshold",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = sem.onWarningContainer.copy(alpha = 0.85f)
                                                            )
                                                        }
                                                    }
                                                    if (lowStockItems.isNotEmpty()) {
                                                        HorizontalDivider(color = sem.onWarningContainer.copy(alpha = 0.18f))
                                                        lowStockItems.take(4).forEach { (item, qty, reorder) ->
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                modifier = Modifier.fillMaxWidth()
                                                            ) {
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = item.name,
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = sem.onWarningContainer,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    Text(
                                                                        text = "SKU: ${item.sku} • Reorder Pt: ${Money.formatQty(reorder)} ${item.unit}",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = sem.onWarningContainer.copy(alpha = 0.8f),
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                                NexbookStatusPill(
                                                                    text = "${Money.formatQty(qty)} ${item.unit}",
                                                                    containerColor = sem.warning.copy(alpha = 0.22f),
                                                                    contentColor = sem.onWarningContainer
                                                                )
                                                            }
                                                        }
                                                        if (lowStockItems.size > 4) {
                                                            Text(
                                                                "+${lowStockItems.size - 4} more item(s) require restocking",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = sem.onWarningContainer.copy(alpha = 0.85f)
                                                            )
                                                        }
                                                    }
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        FilledTonalButton(
                                                            onClick = { onQuickVoucher(VoucherType.PURCHASE_INVOICE) },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 48.dp)
                                                                .testTag("low_stock_restock_button")
                                                        ) {
                                                            Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("Restock", maxLines = 1)
                                                        }
                                                        OutlinedButton(
                                                            onClick = onOpenInventory,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 48.dp)
                                                                .testTag("low_stock_view_inventory_button")
                                                        ) {
                                                            Text("View Inventory", maxLines = 1)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (m.draftVoucherCount > 0) {
                                            Card(
                                                onClick = onOpenVouchersTab,
                                                colors = CardDefaults.cardColors(containerColor = sem.infoContainer),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.padding(12.dp)
                                                ) {
                                                    Icon(Icons.Filled.EditNote, contentDescription = null, tint = sem.onInfoContainer)
                                                    Text(
                                                        "${m.draftVoucherCount} draft voucher(s) pending posting.",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = sem.onInfoContainer,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "View Drafts", tint = sem.onInfoContainer)
                                                }
                                            }
                                        }
                                    }
                                } else if (editLayoutMode) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Alerts appear automatically when stock runs low or drafts are pending.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }

                            DashboardWidgetId.FINANCIAL_CHART -> {
                                FinancialComparisonChart(metrics = m, currency = cur)
                            }

                            DashboardWidgetId.RECENT_ACTIVITY -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(strings.recentActivity, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        TextButton(
                                            onClick = onOpenVouchersTab,
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text(strings.viewAll) }
                                    }
                                    if (recentVouchers.isEmpty()) {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            border = BorderStroke(1.dp, sem.cardBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth().padding(24.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(strings.noTransactions, style = MaterialTheme.typography.titleSmall)
                                                Text("Tap Sales, Purchase, or POS Terminal to record your first entry.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    } else {
                                        recentVouchers.forEach { v ->
                                            VoucherSummaryRowCard(
                                                voucher = v,
                                                partyName = partiesMap[v.partyId]?.name ?: if (v.posTransaction) "Walk-in Customer" else "Internal / Account",
                                                currency = cur,
                                                onClick = { onOpenVoucher(v.id) }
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
    }
}

private fun widgetLabel(widget: DashboardWidgetId, strings: AppStrings): String = when (widget) {
    DashboardWidgetId.WELCOME_BANNER -> strings.widgetWelcome
    DashboardWidgetId.TODAY_OVERVIEW -> strings.widgetTodayOverview
    DashboardWidgetId.QUICK_ACTIONS -> strings.widgetQuickActions
    DashboardWidgetId.ERP_WORKSPACES -> strings.widgetErpWorkspaces
    DashboardWidgetId.FINANCIAL_OVERVIEW -> strings.widgetFinancialOverview
    DashboardWidgetId.ALERTS_CARD -> strings.widgetAlerts
    DashboardWidgetId.FINANCIAL_CHART -> strings.widgetChart
    DashboardWidgetId.RECENT_ACTIVITY -> strings.widgetRecentActivity
}

@Composable
private fun DashboardWidgetFrame(
    title: String,
    editMode: Boolean,
    isHidden: Boolean,
    isDragging: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    strings: AppStrings,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleVisibility: () -> Unit,
    dragModifier: Modifier,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!editMode) {
        Box(modifier = modifier.testTag(testTag)) {
            content()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(20.dp),
            tonalElevation = if (isDragging) 8.dp else 2.dp,
            shadowElevation = if (isDragging) 12.dp else 0.dp,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = if (isDragging) 2.dp else 1.dp,
                color = if (isDragging) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = modifier.testTag(testTag)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .then(dragModifier)
                    ) {
                        Icon(
                            Icons.Filled.DragIndicator,
                            contentDescription = "Reorder $title",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("${testTag}_move_up")
                    ) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = strings.moveUp)
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("${testTag}_move_down")
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = strings.moveDown)
                    }
                    IconButton(
                        onClick = onToggleVisibility,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("${testTag}_toggle_visibility")
                    ) {
                        Icon(
                            if (isHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (isHidden) strings.showWidget else strings.hideWidget,
                            tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (!isHidden) {
                    content()
                }
            }
        }
    }
}

@Composable
fun VoucherSummaryRowCard(
    voucher: Voucher,
    partyName: String,
    currency: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexbookColors.current
    val (statusBg, statusFg) = when (voucher.status) {
        VoucherStatus.POSTED -> sem.successContainer to sem.onSuccessContainer
        VoucherStatus.DRAFT -> sem.infoContainer to sem.onInfoContainer
        VoucherStatus.CANCELLED -> sem.warningContainer to sem.onWarningContainer
        VoucherStatus.REVERSED -> sem.errorContainer to sem.onErrorContainer
    }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth().testTag("voucher_card_${voucher.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(voucher.voucherNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Surface(color = statusBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            voucher.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (voucher.posTransaction) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                "POS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    "${voucher.voucherType.label} • $partyName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(voucher.dateIso, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FittedMoneyText(
                text = Money.format(Money.parse(voucher.totalAmount), currency),
                maxFontSize = 15.sp,
                minFontSize = 11.sp
            )
        }
    }
}
