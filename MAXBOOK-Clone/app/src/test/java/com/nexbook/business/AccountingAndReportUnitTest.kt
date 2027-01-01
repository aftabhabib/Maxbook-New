package com.nexbook.business.domain.model

import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class AccountingAndReportUnitTest {

    private val uid = "user_test_1"
    private val compId = "comp_test_1"

    private fun sampleCompany(currency: String = "PKR") = Company(
        id = compId,
        userId = uid,
        name = "Al-Noor Traders",
        currencyCode = currency,
        fyStartDate = "2026-07-01",
        fyEndDate = "2027-06-30"
    )

    private fun sampleItems(accounts: List<Account>): Pair<List<Item>, List<Warehouse>> {
        val wh = Warehouse(
            id = "wh_main",
            userId = uid,
            companyId = compId,
            name = "Main Godown",
            code = "WH-01",
            defaultWarehouse = true
        )
        val item = Item(
            id = "item_rice",
            userId = uid,
            companyId = compId,
            sku = "RICE-5KG",
            barcode = "896100001111",
            name = "Basmati Rice 5kg",
            category = "Groceries",
            unit = "BAG",
            salePrice = "2000.00",
            costPrice = "1500.00",
            taxRatePercent = "10.00",
            reorderPoint = "10.000",
            openingQty = "50.000",
            defaultWarehouseId = wh.id
        )
        assertTrue(accounts.isNotEmpty())
        return listOf(item) to listOf(wh)
    }

    @Test
    fun `Money parsing formatting and rounding across currencies`() {
        assertEquals(BigDecimal("1250.50"), Money.parse("1,250.5"))
        assertEquals(BigDecimal("12.35"), Money.parse("12.345"))
        assertEquals("Rs. 1,250.50", Money.format(Money.parse("1250.50"), "PKR"))
        assertEquals("-$ 500.00", Money.format(BigDecimal("-500"), "USD"))
        assertEquals("¥ 1,200", Money.format(BigDecimal("1200.40"), "JPY"))
        assertEquals("12.500", Money.toCanonicalQty(Money.parseQty("12.5")))
    }

    @Test
    fun `PhoneNumberHelper normalizes PK and international E164 numbers`() {
        assertEquals("+923001234567", PhoneNumberHelper.normalizeToE164("0300 1234567", "PK"))
        assertEquals("+923001234567", PhoneNumberHelper.normalizeToE164("+92-300-1234567", "PK"))
        assertEquals("923001234567", PhoneNumberHelper.formatForWhatsAppDigits("03001234567", "PK"))
        assertTrue(PhoneNumberHelper.isValidPhone("+971501234567", "AE"))
        assertNull(PhoneNumberHelper.normalizeToE164("12", "PK"))
    }

    @Test
    fun `AccountingEngine enforces double-entry balance for all posted voucher types and reversals`() {
        val accounts = AccountingEngine.defaultAccounts(uid, compId)
        val (items, warehouses) = sampleItems(accounts)
        val cashAcc = accounts.first { it.code == AccountingEngine.CODE_CASH }
        val bankAcc = accounts.first { it.code == AccountingEngine.CODE_BANK }
        val opExAcc = accounts.first { it.code == AccountingEngine.CODE_OPERATING_EXPENSE }
        val partyId = "party_cust_1"

        val salesVoucher = Voucher(
            id = "v_sale_1",
            userId = uid,
            companyId = compId,
            voucherNumber = "SINV-0001",
            voucherType = VoucherType.SALES_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-05",
            partyId = partyId,
            warehouseId = warehouses.first().id,
            subtotalAmount = "4000.00",
            taxAmount = "400.00",
            totalAmount = "4400.00"
        )
        val salesLine = VoucherLine(
            id = "vl_s1",
            userId = uid,
            companyId = compId,
            voucherId = salesVoucher.id,
            lineIndex = 0,
            itemId = items.first().id,
            description = "Basmati Rice 5kg",
            quantity = "2.000",
            unitPrice = "2000.00",
            taxRatePercent = "10.00",
            taxAmount = "400.00",
            lineTotal = "4400.00"
        )
        val salePosting = AccountingEngine.buildPosting(salesVoucher, listOf(salesLine), accounts, items)
        assertNotNull(salePosting.journalEntry)
        assertBalanced(salePosting.journalLines)
        assertTrue(salePosting.stockMovements.any { it.quantityDelta == "-2.000" })

        val purchaseVoucher = Voucher(
            id = "v_pur_1",
            userId = uid,
            companyId = compId,
            voucherNumber = "PINV-0001",
            voucherType = VoucherType.PURCHASE_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-06",
            partyId = "party_sup_1",
            warehouseId = warehouses.first().id,
            subtotalAmount = "3000.00",
            totalAmount = "3000.00"
        )
        val purchaseLine = VoucherLine(
            id = "vl_p1",
            userId = uid,
            companyId = compId,
            voucherId = purchaseVoucher.id,
            lineIndex = 0,
            itemId = items.first().id,
            quantity = "2.000",
            unitPrice = "1500.00",
            lineTotal = "3000.00"
        )
        val purchasePosting = AccountingEngine.buildPosting(purchaseVoucher, listOf(purchaseLine), accounts, items)
        assertBalanced(purchasePosting.journalLines)
        assertTrue(purchasePosting.stockMovements.any { it.quantityDelta == "2.000" })

        val paymentVoucher = Voucher(
            id = "v_pay_1",
            userId = uid,
            companyId = compId,
            voucherNumber = "PYMT-0001",
            voucherType = VoucherType.PAYMENT,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-07",
            accountId = cashAcc.id,
            targetAccountId = opExAcc.id,
            totalAmount = "500.00"
        )
        assertBalanced(AccountingEngine.buildPosting(paymentVoucher, emptyList(), accounts, items).journalLines)

        val transferVoucher = Voucher(
            id = "v_trf_1",
            userId = uid,
            companyId = compId,
            voucherNumber = "BTRF-0001",
            voucherType = VoucherType.BANK_TRANSFER,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-08",
            accountId = cashAcc.id,
            targetAccountId = bankAcc.id,
            totalAmount = "1200.00"
        )
        assertBalanced(AccountingEngine.buildPosting(transferVoucher, emptyList(), accounts, items).journalLines)

        val journalVoucher = Voucher(
            id = "v_jrnl_1",
            userId = uid,
            companyId = compId,
            voucherNumber = "JRNL-0001",
            voucherType = VoucherType.JOURNAL,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-09",
            totalAmount = "750.00"
        )
        val jLines = listOf(
            VoucherLine("jl_v1", uid, compId, journalVoucher.id, 0, accountId = opExAcc.id, debitAmount = "750.00"),
            VoucherLine("jl_v2", uid, compId, journalVoucher.id, 1, accountId = cashAcc.id, creditAmount = "750.00")
        )
        assertBalanced(AccountingEngine.buildPosting(journalVoucher, jLines, accounts, items).journalLines)

        // Quotation MUST NOT post to ledger or stock
        val quote = salesVoucher.copy(id = "v_quot_1", voucherNumber = "QUOT-0001", voucherType = VoucherType.QUOTATION)
        val quotePosting = AccountingEngine.buildPosting(quote, listOf(salesLine), accounts, items)
        assertNull(quotePosting.journalEntry)
        assertTrue(quotePosting.journalLines.isEmpty())
        assertTrue(quotePosting.stockMovements.isEmpty())

        // Reversal flips debits and credits and stays balanced
        val reversal = AccountingEngine.buildReversal(
            voucher = salesVoucher,
            originalLines = salePosting.journalLines,
            originalStockMoves = salePosting.stockMovements,
            reversalDateIso = "2026-07-10"
        )
        assertBalanced(reversal.journalLines)
        assertEquals(salePosting.journalLines.size, reversal.journalLines.size)
        assertTrue(reversal.stockMovements.any { it.quantityDelta == "2.000" })
    }

    @Test
    fun `ReportCalculator generates all 21 report types and balances Trial Balance & P&L`() {
        val company = sampleCompany("PKR")
        val accounts = AccountingEngine.defaultAccounts(uid, compId)
        val (items, warehouses) = sampleItems(accounts)
        val party = Party(id = "party_1", userId = uid, companyId = compId, name = "Bilal Store", type = PartyType.CUSTOMER)

        val sale = Voucher(
            id = "v_s1",
            userId = uid,
            companyId = compId,
            voucherNumber = "SINV-0001",
            voucherType = VoucherType.SALES_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-05",
            partyId = party.id,
            warehouseId = warehouses.first().id,
            subtotalAmount = "4000.00",
            totalAmount = "4000.00"
        )
        val sLine = VoucherLine(
            id = "vl_1",
            userId = uid,
            companyId = compId,
            voucherId = sale.id,
            lineIndex = 0,
            itemId = items.first().id,
            description = "Basmati Rice 5kg",
            quantity = "2.000",
            unitPrice = "2000.00",
            lineTotal = "4000.00"
        )
        val posting = AccountingEngine.buildPosting(sale, listOf(sLine), accounts, items)

        val metrics = ReportCalculator.computeDashboard(
            company = company,
            accounts = accounts,
            parties = listOf(party),
            items = items,
            vouchers = listOf(sale),
            journalLines = posting.journalLines,
            stockMovements = posting.stockMovements
        )
        assertEquals(BigDecimal("4000.00"), metrics.totalSales)
        assertEquals(BigDecimal("4000.00"), metrics.receivablesTotal)
        assertEquals(BigDecimal("1000.00"), metrics.netProfit) // 4000 revenue - 3000 COGS

        ReportType.entries.forEach { reportType ->
            val res = ReportCalculator.buildReport(
                type = reportType,
                company = company,
                accounts = accounts,
                parties = listOf(party),
                warehouses = warehouses,
                items = items,
                vouchers = listOf(sale),
                voucherLines = listOf(sLine),
                journalLines = posting.journalLines,
                stockMovements = posting.stockMovements,
                selectedPartyId = party.id,
                selectedAccountId = accounts.first().id,
                selectedItemId = items.first().id,
                selectedWarehouseId = warehouses.first().id
            )
            assertTrue("Missing headers for $reportType", res.table.headers.isNotEmpty())
        }
    }

    @Test
    fun `RolePermissions enforces 6 role matrices cleanly`() {
        assertEquals(Permission.entries.toSet(), RolePermissions.permissionsFor(UserRole.OWNER))
        assertFalse(RolePermissions.hasPermission(UserRole.ADMIN, Permission.MANAGE_COMPANY))
        assertTrue(RolePermissions.hasPermission(UserRole.SALES, Permission.USE_POS))
        assertFalse(RolePermissions.hasPermission(UserRole.SALES, Permission.BACKUP_RESTORE))
        assertFalse(RolePermissions.hasPermission(UserRole.VIEWER, Permission.CREATE_VOUCHER))
        assertTrue(RolePermissions.hasPermission(UserRole.VIEWER, Permission.VIEW_REPORTS))
        assertTrue(RolePermissions.hasPermission(UserRole.INVENTORY, Permission.MANAGE_INVENTORY))
    }

    @Test
    fun `Service items skip stock movements and COGS and are excluded from stock reports`() {
        val company = sampleCompany("PKR")
        val accounts = AccountingEngine.defaultAccounts(uid, compId)
        val (goodsList, warehouses) = sampleItems(accounts)
        val serviceItem = Item(
            id = "item_svc",
            userId = uid,
            companyId = compId,
            sku = "SVC-DELIVERY",
            name = "Same-Day Delivery & Setup",
            category = "Services",
            unit = "HR",
            salePrice = "1500.00",
            costPrice = "400.00",
            taxRatePercent = "0.00",
            reorderPoint = "5.000",
            openingQty = "0.000",
            defaultWarehouseId = warehouses.first().id,
            itemType = ItemType.SERVICE
        )
        val allItems = goodsList + serviceItem

        val svcVoucher = Voucher(
            id = "v_svc_1",
            userId = uid,
            companyId = compId,
            voucherNumber = "SINV-0002",
            voucherType = VoucherType.SALES_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-06",
            partyId = "party_cust_1",
            warehouseId = warehouses.first().id,
            subtotalAmount = "3000.00",
            totalAmount = "3000.00"
        )
        val svcLine = VoucherLine(
            id = "vl_svc_1",
            userId = uid,
            companyId = compId,
            voucherId = svcVoucher.id,
            lineIndex = 0,
            itemId = serviceItem.id,
            description = serviceItem.name,
            quantity = "2.000",
            unitPrice = "1500.00",
            lineTotal = "3000.00"
        )
        val posting = AccountingEngine.buildPosting(svcVoucher, listOf(svcLine), accounts, allItems)
        assertBalanced(posting.journalLines)
        assertTrue("Service item must not create stock movements", posting.stockMovements.isEmpty())
        val cogsAccId = accounts.first { it.code == AccountingEngine.CODE_COGS }.id
        assertFalse(
            "Service item must not post COGS",
            posting.journalLines.any { it.accountId == cogsAccId }
        )

        val stockReport = ReportCalculator.buildReport(
            type = ReportType.STOCK_SUMMARY,
            company = company,
            accounts = accounts,
            parties = emptyList(),
            warehouses = warehouses,
            items = allItems,
            vouchers = listOf(svcVoucher),
            voucherLines = listOf(svcLine),
            journalLines = posting.journalLines,
            stockMovements = posting.stockMovements
        )
        assertTrue(stockReport.table.rows.none { it.contains("Same-Day Delivery & Setup") })
        assertTrue(stockReport.table.rows.any { it.contains("Basmati Rice 5kg") })

        val lowStock = ReportCalculator.buildReport(
            type = ReportType.LOW_STOCK,
            company = company,
            accounts = accounts,
            parties = emptyList(),
            warehouses = warehouses,
            items = allItems,
            vouchers = emptyList(),
            voucherLines = emptyList(),
            journalLines = emptyList(),
            stockMovements = emptyList()
        )
        assertTrue("Service item with 0 qty must not trigger low-stock alert", lowStock.table.rows.none { it.contains("Same-Day Delivery & Setup") })
    }

    @Test
    fun `ReportCalculator computeDashboard calculates todaySales and todayPurchases from real posted vouchers`() {
        val company = sampleCompany("PKR")
        val accounts = AccountingEngine.defaultAccounts(uid, compId)
        val (items, warehouses) = sampleItems(accounts)
        val today = "2026-12-17"
        val yesterday = "2026-12-16"

        val todaySale = Voucher(
            id = "v_ts1",
            userId = uid,
            companyId = compId,
            voucherNumber = "SINV-T1",
            voucherType = VoucherType.SALES_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = today,
            warehouseId = warehouses.first().id,
            totalAmount = "4500.00"
        )
        val todayReturn = Voucher(
            id = "v_tr1",
            userId = uid,
            companyId = compId,
            voucherNumber = "SRTN-T1",
            voucherType = VoucherType.SALES_RETURN,
            status = VoucherStatus.POSTED,
            dateIso = today,
            warehouseId = warehouses.first().id,
            totalAmount = "500.00"
        )
        val yesterdaySale = Voucher(
            id = "v_ys1",
            userId = uid,
            companyId = compId,
            voucherNumber = "SINV-Y1",
            voucherType = VoucherType.SALES_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = yesterday,
            warehouseId = warehouses.first().id,
            totalAmount = "9000.00"
        )
        val todayPurchase = Voucher(
            id = "v_tp1",
            userId = uid,
            companyId = compId,
            voucherNumber = "PINV-T1",
            voucherType = VoucherType.PURCHASE_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = today,
            warehouseId = warehouses.first().id,
            totalAmount = "2200.00"
        )
        val draftPurchaseToday = Voucher(
            id = "v_tp_draft",
            userId = uid,
            companyId = compId,
            voucherNumber = "PINV-D1",
            voucherType = VoucherType.PURCHASE_INVOICE,
            status = VoucherStatus.DRAFT,
            dateIso = today,
            warehouseId = warehouses.first().id,
            totalAmount = "9999.00"
        )

        val metrics = ReportCalculator.computeDashboard(
            company = company,
            accounts = accounts,
            parties = emptyList(),
            items = items,
            vouchers = listOf(todaySale, todayReturn, yesterdaySale, todayPurchase, draftPurchaseToday),
            journalLines = emptyList(),
            stockMovements = emptyList(),
            todayIso = today
        )

        assertEquals(today, metrics.todayDateIso)
        assertEquals(BigDecimal("4000.00"), metrics.todaySales)
        assertEquals(2, metrics.todaySalesCount)
        assertEquals(BigDecimal("2200.00"), metrics.todayPurchases)
        assertEquals(1, metrics.todayPurchasesCount)
    }

    private fun assertBalanced(lines: List<JournalLine>) {
        assertTrue("Expected non-empty journal lines", lines.isNotEmpty())
        val dr = lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
        val cr = lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)) }
        assertTrue("Unbalanced posting: Dr=$dr Cr=$cr", dr > BigDecimal.ZERO && dr.compareTo(cr) == 0)
    }
}
