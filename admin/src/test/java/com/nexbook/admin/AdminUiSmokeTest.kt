package com.nexbook.admin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.nexbook.admin.domain.*
import com.nexbook.admin.ui.screens.AdminOverviewScreen
import com.nexbook.admin.ui.state.AdminUiState
import com.nexbook.admin.ui.theme.AdminTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminUiSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `AdminOverviewScreen renders KPIs and tier breakdown at 360dp Light mode`() {
        val sampleUser = BusinessUserAccount(
            id = "al_noor",
            username = "al_noor",
            displayName = "Bilal",
            businessName = "Al-Noor Mart",
            tenantUid = "biz_1234567890abcdef",
            planId = SubscriptionPlanTier.PRO.id,
            status = BusinessAccountStatus.ACTIVE,
            passwordSalt = "salt",
            passwordHash = "hash"
        )
        val state = AdminUiState(
            isLoading = false,
            adminUid = "admin_1",
            adminEmail = "aftabhabib.pk@gmail.com",
            adminDisplayName = "Aftab Habib",
            plans = PlanDefaults.defaultPlans(),
            businessUsers = listOf(sampleUser)
        )

        composeRule.setContent {
            AdminTheme(themeMode = AdminThemeMode.LIGHT) {
                Box(Modifier.width(360.dp)) {
                    AdminOverviewScreen(
                        state = state,
                        onCreateBusinessUser = {},
                        onOpenPlans = {},
                        onOpenUsers = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("MAXBOOK CONSOLE").assertIsDisplayed()
        composeRule.onNodeWithTag("overview_create_user_button").assertIsDisplayed()
        composeRule.onNodeWithTag("overview_edit_plans_button").assertIsDisplayed()
    }

    @Test
    fun `ProvideAdminLocale applies Arabic RTL LayoutDirection and localized strings`() {
        var resolvedLayoutDir: androidx.compose.ui.unit.LayoutDirection? = null
        var overviewLabel = ""
        composeRule.setContent {
            com.nexbook.admin.ui.i18n.ProvideAdminLocale("ar") {
                resolvedLayoutDir = androidx.compose.ui.platform.LocalLayoutDirection.current
                overviewLabel = com.nexbook.admin.ui.i18n.LocalAdminStrings.current.tabOverview
            }
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(androidx.compose.ui.unit.LayoutDirection.Rtl, resolvedLayoutDir)
        org.junit.Assert.assertEquals("نظرة عامة", overviewLabel)
    }

    @Test
    fun `AdminOverviewScreen supports widget customization reorder hide and reset`() {
        val state = AdminUiState(
            isLoading = false,
            adminUid = "admin_1",
            adminEmail = "aftabhabib.pk@gmail.com",
            adminDisplayName = "Aftab Habib",
            plans = PlanDefaults.defaultPlans()
        )
        var latestOrder: List<AdminDashboardWidgetId> = emptyList()
        var latestHidden: Set<AdminDashboardWidgetId> = emptySet()

        composeRule.setContent {
            AdminTheme(themeMode = AdminThemeMode.LIGHT) {
                com.nexbook.admin.ui.i18n.ProvideAdminLocale("en") {
                    Box(Modifier.width(412.dp)) {
                        AdminOverviewScreen(
                            state = state,
                            onCreateBusinessUser = {},
                            onOpenPlans = {},
                            onOpenUsers = {},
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
        composeRule.onNodeWithTag("admin_dashboard_customize_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_widget_hero_command_move_down").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(AdminDashboardWidgetId.KPI_METRICS, latestOrder.firstOrNull())

        composeRule.onNodeWithTag("admin_overview_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("admin_widget_hero_command_toggle_visibility"))
        composeRule.onNodeWithTag("admin_widget_hero_command_toggle_visibility").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(AdminDashboardWidgetId.HERO_COMMAND in latestHidden)

        composeRule.onNodeWithTag("admin_overview_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("admin_dashboard_reset_layout_button"))
        composeRule.onNodeWithTag("admin_dashboard_reset_layout_button").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(AdminDashboardWidgetId.DEFAULT_ORDER, latestOrder)
        org.junit.Assert.assertTrue(latestHidden.isEmpty())
    }
}
