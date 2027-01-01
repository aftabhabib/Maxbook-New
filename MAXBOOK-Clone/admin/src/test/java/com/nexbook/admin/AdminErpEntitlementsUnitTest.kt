package com.nexbook.admin

import com.nexbook.admin.data.local.toEntity
import com.nexbook.admin.domain.PlanDefaults
import com.nexbook.admin.domain.SubscriptionPlanTier
import org.junit.Assert.*
import org.junit.Test

class AdminErpEntitlementsUnitTest {

    @Test
    fun defaultPlans_defineProgressiveErp2Capabilities() {
        val plans = PlanDefaults.defaultPlans(now = 1_700_000_000_000L).associateBy { it.tier }

        val lite = plans.getValue(SubscriptionPlanTier.LITE)
        assertEquals(1, lite.maxBranches)
        assertFalse(lite.crmEnabled)
        assertFalse(lite.procurementEnabled)
        assertFalse(lite.manufacturingEnabled)
        assertFalse(lite.hrPayrollEnabled)
        assertFalse(lite.projectsEnabled)
        assertFalse(lite.advancedFinanceEnabled)
        assertTrue(lite.biAnalyticsEnabled)
        assertFalse(lite.automationEnabled)

        val pro = plans.getValue(SubscriptionPlanTier.PRO)
        assertEquals(3, pro.maxBranches)
        assertTrue(pro.crmEnabled)
        assertTrue(pro.procurementEnabled)
        assertFalse(pro.manufacturingEnabled)
        assertFalse(pro.hrPayrollEnabled)
        assertTrue(pro.projectsEnabled)
        assertTrue(pro.advancedFinanceEnabled)
        assertTrue(pro.biAnalyticsEnabled)
        assertFalse(pro.automationEnabled)

        val max = plans.getValue(SubscriptionPlanTier.MAX)
        assertEquals(-1, max.maxBranches)
        assertTrue(max.crmEnabled)
        assertTrue(max.procurementEnabled)
        assertTrue(max.manufacturingEnabled)
        assertTrue(max.hrPayrollEnabled)
        assertTrue(max.projectsEnabled)
        assertTrue(max.advancedFinanceEnabled)
        assertTrue(max.biAnalyticsEnabled)
        assertTrue(max.automationEnabled)
    }

    @Test
    fun planEntityMapper_roundTripsAllErp2Fields() {
        val original = PlanDefaults.defaultPlans().first { it.tier == SubscriptionPlanTier.MAX }.copy(
            maxBranches = 12,
            manufacturingEnabled = true,
            hrPayrollEnabled = false,
            automationEnabled = true
        )
        val roundTripped = original.toEntity().toDomain()

        assertEquals(12, roundTripped.maxBranches)
        assertTrue(roundTripped.crmEnabled)
        assertTrue(roundTripped.procurementEnabled)
        assertTrue(roundTripped.manufacturingEnabled)
        assertFalse(roundTripped.hrPayrollEnabled)
        assertTrue(roundTripped.projectsEnabled)
        assertTrue(roundTripped.advancedFinanceEnabled)
        assertTrue(roundTripped.biAnalyticsEnabled)
        assertTrue(roundTripped.automationEnabled)
    }
}
