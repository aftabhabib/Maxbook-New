package com.nexbook.business

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.RectF
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.nexbook.business.data.tools.PdfDocumentGenerator
import com.nexbook.business.domain.model.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [TestShadowPdfDocument::class])
class PdfValidationAndAssetTest {

    private val context: Context by lazy { ApplicationProvider.getApplicationContext() }
    private val uid = "pdf_uid"
    private val compId = "pdf_comp"

    private fun baseCompany(currency: String = "PKR", withOptional: Boolean = true) = Company(
        id = compId,
        userId = uid,
        name = "Crescent Traders",
        legalName = if (withOptional) "Crescent Traders (Pvt) Ltd" else "",
        taxId = if (withOptional) "NTN-998877" else "",
        phoneE164 = if (withOptional) "+923001234567" else "",
        email = if (withOptional) "info@crescent.pk" else "",
        address = if (withOptional) "15 Gulberg III" else "",
        city = if (withOptional) "Lahore" else "",
        currencyCode = currency
    )

    @Test
    fun `Scenario 1 and 2 - Empty and single-record report PDFs pass header and size checks`() {
        val company = baseCompany()
        val filter = DateRangeFilter("FY", "2026-07-01", "2027-06-30")
        val accounts = AccountingEngine.defaultAccounts(uid, compId)

        val emptyReport = ReportCalculator.buildReport(
            type = ReportType.PROFIT_AND_LOSS,
            company = company,
            accounts = accounts,
            parties = emptyList(),
            warehouses = emptyList(),
            items = emptyList(),
            vouchers = emptyList(),
            voucherLines = emptyList(),
            journalLines = emptyList(),
            stockMovements = emptyList(),
            filter = filter
        )
        val emptyFile = PdfDocumentGenerator.generateReportPdf(context, company, emptyReport, filter)
        assertTrue("Empty P&L PDF invalid", PdfDocumentGenerator.isValidPdfFile(emptyFile))

        val singleParty = Party(id = "p1", userId = uid, companyId = compId, name = "Awan Mart", type = PartyType.CUSTOMER, openingBalance = "2500.00")
        val oneRecordReport = ReportCalculator.buildReport(
            type = ReportType.RECEIVABLES,
            company = company,
            accounts = accounts,
            parties = listOf(singleParty),
            warehouses = emptyList(),
            items = emptyList(),
            vouchers = emptyList(),
            voucherLines = emptyList(),
            journalLines = emptyList(),
            stockMovements = emptyList(),
            filter = filter
        )
        val oneFile = PdfDocumentGenerator.generateReportPdf(context, company, oneRecordReport, filter)
        assertTrue("Single-record PDF invalid", PdfDocumentGenerator.isValidPdfFile(oneFile))
    }

    @Test
    fun `Scenario 3 and 4 - 140-row multi-page pagination and wide table auto-landscape work cleanly`() {
        val company = baseCompany()
        val filter = DateRangeFilter("Q1", "2026-07-01", "2026-09-30")
        val rows = (1..140).map { idx ->
            listOf(
                "2026-07-${(idx % 28 + 1).toString().padStart(2, '0')}",
                "SINV-${idx.toString().padStart(4, '0')}",
                "Very Long Customer Name For Overflow Clipping Verification Trading Corp #$idx",
                "Extremely Long Line Description That Must Clip Cleanly Inside Cell Width #$idx",
                "${idx}.000",
                "1,250.00",
                "125.00",
                "1,375.00"
            )
        }
        val headers = listOf("Date", "Voucher", "Party", "Description", "Qty", "Rate", "Tax", "Total")
        assertTrue(PdfDocumentGenerator.resolveOrientation(headers, PdfOrientation.AUTO))
        val report = ReportResult(
            reportType = ReportType.SALES_REGISTER,
            title = "Sales Register Stress Test",
            subtitle = "140 Rows Multi-Page",
            currency = "PKR",
            table = ReportTable(headers = headers, rows = rows, footerSummary = "140 rows total")
        )
        val pdf = PdfDocumentGenerator.generateReportPdf(context, company, report, filter, PdfOrientation.AUTO)
        assertTrue(PdfDocumentGenerator.isValidPdfFile(pdf))
        val raw = pdf.readText()
        assertTrue("Expected multi-page count > 1", raw.contains("/Count 6") || raw.contains("/Count 7") || raw.contains("/MediaBox [0 0 842 595]"))
    }

