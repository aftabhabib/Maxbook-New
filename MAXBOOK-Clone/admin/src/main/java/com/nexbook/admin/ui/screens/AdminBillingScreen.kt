package com.nexbook.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexbook.admin.domain.*
import com.nexbook.admin.ui.components.AdminCountryPhoneField
import com.nexbook.admin.ui.components.AdminFormDialog
import com.nexbook.admin.ui.components.AdminPdfPreviewDialog
import com.nexbook.admin.ui.components.AdminShareHelper
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.state.AdminViewModel
import com.nexbook.admin.ui.theme.LocalAdminColors
import kotlinx.coroutines.launch
import java.io.File
import java.math.BigDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminBillingScreen(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalAdminColors.current

    var activeTab by remember { mutableIntStateOf(0) } // 0=Invoices, 1=Payments, 2=Counterparties, 3=Taxes
    var showCreateInvoice by remember { mutableStateOf(false) }
    var paymentTargetInvoice by remember { mutableStateOf<AdminInvoice?>(null) }
    var showStandalonePayment by remember { mutableStateOf(false) }
    var showCounterpartyDialog by remember { mutableStateOf(false) }
    var editingCounterparty by remember { mutableStateOf<AdminCounterparty?>(null) }
    var showTaxDialog by remember { mutableStateOf(false) }
    var previewPdf by remember { mutableStateOf<Pair<String, File>?>(null) }

    previewPdf?.let { (title, file) ->
        AdminPdfPreviewDialog(
            title = title,
            pdfFile = file,
            onDismiss = { previewPdf = null },
            onSavedNotice = { viewModel.postBanner(it) }
        )
    }

    if (showCreateInvoice) {
        CreateInvoiceDialog(
            state = state,
            onDismiss = { showCreateInvoice = false },
            onCreate = { inv ->
                viewModel.createInvoice(inv) { showCreateInvoice = false }
            }
        )
    }

    if (paymentTargetInvoice != null || showStandalonePayment) {
        RecordPaymentDialog(
            state = state,
            linkedInvoice = paymentTargetInvoice,
            onDismiss = {
                paymentTargetInvoice = null
                showStandalonePayment = false
            },
            onSave = { payment ->
                viewModel.recordPayment(payment) {
                    paymentTargetInvoice = null
                    showStandalonePayment = false
                }
            }
        )
    }

    if (showCounterpartyDialog) {
        CounterpartyEditorDialog(
            initial = editingCounterparty,
            onDismiss = { showCounterpartyDialog = false; editingCounterparty = null },
            onSave = { cp ->
                viewModel.saveCounterparty(cp) {
                    showCounterpartyDialog = false
                    editingCounterparty = null
                }
            }
        )
    }

    if (showTaxDialog) {
        NewTaxRateDialog(
            onDismiss = { showTaxDialog = false },
            onSave = { rate -> viewModel.saveTaxRate(rate) { showTaxDialog = false } }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Invoices (${state.invoices.size})") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Payments (${state.payments.size})") })
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Parties (${state.counterparties.size})") })
            Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text("Taxes (${state.taxRates.size})") })
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            when (activeTab) {
                                0 -> showCreateInvoice = true
                                1 -> showStandalonePayment = true
                                2 -> { editingCounterparty = null; showCounterpartyDialog = true }
                                else -> showTaxDialog = true
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_billing_primary_add")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when (activeTab) {
                                0 -> "New Invoice / Bill"
                                1 -> "Record Payment"
                                2 -> "Add Counterparty"
                                else -> "Add Tax Rate"
                            }
                        )
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    if (state.invoices.isEmpty()) {
                        item {
                            EmptyConsoleCard(
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                title = "No platform invoices or vendor bills yet",
                                subtitle = "Create Subscription Invoices, Customer Invoices, Vendor Bills, or Renewal Notices with branded PDF export."
                            )
                        }
                    } else {
                        items(state.invoices, key = { it.id }) { inv ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${inv.docNumber} • ${inv.counterpartyName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${inv.docType.label} • Issued ${inv.issueDateIso} • Due ${inv.dueDateIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
                                            Text(inv.status.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Total: ${AdminMoney.format(inv.totalAmount, inv.currencyCode)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Due: ${AdminMoney.format(inv.balanceDue, inv.currencyCode)}", style = MaterialTheme.typography.bodyMedium, color = if (inv.balanceDue > BigDecimal.ZERO) sem.warning else sem.success)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        if (inv.balanceDue > BigDecimal.ZERO && inv.docType != AdminInvoiceDocType.RENEWAL_NOTICE) {
                                            OutlinedButton(
                                                onClick = { paymentTargetInvoice = inv },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Pay")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    viewModel.generateInvoicePdf(inv)
                                                        .onSuccess { previewPdf = "${inv.docNumber} (${inv.counterpartyName})" to it }
                                                        .onFailure { viewModel.postBanner(it.localizedMessage ?: "PDF error") }
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("PDF")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    viewModel.generateInvoicePdf(inv)
                                                        .onSuccess { AdminShareHelper.printPdfFile(context, it, inv.docNumber) }
                                                        .onFailure { viewModel.postBanner(it.localizedMessage ?: "Print error") }
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Print")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (state.payments.isEmpty()) {
                        item {
                            EmptyConsoleCard(
                                icon = Icons.Filled.Payments,
                                title = "No receipts or vendor payments recorded",
                                subtitle = "Record cash or bank settlements linked directly to invoices or on-account."
                            )
                        }
                    } else {
                        items(state.payments, key = { it.id }) { pay ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${pay.receiptNumber} • ${pay.counterpartyName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${pay.direction.label} • ${pay.paymentDateIso} • ${pay.methodName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(AdminMoney.format(pay.amount, pay.currencyCode), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    viewModel.generateReceiptPdf(pay)
                                                        .onSuccess { previewPdf = "${pay.receiptNumber} Receipt" to it }
                                                        .onFailure { viewModel.postBanner(it.localizedMessage ?: "PDF error") }
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Receipt PDF")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (state.counterparties.isEmpty()) {
                        item {
                            EmptyConsoleCard(
                                icon = Icons.Filled.Business,
                                title = "No billing counterparties yet",
                                subtitle = "Add external customers or cloud/telecom vendors with international phone numbers."
                            )
                        }
                    } else {
                        items(state.counterparties, key = { it.id }) { cp ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, sem.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cp.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${cp.type.label} • ${cp.phoneE164.ifBlank { cp.email.ifBlank { cp.country } }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row {
                                        OutlinedButton(
                                            onClick = {
                                                val cpInvoices = state.invoices.filter { it.counterpartyName.equals(cp.name, true) }
                                                val cpPays = state.payments.filter { it.counterpartyName.equals(cp.name, true) }
                                                scope.launch {
                                                    viewModel.generateStatementPdf(
                                                        cp.name, cp.email, cp.phoneE164, cpInvoices, cpPays, "2000-01-01", AdminAccountingEngine.todayIso()
                                                    ).onSuccess { previewPdf = "${cp.name} Statement" to it }
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Statement") }
                                        Spacer(Modifier.width(6.dp))
                                        IconButton(onClick = { editingCounterparty = cp; showCounterpartyDialog = true }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit counterparty")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    items(state.taxRates, key = { it.id }) { tax ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, sem.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(14.dp)
                            ) {
                                Column {
                                    Text("${tax.name} (${tax.code})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(if (tax.isDefault) "Default tax rate" else "Active rate", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${tax.ratePercent}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CreateInvoiceDialog(
    state: AdminUiState,
    onDismiss: () -> Unit,
    onCreate: (AdminInvoice) -> Unit
) {
    var docType by remember { mutableStateOf(AdminInvoiceDocType.SUBSCRIPTION_INVOICE) }
    var selectedUser by remember { mutableStateOf<BusinessUserAccount?>(state.businessUsers.firstOrNull()) }
    var counterpartyName by remember { mutableStateOf(selectedUser?.businessName ?: "") }
    var counterpartyPhone by remember { mutableStateOf(selectedUser?.contactPhone ?: "") }
    var counterpartyEmail by remember { mutableStateOf(selectedUser?.contactEmail ?: "") }
    var currency by remember { mutableStateOf("PKR") }
    var itemDesc by remember { mutableStateOf(selectedUser?.let { "MAXBOOK ${it.planId} Plan Subscription" } ?: "Platform Subscription") }
    var qty by remember { mutableStateOf("1") }
    var unitPrice by remember {
        val p = state.plans.firstOrNull { it.id == selectedUser?.planId }
        mutableStateOf((p?.priceAmount ?: p?.monthlyPricePkr ?: 7900).toString())
    }
    var taxRate by remember { mutableStateOf("0.00") }
    var discount by remember { mutableStateOf("0.00") }
    var dueDate by remember { mutableStateOf(AdminAccountingEngine.todayIso()) }
    var notes by remember { mutableStateOf("") }
    var userMenu by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }

    AdminFormDialog(
        title = "Create Billing Document",
        onDismiss = onDismiss,
        onSave = {
            if (counterpartyName.isBlank() || itemDesc.isBlank()) {
                err = "Counterparty name and description are required."
                return@AdminFormDialog
            }
            val line = AdminAccountingEngine.computeInvoiceLine("ln_1", itemDesc, qty, unitPrice, taxRate)
            if (AdminMoney.parse(line.lineTotal) <= BigDecimal.ZERO) {
                err = "Invoice total must be greater than zero."
                return@AdminFormDialog
            }
            onCreate(
                AdminInvoice(
                    id = "",
                    docType = docType,
                    counterpartyName = counterpartyName.trim(),
                    counterpartyPhone = counterpartyPhone.trim(),
                    counterpartyEmail = counterpartyEmail.trim(),
                    tenantUid = selectedUser?.tenantUid.orEmpty(),
                    planId = selectedUser?.planId.orEmpty(),
                    issueDateIso = AdminAccountingEngine.todayIso(),
                    dueDateIso = dueDate.trim(),
                    currencyCode = currency,
                    lines = listOf(line),
                    discountAmount = discount,
                    notes = notes.trim()
                )
            )
        },
        saveLabel = "Issue Document",
        errorMessage = err
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AdminInvoiceDocType.entries.forEach { dt ->
                FilterChip(selected = docType == dt, onClick = { docType = dt }, label = { Text(dt.label) })
            }
        }
        if (state.businessUsers.isNotEmpty() && docType != AdminInvoiceDocType.VENDOR_BILL) {
            ExposedDropdownMenuBox(expanded = userMenu, onExpandedChange = { userMenu = it }) {
                OutlinedTextField(
                    value = selectedUser?.let { "${it.businessName} (@${it.username})" } ?: "Custom Counterparty",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Link Tenant Account") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(userMenu) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = userMenu, onDismissRequest = { userMenu = false }) {
                    state.businessUsers.forEach { u ->
                        DropdownMenuItem(
                            text = { Text("${u.businessName} (@${u.username}) • ${u.planId}") },
                            onClick = {
                                selectedUser = u
                                counterpartyName = u.businessName
                                counterpartyPhone = u.contactPhone
                                counterpartyEmail = u.contactEmail
                                itemDesc = "MAXBOOK ${u.planId} Subscription"
                                val plan = state.plans.firstOrNull { it.id == u.planId }
                                if (plan != null) {
                                    unitPrice = (plan.priceAmount.takeIf { it > 0 } ?: plan.monthlyPricePkr).toString()
                                    currency = plan.currencyCode.ifBlank { "PKR" }
                                }
                                userMenu = false
                            }
                        )
                    }
                }
            }
        }
        OutlinedTextField(value = counterpartyName, onValueChange = { counterpartyName = it; err = "" }, label = { Text("Counterparty Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = itemDesc, onValueChange = { itemDesc = it; err = "" }, label = { Text("Line Description *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.7f))
            OutlinedTextField(value = unitPrice, onValueChange = { unitPrice = it }, label = { Text("Unit Price ($currency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1.3f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = taxRate, onValueChange = { taxRate = it }, label = { Text("Tax %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun RecordPaymentDialog(
    state: AdminUiState,
    linkedInvoice: AdminInvoice?,
    onDismiss: () -> Unit,
    onSave: (AdminPayment) -> Unit
) {
    val cashOrBank = remember(state.accounts) {
        state.accounts.filter { it.subType == "CASH" || it.subType == "BANK" }
            .ifEmpty { listOf(AdminAccount("acc_cash", "1010", "Cash in Hand", AdminAccountType.ASSET, "CASH")) }
    }
    var direction by remember {
        mutableStateOf(
            if (linkedInvoice?.docType == AdminInvoiceDocType.VENDOR_BILL) AdminPaymentDirection.PAYMENT_OUT
            else AdminPaymentDirection.RECEIPT_IN
        )
    }
    var counterpartyName by remember { mutableStateOf(linkedInvoice?.counterpartyName.orEmpty()) }
    var amount by remember { mutableStateOf(linkedInvoice?.balanceDue?.let { AdminMoney.canonical(it) } ?: "") }
    var methodAcc by remember { mutableStateOf(cashOrBank.first()) }
    var referenceNo by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var accMenu by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }

    AdminFormDialog(
        title = if (linkedInvoice != null) "Settle ${linkedInvoice.docNumber}" else "Record Receipt / Payment",
        onDismiss = onDismiss,
        onSave = {
            if (counterpartyName.isBlank() || AdminMoney.parse(amount) <= BigDecimal.ZERO) {
                err = "Enter counterparty and valid positive amount."
                return@AdminFormDialog
            }
            onSave(
                AdminPayment(
                    id = "",
                    direction = direction,
                    counterpartyId = linkedInvoice?.counterpartyId.orEmpty(),
                    counterpartyName = counterpartyName.trim(),
                    invoiceId = linkedInvoice?.id.orEmpty(),
                    invoiceNumber = linkedInvoice?.docNumber.orEmpty(),
                    paymentDateIso = AdminAccountingEngine.todayIso(),
                    methodAccountId = methodAcc.id,
                    methodName = methodAcc.name,
                    currencyCode = linkedInvoice?.currencyCode ?: "PKR",
                    amount = amount,
                    referenceNo = referenceNo.trim(),
                    notes = notes.trim()
                )
            )
        },
        saveLabel = "Record Payment",
        errorMessage = err
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AdminPaymentDirection.entries.forEach { d ->
                FilterChip(selected = direction == d, onClick = { direction = d }, label = { Text(d.label) })
            }
        }
        OutlinedTextField(value = counterpartyName, onValueChange = { counterpartyName = it; err = "" }, label = { Text("Counterparty *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = amount, onValueChange = { amount = it; err = "" }, label = { Text("Amount *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())

        ExposedDropdownMenuBox(expanded = accMenu, onExpandedChange = { accMenu = it }) {
            OutlinedTextField(
                value = "${methodAcc.code} ${methodAcc.name}",
                onValueChange = {},
                readOnly = true,
                label = { Text("Cash / Bank Account") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accMenu) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = accMenu, onDismissRequest = { accMenu = false }) {
                cashOrBank.forEach { acc ->
                    DropdownMenuItem(text = { Text("${acc.code} ${acc.name}") }, onClick = { methodAcc = acc; accMenu = false })
                }
            }
        }
        OutlinedTextField(value = referenceNo, onValueChange = { referenceNo = it }, label = { Text("Bank Ref / Cheque #") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CounterpartyEditorDialog(
    initial: AdminCounterparty?,
    onDismiss: () -> Unit,
    onSave: (AdminCounterparty) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var type by remember { mutableStateOf(initial?.type ?: AdminCounterpartyType.TENANT_CUSTOMER) }
    var country by remember { mutableStateOf(AdminPhoneHelper.detectCountryFromPhone(initial?.phoneE164, "PK")) }
    var phone by remember { mutableStateOf(initial?.phoneE164.orEmpty()) }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var err by remember { mutableStateOf("") }

    AdminFormDialog(
        title = if (initial == null) "New Counterparty" else "Edit Counterparty",
        onDismiss = onDismiss,
        onSave = {
            if (name.isBlank()) {
                err = "Name is required."
                return@AdminFormDialog
            }
            val norm = if (phone.isNotBlank()) {
                AdminPhoneHelper.normalizeToE164(phone, country.isoCode) ?: run {
                    err = "Enter a valid phone number for ${country.name}."
                    return@AdminFormDialog
                }
            } else ""
            onSave((initial ?: AdminCounterparty(id = "", name = name.trim())).copy(name = name.trim(), type = type, phoneE164 = norm, email = email.trim(), address = address.trim(), country = country.name))
        },
        saveLabel = "Save",
        errorMessage = err
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it; err = "" }, label = { Text("Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AdminCounterpartyType.entries.forEach { t ->
                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
            }
        }
        AdminCountryPhoneField(
            label = "Phone Number",
            valueE164OrRaw = phone,
            selectedCountry = country,
            onCountryChanged = { country = it },
            onValueChange = { phone = it; err = "" }
        )
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun NewTaxRateDialog(
    onDismiss: () -> Unit,
    onSave: (AdminTaxRate) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("18.00") }
    var err by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Tax Rate") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tax Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Rate %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (err.isNotBlank()) Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank() || code.isBlank()) err = "Name and code are required."
                else onSave(AdminTaxRate(id = "", name = name.trim(), code = code.trim(), ratePercent = rate))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
