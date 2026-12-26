package com.nexbook.business.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.CompanyLogoAvatar
import com.nexbook.business.ui.components.NexbookTabHeader
import com.nexbook.business.ui.i18n.AppLanguage
import com.nexbook.business.ui.i18n.LocalAppLanguage
import com.nexbook.business.ui.i18n.LocalAppStrings
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.LocalNexbookColors

data class HubMasterCallbacks(
    val onSaveParty: (Party, () -> Unit) -> Unit = { _, done -> done() },
    val onDeleteParty: (Party, () -> Unit) -> Unit = { _, done -> done() },
    val onSaveItem: (Item, () -> Unit) -> Unit = { _, done -> done() },
    val onDeleteItem: (Item, () -> Unit) -> Unit = { _, done -> done() },
    val onSaveAccount: (Account, () -> Unit) -> Unit = { _, done -> done() },
    val onDeleteAccount: (Account) -> Unit = {},
    val onSaveWarehouse: (Warehouse, () -> Unit) -> Unit = { _, done -> done() },
    val onDeleteWarehouse: (Warehouse, () -> Unit) -> Unit = { _, done -> done() },
    val onSavePartyGroup: (PartyGroup, () -> Unit) -> Unit = { _, done -> done() },
    val onDeletePartyGroup: (PartyGroup) -> Unit = {},
    val onSaveItemCategory: (ItemCategory, () -> Unit) -> Unit = { _, done -> done() },
    val onDeleteItemCategory: (ItemCategory) -> Unit = {},
    val onSaveUnit: (UnitOfMeasure, () -> Unit) -> Unit = { _, done -> done() },
    val onDeleteUnit: (UnitOfMeasure) -> Unit = {},
    val onSaveBrand: (Brand, () -> Unit) -> Unit = { _, done -> done() },
    val onDeleteBrand: (Brand) -> Unit = {},
    val onSaveTaxRate: (TaxRate, () -> Unit) -> Unit = { _, done -> done() },
    val onDeleteTaxRate: (TaxRate) -> Unit = {},
    val onSavePriceList: (PriceList, () -> Unit) -> Unit = { _, done -> done() },
    val onDeletePriceList: (PriceList) -> Unit = {},
    val onSavePaymentMode: (PaymentMode, () -> Unit) -> Unit = { _, done -> done() },
    val onDeletePaymentMode: (PaymentMode) -> Unit = {},
    val onSaveVoucherSeries: (VoucherSeries, () -> Unit) -> Unit = { _, done -> done() },
    val onDeleteVoucherSeries: (VoucherSeries) -> Unit = {},
    val onSaveRegionalLocation: (RegionalLocation, () -> Unit) -> Unit = { _, done -> done() },
    val onDeleteRegionalLocation: (RegionalLocation) -> Unit = {},
    val onEncodeImage: suspend (Uri) -> String = { "" }
)