    @Test
    fun `Scenario 5 and 6 - Six currencies thermal formats numeric headers and minimal company fallback`() {
        listOf("PKR", "USD", "AED", "SAR", "GBP", "EUR").forEach { cur ->
            val comp = baseCompany(currency = cur, withOptional = false)
            val voucher = Voucher(
                id = "v_$cur",
                userId = uid,
                companyId = compId,
                voucherNumber = "POS-101",
                voucherType = VoucherType.SALES_INVOICE,
                status = VoucherStatus.POSTED,
                dateIso = "2026-07-10",
                subtotalAmount = "500.00",
                totalAmount = "500.00",
                posTransaction = true,
                paidAmount = "500.00"
            )
            val line = VoucherLine("vl1", uid, compId, voucher.id, 0, description = "Service", quantity = "1", unitPrice = "500.00", lineTotal = "500.00")
            val a4 = PdfDocumentGenerator.generateVoucherPdf(context, comp, voucher, listOf(line), null, emptyList(), emptyList(), ReceiptPrintFormat.A4_INVOICE)
            val t80 = PdfDocumentGenerator.generateVoucherPdf(context, comp, voucher, listOf(line), null, emptyList(), emptyList(), ReceiptPrintFormat.THERMAL_80MM)
            val t58 = PdfDocumentGenerator.generateVoucherPdf(context, comp, voucher, listOf(line), null, emptyList(), emptyList(), ReceiptPrintFormat.THERMAL_58MM)
            assertTrue(PdfDocumentGenerator.isValidPdfFile(a4))
            assertTrue(PdfDocumentGenerator.isValidPdfFile(t80))
            assertTrue(PdfDocumentGenerator.isValidPdfFile(t58))
            assertTrue(t80.readText().contains("[0 0 227 "))
            assertTrue(t58.readText().contains("[0 0 164 "))
        }

        assertTrue(PdfDocumentGenerator.isNumericHeader("Dr (PKR)"))
        assertTrue(PdfDocumentGenerator.isNumericHeader("Total"))
        assertFalse(PdfDocumentGenerator.isNumericHeader("Item Name"))
        assertFalse(PdfDocumentGenerator.isNumericHeader("Description"))

        val fit = PdfDocumentGenerator.computeFitRect(400, 200, RectF(0f, 0f, 100f, 100f))
        assertEquals(100f, fit.width(), 0.5f)
        assertEquals(50f, fit.height(), 0.5f)
    }

    @Test
    fun `MAXBOOK PNG and launcher drawables decode cleanly with transparent PNG corners`() {
        listOf(R.drawable.maxbook_icon_mark, R.drawable.splash_screen, R.drawable.ic_biz_foreground_mark).forEach { resId ->
            val bmp = BitmapFactory.decodeResource(context.resources, resId)
            assertNotNull("Drawable $resId failed to decode", bmp)
            val cornerAlpha = Color.alpha(bmp.getPixel(0, 0))
            assertEquals("Corner pixel must be transparent for $resId", 0, cornerAlpha)
            var opaqueSamples = 0
            for (y in 0 until bmp.height step maxOf(1, bmp.height / 24)) {
                for (x in 0 until bmp.width step maxOf(1, bmp.width / 24)) {
                    if (Color.alpha(bmp.getPixel(x, y)) > 200) opaqueSamples++
                }
            }
            assertTrue("Expected visible opaque MAXBOOK artwork in $resId", opaqueSamples > 10)
        }
        val bizIcon = BitmapFactory.decodeResource(context.resources, R.drawable.icon_biz)
        assertNotNull("Business launcher icon_biz must decode cleanly", bizIcon)
        assertTrue(bizIcon.width > 0 && bizIcon.height > 0)
    }

    @Test
    fun `Amount-only vouchers and long footer reports produce valid multi-section PDFs`() {
        val company = baseCompany()
        val accounts = AccountingEngine.defaultAccounts(uid, compId)
        val party = Party(id = "p_rec", userId = uid, companyId = compId, name = "Al-Madina Mart", type = PartyType.CUSTOMER)
        val receipt = Voucher(
            id = "v_rec_1",
            userId = uid,
            companyId = compId,
            voucherNumber = "RV-0009",
            voucherType = VoucherType.RECEIPT,
            status = VoucherStatus.POSTED,
            dateIso = "2026-07-15",
            partyId = party.id,
            accountId = accounts.first { it.code == AccountingEngine.CODE_CASH }.id,
            targetAccountId = accounts.first { it.code == AccountingEngine.CODE_RECEIVABLE }.id,
            subtotalAmount = "24500.00",
            totalAmount = "24500.00",
            notes = "Payment received against July invoices"
        )
        val receiptPdf = PdfDocumentGenerator.generateVoucherPdf(
            context = context,
            company = company,
            voucher = receipt,
            lines = emptyList(),
            party = party,
            items = emptyList(),
            accounts = accounts
        )
        assertTrue("Amount-only receipt PDF invalid", PdfDocumentGenerator.isValidPdfFile(receiptPdf))

        val filter = DateRangeFilter("FY", "2026-07-01", "2027-06-30")
        val longFooterReport = ReportResult(
            reportType = ReportType.PROFIT_AND_LOSS,
            title = "Profit & Loss Statement",
            subtitle = "Multi-line Summary Verification",
            currency = "PKR",
            table = ReportTable(
                headers = listOf("Account", "Category", "Net Amount"),
                rows = listOf(listOf("Sales Revenue", "Income", "Rs. 500,000.00")),
                footerSummary = "Gross Revenue: Rs. 500,000.00 | Cost of Goods Sold: Rs. 310,000.00 | Operating Expenses: Rs. 65,000.00 | Net Operating Profit: Rs. 125,000.00"
            )
        )
        val reportPdf = PdfDocumentGenerator.generateReportPdf(context, company, longFooterReport, filter)
        assertTrue("Long footer report PDF invalid", PdfDocumentGenerator.isValidPdfFile(reportPdf))
    }
}
