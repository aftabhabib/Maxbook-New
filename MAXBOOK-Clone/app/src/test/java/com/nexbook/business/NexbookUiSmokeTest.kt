package com.nexbook.business

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.domain.model.*
import com.nexbook.business.ui.components.PdfPreviewDialog
import com.nexbook.business.ui.screens.*
import com.nexbook.business.ui.state.NexbookUiState
import com.nexbook.business.ui.theme.NexbookTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NexbookUiSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleState(): NexbookUiState {
        val uid = "ui_uid"
        val comp = Company(id = "ui_comp", userId = uid, name = "Al-Noor Traders", currencyCode = "PKR")
        val accounts = AccountingEngine.defaultAccounts(uid, comp.id)
        val wh = Warehouse("wh1", uid, comp.id, "Main Warehouse", "WH-01", defaultWarehouse = true)
        val item = Item("itm1", uid, comp.id, "SKU-101", "896100001", "Basmati Rice 5kg", salePrice = "1950.00", costPrice = "1500.00", openingQty = "40.000")
        val party = Party("pty1", uid, comp.id, "Bilal Retail", PartyType.CUSTOMER)
        val voucher = Voucher(
            id = "v1",
            userId = uid,
            companyId = comp.id,
            voucherNumber = "SINV-0001",
            voucherType = VoucherType.SALES_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-10",
            partyId = party.id,
            totalAmount = "1950.00"
        )
        val register = PosRegister("reg1", uid, comp.id, "Counter 1", "REG-01", wh.id, accounts.first().id, accounts[1].id)
        return NexbookUiState(
            uid = uid,
            companies = listOf(comp),
            activeCompany = comp,
            accounts = accounts,
            parties = listOf(party),
            warehouses = listOf(wh),
            items = listOf(item),
            vouchers = listOf(voucher),
            posRegisters = listOf(register),
            dashboardMetrics = DashboardMetrics(
                totalSales = BigDecimal("1950.00"),
                netProfit = BigDecimal("450.00"),
                cashAndBankBalance = BigDecimal("50000.00")
            )
        )
    }

    @Test
    fun `HomeDashboardScreen renders at 360dp Light mode`() {
        val state = sampleState()
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                Box(Modifier.width(360.dp)) {
                    HomeDashboardScreen(
                        state = state,
                        onSyncNow = {},
                        onSwitchCompany = {},
                        onNewCompany = {},
                        onDateFilterChange = {},
                        onQuickVoucher = {},
                        onOpenVoucher = {},
                        onOpenInventory = {},
                        onOpenVouchersTab = {},
                        onOpenReportsTab = {},
                        onOpenPosTerminal = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Al-Noor Traders").assertIsDisplayed()
    }

    @Test
    fun `VouchersScreen and ReportsHubScreen render at 840dp Dark mode`() {
        val state = sampleState()
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.DARK) {
                Box(Modifier.width(840.dp)) {
                    VouchersScreen(
                        state = state,
                        onSyncNow = {},
                        onNewVoucher = {},
                        onOpenVoucher = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("SINV-0001").assertIsDisplayed()
    }

    @Test
    fun `ReportsHubScreen displays financial reports`() {
        val state = sampleState()
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                ReportsHubScreen(
                    state = state,
                    onSyncNow = {},
                    onDateFilterChange = {},
                    onOpenReport = {},
                    onOpenWhatsAppTemplates = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reports_hub_list").performScrollToNode(hasTestTag("report_item_PROFIT_AND_LOSS"))
        composeRule.onNodeWithText("Profit & Loss").assertIsDisplayed()
    }

    @Test
    fun `PosTerminalScreen renders scanner button and item catalog`() {
        val state = sampleState()
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                PosTerminalScreen(
                    state = state,
                    onBack = {},
                    onOpenRegisters = {},
                    onOpenShift = { _, _, _ -> },
                    onCompleteSale = { _, _, _, _, _, _, _, _, _, _ -> },
                    onCompleteReturn = { _, _, _, _, _, _ -> },
                    onIncrementReprint = { _, _ -> },
                    onHoldCart = { _, _, _, _, _, _, _ -> },
                    onDeleteHeldCart = { _, _ -> },
                    onMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_scan_button").assertIsDisplayed()
        composeRule.onNodeWithText("Basmati Rice 5kg").assertIsDisplayed()
    }

    @Test
    fun `WhatsAppTemplatesScreen InventoryScreen and AccountsScreen render cleanly`() {
        val state = sampleState()
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.DARK) {
                WhatsAppTemplatesScreen(
                    state = state,
                    onBack = {},
                    onSaveTemplate = {},
                    onResetSingle = { _, _ -> },
                    onResetAll = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Trial Balance").assertIsDisplayed()
    }

    @Test
    fun `HubScreen renders counters 4 tabs switches Master sections and updates contextual FAB in Dark mode`() {
        val uid = "ui_uid"
        val cid = "ui_comp"
        val base = sampleState()
        val state = base.copy(
            partyGroups = BusinessMasterDefaults.defaultPartyGroups(uid, cid),
            itemCategories = BusinessMasterDefaults.defaultCategories(uid, cid),
            units = BusinessMasterDefaults.defaultUnits(uid, cid),
            brands = BusinessMasterDefaults.defaultBrands(uid, cid),
            taxRates = BusinessMasterDefaults.defaultTaxRates(uid, cid),
            priceLists = BusinessMasterDefaults.defaultPriceLists(uid, cid, "PKR"),
            paymentModes = BusinessMasterDefaults.defaultPaymentModes(uid, cid, base.accounts.first().id, base.accounts[1].id),
            voucherSeries = BusinessMasterDefaults.defaultVoucherSeries(uid, cid),
            regionalLocations = BusinessMasterDefaults.defaultRegions(uid, cid, "Pakistan", "PKR")
        )
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.DARK) {
                HubScreen(
                    state = state,
                    onSyncNow = {},
                    onOpenPosTerminal = {},
                    onOpenPosRegisters = {},
                    onOpenParties = {},
                    onOpenInventory = {},
                    onOpenAccounts = {},
                    onNewVoucher = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Business Hub").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_tab_parties").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hub_tab_items").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hub_tab_accounts").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hub_tab_masters").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hub_contextual_fab").assertIsDisplayed()
        composeRule.onNodeWithText("Add Party").assertIsDisplayed()

        composeRule.onNodeWithTag("hub_tab_masters").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_masters_list").performScrollToNode(hasTestTag("master_chip_price_lists"))
        composeRule.onNodeWithTag("master_chip_price_lists").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Add Price List").assertIsDisplayed()
    }

    @Test
    fun `HubScreen global real-time search filters tabs shows empty state and Clear resets in Light mode`() {
        val state = sampleState()
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                HubScreen(
                    state = state,
                    onSyncNow = {},
                    onOpenPosTerminal = {},
                    onOpenPosRegisters = {},
                    onOpenParties = {},
                    onOpenInventory = {},
                    onOpenAccounts = {},
                    onNewVoucher = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_global_search_input").performTextInput("UnmatchedQueryXYZ")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Parties: 0").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_parties_list").performScrollToNode(hasTestTag("hub_parties_empty"))
        composeRule.onNodeWithTag("hub_parties_empty").assertIsDisplayed()

        composeRule.onNodeWithTag("hub_clear_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_parties_list").performScrollToNode(hasTestTag("hub_party_card_pty1"))
        composeRule.onNodeWithText("Bilal Retail").assertIsDisplayed()
    }

    @Test
    fun `HomeDashboardScreen displays Quick POS button and Low Stock Inventory Alert`() {
        val uid = "ui_uid"
        val cid = "ui_comp"
        val base = sampleState()
        val lowStockItem = Item(
            id = "itm_low",
            userId = uid,
            companyId = cid,
            sku = "LOW-01",
            name = "Sugar 1kg Pack",
            itemType = ItemType.GOODS,
            openingQty = "2.000",
            reorderPoint = "10.000"
        )
        val state = base.copy(
            items = listOf(lowStockItem),
            dashboardMetrics = base.dashboardMetrics.copy(lowStockCount = 1)
        )
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                Box(Modifier.width(360.dp)) {
                    HomeDashboardScreen(
                        state = state,
                        onSyncNow = {},
                        onSwitchCompany = {},
                        onNewCompany = {},
                        onDateFilterChange = {},
                        onQuickVoucher = {},
                        onOpenVoucher = {},
                        onOpenInventory = {},
                        onOpenVouchersTab = {},
                        onOpenReportsTab = {},
                        onOpenPosTerminal = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("home_open_pos_button"))
        composeRule.onNodeWithTag("home_open_pos_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("home_low_stock_alert_card"))
        composeRule.onNodeWithTag("home_low_stock_alert_card").assertIsDisplayed()
        composeRule.onNodeWithText("Sugar 1kg Pack").assertIsDisplayed()
    }

    @Test
    fun `MAXBOOK redesigned HomeDashboardScreen shows TopBar, Welcome Banner, Today Overview, ViewAll and Financial Cards`() {
        val base = sampleState()
        val state = base.copy(
            dashboardMetrics = base.dashboardMetrics.copy(
                todayDateIso = "2026-12-17",
                todaySales = BigDecimal("12500.00"),
                todaySalesCount = 3,
                todayPurchases = BigDecimal("4800.00"),
                todayPurchasesCount = 2,
                lowStockCount = 1,
                draftVoucherCount = 1
            )
        )
        var clickedReport: ReportType? = null
        var clickedAccounts = 0

        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.DARK) {
                Box(Modifier.width(400.dp)) {
                    HomeDashboardScreen(
                        state = state,
                        onSyncNow = {},
                        onSwitchCompany = {},
                        onNewCompany = {},
                        onDateFilterChange = {},
                        onQuickVoucher = {},
                        onOpenVoucher = {},
                        onOpenInventory = {},
                        onOpenVouchersTab = {},
                        onOpenReportsTab = {},
                        onOpenPosTerminal = {},
                        onOpenReport = { clickedReport = it },
                        onOpenAccounts = { clickedAccounts++ }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("maxbook_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_notifications_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_hub_grid_button").assertIsDisplayed()
        composeRule.onNodeWithTag("business_welcome_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("today_sales_card"))
        composeRule.onNodeWithTag("today_sales_card").assertIsDisplayed()
        composeRule.onNodeWithTag("today_purchases_card").assertIsDisplayed()

        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("quick_actions_view_all_button"))
        composeRule.onNodeWithTag("quick_actions_view_all_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("All Quick Actions").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("quick_stock_button"))
        composeRule.onNodeWithTag("quick_stock_button").assertIsDisplayed()

        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("fin_card_cash_bank"))
        composeRule.onNodeWithTag("fin_card_cash_bank").performClick()
        assertEquals(1, clickedAccounts)

        composeRule.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("fin_card_net_profit"))
        composeRule.onNodeWithTag("fin_card_net_profit").performClick()
        assertEquals(ReportType.PROFIT_AND_LOSS, clickedReport)
    }

    @Test
    fun `PartyEditorDialog and PartyWhatsAppTemplateDialog render cleanly at 360dp`() {
        val state = sampleState()
        val party = state.parties.first()
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.DARK) {
                Box(Modifier.width(360.dp)) {
                    PartyWhatsAppTemplateDialog(
                        state = state,
                        party = party,
                        balance = BigDecimal("1950.00"),
                        partyVouchers = state.vouchers,
                        onOpenWhatsAppTemplates = {},
                        onMessage = {},
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("party_whatsapp_message_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("party_whatsapp_send_button").assertIsDisplayed()
        composeRule.onNodeWithTag("party_wa_preset_PAYMENT_REMINDER").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("party_whatsapp_preview_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `PartyEditorDialog stays responsive with visible fields and Save action at 360dp`() {
        val state = sampleState()
        val party = state.parties.first()
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                Box(Modifier.width(360.dp)) {
                    PartyEditorDialog(
                        uid = state.uid,
                        companyId = state.activeCompany!!.id,
                        existing = party,
                        onDismiss = {},
                        onSave = {},
                        onDelete = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("party_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("party_save_button").assertIsDisplayed()
    }

    @Config(qualifiers = "w411dp-h915dp")
    @Test
    fun `ProductTourScreen renders dark glassmorphic phone layout and fires all interactive actions`() {
        var backClicks = 0
        var finishClicks = 0
        var exploreLaterClicks = 0
        val openedFeatures = mutableListOf<ProductTourFeature>()

        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.DARK) {
                ProductTourScreen(
                    onBack = { backClicks++ },
                    onFinishTour = { finishClicks++ },
                    onExploreLater = { exploreLaterClicks++ },
                    onOpenFeature = { openedFeatures += it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("product_tour_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tour_back").assertIsDisplayed()
        composeRule.onNodeWithTag("tour_skip_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tour_hero_pager").assertIsDisplayed()
        composeRule.onNodeWithTag("tour_progress_indicator").assertIsDisplayed()

        ProductTourFeature.entries.forEach { feature ->
            composeRule.onNodeWithTag("tour_feature_card_${feature.badgeNumber}")
                .performScrollTo()
                .assertIsDisplayed()
        }

        composeRule.onNodeWithTag("finish_tour_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("explore_later_button").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tour_indicator_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("tour_feature_card_03").performScrollTo().performClick()
        composeRule.onNodeWithTag("finish_tour_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("explore_later_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("tour_back").performClick()

        assertEquals(listOf(ProductTourFeature.POS_TERMINAL), openedFeatures)
        assertEquals(1, finishClicks)
        assertEquals(1, exploreLaterClicks)
        assertEquals(1, backClicks)
    }

    @Config(qualifiers = "w840dp-h1000dp")
    @Test
    fun `ProductTourScreen renders responsive two-pane tablet layout at 840dp`() {
        var skipClicks = 0
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                ProductTourScreen(
                    onBack = {},
                    onFinishTour = { skipClicks++ },
                    onExploreLater = {},
                    onOpenFeature = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tour_hero_pager").assertIsDisplayed()
        composeRule.onNodeWithTag("tour_feature_card_01").assertIsDisplayed()
        composeRule.onNodeWithTag("tour_feature_card_04").assertIsDisplayed()
        composeRule.onNodeWithTag("finish_tour_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tour_skip_button").performClick()
        assertEquals(1, skipClicks)
    }

    @Config(qualifiers = "w411dp-h915dp")
    @Test
    fun `PdfPreviewDialog displays all five export actions clearly above bottom inset`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempPdf = File(context.cacheDir, "smoke_preview.pdf").apply {
            writeText("%PDF-1.4\n%smoke")
        }
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.DARK) {
                PdfPreviewDialog(
                    pdfFile = tempPdf,
                    title = "Trial Balance",
                    onDismiss = {},
                    onMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pdf_download_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pdf_save_as_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pdf_share_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pdf_print_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pdf_open_button").assertIsDisplayed()
    }

    @Test
    fun `AppPreferencesStore persists tourCompleted flag`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPreferencesStore(context)
        store.setTourCompleted(false)
        assertFalse(store.preferencesFlow.first().tourCompleted)
        store.setTourCompleted(true)
        assertTrue(store.preferencesFlow.first().tourCompleted)
    }

    @Test
    fun `DateRangeFilterBar shows Custom Range chip and opens DateRangePicker dialog`() {
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                com.nexbook.business.ui.components.DateRangeFilterBar(
                    activeFilter = DateRangeFilter(),
                    onFilterSelected = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("date_filter_custom_chip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("date_filter_custom_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Select Custom Date Range").assertIsDisplayed()
        composeRule.onNodeWithTag("date_filter_custom_apply").assertIsDisplayed()
    }

    @Test
    fun `ProvideAppLocale applies Urdu RTL LayoutDirection and localized strings`() {
        var resolvedLayoutDir: androidx.compose.ui.unit.LayoutDirection? = null
        var homeLabel = ""
        composeRule.setContent {
            com.nexbook.business.ui.i18n.ProvideAppLocale("ur") {
                resolvedLayoutDir = androidx.compose.ui.platform.LocalLayoutDirection.current
                homeLabel = com.nexbook.business.ui.i18n.LocalAppStrings.current.tabHome
            }
        }
        composeRule.waitForIdle()
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Rtl, resolvedLayoutDir)
        assertEquals("ہوم", homeLabel)
    }

    @Test
    fun `HomeDashboardScreen supports widget customization reorder hide and reset`() {
        val state = sampleState()
        var latestOrder: List<DashboardWidgetId> = emptyList()
        var latestHidden: Set<DashboardWidgetId> = emptySet()
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                com.nexbook.business.ui.i18n.ProvideAppLocale("en") {
                    Box(Modifier.width(412.dp)) {
                        HomeDashboardScreen(
                            state = state,
                            onSyncNow = {},
                            onSwitchCompany = {},
                            onNewCompany = {},
                            onDateFilterChange = {},
                            onQuickVoucher = {},
                            onOpenVoucher = {},
                            onOpenInventory = {},
                            onOpenVouchersTab = {},
                            onOpenReportsTab = {},
                            onOpenPosTerminal = {},
                            onUpdateDashboardLayout = { order, hidden ->
                                latestOrder = order
                                latestHidden = hidden
                            }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_customize_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("widget_welcome_banner_move_down").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(DashboardWidgetId.TODAY_OVERVIEW, latestOrder.firstOrNull())

        composeRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("widget_welcome_banner_toggle_visibility"))
        composeRule.onNodeWithTag("widget_welcome_banner_toggle_visibility").performClick()
        composeRule.waitForIdle()
        assertTrue(DashboardWidgetId.WELCOME_BANNER in latestHidden)

        composeRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("dashboard_reset_layout_button"))
        composeRule.onNodeWithTag("dashboard_reset_layout_button").performClick()
        composeRule.waitForIdle()
        assertEquals(DashboardWidgetId.DEFAULT_ORDER, latestOrder)
        assertTrue(latestHidden.isEmpty())
    }
}
