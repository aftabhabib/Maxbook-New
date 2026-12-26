package com.nexbook.business.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.theme.JetBrainsMonoFamily
import com.nexbook.business.ui.theme.LocalNexbookColors
import com.nexbook.business.ui.theme.PureWhite
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

@Composable
fun NexbookCompactBrandBadge(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Image(
        painter = painterResource(R.drawable.maxbook_icon_mark),
        contentDescription = "MAXBOOK Logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun NexbookFullBrandLogo(
    modifier: Modifier = Modifier,
    height: Dp = 96.dp
) {
    Image(
        painter = painterResource(R.drawable.splash_screen),
        contentDescription = "MAXBOOK Brand Logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.height(height)
    )
}

@Composable
fun CompanyLogoAvatar(
    companyName: String,
    logoBase64: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val bmp: ImageBitmap? = remember(logoBase64) {
        if (logoBase64.isBlank()) null
        else runCatching {
            val bytes = Base64.decode(logoBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = "$companyName logo",
            contentScale = ContentScale.Fit,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        val initials = companyName.trim().split(Regex("\\s+")).take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "MB" }
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun SyncStatusChip(
    syncState: SyncBannerState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexbookColors.current
    val (bg, fg, icon, label) = when (syncState.status) {
        SyncStatus.SYNCED -> listOf(
            sem.successContainer,
            sem.onSuccessContainer,
            Icons.Filled.CloudDone,
            "Synced"
        )
        SyncStatus.SYNCING -> listOf(
            sem.infoContainer,
            sem.onInfoContainer,
            Icons.Filled.CloudSync,
            "Syncing"
        )
        SyncStatus.PENDING -> listOf(
            sem.warningContainer,
            sem.onWarningContainer,
            Icons.Filled.CloudQueue,
            "Pending (${syncState.pendingCount})"
        )
        SyncStatus.OFFLINE -> listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Filled.CloudOff,
            "Offline"
        )
        SyncStatus.ERROR -> listOf(
            sem.errorContainer,
            sem.onErrorContainer,
            Icons.Filled.CloudOff,
            "Retry (${syncState.pendingCount})"
        )
    }
    val rotation = if (syncState.status == SyncStatus.SYNCING) {
        val transition = rememberInfiniteTransition(label = "sync_chip_spin")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
            label = "sync_chip_angle"
        )
        angle
    } else 0f
    Surface(
        onClick = onClick,
        color = bg as Color,
        contentColor = fg as Color,
        shape = RoundedCornerShape(50),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 34.dp)
            .testTag("sync_status_chip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                icon as ImageVector,
                contentDescription = label as String,
                modifier = Modifier
                    .size(15.dp)
                    .graphicsLayer { rotationZ = rotation }
            )
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun NexbookTabHeader(
    title: String,
    subtitle: String,
    syncState: SyncBannerState? = null,
    onSyncClick: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            NexbookCompactBrandBadge(size = 34.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (syncState != null && onSyncClick != null) {
                SyncStatusChip(syncState = syncState, onClick = onSyncClick)
            }
            trailingAction?.invoke()
        }
    }
}

@Composable
fun FittedMoneyText(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    maxFontSize: TextUnit = 16.sp,
    minFontSize: TextUnit = 10.5.sp,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    val targetSize = remember(text, maxFontSize, minFontSize) {
        when {
            text.length <= 12 -> maxFontSize
            text.length <= 16 -> (maxFontSize.value - 1.5f).coerceAtLeast(minFontSize.value).sp
            text.length <= 20 -> (maxFontSize.value - 3f).coerceAtLeast(minFontSize.value).sp
            else -> minFontSize
        }
    }
    Text(
        text = text,
        color = color,
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = targetSize,
        lineHeight = (targetSize.value + 4f).sp,
        textAlign = textAlign,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
        modifier = modifier
    )
}

@Composable
fun MetricSummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    subtitle: String = "",
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexbookColors.current
    Card(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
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
                modifier = Modifier.padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.13f))
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                FittedMoneyText(text = value, color = MaterialTheme.colorScheme.onSurface)
                if (subtitle.isNotBlank()) {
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
}

@Composable
fun FinancialComparisonChart(
    metrics: DashboardMetrics,
    currency: String,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexbookColors.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val pairs = remember(metrics) {
        listOf(
            Triple("Sales vs Purch", metrics.totalSales.toFloat().coerceAtLeast(0f), metrics.totalPurchases.toFloat().coerceAtLeast(0f)),
            Triple("Inc vs Exp", metrics.totalIncome.toFloat().coerceAtLeast(0f), metrics.totalExpenses.toFloat().coerceAtLeast(0f)),
            Triple("AR vs AP", metrics.receivablesTotal.toFloat().coerceAtLeast(0f), metrics.payablesTotal.toFloat().coerceAtLeast(0f))
        )
    }
    val maxVal = remember(pairs) {
        max(1f, pairs.maxOf { max(it.second, it.third) })
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Financial Comparison", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot("Inflow / Asset", sem.chartIncome)
                    LegendDot("Outflow / Liab", sem.chartExpense)
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                val w = size.width
                val h = size.height
                val bottomPad = 6f
                val chartH = h - bottomPad

                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = chartH * (1f - frac)
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
                }
                drawLine(gridColor, Offset(0f, chartH), Offset(w, chartH), strokeWidth = 2f)

                val groupW = w / pairs.size
                val barW = (groupW * 0.24f).coerceAtMost(42f)
                val gap = 10f

                pairs.forEachIndexed { idx, (_, a, b) ->
                    val centerX = groupW * idx + groupW / 2f
                    val hA = (a / maxVal) * (chartH * 0.9f)
                    val hB = (b / maxVal) * (chartH * 0.9f)

                    if (hA > 1f) {
                        drawRoundRect(
                            color = if (idx == 2) primaryColor else sem.chartIncome,
                            topLeft = Offset(centerX - barW - gap / 2f, chartH - hA),
                            size = Size(barW, hA),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                    if (hB > 1f) {
                        drawRoundRect(
                            color = if (idx == 2) secondaryColor else sem.chartExpense,
                            topLeft = Offset(centerX + gap / 2f, chartH - hB),
                            size = Size(barW, hB),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceAround,
                modifier = Modifier.fillMaxWidth()
            ) {
                pairs.forEach { (label, a, b) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${Money.format(BigDecimal.valueOf(a.toDouble()), currency)} / ${Money.format(BigDecimal.valueOf(b.toDouble()), currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeFilterBar(
    activeFilter: DateRangeFilter,
    onFilterSelected: (DateRangeFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = remember { buildDatePresets() }
    val scroll = rememberScrollState()
    var showCustomPicker by remember { mutableStateOf(false) }
    val isCustomActive = remember(activeFilter, presets) {
        presets.none { it.label == activeFilter.label }
    }

    if (showCustomPicker) {
        val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
        val initStart = remember(activeFilter.startDateIso) {
            runCatching { fmt.parse(activeFilter.startDateIso)?.time }.getOrNull()
        }
        val initEnd = remember(activeFilter.endDateIso) {
            runCatching { fmt.parse(activeFilter.endDateIso)?.time }.getOrNull()
        }
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = if (isCustomActive) initStart else null,
            initialSelectedEndDateMillis = if (isCustomActive) initEnd else null
        )
        DatePickerDialog(
            onDismissRequest = { showCustomPicker = false },
            confirmButton = {
                TextButton(
                    enabled = rangeState.selectedStartDateMillis != null,
                    onClick = {
                        val sMs = rangeState.selectedStartDateMillis ?: return@TextButton
                        val eMs = rangeState.selectedEndDateMillis ?: sMs
                        val startIso = fmt.format(Date(minOf(sMs, eMs)))
                        val endIso = fmt.format(Date(maxOf(sMs, eMs)))
                        val label = if (startIso == endIso) startIso else "$startIso → $endIso"
                        onFilterSelected(DateRangeFilter(label = label, startDateIso = startIso, endDateIso = endIso))
                        showCustomPicker = false
                    },
                    modifier = Modifier.testTag("date_filter_custom_apply")
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomPicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                title = {
                    Text(
                        "Select Custom Date Range",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                },
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
    ) {
        presets.forEach { preset ->
            val selected = activeFilter.label == preset.label
            FilterChip(
                selected = selected,
                onClick = { onFilterSelected(preset) },
                label = {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 40.dp)
            )
        }
        FilterChip(
            selected = isCustomActive,
            onClick = { showCustomPicker = true },
            leadingIcon = {
                Icon(
                    Icons.Filled.DateRange,
                    contentDescription = "Custom date range",
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                Text(
                    text = if (isCustomActive) activeFilter.label else "Custom Range",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 40.dp)
                .testTag("date_filter_custom_chip")
        )
    }
}

private fun buildDatePresets(): List<DateRangeFilter> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val now = Calendar.getInstance()
    val today = fmt.format(now.time)

    val monthStartCal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
    val monthStart = fmt.format(monthStartCal.time)

    val fyCal = Calendar.getInstance()
    val fyYear = if (fyCal.get(Calendar.MONTH) >= Calendar.JULY) fyCal.get(Calendar.YEAR) else fyCal.get(Calendar.YEAR) - 1
    val fyStart = "$fyYear-07-01"
    val fyEnd = "${fyYear + 1}-06-30"

    return listOf(
        DateRangeFilter("All Time", "2000-01-01", "2099-12-31"),
        DateRangeFilter("This Month", monthStart, today),
        DateRangeFilter("Today", today, today),
        DateRangeFilter("FY $fyYear-${(fyYear + 1).toString().takeLast(2)}", fyStart, fyEnd)
    )
}

@Composable
fun AppLockOverlay(
    biometricEnabled: Boolean,
    onVerifyPin: suspend (String) -> Boolean,
    onRequestBiometric: () -> Unit,
    onUnlocked: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    val sem = LocalNexbookColors.current

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) {
            onRequestBiometric()
        }
    }

    LaunchedEffect(pin) {
        if (pin.length in 4..8 && errorMsg.isNotBlank()) {
            errorMsg = ""
        }
    }

    var triggerVerify by remember { mutableStateOf(0) }
    LaunchedEffect(triggerVerify) {
        if (triggerVerify > 0) {
            checking = true
            val ok = onVerifyPin(pin)
            checking = false
            if (ok) {
                onUnlocked()
            } else {
                errorMsg = "Incorrect PIN. Please try again."
                pin = ""
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(sem.heroStart, sem.heroEnd))
            )
            .padding(24.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                NexbookCompactBrandBadge(size = 54.dp)
                Text("MAXBOOK Locked", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Enter your 4–8 digit security PIN or authenticate with biometrics to open your business books.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all { ch -> ch.isDigit() }) pin = it },
                    label = { Text("Security PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = errorMsg.isNotBlank(),
                    supportingText = if (errorMsg.isNotBlank()) ({ Text(errorMsg) }) else null,
                    modifier = Modifier.fillMaxWidth().testTag("app_lock_pin_input")
                )
                Button(
                    onClick = { if (pin.length >= 4 && !checking) triggerVerify++ },
                    enabled = pin.length >= 4 && !checking,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("app_lock_unlock_button")
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (checking) "Verifying..." else "Unlock Books")
                }
                if (biometricEnabled) {
                    OutlinedButton(
                        onClick = onRequestBiometric,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("app_lock_biometric_button")
                    ) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Use Biometrics")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexbookDatePickerDialog(
    initialIso: String,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit
) {
    val initialMillis = remember(initialIso) {
        runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(initialIso)?.time
        }.getOrNull() ?: System.currentTimeMillis()
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val ms = state.selectedDateMillis ?: initialMillis
                val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))
                onDateSelected(iso)
            }) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(state = state)
    }
}

@Composable
fun NexbookEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    testTag: String = "nexbook_empty_state",
    modifier: Modifier = Modifier
) {
    val sem = LocalNexbookColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sem.cardBorder),
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth().testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(58.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("${testTag}_cta")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun NexbookConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_delete_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun NexbookStatusPill(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun NexbookDialogSectionTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 4.dp)
    )
}

@Composable
fun ResponsiveTwoColumnRow(
    modifier: Modifier = Modifier,
    minRowWidth: Dp = 360.dp,
    leftWeight: Float = 1f,
    rightWeight: Float = 1f,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= minRowWidth) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.weight(leftWeight)) { first() }
                Box(modifier = Modifier.weight(rightWeight)) { second() }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                first()
                second()
            }
        }
    }
}

@Composable
fun NexbookFormDialog(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    onSave: (() -> Unit)? = null,
    saveLabel: String = "Save",
    saveEnabled: Boolean = true,
    saveTestTag: String? = null,
    cancelLabel: String = "Cancel",
    errorMessage: String = "",
    secondaryDestructiveLabel: String? = null,
    onSecondaryDestructive: (() -> Unit)? = null,
    dialogTestTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val hostSafePadding = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDir = LocalLayoutDirection.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
            }
        }

        val dialogSafePadding = WindowInsets.safeDrawing.asPaddingValues()
        val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val safeTop = maxOf(dialogSafePadding.calculateTopPadding(), hostSafePadding.calculateTopPadding())
        val safeBottom = maxOf(dialogSafePadding.calculateBottomPadding(), hostSafePadding.calculateBottomPadding())
        val safeStart = maxOf(dialogSafePadding.calculateStartPadding(layoutDir), hostSafePadding.calculateStartPadding(layoutDir))
        val safeEnd = maxOf(dialogSafePadding.calculateEndPadding(layoutDir), hostSafePadding.calculateEndPadding(layoutDir))
        val effectiveBottom = maxOf(safeBottom, imeBottom)

        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = safeStart,
                    top = safeTop,
                    end = safeEnd,
                    bottom = effectiveBottom
                )
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            val compact = maxWidth < 600.dp
            val dialogModifier = if (compact) {
                Modifier.fillMaxWidth().heightIn(max = maxHeight)
            } else {
                Modifier.widthIn(min = 460.dp, max = 660.dp).fillMaxWidth(0.92f).heightIn(max = maxHeight.coerceAtMost(840.dp))
            }.let { base -> if (dialogTestTag != null) base.testTag(dialogTestTag) else base }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = dialogModifier
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Sticky Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close dialog")
                        }
                    }
                    HorizontalDivider()

                    // Scrollable Body
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        content = content
                    )

                    if (errorMessage.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                            )
                        }
                    }

                    HorizontalDivider()
                    // Sticky Footer
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        if (!secondaryDestructiveLabel.isNullOrBlank() && onSecondaryDestructive != null) {
                            OutlinedButton(
                                onClick = onSecondaryDestructive,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(secondaryDestructiveLabel)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(cancelLabel)
                        }
                        if (onSave != null) {
                            Button(
                                onClick = onSave,
                                enabled = saveEnabled,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .let { m -> if (saveTestTag != null) m.testTag(saveTestTag) else m }
                            ) {
                                Text(saveLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}


