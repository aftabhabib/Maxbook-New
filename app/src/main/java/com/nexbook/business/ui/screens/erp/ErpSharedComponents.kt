package com.nexbook.business.ui.screens.erp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.erp.ErpRecordEnvelope
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal val erpUiJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

internal inline fun <reified T> decodeErpRecords(
    records: List<ErpRecordEnvelope>,
    kind: String
): List<Pair<ErpRecordEnvelope, T>> = records
    .filter { it.recordKind == kind }
    .mapNotNull { env ->
        runCatching { env to erpUiJson.decodeFromString<T>(env.payloadJson) }.getOrNull()
    }

internal fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ErpTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("erp_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        title = {
            Column {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = actions
    )
}

@Composable
internal fun ErpBadgePill(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun ErpEmptyState(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(20.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                FilledTonalButton(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
internal fun ErpModuleGate(
    title: String,
    modules: List<com.nexbook.business.domain.erp.ErpModuleId>,
    state: com.nexbook.business.ui.state.NexbookUiState,
    onBack: () -> Unit,
    onOpenConfig: () -> Unit,
    content: @Composable () -> Unit
) {
    val enabledSet = state.resolvedErpConfig.enabledModuleIds()
    val results = modules.map {
        com.nexbook.business.domain.erp.ErpEntitlementEvaluator.evaluate(
            module = it,
            enabledByCompany = enabledSet,
            plan = state.activePlan,
            role = state.currentUserRole
        )
    }
    if (results.any { it is com.nexbook.business.domain.erp.ModuleAccessResult.Enabled }) {
        content()
        return
    }
    val reason = when (val first = results.firstOrNull()) {
        is com.nexbook.business.domain.erp.ModuleAccessResult.DisabledByCompany ->
            "${first.module.title} is turned off for this company. Enable it in ERP Modules Setup."
        is com.nexbook.business.domain.erp.ModuleAccessResult.LockedByPlan ->
            "${first.module.title} is not included in your current ${first.planName} plan. Contact your administrator in MAXBOOK CONSOLE."
        is com.nexbook.business.domain.erp.ModuleAccessResult.DeniedByRole ->
            "Your role (${first.role.label}) does not have permission to open ${first.module.title}."
        is com.nexbook.business.domain.erp.ModuleAccessResult.MissingDependency ->
            "${first.module.title} requires ${first.missing.title} to be enabled first."
        else -> "This workspace is currently unavailable."
    }
    Scaffold(topBar = { ErpTopBar(title, "Access restricted", onBack) }) { padding ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp)
        ) {
            ErpEmptyState(
                title = "Module unavailable",
                body = reason,
                actionLabel = "Configure Modules",
                onAction = onOpenConfig
            )
        }
    }
}
