package com.nexbook.business.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.CompanyLogoAvatar
import com.nexbook.business.ui.components.FittedMoneyText
import com.nexbook.business.ui.components.NexbookCompactBrandBadge
import com.nexbook.business.ui.components.NexbookStatusPill
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors
import com.nexbook.business.ui.theme.PureWhite
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DashboardAlertNotification(
    val id: String,
    val title: String,
    val body: String,
    val icon: ImageVector,
    val isWarning: Boolean,
    val actionLabel: String,
    val onAction: () -> Unit
)

@Composable
fun MaxbookTopAppBar(
    company: Company,
    accountHandle: String,
    roleLabel: String,
    syncState: SyncBannerState,
    unreadCount: Int,
    onSyncClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onMenuGridClick: () -> Unit,
    onSwitchBusinessClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = LocalNexbookColors.current
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val rotation = if (syncState.status == SyncStatus.SYNCING) {
        val transition = rememberInfiniteTransition(label = "top_sync_spin")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
            label = "top_sync_angle"
        )
        angle
    } else 0f

    val pulseAlpha = if (syncState.status == SyncStatus.SYNCING || syncState.status == SyncStatus.PENDING) {
        val transition = rememberInfiniteTransition(label = "top_sync_pulse")
        val a by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
            label = "top_sync_alpha"
        )
        a
    } else 1f

    val (syncIcon, syncColor, syncLabel) = when (syncState.status) {
        SyncStatus.SYNCED -> Triple(Icons.Filled.CloudDone, if (isDarkTheme) Color(0xFF4ADE80) else sem.success, "Synced")
        SyncStatus.SYNCING -> Triple(Icons.Filled.CloudSync, if (isDarkTheme) Color(0xFF60A5FA) else sem.info, "Syncing")
        SyncStatus.PENDING -> Triple(Icons.Filled.CloudQueue, if (isDarkTheme) Color(0xFFFBBF24) else sem.warning, "${syncState.pendingCount}")
        SyncStatus.OFFLINE -> Triple(Icons.Filled.CloudOff, if (isDarkTheme) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant, "Offline")
        SyncStatus.ERROR -> Triple(Icons.Filled.CloudOff, if (isDarkTheme) Color(0xFFFF6B76) else sem.error, "Retry")
    }

    val barBackground = if (isDarkTheme) {
        Color(0xFF14070A).copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    }
    val titleColor = if (isDarkTheme) PureWhite else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (isDarkTheme) PureWhite.copy(alpha = 0.80f) else MaterialTheme.colorScheme.onSurfaceVariant
    val pillBg = if (isDarkTheme) PureWhite.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val pillBorder = if (isDarkTheme) PureWhite.copy(alpha = 0.14f) else sem.cardBorder
    val dividerColor = if (isDarkTheme) PureWhite.copy(alpha = 0.10f) else MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = barBackground,
        modifier = modifier
            .fillMaxWidth()
            .testTag("maxbook_top_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                // Left: Brand + App Name + Active Business Switcher
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            onClickLabel = "Switch active business",
                            onClick = onSwitchBusinessClick
                        )
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("top_bar_switch_business_button")
                ) {
                    NexbookCompactBrandBadge(size = 28.dp)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = "MAXBOOK",
                            style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.4.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = company.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = subTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Switch business (${company.name})",
                                tint = subTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Right: Compact Cloud Sync Chip + Notification Bell + Hub Grid
                Surface(
                    onClick = onSyncClick,
                    color = pillBg,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, syncColor.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 34.dp)
                        .testTag("sync_status_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(syncColor.copy(alpha = pulseAlpha))
                        )
                        Icon(
                            imageVector = syncIcon,
                            contentDescription = "Cloud sync: $syncLabel",
                            tint = syncColor,
                            modifier = Modifier
                                .size(15.dp)
                                .graphicsLayer { rotationZ = rotation }
                        )
                        Text(
                            text = syncLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = titleColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(
                                    containerColor = sem.heroAccent,
                                    contentColor = PureWhite,
                                    modifier = Modifier.testTag("home_notifications_badge")
                                ) {
                                    Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Notifications ($unreadCount unread)",
                            tint = titleColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onMenuGridClick,
                    modifier = Modifier.testTag("home_hub_grid_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = "Business Hub Menu",
                        tint = titleColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.8.dp, color = dividerColor)
        }
    }
}