@Composable
fun HubScreen(
    state: NexbookUiState,
    onSyncNow: () -> Unit,
    onOpenPosTerminal: () -> Unit,
    onOpenPosRegisters: () -> Unit,
    onOpenParties: () -> Unit,
    onOpenPartyDetail: (String) -> Unit = { _ -> onOpenParties() },
    onOpenInventory: () -> Unit,
    onOpenAccounts: () -> Unit,
    onNewVoucher: (VoucherType) -> Unit,
    callbacks: HubMasterCallbacks = HubMasterCallbacks(),
    onOpenWhatsAppTemplates: () -> Unit = {},
    onMessage: (String) -> Unit = {}
) {
    val company = state.activeCompany ?: return
    val sem = LocalNexbookColors.current

    var activeTab by remember { mutableStateOf(HubMainTab.PARTIES) }
    var selectedMasterSection by remember { mutableStateOf(MasterSection.PARTY_GROUPS) }
    var globalQuery by remember { mutableStateOf("") }
    var showQuickVouchersMenu by remember { mutableStateOf(false) }

    // Modal editor states
    var showPartyDialog by remember { mutableStateOf(false) }
    var editingParty by remember { mutableStateOf<Party?>(null) }
    var whatsAppPartyTarget by remember { mutableStateOf<Party?>(null) }
    var showItemDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<Item?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var showWarehouseDialog by remember { mutableStateOf(false) }
    var editingWarehouse by remember { mutableStateOf<Warehouse?>(null) }

    var showPartyGroupDialog by remember { mutableStateOf(false) }
    var editingPartyGroup by remember { mutableStateOf<PartyGroup?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<ItemCategory?>(null) }
    var showUnitDialog by remember { mutableStateOf(false) }
    var editingUnit by remember { mutableStateOf<UnitOfMeasure?>(null) }
    var showBrandDialog by remember { mutableStateOf(false) }
    var editingBrand by remember { mutableStateOf<Brand?>(null) }
    var showTaxDialog by remember { mutableStateOf(false) }
    var editingTax by remember { mutableStateOf<TaxRate?>(null) }
    var showPriceListDialog by remember { mutableStateOf(false) }
    var editingPriceList by remember { mutableStateOf<PriceList?>(null) }
    var showPaymentModeDialog by remember { mutableStateOf(false) }
    var editingPaymentMode by remember { mutableStateOf<PaymentMode?>(null) }
    var showVoucherSeriesDialog by remember { mutableStateOf(false) }
    var editingVoucherSeries by remember { mutableStateOf<VoucherSeries?>(null) }
    var showRegionDialog by remember { mutableStateOf(false) }
    var editingRegion by remember { mutableStateOf<RegionalLocation?>(null) }

    val canManageParties = RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_PARTIES)
    val canManageInventory = RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_INVENTORY)
    val canManageAccounts = RolePermissions.hasPermission(state.currentUserRole, Permission.MANAGE_ACCOUNTS)

    val totalMastersCount = remember(
        state.partyGroups, state.itemCategories, state.units, state.brands,
        state.taxRates, state.priceLists, state.warehouses, state.paymentModes,
        state.voucherSeries, state.regionalLocations
    ) {
        state.partyGroups.size + state.itemCategories.size + state.units.size + state.brands.size +
            state.taxRates.size + state.priceLists.size + state.warehouses.size +
            state.paymentModes.size + state.voucherSeries.size + state.regionalLocations.size
    }

    val partyMatches = remember(state.parties, globalQuery) {
        if (globalQuery.isBlank()) state.parties.size
        else state.parties.count {
            it.name.contains(globalQuery, true) || it.phoneE164.contains(globalQuery, true) || it.city.contains(globalQuery, true)
        }
    }
    val itemMatches = remember(state.items, globalQuery) {
        if (globalQuery.isBlank()) state.items.size
        else state.items.count {
            it.name.contains(globalQuery, true) || it.sku.contains(globalQuery, true) ||
                it.barcode.contains(globalQuery, true) || it.brandName.contains(globalQuery, true)
        }
    }
    val accountMatches = remember(state.accounts, globalQuery) {
        if (globalQuery.isBlank()) state.accounts.size
        else state.accounts.count {
            it.name.contains(globalQuery, true) || it.code.contains(globalQuery, true) || it.accountGroup.label.contains(globalQuery, true)
        }
    }
    val masterMatches = remember(
        globalQuery, state.partyGroups, state.itemCategories, state.units, state.brands,
        state.taxRates, state.priceLists, state.warehouses, state.paymentModes, state.voucherSeries, state.regionalLocations
    ) {
        if (globalQuery.isBlank()) totalMastersCount
        else state.partyGroups.count { it.name.contains(globalQuery, true) } +
            state.itemCategories.count { it.name.contains(globalQuery, true) } +
            state.units.count { it.name.contains(globalQuery, true) || it.symbol.contains(globalQuery, true) } +
            state.brands.count { it.name.contains(globalQuery, true) || it.manufacturer.contains(globalQuery, true) } +
            state.taxRates.count { it.name.contains(globalQuery, true) || it.code.contains(globalQuery, true) } +
            state.priceLists.count { it.name.contains(globalQuery, true) || it.code.contains(globalQuery, true) } +
            state.warehouses.count { it.name.contains(globalQuery, true) || it.code.contains(globalQuery, true) } +
            state.paymentModes.count { it.name.contains(globalQuery, true) } +
            state.voucherSeries.count { it.name.contains(globalQuery, true) || it.prefix.contains(globalQuery, true) } +
            state.regionalLocations.count { it.countryName.contains(globalQuery, true) || it.stateName.contains(globalQuery, true) }
    }

    fun openAddForMaster(section: MasterSection) {
        when (section) {
            MasterSection.PARTY_GROUPS -> { editingPartyGroup = null; showPartyGroupDialog = true }
            MasterSection.ITEM_CATEGORIES -> { editingCategory = null; showCategoryDialog = true }
            MasterSection.UNITS -> { editingUnit = null; showUnitDialog = true }
            MasterSection.BRANDS -> { editingBrand = null; showBrandDialog = true }
            MasterSection.TAX_RATES -> { editingTax = null; showTaxDialog = true }
            MasterSection.PRICE_LISTS -> { editingPriceList = null; showPriceListDialog = true }
            MasterSection.WAREHOUSES -> { editingWarehouse = null; showWarehouseDialog = true }
            MasterSection.PAYMENT_MODES -> { editingPaymentMode = null; showPaymentModeDialog = true }
            MasterSection.VOUCHER_SERIES -> { editingVoucherSeries = null; showVoucherSeriesDialog = true }
            MasterSection.REGIONAL_LOCATIONS -> { editingRegion = null; showRegionDialog = true }
        }
    }

    // Active Editor Dialogs
    if (showPartyDialog) {
        PartyEditorDialog(
            uid = state.uid,
            companyId = company.id,
            existing = editingParty,
            partyGroups = state.partyGroups,
            regionalLocations = state.regionalLocations,
            onDismiss = { showPartyDialog = false },
            onSave = { p -> callbacks.onSaveParty(p) { showPartyDialog = false } },
            onDelete = editingParty?.let { target -> { callbacks.onDeleteParty(target) { showPartyDialog = false } } }
        )
    }
    if (whatsAppPartyTarget != null) {
        val target = whatsAppPartyTarget!!
        val targetBal = remember(target, state.accounts, state.journalLines) {
            ReportCalculator.computePartyBalance(target, state.accounts, state.journalLines)
        }
        val targetVouchers = remember(state.vouchers, target.id) {
            state.vouchers.filter { it.partyId == target.id }.sortedByDescending { it.dateIso }
        }
        PartyWhatsAppTemplateDialog(
            state = state,
            party = target,
            balance = targetBal,
            partyVouchers = targetVouchers,
            onOpenWhatsAppTemplates = {
                whatsAppPartyTarget = null
                onOpenWhatsAppTemplates()
            },
            onMessage = onMessage,
            onDismiss = { whatsAppPartyTarget = null }
        )
    }
    if (showItemDialog) {
        ItemEditorDialog(
            uid = state.uid,
            companyId = company.id,
            warehouses = state.warehouses.filter { !it.archived },
            categories = state.itemCategories,
            units = state.units,
            brands = state.brands,
            taxRates = state.taxRates,
            existing = editingItem,
            onEncodeImage = callbacks.onEncodeImage,
            onDismiss = { showItemDialog = false },
            onSave = { item -> callbacks.onSaveItem(item) { showItemDialog = false } },
            onDelete = editingItem?.let { target -> { callbacks.onDeleteItem(target) { showItemDialog = false } } },
            existingSkus = state.items.filter { it.id != editingItem?.id }.map { it.sku }
        )
    }
    if (showAccountDialog) {
        AccountEditorDialog(
            uid = state.uid,
            companyId = company.id,
            allAccounts = state.accounts,
            existing = editingAccount,
            onDismiss = { showAccountDialog = false },
            onSave = { acc -> callbacks.onSaveAccount(acc) { showAccountDialog = false } },
            onDelete = editingAccount?.takeIf { !it.systemAccount }?.let { target ->
                { callbacks.onDeleteAccount(target); showAccountDialog = false }
            }
        )
    }
    if (showWarehouseDialog) {
        WarehouseEditorDialog(
            uid = state.uid,
            companyId = company.id,
            existing = editingWarehouse,
            onDismiss = { showWarehouseDialog = false },
            onSave = { wh -> callbacks.onSaveWarehouse(wh) { showWarehouseDialog = false } },
            onDelete = editingWarehouse?.takeIf { !it.defaultWarehouse }?.let { target ->
                { callbacks.onDeleteWarehouse(target) { showWarehouseDialog = false } }
            }
        )
    }
    if (showPartyGroupDialog) {
        PartyGroupEditorDialog(state.uid, company.id, editingPartyGroup, { showPartyGroupDialog = false }) { g ->
            callbacks.onSavePartyGroup(g) { showPartyGroupDialog = false }
        }
    }
    if (showCategoryDialog) {
        ItemCategoryEditorDialog(state.uid, company.id, state.itemCategories, editingCategory, { showCategoryDialog = false }) { c ->
            callbacks.onSaveItemCategory(c) { showCategoryDialog = false }
        }
    }
    if (showUnitDialog) {
        UnitOfMeasureEditorDialog(state.uid, company.id, state.units, editingUnit, { showUnitDialog = false }) { u ->
            callbacks.onSaveUnit(u) { showUnitDialog = false }
        }
    }
    if (showBrandDialog) {
        BrandEditorDialog(state.uid, company.id, editingBrand, { showBrandDialog = false }) { b ->
            callbacks.onSaveBrand(b) { showBrandDialog = false }
        }
    }
    if (showTaxDialog) {
        TaxRateEditorDialog(state.uid, company.id, editingTax, { showTaxDialog = false }) { t ->
            callbacks.onSaveTaxRate(t) { showTaxDialog = false }
        }
    }
    if (showPriceListDialog) {
        PriceListEditorDialog(state.uid, company.id, company.currencyCode, editingPriceList, { showPriceListDialog = false }) { p ->
            callbacks.onSavePriceList(p) { showPriceListDialog = false }
        }
    }
    if (showPaymentModeDialog) {
        PaymentModeEditorDialog(state.uid, company.id, state.accounts, editingPaymentMode, { showPaymentModeDialog = false }) { pm ->
            callbacks.onSavePaymentMode(pm) { showPaymentModeDialog = false }
        }
    }
    if (showVoucherSeriesDialog) {
        VoucherSeriesEditorDialog(state.uid, company.id, editingVoucherSeries, { showVoucherSeriesDialog = false }) { vs ->
            callbacks.onSaveVoucherSeries(vs) { showVoucherSeriesDialog = false }
        }
    }
    if (showRegionDialog) {
        RegionalLocationEditorDialog(state.uid, company.id, company.currencyCode, editingRegion, { showRegionDialog = false }) { r ->
            callbacks.onSaveRegionalLocation(r) { showRegionDialog = false }
        }
    }

    val fabAllowed = when (activeTab) {
        HubMainTab.PARTIES -> canManageParties
        HubMainTab.ITEMS -> canManageInventory
        HubMainTab.ACCOUNTS -> canManageAccounts
        HubMainTab.MASTERS -> when (selectedMasterSection) {
            MasterSection.PARTY_GROUPS, MasterSection.REGIONAL_LOCATIONS -> canManageParties
            MasterSection.PAYMENT_MODES, MasterSection.VOUCHER_SERIES -> canManageAccounts
            else -> canManageInventory
        }
    }
    val fabLabel = when (activeTab) {
        HubMainTab.PARTIES -> "Add Party"
        HubMainTab.ITEMS -> "Add Item"
        HubMainTab.ACCOUNTS -> "Add Account"
        HubMainTab.MASTERS -> "Add ${selectedMasterSection.singularTitle}"
    }
    val fabIcon = when (activeTab) {
        HubMainTab.PARTIES -> Icons.Filled.PersonAdd
        HubMainTab.ITEMS -> Icons.Filled.AddBox
        HubMainTab.ACCOUNTS -> Icons.Filled.AccountBalanceWallet
        HubMainTab.MASTERS -> Icons.Filled.Add
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            if (fabAllowed) {
                ExtendedFloatingActionButton(
                    onClick = {
                        when (activeTab) {
                            HubMainTab.PARTIES -> { editingParty = null; showPartyDialog = true }
                            HubMainTab.ITEMS -> { editingItem = null; showItemDialog = true }
                            HubMainTab.ACCOUNTS -> { editingAccount = null; showAccountDialog = true }
                            HubMainTab.MASTERS -> openAddForMaster(selectedMasterSection)
                        }
                    },
                    modifier = Modifier.testTag("hub_contextual_fab")
                ) {
                    Icon(fabIcon, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Text(fabLabel)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("hub_screen_root")
        ) {
            // Top Business Hub Header + Live Counters + Quick Operations
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                val hubStrings = LocalAppStrings.current
                val hubTitle = if (LocalAppLanguage.current == AppLanguage.EN) "Business Hub" else hubStrings.tabHub
                NexbookTabHeader(
                    title = hubTitle,
                    subtitle = "${state.parties.count { !it.archived }} Parties • ${state.items.count { !it.archived }} Items • ${state.accounts.count { !it.archived }} Accounts",
                    syncState = state.syncState,
                    onSyncClick = onSyncNow
                )

                // Compact Active Book + POS / Operational Vouchers Quick Bar
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, sem.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        CompanyLogoAvatar(company.name, company.logoBase64, size = 32.dp)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
                        ) {
                            FilledTonalButton(
                                onClick = onOpenPosTerminal,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("hub_pos_terminal_button")
                            ) {
                                Icon(Icons.Filled.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("POS", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onOpenPosRegisters,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("hub_pos_registers_button")
                            ) {
                                Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Registers", style = MaterialTheme.typography.labelMedium)
                            }
                            Box {
                                OutlinedButton(
                                    onClick = { showQuickVouchersMenu = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("hub_quick_vouchers_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Quick Voucher", style = MaterialTheme.typography.labelMedium)
                                }
                                DropdownMenu(
                                    expanded = showQuickVouchersMenu,
                                    onDismissRequest = { showQuickVouchersMenu = false }
                                ) {
                                    listOf(
                                        VoucherType.BANK_TRANSFER,
                                        VoucherType.CASH_TRANSFER,
                                        VoucherType.STOCK_ADJUSTMENT,
                                        VoucherType.STOCK_TRANSFER,
                                        VoucherType.JOURNAL,
                                        VoucherType.QUOTATION
                                    ).forEach { vt ->
                                        DropdownMenuItem(
                                            text = { Text(vt.label) },
                                            onClick = {
                                                showQuickVouchersMenu = false
                                                onNewVoucher(vt)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Global Real-Time Search Bar
                OutlinedTextField(
                    value = globalQuery,
                    onValueChange = { globalQuery = it },
                    placeholder = { Text("Search parties, items, accounts & masters...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (globalQuery.isNotBlank()) {
                            IconButton(
                                onClick = { globalQuery = "" },
                                modifier = Modifier.testTag("hub_clear_search_button")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear Search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().testTag("hub_global_search_input")
                )

                if (globalQuery.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        AssistChip(
                            onClick = { activeTab = HubMainTab.PARTIES },
                            label = { Text("Parties: $partyMatches") }
                        )
                        AssistChip(
                            onClick = { activeTab = HubMainTab.ITEMS },
                            label = { Text("Items: $itemMatches") }
                        )
                        AssistChip(
                            onClick = { activeTab = HubMainTab.ACCOUNTS },
                            label = { Text("Accounts: $accountMatches") }
                        )
                        AssistChip(
                            onClick = { activeTab = HubMainTab.MASTERS },
                            label = { Text("Masters: $masterMatches") }
                        )
                    }
                }
            }

            // 4 Main Tabs with Live Database Counts
            ScrollableTabRow(
                selectedTabIndex = activeTab.ordinal,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                HubMainTab.entries.forEach { tab ->
                    val count = when (tab) {
                        HubMainTab.PARTIES -> partyMatches
                        HubMainTab.ITEMS -> itemMatches
                        HubMainTab.ACCOUNTS -> accountMatches
                        HubMainTab.MASTERS -> masterMatches
                    }
                    Tab(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        text = {
                            Text(
                                text = "${tab.label} ($count)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("hub_tab_${tab.name.lowercase()}")
                    )
                }
            }

            // Active Tab Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    HubMainTab.PARTIES -> HubPartiesTab(
                        state = state,
                        globalQuery = globalQuery,
                        canManage = canManageParties,
                        onAddParty = { editingParty = null; showPartyDialog = true },
                        onEditParty = { editingParty = it; showPartyDialog = true },
                        onDeleteParty = { target -> callbacks.onDeleteParty(target) {} },
                        onOpenPartyDetail = onOpenPartyDetail,
                        onClearSearch = { globalQuery = "" },
                        onWhatsAppParty = { whatsAppPartyTarget = it }
                    )
                    HubMainTab.ITEMS -> HubItemsTab(
                        state = state,
                        globalQuery = globalQuery,
                        canManage = canManageInventory,
                        onAddItem = { editingItem = null; showItemDialog = true },
                        onEditItem = { editingItem = it; showItemDialog = true },
                        onDeleteItem = { target -> callbacks.onDeleteItem(target) {} },
                        onOpenInventoryModule = onOpenInventory,
                        onClearSearch = { globalQuery = "" }
                    )
                    HubMainTab.ACCOUNTS -> HubAccountsTab(
                        state = state,
                        globalQuery = globalQuery,
                        canManage = canManageAccounts,
                        onAddAccount = { editingAccount = null; showAccountDialog = true },
                        onEditAccount = { editingAccount = it; showAccountDialog = true },
                        onDeleteAccount = callbacks.onDeleteAccount,
                        onOpenFullAccounts = onOpenAccounts,
                        onClearSearch = { globalQuery = "" }
                    )
                    HubMainTab.MASTERS -> HubMastersTab(
                        state = state,
                        globalQuery = globalQuery,
                        selectedSection = selectedMasterSection,
                        onSelectSection = { selectedMasterSection = it },
                        onAddForSection = ::openAddForMaster,
                        onEditMaster = { sec, id ->
                            when (sec) {
                                MasterSection.PARTY_GROUPS -> state.partyGroups.firstOrNull { it.id == id }?.let { editingPartyGroup = it; showPartyGroupDialog = true }
                                MasterSection.ITEM_CATEGORIES -> state.itemCategories.firstOrNull { it.id == id }?.let { editingCategory = it; showCategoryDialog = true }
                                MasterSection.UNITS -> state.units.firstOrNull { it.id == id }?.let { editingUnit = it; showUnitDialog = true }
                                MasterSection.BRANDS -> state.brands.firstOrNull { it.id == id }?.let { editingBrand = it; showBrandDialog = true }
                                MasterSection.TAX_RATES -> state.taxRates.firstOrNull { it.id == id }?.let { editingTax = it; showTaxDialog = true }
                                MasterSection.PRICE_LISTS -> state.priceLists.firstOrNull { it.id == id }?.let { editingPriceList = it; showPriceListDialog = true }
                                MasterSection.WAREHOUSES -> state.warehouses.firstOrNull { it.id == id }?.let { editingWarehouse = it; showWarehouseDialog = true }
                                MasterSection.PAYMENT_MODES -> state.paymentModes.firstOrNull { it.id == id }?.let { editingPaymentMode = it; showPaymentModeDialog = true }
                                MasterSection.VOUCHER_SERIES -> state.voucherSeries.firstOrNull { it.id == id }?.let { editingVoucherSeries = it; showVoucherSeriesDialog = true }
                                MasterSection.REGIONAL_LOCATIONS -> state.regionalLocations.firstOrNull { it.id == id }?.let { editingRegion = it; showRegionDialog = true }
                            }
                        },
                        onDeleteMaster = { sec, id ->
                            when (sec) {
                                MasterSection.PARTY_GROUPS -> state.partyGroups.firstOrNull { it.id == id }?.let(callbacks.onDeletePartyGroup)
                                MasterSection.ITEM_CATEGORIES -> state.itemCategories.firstOrNull { it.id == id }?.let(callbacks.onDeleteItemCategory)
                                MasterSection.UNITS -> state.units.firstOrNull { it.id == id }?.let(callbacks.onDeleteUnit)
                                MasterSection.BRANDS -> state.brands.firstOrNull { it.id == id }?.let(callbacks.onDeleteBrand)
                                MasterSection.TAX_RATES -> state.taxRates.firstOrNull { it.id == id }?.let(callbacks.onDeleteTaxRate)
                                MasterSection.PRICE_LISTS -> state.priceLists.firstOrNull { it.id == id }?.let(callbacks.onDeletePriceList)
                                MasterSection.WAREHOUSES -> state.warehouses.firstOrNull { it.id == id }?.let { w -> callbacks.onDeleteWarehouse(w) {} }
                                MasterSection.PAYMENT_MODES -> state.paymentModes.firstOrNull { it.id == id }?.let(callbacks.onDeletePaymentMode)
                                MasterSection.VOUCHER_SERIES -> state.voucherSeries.firstOrNull { it.id == id }?.let(callbacks.onDeleteVoucherSeries)
                                MasterSection.REGIONAL_LOCATIONS -> state.regionalLocations.firstOrNull { it.id == id }?.let(callbacks.onDeleteRegionalLocation)
                            }
                        },
                        onToggleActiveMaster = { sec, id, nextActive ->
                            when (sec) {
                                MasterSection.PARTY_GROUPS -> state.partyGroups.firstOrNull { it.id == id }?.let { callbacks.onSavePartyGroup(it.copy(active = nextActive)) {} }
                                MasterSection.ITEM_CATEGORIES -> state.itemCategories.firstOrNull { it.id == id }?.let { callbacks.onSaveItemCategory(it.copy(active = nextActive)) {} }
                                MasterSection.UNITS -> state.units.firstOrNull { it.id == id }?.let { callbacks.onSaveUnit(it.copy(active = nextActive)) {} }
                                MasterSection.BRANDS -> state.brands.firstOrNull { it.id == id }?.let { callbacks.onSaveBrand(it.copy(active = nextActive)) {} }
                                MasterSection.TAX_RATES -> state.taxRates.firstOrNull { it.id == id }?.let { callbacks.onSaveTaxRate(it.copy(active = nextActive)) {} }
                                MasterSection.PRICE_LISTS -> state.priceLists.firstOrNull { it.id == id }?.let { callbacks.onSavePriceList(it.copy(active = nextActive)) {} }
                                MasterSection.WAREHOUSES -> state.warehouses.firstOrNull { it.id == id }?.let {
                                    if (!it.defaultWarehouse) callbacks.onSaveWarehouse(it.copy(archived = !nextActive)) {}
                                }
                                MasterSection.PAYMENT_MODES -> state.paymentModes.firstOrNull { it.id == id }?.let { callbacks.onSavePaymentMode(it.copy(active = nextActive)) {} }
                                MasterSection.VOUCHER_SERIES -> state.voucherSeries.firstOrNull { it.id == id }?.let { callbacks.onSaveVoucherSeries(it.copy(active = nextActive)) {} }
                                MasterSection.REGIONAL_LOCATIONS -> state.regionalLocations.firstOrNull { it.id == id }?.let { callbacks.onSaveRegionalLocation(it.copy(active = nextActive)) {} }
                            }
                        },
                        onClearSearch = { globalQuery = "" }
                    )
                }
            }
        }
    }
}
