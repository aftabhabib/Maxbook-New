package com.nexbook.business.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.nexbook.business.domain.model.ReportType
import com.nexbook.business.domain.model.VoucherType
import com.nexbook.business.domain.model.enumValueOrDefault
import com.nexbook.business.ui.components.AppLockOverlay
import com.nexbook.business.ui.components.NexbookCompactBrandBadge
import com.nexbook.business.ui.onboarding.CompanySetupScreen
import com.nexbook.business.ui.screens.*
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.state.NexbookViewModel
import com.nexbook.business.ui.theme.LocalNexbookColors

private data class TopTabItem(
    val route: NexbookRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_TABS = listOf(
    TopTabItem(NexbookRoute.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home, "tab_home"),
    TopTabItem(NexbookRoute.Vouchers, "Vouchers", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "tab_vouchers"),
    TopTabItem(NexbookRoute.Reports, "Reports", Icons.Filled.Assessment, Icons.Outlined.Assessment, "tab_reports"),
    TopTabItem(NexbookRoute.Hub, "Hub", Icons.Filled.GridView, Icons.Outlined.GridView, "tab_hub"),
    TopTabItem(NexbookRoute.More, "More", Icons.Filled.Menu, Icons.Outlined.Menu, "tab_more")
)

@Composable
fun NexbookAppShell(
    state: NexbookUiState,
    viewModel: NexbookViewModel,
    onRequestBiometric: (onSuccess: () -> Unit) -> Unit,
    onResetDemoData: () -> Unit = {},
    deepLinkTicketId: String? = null,
    onConsumeDeepLinkTicket: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var unlockedSession by remember(state.uid) { mutableStateOf(false) }

    if (state.preferences.appLockEnabled && state.preferences.hasPinConfigured && !unlockedSession) {
        AppLockOverlay(
            biometricEnabled = state.preferences.biometricEnabled,
            onVerifyPin = { pin -> viewModel.verifyPin(pin) },
            onRequestBiometric = { onRequestBiometric { unlockedSession = true } },
            onUnlocked = { unlockedSession = true }
        )
        return
    }

    if (state.isLoading) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            CircularProgressIndicator()
        }
        return
    }

    // First-time company onboarding gate
    val nonArchivedCompanies = state.companies.filter { !it.archived }
    if (nonArchivedCompanies.isEmpty()) {
        CompanySetupScreen(
            uid = state.uid,
            existingCompany = null,
            isFirstCompany = true,
            onEncodeLogo = { uri -> viewModel.encodeImageUriToBase64(context, uri) },
            onSaveCompany = { draft -> viewModel.createCompany(draft) }
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val isTopTab = currentDest?.let { dest ->
        TOP_TABS.any { dest.hasRoute(it.route::class) }
    } ?: true

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(deepLinkTicketId, unlockedSession) {
        if (!deepLinkTicketId.isNullOrBlank() && (!state.preferences.appLockEnabled || unlockedSession)) {
            navController.navigate(NexbookRoute.SupportTicketDetail(deepLinkTicketId)) {
                launchSingleTop = true
            }
            onConsumeDeepLinkTicket()
        }
    }

    fun navigateTopTab(route: NexbookRoute) {
        navController.navigate(route) {
            popUpTo(NexbookRoute.Home) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun exitProductTourToDashboard() {
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        } else {
            navController.navigate(NexbookRoute.Home) {
                popUpTo<NexbookRoute.ProductTour> { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && isTopTab) {
                NavigationRail(
                    header = {
                        Box(modifier = Modifier.padding(vertical = 12.dp)) {
                            NexbookCompactBrandBadge(size = 38.dp)
                        }
                    },
                    modifier = Modifier.testTag("nexbook_nav_rail")
                ) {
                    val navStrings = com.nexbook.business.ui.i18n.LocalAppStrings.current
                    TOP_TABS.forEach { tab ->
                        val selected = currentDest?.hasRoute(tab.route::class) == true
                        val tabLabel = when (tab.route) {
                            NexbookRoute.Home -> navStrings.tabHome
                            NexbookRoute.Vouchers -> navStrings.tabVouchers
                            NexbookRoute.Reports -> navStrings.tabReports
                            NexbookRoute.Hub -> navStrings.tabHub
                            NexbookRoute.More -> navStrings.tabMore
                            else -> tab.label
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tabLabel) },
                            label = { Text(tabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                VerticalDivider()
            }

            val sem = LocalNexbookColors.current
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = if (isTopTab) WindowInsets.systemBars.union(WindowInsets.displayCutout) else WindowInsets(0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && isTopTab) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = sem.floatingNavBg,
                                border = BorderStroke(1.dp, sem.cardBorder),
                                shadowElevation = 12.dp,
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxWidth()
                                    .testTag("nexbook_bottom_nav")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    val navStrings = com.nexbook.business.ui.i18n.LocalAppStrings.current
                                    TOP_TABS.forEach { tab ->
                                        val selected = currentDest?.hasRoute(tab.route::class) == true
                                        val tabLabel = when (tab.route) {
                                            NexbookRoute.Home -> navStrings.tabHome
                                            NexbookRoute.Vouchers -> navStrings.tabVouchers
                                            NexbookRoute.Reports -> navStrings.tabReports
                                            NexbookRoute.Hub -> navStrings.tabHub
                                            NexbookRoute.More -> navStrings.tabMore
                                            else -> tab.label
                                        }
                                        val pillColor by animateColorAsState(
                                            targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            label = "bottom_nav_pill"
                                        )
                                        val contentTint by animateColorAsState(
                                            targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            label = "bottom_nav_tint"
                                        )
                                        Surface(
                                            color = pillColor,
                                            shape = RoundedCornerShape(22.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .clickable { navigateTopTab(tab.route) }
                                                .testTag(tab.testTag)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tabLabel,
                                                    tint = contentTint,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = tabLabel,
                                                    color = contentTint,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { innerPadding ->
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    val initialStartRoute = remember(state.uid) {
                        if (state.preferences.tourCompleted) NexbookRoute.Home else NexbookRoute.ProductTour
                    }
                    Column(modifier = Modifier.widthIn(max = 1080.dp).fillMaxSize()) {
                        if (state.session?.isDemo == true) {
                            DemoModeBanner(
                                onReset = onResetDemoData,
                                onExitDemo = onSignOut
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            NavHost(navController = navController, startDestination = initialStartRoute) {
                            composable<NexbookRoute.Home> {
                                HomeDashboardScreen(
                                    state = state,
                                    onSyncNow = viewModel::syncNow,
                                    onSwitchCompany = viewModel::switchCompany,
                                    onNewCompany = { navController.navigate(NexbookRoute.CompanySetup(null)) },
                                    onDateFilterChange = viewModel::setDateFilter,
                                    onQuickVoucher = { vt -> navController.navigate(NexbookRoute.VoucherEditor(null, vt.name)) },
                                    onOpenVoucher = { vid -> navController.navigate(NexbookRoute.VoucherDetail(vid)) },
                                    onOpenInventory = { navController.navigate(NexbookRoute.InventoryHome) },
                                    onOpenVouchersTab = { navigateTopTab(NexbookRoute.Vouchers) },
                                    onOpenReportsTab = { navigateTopTab(NexbookRoute.Reports) },
                                    onOpenPosTerminal = { navController.navigate(NexbookRoute.PosTerminal) },
                                    onOpenHubTab = { navigateTopTab(NexbookRoute.Hub) },
                                    onOpenReport = { rt -> navController.navigate(NexbookRoute.ReportDetail(rt.name)) },
                                    onOpenAccounts = { navController.navigate(NexbookRoute.AccountsList) },
                                    onOpenParties = { navController.navigate(NexbookRoute.PartiesList) },
                                    onOpenPosRegisters = { navController.navigate(NexbookRoute.PosRegisters) },
                                    onPlanBlocked = viewModel::postBanner,
                                    onOpenSupport = { navController.navigate(NexbookRoute.SupportTickets) },
                                    onOpenSupportTicket = { tid -> navController.navigate(NexbookRoute.SupportTicketDetail(tid)) },
                                    onMarkSupportNotificationRead = viewModel::markSupportNotificationRead,
                                    onMarkAllSupportNotificationsRead = viewModel::markAllSupportNotificationsRead,
                                    onOpenErpHub = { navController.navigate(NexbookRoute.ErpModulesHub) },
                                    onUpdateDashboardLayout = viewModel::setDashboardLayout
                                )
                            }

                            composable<NexbookRoute.Vouchers> {
                                VouchersScreen(
                                    state = state,
                                    onSyncNow = viewModel::syncNow,
                                    onNewVoucher = { vt -> navController.navigate(NexbookRoute.VoucherEditor(null, vt.name)) },
                                    onOpenVoucher = { vid -> navController.navigate(NexbookRoute.VoucherDetail(vid)) }
                                )
                            }

                            composable<NexbookRoute.Reports> {
                                ReportsHubScreen(
                                    state = state,
                                    onSyncNow = viewModel::syncNow,
                                    onDateFilterChange = viewModel::setDateFilter,
                                    onOpenReport = { rt -> navController.navigate(NexbookRoute.ReportDetail(rt.name)) },
                                    onOpenWhatsAppTemplates = { navController.navigate(NexbookRoute.WhatsAppTemplates) }
                                )
                            }

                            composable<NexbookRoute.Hub> {
                                HubScreen(
                                    state = state,
                                    onSyncNow = viewModel::syncNow,
                                    onOpenPosTerminal = { navController.navigate(NexbookRoute.PosTerminal) },
                                    onOpenPosRegisters = { navController.navigate(NexbookRoute.PosRegisters) },
                                    onOpenParties = { navController.navigate(NexbookRoute.PartiesList) },
                                    onOpenPartyDetail = { pid -> navController.navigate(NexbookRoute.PartyDetail(pid)) },
                                    onOpenInventory = { navController.navigate(NexbookRoute.InventoryHome) },
                                    onOpenAccounts = { navController.navigate(NexbookRoute.AccountsList) },
                                    onNewVoucher = { vt -> navController.navigate(NexbookRoute.VoucherEditor(null, vt.name)) },
                                    callbacks = HubMasterCallbacks(
                                        onSaveParty = viewModel::saveParty,
                                        onDeleteParty = viewModel::deleteParty,
                                        onSaveItem = viewModel::saveItem,
                                        onDeleteItem = viewModel::deleteItem,
                                        onSaveAccount = viewModel::saveAccount,
                                        onDeleteAccount = viewModel::deleteAccount,
                                        onSaveWarehouse = viewModel::saveWarehouse,
                                        onDeleteWarehouse = viewModel::deleteWarehouse,
                                        onSavePartyGroup = viewModel::savePartyGroup,
                                        onDeletePartyGroup = viewModel::deletePartyGroup,
                                        onSaveItemCategory = viewModel::saveItemCategory,
                                        onDeleteItemCategory = viewModel::deleteItemCategory,
                                        onSaveUnit = viewModel::saveUnitOfMeasure,
                                        onDeleteUnit = viewModel::deleteUnitOfMeasure,
                                        onSaveBrand = viewModel::saveBrand,
                                        onDeleteBrand = viewModel::deleteBrand,
                                        onSaveTaxRate = viewModel::saveTaxRate,
                                        onDeleteTaxRate = viewModel::deleteTaxRate,
                                        onSavePriceList = viewModel::savePriceList,
                                        onDeletePriceList = viewModel::deletePriceList,
                                        onSavePaymentMode = viewModel::savePaymentMode,
                                        onDeletePaymentMode = viewModel::deletePaymentMode,
                                        onSaveVoucherSeries = viewModel::saveVoucherSeries,
                                        onDeleteVoucherSeries = viewModel::deleteVoucherSeries,
                                        onSaveRegionalLocation = viewModel::saveRegionalLocation,
                                        onDeleteRegionalLocation = viewModel::deleteRegionalLocation,
                                        onEncodeImage = { uri -> viewModel.encodeImageUriToBase64(context, uri) }
                                    ),
                                    onOpenWhatsAppTemplates = { navController.navigate(NexbookRoute.WhatsAppTemplates) },
                                    onMessage = viewModel::postBanner
                                )
                            }

                            composable<NexbookRoute.More> {
                                MoreScreen(
                                    state = state,
                                    onSyncNow = viewModel::syncNow,
                                    onOpenCompanies = { navController.navigate(NexbookRoute.CompaniesList) },
                                    onEditActiveCompany = { cid -> navController.navigate(NexbookRoute.CompanySetup(cid)) },
                                    onOpenPosRegisters = { navController.navigate(NexbookRoute.PosRegisters) },
                                    onOpenTeam = { navController.navigate(NexbookRoute.TeamAndRoles) },
                                    onOpenWhatsAppTemplates = { navController.navigate(NexbookRoute.WhatsAppTemplates) },
                                    onOpenDocumentsCsv = { navController.navigate(NexbookRoute.DocumentsAndImportExport) },
                                    onOpenBackupRestore = { navController.navigate(NexbookRoute.BackupAndRestore) },
                                    onOpenAuditHistory = { navController.navigate(NexbookRoute.AuditHistory) },
                                    onOpenSecurity = { navController.navigate(NexbookRoute.SecuritySettings) },
                                    onOpenPreferences = { navController.navigate(NexbookRoute.PreferencesSettings) },
                                    onOpenHelp = { navController.navigate(NexbookRoute.HelpAndAbout) },
                                    onOpenTour = { navController.navigate(NexbookRoute.ProductTour) },
                                    onResetDemoData = onResetDemoData,
                                    onSignOut = onSignOut,
                                    onPlanBlocked = viewModel::postBanner,
                                    onOpenSupport = { navController.navigate(NexbookRoute.SupportTickets) },
                                    onOpenErpHub = { navController.navigate(NexbookRoute.ErpModulesHub) },
                                    onOpenErpProfile = { navController.navigate(NexbookRoute.CompanyProfileConfig) }
                                )
                            }

                            composable<NexbookRoute.CompanySetup> { entry ->
                                val route = entry.toRoute<NexbookRoute.CompanySetup>()
                                val existing = route.companyId?.let { id -> state.companies.firstOrNull { it.id == id } }
                                CompanySetupScreen(
                                    uid = state.uid,
                                    existingCompany = existing,
                                    isFirstCompany = false,
                                    onEncodeLogo = { uri -> viewModel.encodeImageUriToBase64(context, uri) },
                                    onSaveCompany = { payload ->
                                        if (existing != null) viewModel.updateCompany(payload) { navController.popBackStack() }
                                        else viewModel.createCompany(payload) { navController.popBackStack() }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<NexbookRoute.CompaniesList> {
                                CompaniesListScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSwitchCompany = viewModel::switchCompany,
                                    onNewCompany = { navController.navigate(NexbookRoute.CompanySetup(null)) },
                                    onEditCompany = { cid -> navController.navigate(NexbookRoute.CompanySetup(cid)) },
                                    onUpdateCompany = { viewModel.updateCompany(it) }
                                )
                            }

                            composable<NexbookRoute.VoucherEditor> { entry ->
                                val route = entry.toRoute<NexbookRoute.VoucherEditor>()
                                val initType = enumValueOrDefault(route.initialType, VoucherType.SALES_INVOICE)
                                VoucherEditorScreen(
                                    state = state,
                                    voucherId = route.voucherId,
                                    initialType = initType,
                                    onBack = { navController.popBackStack() },
                                    onSave = { v, l ->
                                        viewModel.saveVoucher(v, l) { saved ->
                                            navController.popBackStack()
                                            navController.navigate(NexbookRoute.VoucherDetail(saved.id))
                                        }
                                    }
                                )
                            }

                            composable<NexbookRoute.VoucherDetail> { entry ->
                                val route = entry.toRoute<NexbookRoute.VoucherDetail>()
                                VoucherDetailScreen(
                                    state = state,
                                    voucherId = route.voucherId,
                                    onBack = { navController.popBackStack() },
                                    onEditDraft = { v -> navController.navigate(NexbookRoute.VoucherEditor(v.id, v.voucherType.name)) },
                                    onReverseVoucher = viewModel::reverseVoucher,
                                    onCancelVoucher = viewModel::cancelVoucher,
                                    onDeleteDraft = { vid -> viewModel.deleteDraftVoucher(vid) { navController.popBackStack() } },
                                    onConvertQuotation = { q, _ ->
                                        viewModel.convertQuotationToSalesInvoice(q) { created ->
                                            navController.navigate(NexbookRoute.VoucherDetail(created.id))
                                        }
                                    },
                                    onIncrementReprint = viewModel::incrementReprintCount,
                                    onMessage = viewModel::postBanner
                                )
                            }

                            composable<NexbookRoute.ReportDetail> { entry ->
                                val route = entry.toRoute<NexbookRoute.ReportDetail>()
                                val rt = enumValueOrDefault(route.reportType, ReportType.PROFIT_AND_LOSS)
                                ReportDetailScreen(
                                    state = state,
                                    reportType = rt,
                                    onDateFilterChange = viewModel::setDateFilter,
                                    onBack = { navController.popBackStack() },
                                    onMessage = viewModel::postBanner
                                )
                            }

                            composable<NexbookRoute.PartiesList> {
                                PartiesListScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenParty = { pid -> navController.navigate(NexbookRoute.PartyDetail(pid)) },
                                    onSaveParty = viewModel::saveParty,
                                    onDeleteParty = viewModel::deleteParty,
                                    onMessage = viewModel::postBanner,
                                    onOpenWhatsAppTemplates = { navController.navigate(NexbookRoute.WhatsAppTemplates) }
                                )
                            }

                            composable<NexbookRoute.PartyDetail> { entry ->
                                val route = entry.toRoute<NexbookRoute.PartyDetail>()
                                PartyDetailScreen(
                                    state = state,
                                    partyId = route.partyId,
                                    onBack = { navController.popBackStack() },
                                    onSaveParty = viewModel::saveParty,
                                    onOpenVoucher = { vid -> navController.navigate(NexbookRoute.VoucherDetail(vid)) },
                                    onMessage = viewModel::postBanner,
                                    onDeleteParty = viewModel::deleteParty,
                                    onOpenWhatsAppTemplates = { navController.navigate(NexbookRoute.WhatsAppTemplates) }
                                )
                            }

                            composable<NexbookRoute.InventoryHome> {
                                InventoryScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveItem = viewModel::saveItem,
                                    onSaveWarehouse = viewModel::saveWarehouse,
                                    onEncodeImage = { uri -> viewModel.encodeImageUriToBase64(context, uri) },
                                    onMessage = viewModel::postBanner,
                                    onDeleteItem = viewModel::deleteItem,
                                    onDeleteWarehouse = viewModel::deleteWarehouse
                                )
                            }

                            composable<NexbookRoute.AccountsList> {
                                AccountsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveAccount = viewModel::saveAccount,
                                    onDeleteAccount = viewModel::deleteAccount,
                                    onMessage = viewModel::postBanner
                                )
                            }

                            composable<NexbookRoute.PosTerminal> {
                                PosTerminalScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenRegisters = { navController.navigate(NexbookRoute.PosRegisters) },
                                    onOpenShift = viewModel::openPosShift,
                                    onCompleteSale = viewModel::completePosSale,
                                    onCompleteReturn = viewModel::completePosReturn,
                                    onIncrementReprint = viewModel::incrementReprintCount,
                                    onHoldCart = viewModel::holdPosCart,
                                    onDeleteHeldCart = viewModel::deleteSuspendedCart,
                                    onMessage = viewModel::postBanner
                                )
                            }

                            composable<NexbookRoute.PosRegisters> {
                                PosRegistersScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveRegister = viewModel::savePosRegister,
                                    onOpenShift = viewModel::openPosShift,
                                    onCloseShift = viewModel::closePosShift,
                                    onRecordCashMovement = viewModel::recordRegisterCashMovement
                                )
                            }

                            composable<NexbookRoute.WhatsAppTemplates> {
                                WhatsAppTemplatesScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveTemplate = viewModel::saveWhatsAppTemplate,
                                    onResetSingle = viewModel::resetWhatsAppTemplate,
                                    onResetAll = viewModel::resetAllWhatsAppTemplates
                                )
                            }

                            composable<NexbookRoute.TeamAndRoles> {
                                TeamAndRolesScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveMember = viewModel::saveTeamMember,
                                    onDeleteMember = viewModel::deleteTeamMember
                                )
                            }

                            composable<NexbookRoute.DocumentsAndImportExport> {
                                DocumentsAndImportExportScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onImportParties = { list -> list.forEach { viewModel.saveParty(it) } },
                                    onImportItems = { list -> list.forEach { viewModel.saveItem(it) } },
                                    onMessage = viewModel::postBanner
                                )
                            }

                            composable<NexbookRoute.BackupAndRestore> {
                                BackupAndRestoreScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onExportBackupJson = viewModel::exportBackupJson,
                                    onRestoreBackupJson = viewModel::restoreBackupJson,
                                    onMessage = viewModel::postBanner
                                )
                            }

                            composable<NexbookRoute.AuditHistory> {
                                AuditHistoryScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<NexbookRoute.SecuritySettings> {
                                SecuritySettingsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onConfigurePin = { pin, lock, bio -> viewModel.configurePin(pin, lock, bio) },
                                    onUpdateLock = viewModel::updateAppLockSettings,
                                    onClearPin = viewModel::clearPinAndDisableLock
                                )
                            }

                            composable<NexbookRoute.PreferencesSettings> {
                                PreferencesSettingsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onThemeChange = viewModel::setThemeMode,
                                    onLowStockAlertsChange = viewModel::setLowStockAlerts,
                                    onSyncNow = viewModel::syncNow,
                                    onSupportAlertsChange = viewModel::setSupportAlerts,
                                    onLanguageChange = viewModel::setLanguageCode
                                )
                            }

                            composable<NexbookRoute.SupportTickets> {
                                SupportTicketsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenTicket = { tid -> navController.navigate(NexbookRoute.SupportTicketDetail(tid)) },
                                    onStageAttachments = viewModel::stageSupportAttachments,
                                    onRemoveStagedAttachment = viewModel::removeStagedSupportAttachment,
                                    onClearStagedAttachments = viewModel::clearStagedSupportAttachments,
                                    onCreateTicket = viewModel::createSupportTicket
                                )
                            }

                            composable<NexbookRoute.SupportTicketDetail> { entry ->
                                val route = entry.toRoute<NexbookRoute.SupportTicketDetail>()
                                SupportTicketDetailScreen(
                                    state = state,
                                    ticketId = route.ticketId,
                                    onBack = { navController.popBackStack() },
                                    onEnterTicket = { tid -> viewModel.openSupportTicket(tid) },
                                    onLeaveTicket = { viewModel.openSupportTicket(null) },
                                    onStageAttachments = viewModel::stageSupportAttachments,
                                    onRemoveStagedAttachment = viewModel::removeStagedSupportAttachment,
                                    onSendMessage = viewModel::sendSupportMessage,
                                    onRetryMessage = viewModel::retrySupportMessage,
                                    onUpdateStatus = viewModel::updateSupportTicketStatus,
                                    onRenderPdfPreview = { att -> viewModel.renderPdfPreview(att) },
                                    onOpenAttachmentExternally = viewModel::openAttachmentExternally
                                )
                            }

                            composable<NexbookRoute.HelpAndAbout> {
                                HelpAndAboutScreen(onBack = { navController.popBackStack() })
                            }

                            composable<NexbookRoute.ProductTour> {
                                ProductTourScreen(
                                    onBack = { exitProductTourToDashboard() },
                                    onFinishTour = {
                                        viewModel.setTourCompleted(true)
                                        exitProductTourToDashboard()
                                    },
                                    onExploreLater = {
                                        if (navController.previousBackStackEntry != null) {
                                            navController.popBackStack()
                                        } else {
                                            navController.navigate(NexbookRoute.Home) {
                                                popUpTo<NexbookRoute.ProductTour> { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    onOpenFeature = { feature ->
                                        viewModel.setTourCompleted(true)
                                        when (feature) {
                                            ProductTourFeature.MULTI_COMPANY -> navController.navigate(NexbookRoute.CompaniesList) {
                                                popUpTo<NexbookRoute.ProductTour> { inclusive = true }
                                            }
                                            ProductTourFeature.DOUBLE_ENTRY_VOUCHERS -> {
                                                navController.navigate(NexbookRoute.Home) {
                                                    popUpTo<NexbookRoute.ProductTour> { inclusive = true }
                                                }
                                                navController.navigate(NexbookRoute.Vouchers) { launchSingleTop = true }
                                            }
                                            ProductTourFeature.POS_TERMINAL -> navController.navigate(NexbookRoute.PosTerminal) {
                                                popUpTo<NexbookRoute.ProductTour> { inclusive = true }
                                            }
                                            ProductTourFeature.REPORTS_PDF_WHATSAPP -> {
                                                navController.navigate(NexbookRoute.Home) {
                                                    popUpTo<NexbookRoute.ProductTour> { inclusive = true }
                                                }
                                                navController.navigate(NexbookRoute.Reports) { launchSingleTop = true }
                                            }
                                        }
                                    }
                                )
                            }

                            composable<NexbookRoute.ErpModulesHub> {
                                com.nexbook.business.ui.screens.erp.ErpModulesHubScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenProfileConfig = { navController.navigate(NexbookRoute.CompanyProfileConfig) },
                                    onOpenFinance = { navController.navigate(NexbookRoute.ErpFinance) },
                                    onOpenSalesProcurement = { navController.navigate(NexbookRoute.ErpSalesProcurement) },
                                    onOpenOperations = { navController.navigate(NexbookRoute.ErpOperations) },
                                    onOpenAutomationBi = { navController.navigate(NexbookRoute.ErpAutomationBi) },
                                    onOpenPosTerminal = { navController.navigate(NexbookRoute.PosTerminal) },
                                    onOpenInventory = { navController.navigate(NexbookRoute.InventoryHome) },
                                    onOpenReports = { navigateTopTab(NexbookRoute.Reports) },
                                    onSwitchBranch = viewModel::switchActiveBranch,
                                    onBlockedMessage = viewModel::postBanner
                                )
                            }

                            composable<NexbookRoute.CompanyProfileConfig> {
                                com.nexbook.business.ui.screens.erp.CompanyProfileConfigScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveConfig = { cfg ->
                                        viewModel.saveCompanyErpConfig(cfg) { navController.popBackStack() }
                                    }
                                )
                            }

                            composable<NexbookRoute.ErpFinance> {
                                com.nexbook.business.ui.screens.erp.ErpModuleGate(
                                    title = "Advanced Finance",
                                    modules = listOf(
                                        com.nexbook.business.domain.erp.ErpModuleId.ADVANCED_FINANCE,
                                        com.nexbook.business.domain.erp.ErpModuleId.MULTI_CURRENCY
                                    ),
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenConfig = { navController.navigate(NexbookRoute.CompanyProfileConfig) }
                                ) {
                                    com.nexbook.business.ui.screens.erp.ErpFinanceWorkspaceScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() },
                                        onSaveRecord = { cid, kind, id, title, code, status, jsonPayload, perm ->
                                            viewModel.saveErpRecord(cid, kind, id, state.resolvedErpConfig.activeBranchId, title, code, status, jsonPayload, perm)
                                        },
                                        onDeleteRecord = { cid, id, kind ->
                                            viewModel.deleteErpRecord(cid, id, kind)
                                        }
                                    )
                                }
                            }

                            composable<NexbookRoute.ErpSalesProcurement> {
                                com.nexbook.business.ui.screens.erp.ErpModuleGate(
                                    title = "CRM & Procurement",
                                    modules = listOf(
                                        com.nexbook.business.domain.erp.ErpModuleId.CRM_PIPELINE,
                                        com.nexbook.business.domain.erp.ErpModuleId.PROCUREMENT_RFQ
                                    ),
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenConfig = { navController.navigate(NexbookRoute.CompanyProfileConfig) }
                                ) {
                                    com.nexbook.business.ui.screens.erp.ErpSalesProcurementScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() },
                                        onSaveRecord = { cid, kind, id, title, code, status, jsonPayload, perm ->
                                            viewModel.saveErpRecord(cid, kind, id, state.resolvedErpConfig.activeBranchId, title, code, status, jsonPayload, perm)
                                        },
                                        onDeleteRecord = { cid, id, kind ->
                                            viewModel.deleteErpRecord(cid, id, kind)
                                        }
                                    )
                                }
                            }

                            composable<NexbookRoute.ErpOperations> {
                                com.nexbook.business.ui.screens.erp.ErpModuleGate(
                                    title = "Operations & People",
                                    modules = listOf(
                                        com.nexbook.business.domain.erp.ErpModuleId.MANUFACTURING_BOM,
                                        com.nexbook.business.domain.erp.ErpModuleId.PROJECTS_SERVICES,
                                        com.nexbook.business.domain.erp.ErpModuleId.HR_PAYROLL
                                    ),
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenConfig = { navController.navigate(NexbookRoute.CompanyProfileConfig) }
                                ) {
                                    com.nexbook.business.ui.screens.erp.ErpOperationsScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() },
                                        onSaveRecord = { cid, kind, id, title, code, status, jsonPayload, perm ->
                                            viewModel.saveErpRecord(cid, kind, id, state.resolvedErpConfig.activeBranchId, title, code, status, jsonPayload, perm)
                                        },
                                        onDeleteRecord = { cid, id, kind ->
                                            viewModel.deleteErpRecord(cid, id, kind)
                                        }
                                    )
                                }
                            }

                            composable<NexbookRoute.ErpAutomationBi> {
                                com.nexbook.business.ui.screens.erp.ErpModuleGate(
                                    title = "Automation & BI",
                                    modules = listOf(
                                        com.nexbook.business.domain.erp.ErpModuleId.BI_INSIGHTS,
                                        com.nexbook.business.domain.erp.ErpModuleId.AUTOMATION_APPROVALS
                                    ),
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenConfig = { navController.navigate(NexbookRoute.CompanyProfileConfig) }
                                ) {
                                    com.nexbook.business.ui.screens.erp.ErpAutomationBiScreen(
                                        state = state,
                                        onBack = { navController.popBackStack() },
                                        onSaveRecord = { cid, kind, id, title, code, status, jsonPayload, perm ->
                                            viewModel.saveErpRecord(cid, kind, id, state.resolvedErpConfig.activeBranchId, title, code, status, jsonPayload, perm)
                                        },
                                        onDeleteRecord = { cid, id, kind ->
                                            viewModel.deleteErpRecord(cid, id, kind)
                                        }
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

@Composable
private fun DemoModeBanner(
    onReset: () -> Unit,
    onExitDemo: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("demo_mode_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                Icons.Filled.Science,
                contentDescription = "Demo Mode",
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "DEMO MODE • Interactive Sample Sandbox",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onReset,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("demo_reset_banner_button")
            ) {
                Text("Reset")
            }
            TextButton(
                onClick = onExitDemo,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("demo_exit_banner_button")
            ) {
                Text("Exit Demo")
            }
        }
    }
}