@Composable
fun MaxbookWelcomeBanner(
    company: Company,
    userName: String,
    userRole: UserRole,
    planName: String,
    onSwitchCompany: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexbookColors.current
    val appStrings = com.nexbook.business.ui.i18n.LocalAppStrings.current
    val greeting = remember(appStrings) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> appStrings.goodMorning
            hour < 17 -> appStrings.goodAfternoon
            else -> appStrings.goodEvening
        }
    }
    val currentDateFormatted = remember {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date())
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, sem.glassBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("business_welcome_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(sem.heroStart, sem.heroMid, sem.heroEnd)
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.16f),
                        radius = size.maxDimension * 0.45f
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.88f, size.height * 0.16f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF525D).copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.92f),
                        radius = size.maxDimension * 0.38f
                    ),
                    radius = size.maxDimension * 0.38f,
                    center = Offset(size.width * 0.14f, size.height * 0.92f)
                )
                val trendPath = Path().apply {
                    moveTo(0f, size.height * 0.78f)
                    cubicTo(
                        size.width * 0.28f, size.height * 0.62f,
                        size.width * 0.52f, size.height * 0.88f,
                        size.width * 0.78f, size.height * 0.54f
                    )
                    lineTo(size.width, size.height * 0.38f)
                }
                drawPath(
                    path = trendPath,
                    color = Color.White.copy(alpha = 0.10f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                val barX = size.width * 0.78f
                val heights = listOf(0.18f, 0.28f, 0.22f, 0.36f)
                heights.forEachIndexed { idx, frac ->
                    val x = barX + idx * 14.dp.toPx()
                    val h = size.height * frac
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(x, size.height * 0.92f),
                        end = Offset(x, size.height * 0.92f - h),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = sem.glassSurface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, sem.glassBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            NexbookCompactBrandBadge(size = 16.dp)
                            Text(
                                text = "MAXBOOK • ${planName.uppercase()} PLAN",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        onClick = onSwitchCompany,
                        color = sem.glassSurface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, sem.glassBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("switch_company_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Filled.SwapHoriz,
                                contentDescription = "Switch Business Book",
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = appStrings.switchBook,
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = PureWhite.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, sem.glassBorder),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(3.dp)) {
                            CompanyLogoAvatar(
                                companyName = company.name.ifBlank { "A A Trading" },
                                logoBase64 = company.logoBase64,
                                size = 50.dp
                            )
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "$greeting, ${userName.ifBlank { "Business Owner" }}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${userRole.label} • ${company.businessType.ifBlank { "Business ERP" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Book: ${company.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = sem.glassSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, sem.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        BannerMetaColumn(
                            label = "FINANCIAL YEAR",
                            value = "${company.fyStartDate.take(10)}\n${company.fyEndDate.take(10)}",
                            modifier = Modifier.weight(1.25f)
                        )
                        VerticalDivider(
                            color = PureWhite.copy(alpha = 0.22f),
                            modifier = Modifier.height(34.dp)
                        )
                        BannerMetaColumn(
                            label = "TODAY",
                            value = currentDateFormatted,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = PureWhite.copy(alpha = 0.22f),
                            modifier = Modifier.height(28.dp)
                        )
                        BannerMetaColumn(
                            label = "CURRENCY",
                            value = company.currencyCode,
                            modifier = Modifier.weight(0.65f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerMetaColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = PureWhite.copy(alpha = 0.70f),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TodaySummaryCard(
    title: String,
    amountFormatted: String,
    transactionCount: Int,
    summaryText: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexbookColors.current
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.testTag(testTag)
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
                Surface(
                    color = accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    color = accentColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "$transactionCount tx",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            FittedMoneyText(
                text = amountFormatted,
                color = MaterialTheme.colorScheme.onSurface,
                maxFontSize = 17.sp,
                minFontSize = 11.sp
            )
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun QuickActionTwoColCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    locked: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexbookColors.current
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .heightIn(min = 68.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (locked) Icons.Filled.Lock else icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun FinancialOverviewCard(
    title: String,
    amount: BigDecimal,
    currency: String,
    icon: ImageVector,
    accentColor: Color,
    isLiabilityMetric: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexbookColors.current
    val isNegative = amount < BigDecimal.ZERO
    val (indicatorText, indicatorBg, indicatorFg) = when {
        isLiabilityMetric && amount > BigDecimal.ZERO -> Triple("Due Out", sem.warningContainer, sem.onWarningContainer)
        isLiabilityMetric -> Triple("Clear", sem.successContainer, sem.onSuccessContainer)
        isNegative -> Triple("Deficit", sem.errorContainer, sem.onErrorContainer)
        amount > BigDecimal.ZERO -> Triple("Positive", sem.successContainer, sem.onSuccessContainer)
        else -> Triple("Balanced", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.testTag(testTag)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.13f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        color = indicatorBg,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = indicatorText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = indicatorFg,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FittedMoneyText(
                    text = Money.format(amount, currency),
                    color = if (isNegative) sem.error else MaterialTheme.colorScheme.onSurface,
                    maxFontSize = 16.sp,
                    minFontSize = 10.5.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsModalSheet(
    notifications: List<DashboardAlertNotification>,
    onDismiss: () -> Unit,
    onMarkAllRead: () -> Unit,
    supportNotifications: List<SupportNotification> = emptyList(),
    onOpenSupportTicket: (String) -> Unit = {},
    onMarkSupportNotificationRead: (String) -> Unit = {},
    onOpenSupportCenter: () -> Unit = {}
) {
    val sem = LocalNexbookColors.current
    val timeFmt = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.US) }
    val hasAny = notifications.isNotEmpty() || supportNotifications.isNotEmpty()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("notifications_modal_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Notifications & Alerts", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (hasAny) {
                    TextButton(
                        onClick = {
                            onMarkAllRead()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("notifications_mark_all_read_button")
                    ) {
                        Text("Mark All Read")
                    }
                }
            }

            if (!hasAny) {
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
                        Text("All caught up!", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "No unread support messages, inventory alerts, or sync notices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                if (supportNotifications.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Support & Live Chat (${supportNotifications.count { !it.read }} unread)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = {
                                onDismiss()
                                onOpenSupportCenter()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("notifications_open_support_button")
                        ) {
                            Text("All Tickets")
                        }
                    }

                    supportNotifications.take(15).forEach { sn ->
                        val (statusBg, statusFg) = supportStatusColors(sn.ticketStatus, sem)
                        Card(
                            onClick = {
                                if (!sn.read) onMarkSupportNotificationRead(sn.id)
                                onDismiss()
                                onOpenSupportTicket(sn.ticketId)
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (!sn.read) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (!sn.read) 1.4.dp else 1.dp,
                                color = if (!sn.read) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else sem.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_notif_card_${sn.id}")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (!sn.read) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    NexbookStatusPill(
                                        text = sn.ticketNumber,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    NexbookStatusPill(
                                        text = sn.ticketStatus.label,
                                        containerColor = statusBg,
                                        contentColor = statusFg
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = timeFmt.format(Date(sn.createdAtEpochMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${sn.eventType.label}: ${sn.subject}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (!sn.read) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (sn.messagePreview.isNotBlank()) {
                                    Text(
                                        text = sn.messagePreview,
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

                if (notifications.isNotEmpty()) {
                    Text(
                        "Business & Sync Alerts",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    notifications.forEach { n ->
                        Card(
                            onClick = {
                                onDismiss()
                                n.onAction()
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (n.isWarning) sem.warningContainer else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, sem.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    n.icon,
                                    contentDescription = null,
                                    tint = if (n.isWarning) sem.onWarningContainer else MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(n.body, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(n.actionLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            if (supportNotifications.isEmpty()) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenSupportCenter()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("notifications_support_center_cta")
                ) {
                    Icon(Icons.Filled.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Support & Complaints")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

internal fun supportStatusColors(status: TicketStatus, sem: com.nexbook.business.ui.theme.NexbookSemanticColors): Pair<Color, Color> =
    when (status) {
        TicketStatus.OPEN -> sem.infoContainer to sem.onInfoContainer
        TicketStatus.IN_PROGRESS -> sem.warningContainer to sem.onWarningContainer
        TicketStatus.AWAITING_RESPONSE -> Color(0xFFFEE2E2) to Color(0xFF991B1B)
        TicketStatus.RESOLVED -> sem.successContainer to sem.onSuccessContainer
        TicketStatus.CLOSED -> Color(0xFFE2E8F0) to Color(0xFF334155)
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsAllSheet(
    state: NexbookUiState,
    onQuickVoucher: (VoucherType) -> Unit,
    onOpenPosTerminal: () -> Unit,
    onOpenPosRegisters: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenParties: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenReports: () -> Unit,
    onPermissionOrPlanBlocked: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sem = LocalNexbookColors.current
    val canVoucher = RolePermissions.hasPermission(state.currentUserRole, Permission.CREATE_VOUCHER)
    val canPos = RolePermissions.hasPermission(state.currentUserRole, Permission.USE_POS) && state.activePlan.posEnabled
    val canRegisters = RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_REGISTERS) && state.activePlan.posEnabled
    val canReports = RolePermissions.hasPermission(state.currentUserRole, Permission.VIEW_REPORTS)

    data class ShortcutSpec(
        val label: String,
        val subtitle: String,
        val icon: ImageVector,
        val tint: Color,
        val locked: Boolean,
        val onTap: () -> Unit
    )

    val shortcuts = listOf(
        ShortcutSpec("Sales Invoice", "Bill customer", Icons.AutoMirrored.Filled.ReceiptLong, MaterialTheme.colorScheme.primary, !canVoucher) {
            if (canVoucher) onQuickVoucher(VoucherType.SALES_INVOICE) else onPermissionOrPlanBlocked("Your role (${state.currentUserRole.label}) cannot create vouchers.")
        },
        ShortcutSpec("Purchase Bill", "Record vendor", Icons.Filled.ShoppingCart, MaterialTheme.colorScheme.secondary, !canVoucher) {
            if (canVoucher) onQuickVoucher(VoucherType.PURCHASE_INVOICE) else onPermissionOrPlanBlocked("Your role (${state.currentUserRole.label}) cannot create vouchers.")
        },
        ShortcutSpec("Quotation", "Estimate order", Icons.Filled.RequestQuote, sem.info, !canVoucher) {
            if (canVoucher) onQuickVoucher(VoucherType.QUOTATION) else onPermissionOrPlanBlocked("Your role (${state.currentUserRole.label}) cannot create vouchers.")
        },
        ShortcutSpec("Sales Return", "Credit note", Icons.AutoMirrored.Filled.AssignmentReturn, sem.error, !canVoucher) {
            if (canVoucher) onQuickVoucher(VoucherType.SALES_RETURN) else onPermissionOrPlanBlocked("Your role (${state.currentUserRole.label}) cannot create vouchers.")
        },
        ShortcutSpec("Purchase Return", "Debit note", Icons.AutoMirrored.Filled.Undo, sem.warning, !canVoucher) {
            if (canVoucher) onQuickVoucher(VoucherType.PURCHASE_RETURN) else onPermissionOrPlanBlocked("Your role (${state.currentUserRole.label}) cannot create vouchers.")
        },
        ShortcutSpec("Journal Entry", "Manual Dr/Cr", Icons.Filled.Book, MaterialTheme.colorScheme.tertiary, !canVoucher) {
            if (canVoucher) onQuickVoucher(VoucherType.JOURNAL) else onPermissionOrPlanBlocked("Your role (${state.currentUserRole.label}) cannot create vouchers.")
        },
        ShortcutSpec("Cash Transfer", "Contra cash", Icons.Filled.SwapHoriz, sem.success, !canVoucher) {
            if (canVoucher) onQuickVoucher(VoucherType.CASH_TRANSFER) else onPermissionOrPlanBlocked("Your role (${state.currentUserRole.label}) cannot create vouchers.")
        },
        ShortcutSpec("Bank Transfer", "Contra bank", Icons.Filled.AccountBalance, sem.info, !canVoucher) {
            if (canVoucher) onQuickVoucher(VoucherType.BANK_TRANSFER) else onPermissionOrPlanBlocked("Your role (${state.currentUserRole.label}) cannot create vouchers.")
        },
        ShortcutSpec("POS Terminal", if (state.activePlan.posEnabled) "Fast checkout" else "Pro / Max Plan", Icons.Filled.PointOfSale, MaterialTheme.colorScheme.primary, !canPos) {
            if (!state.activePlan.posEnabled) onPermissionOrPlanBlocked("POS Terminal requires Pro or Max plan. Ask MAXBOOK Admin to upgrade.")
            else if (!RolePermissions.hasPermission(state.currentUserRole, Permission.USE_POS)) onPermissionOrPlanBlocked("Your role (${state.currentUserRole.label}) cannot access POS.")
            else onOpenPosTerminal()
        },
        ShortcutSpec("POS Registers", "Shifts & float", Icons.Filled.Storefront, MaterialTheme.colorScheme.secondary, !canRegisters) {
            if (!state.activePlan.posEnabled) onPermissionOrPlanBlocked("POS Registers require Pro or Max plan. Ask MAXBOOK Admin to upgrade.")
            else if (!RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_REGISTERS)) onPermissionOrPlanBlocked("Your role (${state.currentUserRole.label}) cannot manage POS registers.")
            else onOpenPosRegisters()
        },
        ShortcutSpec("Stock & Items", "Warehouses", Icons.Filled.Inventory2, MaterialTheme.colorScheme.tertiary, false) {
            onOpenInventory()
        },
        ShortcutSpec("Parties & CRM", "Customers & Vendors", Icons.Filled.Groups, sem.info, false) {
            onOpenParties()
        },
        ShortcutSpec("Chart of Accounts", "Balances & Ledgers", Icons.Filled.AccountBalanceWallet, sem.success, false) {
            onOpenAccounts()
        },
        ShortcutSpec("All 21 Reports", "Statements & PDF", Icons.Filled.Assessment, sem.warning, !canReports) {
            if (canReports) onOpenReports() else onPermissionOrPlanBlocked("Your role cannot view financial reports.")
        }
    )

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("All Quick Actions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.SemiBold)
                }
            }
            shortcuts.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { s ->
                        QuickActionTwoColCard(
                            title = s.label,
                            subtitle = s.subtitle,
                            icon = s.icon,
                            accentColor = s.tint,
                            locked = s.locked,
                            onClick = {
                                onDismiss()
                                s.onTap()
                            },
                            testTag = "all_action_${s.label.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
