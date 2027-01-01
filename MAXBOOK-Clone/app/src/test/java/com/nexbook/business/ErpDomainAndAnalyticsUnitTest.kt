package com.nexbook.business

import com.nexbook.business.domain.erp.*
import com.nexbook.business.domain.model.*
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class ErpDomainAndAnalyticsUnitTest {

    private val sampleCompany = Company(
        id = "comp_1",
        userId = "biz_1234567890abcdef",
        name = "Apex Trading",
        currencyCode = "PKR"
    )

    @Test
    fun catalogs_containExpectedModulesAndIndustryProfiles() {
        assertEquals(12, ErpModuleId.entries.size)
        assertEquals(16, IndustryProfileId.entries.size)
        assertTrue(ErpModuleId.CORE_ACCOUNTING.isCore)
        assertTrue(ErpModuleId.INVENTORY_WAREHOUSE.isCore)
        assertEquals(
            ErpModuleId.CORE_ACCOUNTING,
            ErpModuleId.entries.first { it == ErpModuleId.ADVANCED_FINANCE }.dependencies.first()
        )
    }

    @Test
    fun entitlementEvaluator_handlesAllAccessStates() {
        val litePlan = PlanDefaults.forTier(SubscriptionPlanTier.LITE)
        val maxPlan = PlanDefaults.forTier(SubscriptionPlanTier.MAX)

        // Core always enabled for owner
        assertEquals(
            ModuleAccessResult.Enabled,
            ErpEntitlementEvaluator.evaluate(ErpModuleId.CORE_ACCOUNTING, emptySet(), litePlan, UserRole.OWNER)
        )

        // Disabled by company toggle
        val disabled = ErpEntitlementEvaluator.evaluate(
            ErpModuleId.CRM_PIPELINE,
            enabledByCompany = setOf(ErpModuleId.CORE_ACCOUNTING),
            plan = maxPlan,
            role = UserRole.OWNER
        )
        assertTrue(disabled is ModuleAccessResult.DisabledByCompany)

        // Locked by plan (LITE disables manufacturing)
        val locked = ErpEntitlementEvaluator.evaluate(
            ErpModuleId.MANUFACTURING_BOM,
            enabledByCompany = ErpModuleId.entries.toSet(),
            plan = litePlan,
            role = UserRole.OWNER
        )
        assertTrue(locked is ModuleAccessResult.LockedByPlan)

        // Denied by role (VIEWER cannot access HR_PAYROLL which requires MANAGE_USERS)
        val denied = ErpEntitlementEvaluator.evaluate(
            ErpModuleId.HR_PAYROLL,
            enabledByCompany = ErpModuleId.entries.toSet(),
            plan = maxPlan,
            role = UserRole.VIEWER
        )
        assertTrue(denied is ModuleAccessResult.DeniedByRole)

        // Enabled when toggled on, plan allows, and role has permission
        assertTrue(
            ErpEntitlementEvaluator.isEnabled(
                ErpModuleId.MANUFACTURING_BOM,
                enabledByCompany = ErpModuleId.entries.toSet(),
                plan = maxPlan,
                role = UserRole.ADMIN
            )
        )
    }

    @Test
    fun periodLock_blocksDatesOnOrBeforeLockedThroughDate() {
        assertTrue(ErpAnalyticsEngine.isDateLocked("2026-11-30", "2026-11-30"))
        assertTrue(ErpAnalyticsEngine.isDateLocked("2026-10-15", "2026-11-30"))
        assertFalse(ErpAnalyticsEngine.isDateLocked("2026-12-01", "2026-11-30"))
        assertFalse(ErpAnalyticsEngine.isDateLocked("2026-10-15", ""))
    }

    @Test
    fun currencyHelpers_neverSilentlyMixCurrencies_andConvertExplicitly() {
        val rates = listOf(
            ExchangeRateRecord(
                id = "fx1",
                fromCurrency = "USD",
                toCurrency = "PKR",
                rate = "278.50",
                effectiveDateIso = "2026-12-01"
            )
        )
        assertEquals(
            BigDecimal("27850.00"),
            ErpAnalyticsEngine.convertExplicit(BigDecimal("100"), "USD", "PKR", rates)
        )
        assertEquals(
            BigDecimal("100.00"),
            ErpAnalyticsEngine.convertExplicit(BigDecimal("27850.00"), "PKR", "USD", rates)
        )
        assertNull(
            ErpAnalyticsEngine.convertExplicit(BigDecimal("100"), "EUR", "PKR", rates)
        )

        val (sum, excluded) = ErpAnalyticsEngine.sumSameCurrency(
            listOf(
                BigDecimal("1000") to "PKR",
                BigDecimal("500") to "USD",
                BigDecimal("250") to "PKR"
            ),
            targetCurrency = "PKR"
        )
        assertEquals(BigDecimal("1250.00"), sum)
        assertEquals(1, excluded)
    }

    @Test
    fun depreciation_straightLineAndDecliningBalance_respectSalvageFloor() {
        val slAsset = FixedAssetRecord(
            id = "fa1",
            assetCode = "FA-001",
            name = "Delivery Van",
            purchaseDateIso = "2026-01-01",
            purchaseCost = "120000.00",
            salvageValue = "20000.00",
            usefulLifeMonths = 100,
            method = DepreciationMethod.STRAIGHT_LINE
        )
        val sl = ErpAnalyticsEngine.computeDepreciation(slAsset, asOfDateIso = "2026-07-01")
        assertEquals(BigDecimal("1000.00"), sl.monthlyDepreciation)
        assertEquals(6, sl.elapsedMonths)
        assertEquals(BigDecimal("6000.00"), sl.accumulatedDepreciation)
        assertEquals(BigDecimal("114000.00"), sl.netBookValue)

        val dbAsset = slAsset.copy(
            id = "fa2",
            method = DepreciationMethod.DECLINING_BALANCE,
            annualDecliningRatePercent = "24.00",
            usefulLifeMonths = 240
        )
        val db = ErpAnalyticsEngine.computeDepreciation(dbAsset, asOfDateIso = "2026-07-01")
        assertTrue(db.accumulatedDepreciation > BigDecimal.ZERO)
        assertTrue(db.netBookValue < BigDecimal("120000.00"))
        assertTrue(db.netBookValue >= BigDecimal("20000.00"))
    }

    @Test
    fun budgetVsActual_andExecutiveRatios_computeAccurateFigures() {
        val cash = Account("a1", sampleCompany.userId, sampleCompany.id, "1001", "Cash", AccountType.ASSET, AccountSubType.CASH, "50000.00")
        val ar = Account("a2", sampleCompany.userId, sampleCompany.id, "1200", "Receivable", AccountType.ASSET, AccountSubType.RECEIVABLE, "10000.00")
        val ap = Account("a3", sampleCompany.userId, sampleCompany.id, "2001", "Payable", AccountType.LIABILITY, AccountSubType.PAYABLE, "20000.00")
        val sales = Account("a4", sampleCompany.userId, sampleCompany.id, "4001", "Sales", AccountType.INCOME, AccountSubType.GENERAL, "0.00")
        val rent = Account("a5", sampleCompany.userId, sampleCompany.id, "5001", "Rent", AccountType.EXPENSE, AccountSubType.GENERAL, "0.00")
        val accounts = listOf(cash, ar, ap, sales, rent)

        val lines = listOf(
            JournalLine("jl1", sampleCompany.userId, sampleCompany.id, "je1", "v1", sales.id, dateIso = "2026-12-05", debitAmount = "0.00", creditAmount = "100000.00"),
            JournalLine("jl2", sampleCompany.userId, sampleCompany.id, "je1", "v1", cash.id, dateIso = "2026-12-05", debitAmount = "100000.00", creditAmount = "0.00"),
            JournalLine("jl3", sampleCompany.userId, sampleCompany.id, "je2", "v2", rent.id, dateIso = "2026-12-10", debitAmount = "25000.00", creditAmount = "0.00"),
            JournalLine("jl4", sampleCompany.userId, sampleCompany.id, "je2", "v2", cash.id, dateIso = "2026-12-10", debitAmount = "0.00", creditAmount = "25000.00")
        )

        val ratios = ErpAnalyticsEngine.computeExecutiveRatios(sampleCompany, accounts, lines)
        assertEquals(BigDecimal("125000.00"), ratios.cashAndBank)
        assertEquals(BigDecimal("100000.00"), ratios.revenue)
        assertEquals(BigDecimal("25000.00"), ratios.expenses)
        assertEquals(BigDecimal("75000.00"), ratios.netProfit)
        assertEquals(BigDecimal("75.0"), ratios.netMarginPercent)
        assertEquals(BigDecimal("6.75"), ratios.currentRatio)

        val budgets = listOf(
            BudgetRecord("b1", "Dec Rent", rent.id, rent.name, periodLabel = "2026-12", startDateIso = "2026-12-01", endDateIso = "2026-12-31", budgetAmount = "30000.00")
        )
        val bva = ErpAnalyticsEngine.computeBudgetVsActual(budgets, accounts, lines).single()
        assertEquals(BigDecimal("25000.00"), bva.actualAmount)
        assertEquals(BigDecimal("5000.00"), bva.variance)
    }

    @Test
    fun aging_mrpShortfalls_reorder_andLocalInsights_workWithoutAutoPosting() {
        val vouchers = listOf(
            Voucher("v1", sampleCompany.userId, sampleCompany.id, "SI-1", VoucherType.SALES_INVOICE, VoucherStatus.POSTED, "2026-12-01", dueDateIso = "2026-12-10", totalAmount = "1000.00", paidAmount = "200.00"),
            Voucher("v2", sampleCompany.userId, sampleCompany.id, "SI-2", VoucherType.SALES_INVOICE, VoucherStatus.POSTED, "2026-09-01", dueDateIso = "2026-09-01", totalAmount = "500.00", paidAmount = "0.00")
        )
        val arAging = ErpAnalyticsEngine.computeAging(vouchers, setOf(VoucherType.SALES_INVOICE), asOfDateIso = "2026-12-19")
        assertEquals(BigDecimal("800.00"), arAging.current0To30)
        assertEquals(BigDecimal("500.00"), arAging.days90Plus)
        assertEquals(BigDecimal("1300.00"), arAging.total)

        val rawItem = Item("it1", sampleCompany.userId, sampleCompany.id, "RAW-1", name = "Steel Sheet", openingQty = "4.000", reorderPoint = "10.000", maxStockLevel = "30.000")
        val bom = BomRecord(
            id = "bom1",
            code = "BOM-1",
            finishedItemName = "Cabinet",
            outputQty = "1.000",
            components = listOf(BomComponent(itemId = rawItem.id, itemName = rawItem.name, qtyPerUnit = "3.000"))
        )
        val mrp = ErpAnalyticsEngine.computeMrpShortfalls(bom, BigDecimal("5"), listOf(rawItem), emptyList()).single()
        assertEquals(BigDecimal("15.000"), mrp.requiredQty)
        assertEquals(BigDecimal("4.000"), mrp.onHandQty)
        assertEquals(BigDecimal("11.000"), mrp.shortfallQty)

        val reorders = ErpAnalyticsEngine.computeReorderSuggestions(listOf(rawItem), emptyList())
        assertEquals(1, reorders.size)
        assertEquals(BigDecimal("26.000"), reorders.first().suggestedOrderQty)

        val ratios = ErpAnalyticsEngine.computeExecutiveRatios(sampleCompany, emptyList(), emptyList())
        val answer = ErpAnalyticsEngine.answerLocalQuery(
            query = "Show my CRM pipeline",
            company = sampleCompany,
            ratios = ratios,
            arAging = arAging,
            apAging = AgingBuckets(),
            reorders = reorders,
            crmLeads = listOf(
                CrmLeadRecord("l1", "Local Deal", "Ali", estimatedValue = "10000", currencyCode = "PKR", stage = CrmStage.PROPOSAL, probabilityPercent = 50),
                CrmLeadRecord("l2", "FX Deal", "Sara", estimatedValue = "200", currencyCode = "USD", stage = CrmStage.QUALIFIED, probabilityPercent = 50)
            ),
            pendingApprovals = 2
        )
        assertTrue(answer.facts.any { it.contains("1 foreign-currency deal") })
        assertTrue(answer.scopeNote.contains("Does not auto-post"))
    }

    @Test
    fun workflowTriggerEvaluator_handlesAllTriggersAccurately() {
        val reorders = listOf(
            ReorderSuggestion("it1", "Steel Sheet", "RAW-1", BigDecimal("4"), BigDecimal("10"), BigDecimal("26"))
        )
        val arAging = AgingBuckets(
            current0To30 = BigDecimal("100.00"),
            days61To90 = BigDecimal("250.00"),
            days90Plus = BigDecimal("500.00")
        )
        val leads = listOf(
            CrmLeadRecord("l1", "Big Deal", "Ali", estimatedValue = "5000", currencyCode = "PKR", stage = CrmStage.NEGOTIATION),
            CrmLeadRecord("l2", "Early Deal", "Zara", estimatedValue = "1000", currencyCode = "PKR", stage = CrmStage.LEAD)
        )
        val lowStock = ErpAnalyticsEngine.evaluateWorkflowTrigger("LOW_STOCK_ALERT", "PKR", 5, reorders, arAging, 3, leads, "2026-12-19")
        assertTrue(lowStock.contains("Checked 5 items: 1 need reorder"))

        val overdueAr = ErpAnalyticsEngine.evaluateWorkflowTrigger("OVERDUE_AR_CHECK", "PKR", 5, reorders, arAging, 3, leads, "2026-12-19")
        assertTrue(overdueAr.contains("750.00"))
        assertTrue(overdueAr.contains("850.00"))

        val approvals = ErpAnalyticsEngine.evaluateWorkflowTrigger("PENDING_APPROVALS_CHECK", "PKR", 5, reorders, arAging, 3, leads, "2026-12-19")
        assertTrue(approvals.contains("3 approval request(s)"))

        val crm = ErpAnalyticsEngine.evaluateWorkflowTrigger("HIGH_VALUE_CRM", "PKR", 5, reorders, arAging, 3, leads, "2026-12-19")
        assertTrue(crm.contains("1 deal(s) in Negotiation"))
        assertTrue(crm.contains("5,000.00") || crm.contains("5000.00"))
    }

    @Test
    fun exportErpRecordsCsv_escapesQuotesAndIncludesHeaders() {
        val env = ErpRecordEnvelope(
            id = "crm_1",
            userId = sampleCompany.userId,
            companyId = sampleCompany.id,
            branchId = "br_1",
            recordKind = ErpRecordKind.CRM_LEAD,
            title = "Acme, \"North\" Deal",
            code = "LEAD",
            status = "LEAD",
            payloadJson = """{"id":"crm_1"}""",
            updatedAtEpochMs = 1_766_100_000_000L
        )
        val csv = com.nexbook.business.data.tools.CsvImportExportManager.exportErpRecordsCsv(listOf(env))
        assertTrue(csv.contains("ID,RecordKind,Code,Title,Status,BranchID,UpdatedAt,PayloadJSON"))
        assertTrue(csv.contains("\"Acme, \"\"North\"\" Deal\""))
        assertTrue(csv.contains("\"{"))
    }
}
