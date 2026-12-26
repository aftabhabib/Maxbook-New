package com.nexbook.admin

import com.nexbook.admin.domain.AdminAccount
import com.nexbook.admin.domain.AdminAccountType
import com.nexbook.admin.domain.AdminAccountingDefaults
import com.nexbook.admin.domain.AdminAccountingEngine
import com.nexbook.admin.domain.AdminInvoice
import com.nexbook.admin.domain.AdminInvoiceStatus
import com.nexbook.admin.domain.AdminJournalEntry
import com.nexbook.admin.domain.AdminJournalLine
import com.nexbook.admin.domain.AdminMoney
import com.nexbook.admin.domain.AdminPhoneHelper
import com.nexbook.admin.domain.BusinessAccountStatus
import com.nexbook.admin.domain.BusinessUserAccount
import com.nexbook.admin.domain.PasswordSecurity
import com.nexbook.admin.domain.PlanBillingCycle
import com.nexbook.admin.domain.PlanDefaults
import com.nexbook.admin.domain.PlanDefinition
import com.nexbook.admin.domain.SubscriptionPlanTier
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class AdminSecurityAndPlanUnitTest {

    @Test
    fun `PasswordSecurity hashes with unique salt and verifies accurately`() {
        val saltA = PasswordSecurity.generateSalt()
        val saltB = PasswordSecurity.generateSalt()
        assertNotEquals(saltA, saltB)

        val hashA = PasswordSecurity.hashPassword("Nexbook@2026", saltA)
        val hashB = PasswordSecurity.hashPassword("Nexbook@2026", saltB)
        assertNotEquals(hashA, hashB)

        assertTrue(PasswordSecurity.verifyPassword("Nexbook@2026", saltA, hashA))
        assertFalse(PasswordSecurity.verifyPassword("WrongPass!", saltA, hashA))
        assertFalse(PasswordSecurity.verifyPassword("", saltA, hashA))
    }

    @Test
    fun `Username normalization and validation follow zero-trust rules`() {
        assertTrue(PasswordSecurity.isValidUsername("al_noor_traders"))
        assertTrue(PasswordSecurity.isValidUsername("Shop-01"))
        assertFalse(PasswordSecurity.isValidUsername("ab"))
        assertFalse(PasswordSecurity.isValidUsername("bad user name!"))
        assertEquals("shop-01", PasswordSecurity.normalizeUsernameKey(" Shop-01 "))
        assertTrue(PasswordSecurity.generateTenantUid().matches(Regex("^biz_[a-f0-9]{16}$")))
    }

    @Test
    fun `PlanDefaults define distinct Lite Pro and Max capabilities`() {
        val plans = PlanDefaults.defaultPlans()
        assertEquals(3, plans.size)

        val lite = plans.first { it.tier == SubscriptionPlanTier.LITE }
        val pro = plans.first { it.tier == SubscriptionPlanTier.PRO }
        val max = plans.first { it.tier == SubscriptionPlanTier.MAX }

        assertFalse(lite.posEnabled)
        assertEquals(1, lite.maxCompanies)
        assertEquals(100, lite.maxItems)

        assertTrue(pro.posEnabled)
        assertTrue(pro.thermalPrintingEnabled)
        assertEquals(3, pro.maxCompanies)
        assertEquals(-1, pro.maxMonthlyVouchers)

        assertTrue(max.posEnabled)
        assertTrue(max.backupRestoreEnabled)
        assertTrue(max.auditTrailEnabled)
        assertEquals(-1, max.maxCompanies)
        assertEquals(-1, max.maxItems)
    }

    @Test
    fun `Custom PlanDefinition ID validation normalization and price formatting work cleanly`() {
        assertTrue(PlanDefinition.isValidPlanId("ENTERPRISE_ANNUAL"))
        assertFalse(PlanDefinition.isValidPlanId("A"))
        assertEquals("ENTERPRISE_VIP_2026", PlanDefinition.normalizePlanId("  enterprise vip 2026! "))

        val custom = PlanDefaults.defaultPlans().first { it.id == "PRO" }.copy(
            id = "ENTERPRISE_VIP",
            name = "Enterprise VIP",
            billingCycle = PlanBillingCycle.YEARLY,
            durationDays = 365,
            currencyCode = "USD",
            priceAmount = 299,
            isSystemPlan = false
        )
        assertFalse(custom.isSystemPlan)
        assertEquals("USD 299/yr", custom.effectivePriceLabel)
    }

    @Test
    fun `AdminPhoneHelper supports international E164 normalization search and detection`() {
        assertTrue(AdminPhoneHelper.SUPPORTED_COUNTRIES.size >= 45)
        assertEquals("+923001234567", AdminPhoneHelper.normalizeToE164("03001234567", "PK"))
        assertEquals("+966501234567", AdminPhoneHelper.normalizeToE164("0501234567", "SA"))
        assertEquals("+971501234567", AdminPhoneHelper.normalizeToE164("0501234567", "AE"))
        assertEquals("SA", AdminPhoneHelper.detectCountryFromPhone("+966501234567").isoCode)
        assertTrue(AdminPhoneHelper.filterCountries("+966").any { it.isoCode == "SA" })
        assertTrue(AdminPhoneHelper.filterCountries("Saudi").any { it.dialCode == "+966" })
    }

    @Test
    fun `AdminAccountingEngine maintains balanced double-entry Trial Balance PnL and Balance Sheet`() {
        val accounts = AdminAccountingDefaults.defaultAccounts()
        val ar = accounts.first { it.code == "1100" }
        val rev = accounts.first { it.code == "4010" }
        val tax = accounts.first { it.code == "2100" }
        val bank = accounts.first { it.code == "1020" }
        val exp = accounts.first { it.code == "5010" }

        val line = AdminAccountingEngine.computeInvoiceLine("l1", "Pro Annual", "2", "1000.00", "18.00")
        assertEquals("2000.00", line.lineSubtotal)
        assertEquals("360.00", line.lineTax)
        assertEquals("2360.00", line.lineTotal)

        val jeInvoice = AdminJournalEntry(
            id = "je1",
            entryNumber = "AJE-0001",
            entryDateIso = "2026-07-10",
            sourceType = "INVOICE",
            lines = listOf(
                AdminJournalLine("1", ar.id, ar.code, ar.name, debit = "2360.00"),
                AdminJournalLine("2", rev.id, rev.code, rev.name, credit = "2000.00"),
                AdminJournalLine("3", tax.id, tax.code, tax.name, credit = "360.00")
            )
        )
        val jePayment = AdminJournalEntry(
            id = "je2",
            entryNumber = "AJE-0002",
            entryDateIso = "2026-07-11",
            sourceType = "PAYMENT",
            lines = listOf(
                AdminJournalLine("4", bank.id, bank.code, bank.name, debit = "2360.00"),
                AdminJournalLine("5", ar.id, ar.code, ar.name, credit = "2360.00")
            )
        )
        val jeExpense = AdminJournalEntry(
            id = "je3",
            entryNumber = "AJE-0003",
            entryDateIso = "2026-07-12",
            sourceType = "MANUAL",
            lines = listOf(
                AdminJournalLine("6", exp.id, exp.code, exp.name, debit = "500.00"),
                AdminJournalLine("7", bank.id, bank.code, bank.name, credit = "500.00")
            )
        )

        val entries = listOf(jeInvoice, jePayment, jeExpense)
        assertTrue(AdminAccountingEngine.isEntryBalanced(jeInvoice.lines))
        assertFalse(AdminAccountingEngine.isEntryBalanced(jeInvoice.lines.take(2)))

        val tb = AdminAccountingEngine.computeTrialBalance(accounts, entries, "2026-07-01", "2026-07-31")
        assertTrue(tb.isBalanced)
        assertEquals(0, tb.totalDebit.compareTo(tb.totalCredit))

        val pnl = AdminAccountingEngine.computeProfitAndLoss(accounts, entries, "2026-07-01", "2026-07-31")
        assertEquals(0, pnl.netProfit.compareTo(BigDecimal("1500.00")))

        val bs = AdminAccountingEngine.computeBalanceSheet(accounts, entries, "2026-07-31")
        assertEquals(0, bs.totalAssets.compareTo(bs.totalLiabilitiesAndEquity))

        val users = listOf(
            BusinessUserAccount(
                id = "al_noor",
                username = "al_noor",
                displayName = "Bilal",
                businessName = "Al Noor",
                tenantUid = "biz_1234567890abcdef",
                planId = "PRO",
                status = BusinessAccountStatus.ACTIVE,
                passwordSalt = "s",
                passwordHash = "h"
            )
        )
        val invoices = listOf(
            AdminInvoice(
                id = "inv1",
                docNumber = "SUB-0001",
                counterpartyName = "Al Noor",
                tenantUid = "biz_1234567890abcdef",
                planId = "PRO",
                issueDateIso = "2026-07-10",
                dueDateIso = "2026-07-25",
                totalAmount = "2360.00",
                paidAmount = "2360.00",
                status = AdminInvoiceStatus.PAID
            )
        )
        val revRows = AdminAccountingEngine.computeBusinessRevenueReport(users, invoices, "2026-07-01", "2026-07-31")
        assertEquals(1, revRows.size)
        assertEquals(0, revRows.first().collectedTotal.compareTo(BigDecimal("2360.00")))
        assertEquals(0, revRows.first().outstandingTotal.compareTo(BigDecimal.ZERO))
    }
}
