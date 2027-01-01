package com.nexbook.business.domain.model

import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class PosAndTemplatesTest {

    private val uid = "pos_user"
    private val compId = "pos_comp"

    @Test
    fun `POS split tender sale and return post balanced double-entry journals`() {
        val accounts = AccountingEngine.defaultAccounts(uid, compId)
        val cashAcc = accounts.first { it.code == AccountingEngine.CODE_CASH }
        val bankAcc = accounts.first { it.code == AccountingEngine.CODE_BANK }
        val arAcc = accounts.first { it.code == AccountingEngine.CODE_RECEIVABLE }

        val item = Item(
            id = "itm_tea",
            userId = uid,
            companyId = compId,
            sku = "TEA-1",
            name = "Green Tea Pack",
            salePrice = "1000.00",
            costPrice = "600.00",
            openingQty = "20.000"
        )
        val splits = listOf(
            PosPaymentSplit(PosPaymentMethod.CASH, "400.00", cashAcc.id),
            PosPaymentSplit(PosPaymentMethod.BANK, "300.00", bankAcc.id),
            PosPaymentSplit(PosPaymentMethod.CREDIT, "300.00", arAcc.id)
        )

        val sale = Voucher(
            id = "pos_v1",
            userId = uid,
            companyId = compId,
            voucherNumber = "POS-0001",
            voucherType = VoucherType.SALES_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-10",
            partyId = "pty_walkin",
            warehouseId = "wh_1",
            subtotalAmount = "1000.00",
            totalAmount = "1000.00",
            posTransaction = true,
            paidAmount = "700.00"
        )
        val line = VoucherLine(
            id = "vl_pos_1",
            userId = uid,
            companyId = compId,
            voucherId = sale.id,
            lineIndex = 0,
            itemId = item.id,
            description = item.name,
            quantity = "1.000",
            unitPrice = "1000.00",
            lineTotal = "1000.00"
        )
        val salePosting = AccountingEngine.buildPosting(sale, listOf(line), accounts, listOf(item), splits)
        val dr = salePosting.journalLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
        val cr = salePosting.journalLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)) }
        assertEquals(0, dr.compareTo(cr))
        assertTrue(salePosting.journalLines.any { it.accountId == cashAcc.id && it.debitAmount == "400.00" })
        assertTrue(salePosting.journalLines.any { it.accountId == bankAcc.id && it.debitAmount == "300.00" })
        assertTrue(salePosting.journalLines.any { it.accountId == arAcc.id && it.debitAmount == "300.00" })

        val returnVoucher = Voucher(
            id = "pos_ret_1",
            userId = uid,
            companyId = compId,
            voucherNumber = "SRTN-0001",
            voucherType = VoucherType.SALES_RETURN,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-10",
            partyId = "pty_walkin",
            accountId = cashAcc.id,
            warehouseId = "wh_1",
            subtotalAmount = "1000.00",
            totalAmount = "1000.00",
            posTransaction = true,
            returnSourceVoucherId = sale.id
        )
        val retPosting = AccountingEngine.buildPosting(
            returnVoucher,
            listOf(line.copy(id = "vl_ret_1", voucherId = returnVoucher.id)),
            accounts,
            listOf(item)
        )
        val retDr = retPosting.journalLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
        val retCr = retPosting.journalLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)) }
        assertEquals(0, retDr.compareTo(retCr))
        assertTrue(retPosting.stockMovements.any { it.quantityDelta == "1.000" })
    }

    @Test
    fun `POS shift expected cash and variance math is exact`() {
        val opening = Money.parse("5000.00")
        val cashSales = Money.parse("3400.00")
        val cashIn = Money.parse("1000.00")
        val cashRefunds = Money.parse("400.00")
        val cashOut = Money.parse("500.00")
        val expectedCash = opening.add(cashSales).add(cashIn).subtract(cashRefunds).subtract(cashOut)
        assertEquals(BigDecimal("8500.00"), Money.scale(expectedCash))
        val actualCounted = Money.parse("8450.00")
        val variance = Money.scale(actualCounted.subtract(expectedCash))
        assertEquals(BigDecimal("-50.00"), variance)
    }

    @Test
    fun `WhatsAppTemplateRegistry covers all 21 reports and renders clean output without raw tokens`() {
        val company = Company(id = compId, userId = uid, name = "Karachi Mart", currencyCode = "PKR")
        val filter = DateRangeFilter("FY 2026-27", "2026-07-01", "2027-06-30")
        val templates = WhatsAppTemplateRegistry.defaultTemplates(uid, compId)
        assertEquals(21, templates.size)
        assertEquals(ReportType.entries.toSet(), templates.map { it.reportType }.toSet())

        templates.forEach { tpl ->
            val report = ReportResult(
                reportType = tpl.reportType,
                title = tpl.reportType.title,
                subtitle = tpl.reportType.subtitle,
                currency = "PKR",
                table = ReportTable(
                    headers = listOf("Name", "Amount"),
                    rows = listOf(listOf("Row 1", "Rs. 1,500.00")),
                    footerSummary = "Total: Rs. 1,500.00"
                )
            )
            val msg = WhatsAppTemplateRegistry.render(tpl, report, company, filter, "Walk-in")
            assertTrue(msg.contains("Karachi Mart"))
            assertFalse("Unreplaced token left in ${tpl.reportType}: $msg", Regex("\\{[a-z_]+\\}").containsMatchIn(msg))
        }
    }

    @Test
    fun `WhatsAppTemplateRegistry renderPartyStatement handles all presets and custom saved templates cleanly`() {
        val company = Company(id = compId, userId = uid, name = "Karachi Mart", currencyCode = "PKR")
        val party = Party(id = "p_cust", userId = uid, companyId = compId, name = "Awan Traders", type = PartyType.CUSTOMER)
        val filter = DateRangeFilter("FY 2026-27", "2026-07-01", "2027-06-30")
        val recent = listOf(
            Voucher(
                id = "v_1",
                userId = uid,
                companyId = compId,
                voucherNumber = "SINV-0042",
                voucherType = VoucherType.SALES_INVOICE,
                status = VoucherStatus.POSTED,
                dateIso = "2026-08-01",
                partyId = party.id,
                totalAmount = "12500.00"
            )
        )
        val savedCustom = WhatsAppReportTemplate(
            id = "tpl_custom",
            userId = uid,
            companyId = compId,
            reportType = ReportType.CUSTOMER_LEDGER,
            title = "Custom Ledger",
            templateBody = "Custom for {party_name}: balance is {party_balance} ({balance_status}).\n{recent_vouchers}",
            custom = true
        )

        PartyStatementPreset.entries.forEach { preset ->
            val msg = WhatsAppTemplateRegistry.renderPartyStatement(
                preset = preset,
                customBody = null,
                savedTemplate = savedCustom,
                company = company,
                party = party,
                balance = BigDecimal("12500.00"),
                recentVouchers = recent,
                filter = filter
            )
            assertTrue("Expected party name in $preset", msg.contains("Awan Traders"))
            assertTrue("Expected balance in $preset", msg.contains("12,500.00"))
            assertFalse("Unreplaced token in $preset: $msg", Regex("\\{[a-z_]+\\}").containsMatchIn(msg))
        }

        val customRendered = WhatsAppTemplateRegistry.renderPartyStatement(
            preset = PartyStatementPreset.LEDGER_STATEMENT,
            customBody = null,
            savedTemplate = savedCustom,
            company = company,
            party = party,
            balance = BigDecimal("12500.00"),
            recentVouchers = recent,
            filter = filter
        )
        assertTrue(customRendered.startsWith("Custom for Awan Traders"))
        assertTrue(customRendered.contains("SINV-0042"))
    }
}
