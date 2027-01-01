package com.nexbook.admin.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nexbook.admin.R
import com.nexbook.admin.domain.AdminDashboardWidgetId
import com.nexbook.admin.domain.AdminMoney
import com.nexbook.admin.domain.SubscriptionPlanTier
import com.nexbook.admin.ui.i18n.AdminStrings
import com.nexbook.admin.ui.i18n.LocalAdminStrings
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.theme.LocalAdminColors
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminOverviewScreen(
    state: AdminUiState,
    onCreateBusinessUser: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenBilling: () -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onUpdateDashboardLayout: (List<AdminDashboardWidgetId>, Set<AdminDashboardWidgetId>) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val sem = LocalAdminColors.current
    val strings = LocalAdminStrings.current
    val haptics = LocalHapticFeedback.current
    val pkrFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val dateFmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }

    val totalUsersCount = state.businessUsers.size.coerceAtLeast(1)
    val displayPlans = state.plans

    var editLayoutMode by remember { mutableStateOf(false) }
    var draggingWidget by remember { mutableStateOf<AdminDashboardWidgetId?>(null) }
    var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }

    val persistedOrder = remember(state.preferences.dashboardWidgetOrderCsv) {
        AdminDashboardWidgetId.parseOrder(state.preferences.dashboardWidgetOrderCsv)
    }
    val persistedHidden = remember(state.preferences.hiddenDashboardWidgetsCsv) {
        AdminDashboardWidgetId.parseHidden(state.preferences.hiddenDashboardWidgetsCsv)
    }
    var widgetOrder by remember(persistedOrder) { mutableStateOf(persistedOrder) }
    var hiddenWidgets by remember(persistedHidden) { mutableStateOf(persistedHidden) }

    val displayedWidgets = remember(widgetOrder, hiddenWidgets, editLayoutMode) {
        if (editLayoutMode) widgetOrder else widgetOrder.filterNot { it in hiddenWidgets }
    }

    fun moveWidget(from: Int, to: Int) {
        val next = AdminDashboardWidgetId.moveItem(widgetOrder, from, to)
        if (next != widgetOrder) {
            widgetOrder = next
            onUpdateDashboardLayout(next, hiddenWidgets)
        }
    }

    fun toggleWidgetVisibility(id: AdminDashboardWidgetId) {
        val nextHidden = if (id in hiddenWidgets) hiddenWidgets - id else hiddenWidgets + id
        hiddenWidgets = nextHidden
        onUpdateDashboardLayout(widgetOrder, nextHidden)
    }

    fun resetDashboardLayout() {
        widgetOrder = AdminDashboardWidgetId.DEFAULT_ORDER
        hiddenWidgets = emptySet()
        onUpdateDashboardLayout(widgetOrder, hiddenWidgets)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_overview_list")
    ) {
        item(key = "admin_dashboard_toolbar") {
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
                                    .testTag("admin_dashboard_reset_layout_button")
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
                                .testTag("admin_dashboard_customize_button")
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
        ) { _, widget ->
            val actualIndex = widgetOrder.indexOf(widget)
            val isHidden = widget in hiddenWidgets
            val isDragging = draggingWidget == widget

            val cardModifier = Modifier
                .fillMaxWidth()
                .animateItem()
                .zIndex(if (isDragging) 1f else 0f)
                .alpha(if (isHidden) 0.45f else 1f)

            AdminWidgetFrame(
                title = adminWidgetLabel(widget, strings),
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
                testTag = "admin_widget_${widget.name.lowercase()}",
                modifier = cardModifier
            ) {
                when (widget) {
                    AdminDashboardWidgetId.HERO_COMMAND -> {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(sem.heroStart, sem.heroEnd)))
                                    .padding(18.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.maxbook_icon_mark),
                                            contentDescription = strings.consoleTitle,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.consoleTitle,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = state.adminEmail.ifBlank { "Platform Administrator" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFE5D4D7),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = onCreateBusinessUser,
                                            colors = ButtonDefaults.buttonColors(containerColor = sem.crimsonAccent, contentColor = Color.White),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("overview_create_user_button")
                                        ) {
                                            Icon(Icons.Filled.PersonAdd, contentDescription = strings.provisionUser, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(strings.provisionUser, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = onOpenPlans,
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("overview_edit_plans_button")
                                        ) {
                                            Icon(Icons.Filled.Layers, contentDescription = strings.designPlans, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(strings.designPlans, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = onOpenBilling,
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("overview_open_billing_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = strings.billingPdf, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.billingPdf, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = onOpenReports,
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("overview_open_reports_button")
                                        ) {
                                            Icon(Icons.Filled.Assessment, contentDescription = strings.reportsExcel, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.reportsExcel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminDashboardWidgetId.KPI_METRICS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                KpiMetricCard(
                                    title = strings.businessTenants,
                                    value = state.businessUsers.size.toString(),
                                    subtitle = "${state.activeUsersCount} active • ${state.suspendedUsersCount} paused",
                                    icon = Icons.Filled.Business,
                                    accent = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMetricCard(
                                    title = strings.monthlyMrr,
                                    value = "PKR ${pkrFormat.format(state.estimatedMonthlyPkr)}",
                                    subtitle = "${state.plans.count { it.active }} active plan(s)",
                                    icon = Icons.Filled.Payments,
                                    accent = sem.success,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                KpiMetricCard(
                                    title = strings.totalInvoiced,
                                    value = AdminMoney.format(state.totalInvoiced),
                                    subtitle = "${state.invoices.size} billing doc(s)",
                                    icon = Icons.Filled.Description,
                                    accent = sem.info,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMetricCard(
                                    title = strings.collectedCash,
                                    value = AdminMoney.format(state.totalCollected),
                                    subtitle = "${state.payments.size} receipt/payment(s)",
                                    icon = Icons.Filled.AccountBalanceWallet,
                                    accent = sem.success,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    AdminDashboardWidgetId.SUPPORT_CARD -> {
                        Card(
                            onClick = onOpenSupport,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, sem.cardBorder),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("overview_open_support_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.SupportAgent, contentDescription = strings.supportTickets, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.supportTickets, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${state.openSupportTicketsCount} active ticket(s) • ${state.unreadSupportNotificationsCount} unread alert(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (state.unreadSupportNotificationsCount > 0) {
                                    Badge(containerColor = sem.crimsonAccent, contentColor = Color.White) {
                                        Text(state.unreadSupportNotificationsCount.toString())
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    AdminDashboardWidgetId.PLAN_DISTRIBUTION -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, sem.cardBorder),
                            shape = MaterialTheme.shapes.medium,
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
                                    Text(
                                        text = strings.planDistribution,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = onOpenUsers,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("overview_view_all_users_button")
                                    ) {
                                        Text(strings.manageAll)
                                    }
                                }

                                if (displayPlans.isEmpty()) {
                                    val liteCount = state.businessUsers.count { it.planId == SubscriptionPlanTier.LITE.id }
                                    val proCount = state.businessUsers.count { it.planId == SubscriptionPlanTier.PRO.id }
                                    val maxCount = state.businessUsers.count { it.planId == SubscriptionPlanTier.MAX.id }
                                    PlanBarRow("Lite", liteCount, totalUsersCount, sem.liteColor)
                                    PlanBarRow("Pro", proCount, totalUsersCount, sem.proColor)
                                    PlanBarRow("Max", maxCount, totalUsersCount, sem.maxColor)
                                } else {
                                    displayPlans.forEach { plan ->
                                        val count = state.businessUsers.count { it.planId.equals(plan.id, ignoreCase = true) }
                                        val color = when (plan.id) {
                                            SubscriptionPlanTier.LITE.id -> sem.liteColor
                                            SubscriptionPlanTier.PRO.id -> sem.proColor
                                            SubscriptionPlanTier.MAX.id -> sem.maxColor
                                            else -> MaterialTheme.colorScheme.tertiary
                                        }
                                        PlanBarRow("${plan.name} (${plan.effectivePriceLabel})", count, totalUsersCount, color)
                                    }
                                }
                            }
                        }
                    }

                    AdminDashboardWidgetId.RECENT_ACTIVITY -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = strings.recentActivity,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (state.auditLogs.isEmpty()) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, sem.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp)
                                    ) {
                                        Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("No console activity recorded yet.", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            "Provision a Business user, design custom plans, or issue your first subscription invoice.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                state.auditLogs.take(12).forEach { log ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, sem.cardBorder),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                    Icons.AutoMirrored.Filled.EventNote,
                                                        contentDescription = log.action,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                                                Text(
                                                    "${log.actorEmail} • ${dateFmt.format(Date(log.createdAtEpochMs))}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
}

private fun adminWidgetLabel(widget: AdminDashboardWidgetId, strings: AdminStrings): String = when (widget) {
    AdminDashboardWidgetId.HERO_COMMAND -> strings.widgetHero
    AdminDashboardWidgetId.KPI_METRICS -> strings.widgetKpis
    AdminDashboardWidgetId.SUPPORT_CARD -> strings.widgetSupport
    AdminDashboardWidgetId.PLAN_DISTRIBUTION -> strings.widgetPlans
    AdminDashboardWidgetId.RECENT_ACTIVITY -> strings.widgetActivity
}

@Composable
private fun AdminWidgetFrame(
    title: String,
    editMode: Boolean,
    isHidden: Boolean,
    isDragging: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    strings: AdminStrings,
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
private fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val sem = LocalAdminColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PlanBarRow(label: String, count: Int, total: Int, color: Color) {
    val fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            Text("$count account(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = color,
            trackColor = color.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}
