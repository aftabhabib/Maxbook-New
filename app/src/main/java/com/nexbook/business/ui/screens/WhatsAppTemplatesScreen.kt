package com.nexbook.business.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WhatsAppTemplatesScreen(
    state: NexbookUiState,
    onBack: () -> Unit,
    onSaveTemplate: (WhatsAppReportTemplate) -> Unit,
    onResetSingle: (String, ReportType) -> Unit,
    onResetAll: (String) -> Unit
) {
    val company = state.activeCompany ?: return
    val sem = LocalNexbookColors.current
    var query by remember { mutableStateOf("") }
    var editingType by remember { mutableStateOf<ReportType?>(null) }

    val templateByType = remember(state.whatsappTemplates, company.id, state.uid) {
        val map = state.whatsappTemplates.associateBy { it.reportType }
        ReportType.entries.associateWith { rt ->
            map[rt] ?: WhatsAppTemplateRegistry.defaultTemplateFor(state.uid, company.id, rt)
        }
    }

    val filteredTypes = remember(query) {
        ReportType.entries.filter {
            query.isBlank() || it.title.contains(query, true) || it.category.label.contains(query, true)
        }
    }

    if (editingType != null) {
        val rt = editingType!!
        val tpl = templateByType.getValue(rt)
        var title by remember(rt) { mutableStateOf(tpl.title) }
        var body by remember(rt) { mutableStateOf(tpl.templateBody) }

        val previewReport = remember(rt, company, state.accounts, state.parties, state.vouchers) {
            ReportCalculator.buildReport(
                type = rt,
                company = company,
                accounts = state.accounts,
                parties = state.parties,
                warehouses = state.warehouses,
                items = state.items,
                vouchers = state.vouchers,
                voucherLines = state.voucherLines,
                journalLines = state.journalLines,
                stockMovements = state.stockMovements,
                filter = state.dateFilter
            )
        }
        val renderedPreview = remember(title, body, previewReport) {
            WhatsAppTemplateRegistry.render(tpl.copy(title = title, templateBody = body), previewReport, company, state.dateFilter)
        }

        ModalBottomSheet(onDismissRequest = { editingType = null }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp)
            ) {
                Text("Edit Template • ${rt.title}", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Template Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Tap Placeholder Token to Insert:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WhatsAppTemplateRegistry.tokensFor(rt).forEach { token ->
                        SuggestionChip(
                            onClick = { body = "$body\n$token" },
                            label = { Text(token, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("WhatsApp Message Template") },
                    minLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("wa_template_body_input")
                )

                Text("Live Preview", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Card(
                    colors = CardDefaults.cardColors(containerColor = sem.successContainer.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(renderedPreview, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            onResetSingle(company.id, rt)
                            editingType = null
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Reset Default") }
                    Button(
                        onClick = {
                            onSaveTemplate(tpl.copy(title = title.trim(), templateBody = body))
                            editingType = null
                        },
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("wa_save_template_button")
                    ) { Text("Save Template") }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("WhatsApp Templates") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("wa_templates_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_WHATSAPP_TEMPLATES)) {
                        TextButton(
                            onClick = { onResetAll(company.id) },
                            modifier = Modifier.testTag("wa_reset_all_button")
                        ) { Text("Reset All") }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search report templates") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(filteredTypes, key = { it.name }) { rt ->
                val tpl = templateByType.getValue(rt)
                Card(
                    onClick = { editingType = rt },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("wa_template_${rt.name}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = sem.success)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rt.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                if (tpl.custom) "Customized • ${rt.category.label}" else "Built-in Default • ${rt.category.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (tpl.custom) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Template")
                    }
                }
            }
        }
    }
}
