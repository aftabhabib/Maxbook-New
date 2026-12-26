package com.nexbook.business.data.tools

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.R
import com.nexbook.business.domain.model.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object PdfDocumentGenerator {

    private const val A4_PORTRAIT_W = 595
    private const val A4_PORTRAIT_H = 842
    private const val A4_LANDSCAPE_W = 842
    private const val A4_LANDSCAPE_H = 595
    private const val MARGIN_H = 28f
    private const val MARGIN_TOP = 24f
    private const val FOOTER_RESERVED = 32f

    private val NUMERIC_HEADER_TOKENS = setOf(
        "dr", "cr", "qty", "disc", "debit", "credit", "balance", "amount", "price", "cost",
        "value", "total", "tax", "inflow", "outflow", "receipt", "payment", "delta",
        "rate", "unit price", "unit cost", "on hand", "reorder pt", "outstanding"
    )

    fun isNumericHeader(header: String): Boolean {
        val cleaned = header.lowercase(Locale.US)
            .replace(Regex("\\([^)]*\\)"), "")
            .trim()
        if (cleaned in NUMERIC_HEADER_TOKENS) return true
        val words = cleaned.split(Regex("[\\s/]+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return false
        if ("description" in words || "particulars" in words || "account" in words ||
            "party" in words || "item" in words || "name" in words || "memo" in words ||
            "category" in words || "type" in words || "sku" in words || "warehouse" in words ||
            "city" in words || "phone" in words || "date" in words || "voucher" in words || "code" in words
        ) {
            return words.last() in setOf("dr", "cr", "amount", "balance", "total", "qty", "tax", "value", "cost", "price")
        }
        return words.any { it in NUMERIC_HEADER_TOKENS }
    }

    fun computeFitRect(imgW: Int, imgH: Int, box: RectF): RectF {
        if (imgW <= 0 || imgH <= 0) return box
        val scale = min(box.width() / imgW.toFloat(), box.height() / imgH.toFloat())
        val drawW = imgW * scale
        val drawH = imgH * scale
        val left = box.left + (box.width() - drawW) / 2f
        val top = box.top + (box.height() - drawH) / 2f
        return RectF(left, top, left + drawW, top + drawH)
    }

    fun resolveOrientation(headers: List<String>, requested: PdfOrientation): Boolean {
        return when (requested) {
            PdfOrientation.LANDSCAPE -> true
            PdfOrientation.PORTRAIT -> false
            PdfOrientation.AUTO -> headers.size >= 6 || headers.sumOf { it.length } > 55
        }
    }

    fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").replace(Regex("_+"), "_").trim('_').ifBlank { "MAXBOOK_Document" }

    fun generateReportPdf(
        context: Context,
        company: Company,
        report: ReportResult,
        filter: DateRangeFilter,
        orientation: PdfOrientation = PdfOrientation.AUTO
    ): File {
        val isLandscape = resolveOrientation(report.table.headers, orientation)
        val pageW = if (isLandscape) A4_LANDSCAPE_W else A4_PORTRAIT_W
        val pageH = if (isLandscape) A4_LANDSCAPE_H else A4_PORTRAIT_H
        val fileName = "${sanitizeFileName(company.name)}_${sanitizeFileName(report.title)}_${filter.endDateIso}.pdf"
        val outFile = File(exportDir(context), fileName)

        return buildTablePdf(
            context = context,
            outFile = outFile,
            company = company,
            docTitle = report.title,
            docSubtitle = "${report.subtitle} • Period: ${filter.startDateIso} to ${filter.endDateIso}",
            docRef = "Currency: ${report.currency}",
            headers = report.table.headers,
            rows = report.table.rows,
            footerSummary = report.table.footerSummary,
            pageW = pageW,
            pageH = pageH
        )
    }

    fun generateVoucherPdf(
        context: Context,
        company: Company,
        voucher: Voucher,
        lines: List<VoucherLine>,
        party: Party?,
        items: List<Item>,
        accounts: List<Account>,
        printFormat: ReceiptPrintFormat = ReceiptPrintFormat.A4_INVOICE
    ): File {
        val safeNum = sanitizeFileName(voucher.voucherNumber)
        val suffix = when (printFormat) {
            ReceiptPrintFormat.A4_INVOICE -> "A4"
            ReceiptPrintFormat.THERMAL_80MM -> "80mm"
            ReceiptPrintFormat.THERMAL_58MM -> "58mm"
        }
        val outFile = File(exportDir(context), "${sanitizeFileName(company.name)}_${safeNum}_$suffix.pdf")

        if (printFormat != ReceiptPrintFormat.A4_INVOICE) {
            return buildThermalReceiptPdf(context, outFile, company, voucher, lines, party, items, printFormat)
        }

        val itemsById = items.associateBy { it.id }
        val accountsById = accounts.associateBy { it.id }
        val partyLabel = party?.name ?: if (voucher.posTransaction) "Walk-in Customer" else "Internal / Account"

        if (lines.isEmpty() && voucher.voucherType in setOf(
                VoucherType.RECEIPT, VoucherType.PAYMENT, VoucherType.CASH_TRANSFER, VoucherType.BANK_TRANSFER
            )
        ) {
            return buildAmountOnlyVoucherPdf(context, outFile, company, voucher, partyLabel, accountsById)
        }

        val cur = company.currencyCode
        val headers = if (voucher.voucherType == VoucherType.JOURNAL) {
            listOf("#", "Account", "Description", "Dr ($cur)", "Cr ($cur)")
        } else {
            listOf("#", "Item / Description", "Qty", "Rate ($cur)", "Tax", "Total ($cur)")
        }

        val rows = lines.sortedBy { it.lineIndex }.mapIndexed { idx, l ->
            if (voucher.voucherType == VoucherType.JOURNAL) {
                val accName = accountsById[l.accountId]?.let { "${it.code} ${it.name}" } ?: l.accountId
                listOf(
                    (idx + 1).toString(),
                    accName,
                    l.description.ifBlank { voucher.notes.ifBlank { "-" } },
                    Money.formatPlain(Money.parse(l.debitAmount)),
                    Money.formatPlain(Money.parse(l.creditAmount))
                )
            } else {
                val itemName = itemsById[l.itemId]?.name ?: l.description.ifBlank { "Line ${idx + 1}" }
                listOf(
                    (idx + 1).toString(),
                    itemName,
                    Money.formatQty(Money.parseQty(l.quantity)),
                    Money.formatPlain(Money.parse(l.unitPrice)),
                    Money.formatPlain(Money.parse(l.taxAmount)),
                    Money.formatPlain(Money.parse(l.lineTotal))
                )
            }
        }

        val summaryParts = buildList {
            add("Subtotal: ${Money.format(Money.parse(voucher.subtotalAmount), cur)}")
            if (Money.parse(voucher.discountAmount) > java.math.BigDecimal.ZERO) {
                add("Discount: ${Money.format(Money.parse(voucher.discountAmount), cur)}")
            }
            if (Money.parse(voucher.taxAmount) > java.math.BigDecimal.ZERO) {
                add("Tax: ${Money.format(Money.parse(voucher.taxAmount), cur)}")
            }
            add("Grand Total: ${Money.format(Money.parse(voucher.totalAmount), cur)}")
            if (voucher.posTransaction) {
                add("Paid: ${Money.format(Money.parse(voucher.paidAmount), cur)}")
            }
        }

        val extraBadge = if (voucher.reprintCount > 0) " • REPRINT COPY #${voucher.reprintCount}" else ""

        return buildTablePdf(
            context = context,
            outFile = outFile,
            company = company,
            docTitle = "${voucher.voucherType.label} (${voucher.status.label})$extraBadge",
            docSubtitle = "Party: $partyLabel • Date: ${voucher.dateIso}${if (voucher.notes.isNotBlank()) " • ${voucher.notes}" else ""}",
            docRef = "Voucher #: ${voucher.voucherNumber}",
            headers = headers,
            rows = rows,
            footerSummary = summaryParts.joinToString("   |   "),
            pageW = A4_PORTRAIT_W,
            pageH = A4_PORTRAIT_H
        )
    }

    private fun buildAmountOnlyVoucherPdf(
        context: Context,
        outFile: File,
        company: Company,
        voucher: Voucher,
        partyLabel: String,
        accountsById: Map<String, Account>
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_PORTRAIT_W, A4_PORTRAIT_H, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBottom = drawFirstPageHeader(
            context = context,
            canvas = canvas,
            pageW = A4_PORTRAIT_W.toFloat(),
            company = company,
            docTitle = "${voucher.voucherType.label} (${voucher.status.label})",
            docSubtitle = "Date: ${voucher.dateIso} • Party: $partyLabel",
            docRef = "Voucher #: ${voucher.voucherNumber}"
        )

        drawAmountOnlyVoucherSummaryBox(
            canvas = canvas,
            startY = headerBottom + 18f,
            pageW = A4_PORTRAIT_W.toFloat(),
            company = company,
            voucher = voucher,
            partyLabel = partyLabel,
            fromAccount = accountsById[voucher.accountId]?.let { "${it.code} • ${it.name}" } ?: "Primary Account",
            toAccount = accountsById[voucher.targetAccountId]?.let { "${it.code} • ${it.name}" } ?: "Counter Account"
        )

        drawFooter(context, canvas, A4_PORTRAIT_W.toFloat(), A4_PORTRAIT_H.toFloat(), 1, 1)
        doc.finishPage(page)
        return writeValidatedPdf(doc, outFile)
    }

    private fun drawAmountOnlyVoucherSummaryBox(
        canvas: Canvas,
        startY: Float,
        pageW: Float,
        company: Company,
        voucher: Voucher,
        partyLabel: String,
        fromAccount: String,
        toAccount: String
    ) {
        val usableW = pageW - MARGIN_H * 2f
        val detailsRect = RectF(MARGIN_H, startY, pageW - MARGIN_H, startY + 216f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAF8F8") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3DADD")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRoundRect(detailsRect, 8f, 8f, bgPaint)
        canvas.drawRoundRect(detailsRect, 8f, 8f, borderPaint)

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5A0C14")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B6064")
            textSize = 9f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1315")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#ECE4E6")
            strokeWidth = 0.8f
        }

        val leftColX = MARGIN_H + 16f
        val rightColX = MARGIN_H + usableW * 0.52f
        var y = startY + 22f
        canvas.drawText("VOUCHER & ACCOUNTING DETAILS", leftColX, y, sectionPaint)
        y += 8f
        canvas.drawLine(leftColX, y, pageW - MARGIN_H - 16f, y, dividerPaint)

        y += 18f
        canvas.drawText("VOUCHER NUMBER", leftColX, y, labelPaint)
        canvas.drawText("POSTING DATE", rightColX, y, labelPaint)
        y += 14f
        canvas.drawText(voucher.voucherNumber, leftColX, y, valPaint)
        canvas.drawText(voucher.dateIso, rightColX, y, valPaint)

        y += 22f
        canvas.drawText("PRIMARY ACCOUNT", leftColX, y, labelPaint)
        canvas.drawText("COUNTER ACCOUNT", rightColX, y, labelPaint)
        y += 14f
        val colMaxW = usableW * 0.44f
        canvas.drawText(clipText(fromAccount, valPaint, colMaxW), leftColX, y, valPaint)
        canvas.drawText(clipText(toAccount, valPaint, colMaxW), rightColX, y, valPaint)

        y += 22f
        canvas.drawText("PARTY / PAYEE", leftColX, y, labelPaint)
        canvas.drawText("REFERENCE NO.", rightColX, y, labelPaint)
        y += 14f
        canvas.drawText(clipText(partyLabel, valPaint, colMaxW), leftColX, y, valPaint)
        canvas.drawText(clipText(voucher.referenceNo.ifBlank { "-" }, valPaint, colMaxW), rightColX, y, valPaint)

        y += 22f
        canvas.drawText("NARRATION / NOTES", leftColX, y, labelPaint)
        y += 14f
        canvas.drawText(clipText(voucher.notes.ifBlank { "No additional notes recorded." }, valPaint, usableW - 32f), leftColX, y, valPaint)

        // Prominent Amount Highlight Banner
        val amountTop = detailsRect.bottom + 16f
        val amountRect = RectF(MARGIN_H, amountTop, pageW - MARGIN_H, amountTop + 64f)
        val amountBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FCECEE") }
        val amountBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D91E2A")
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        canvas.drawRoundRect(amountRect, 8f, 8f, amountBg)
        canvas.drawRoundRect(amountRect, 8f, 8f, amountBorder)

        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D91E2A")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("TOTAL VOUCHER AMOUNT", MARGIN_H + 16f, amountTop + 26f, sectionPaint)
        canvas.drawText("Currency: ${company.currencyCode} • Status: ${voucher.status.label}", MARGIN_H + 16f, amountTop + 44f, labelPaint)
        canvas.drawText(
            Money.format(Money.parse(voucher.totalAmount), company.currencyCode),
            pageW - MARGIN_H - 16f,
            amountTop + 40f,
            totalPaint
        )

        // Authorization & Signature Blocks
        val sigTop = amountRect.bottom + 68f
        val sigWidth = (usableW - 40f) / 3f
        val sigLabels = listOf("Prepared By", "Approved By", "Receiver / Party Signature")
        sigLabels.forEachIndexed { idx, label ->
            val sx = MARGIN_H + idx * (sigWidth + 20f)
            canvas.drawLine(sx, sigTop, sx + sigWidth, sigTop, dividerPaint)
            canvas.drawText(label, sx, sigTop + 14f, labelPaint)
        }
    }

    private fun buildThermalReceiptPdf(
        context: Context,
        outFile: File,
        company: Company,
        voucher: Voucher,
        lines: List<VoucherLine>,
        party: Party?,
        items: List<Item>,
        format: ReceiptPrintFormat
    ): File {
        val pageW = format.widthPt
        val pad = if (format == ReceiptPrintFormat.THERMAL_58MM) 8f else 12f
        val contentW = pageW - pad * 2
        val itemsById = items.associateBy { it.id }

        val estHeight = max(280, 190 + lines.size * 26 + 110)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageW, estHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val centerBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = if (format == ReceiptPrintFormat.THERMAL_58MM) 9.5f else 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val centerSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = if (format == ReceiptPrintFormat.THERMAL_58MM) 6.5f else 7.5f
            textAlign = Paint.Align.CENTER
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = if (format == ReceiptPrintFormat.THERMAL_58MM) 7f else 8f
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = if (format == ReceiptPrintFormat.THERMAL_58MM) 7f else 8f
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint().apply {
            color = Color.DKGRAY
            strokeWidth = 0.7f
        }

        var y = 18f
        c.drawText(company.name, pageW / 2f, y, centerBold)
        y += 11f
        if (company.phoneE164.isNotBlank()) {
            c.drawText(PhoneNumberHelper.formatForDisplay(company.phoneE164), pageW / 2f, y, centerSub)
            y += 9f
        }
        if (company.taxId.isNotBlank()) {
            c.drawText("Tax ID: ${company.taxId}", pageW / 2f, y, centerSub)
            y += 9f
        }
        if (voucher.reprintCount > 0) {
            c.drawText("REPRINT COPY #${voucher.reprintCount}", pageW / 2f, y, centerBold)
            y += 11f
        }
        c.drawLine(pad, y, pageW - pad, y, linePaint)
        y += 11f
        c.drawText("Receipt: ${voucher.voucherNumber}", pad, y, textPaint)
        c.drawText(voucher.dateIso, pageW - pad, y, rightPaint)
        y += 10f
        c.drawText("Party: ${party?.name ?: "Walk-in"}", pad, y, textPaint)
        y += 10f
        if (voucher.cashierName.isNotBlank()) {
            c.drawText("Cashier: ${voucher.cashierName}", pad, y, textPaint)
            y += 10f
        }
        c.drawLine(pad, y, pageW - pad, y, linePaint)
        y += 11f

        val cur = company.currencyCode
        lines.sortedBy { it.lineIndex }.forEach { l ->
            val name = itemsById[l.itemId]?.name ?: l.description
            val maxChars = if (format == ReceiptPrintFormat.THERMAL_58MM) 22 else 30
            c.drawText(name.take(maxChars), pad, y, textPaint)
            y += 10f
            val qtyStr = "${Money.formatQty(Money.parseQty(l.quantity))} x ${Money.formatPlain(Money.parse(l.unitPrice))}"
            c.drawText(qtyStr, pad + 4f, y, textPaint)
            c.drawText(Money.formatPlain(Money.parse(l.lineTotal)), pageW - pad, y, rightPaint)
            y += 12f
        }
        c.drawLine(pad, y, pageW - pad, y, linePaint)
        y += 12f

        c.drawText("Subtotal", pad, y, textPaint)
        c.drawText(Money.format(Money.parse(voucher.subtotalAmount), cur), pageW - pad, y, rightPaint)
        y += 10f
        if (Money.parse(voucher.discountAmount) > java.math.BigDecimal.ZERO) {
            c.drawText("Discount", pad, y, textPaint)
            c.drawText("-${Money.format(Money.parse(voucher.discountAmount), cur)}", pageW - pad, y, rightPaint)
            y += 10f
        }
        if (Money.parse(voucher.taxAmount) > java.math.BigDecimal.ZERO) {
            c.drawText("Tax", pad, y, textPaint)
            c.drawText(Money.format(Money.parse(voucher.taxAmount), cur), pageW - pad, y, rightPaint)
            y += 10f
        }
        val boldLeft = Paint(textPaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val boldRight = Paint(rightPaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        c.drawText("TOTAL", pad, y, boldLeft)
        c.drawText(Money.format(Money.parse(voucher.totalAmount), cur), pageW - pad, y, boldRight)
        y += 11f
        if (Money.parse(voucher.paidAmount) > java.math.BigDecimal.ZERO) {
            c.drawText("Paid", pad, y, textPaint)
            c.drawText(Money.format(Money.parse(voucher.paidAmount), cur), pageW - pad, y, rightPaint)
            y += 10f
        }
        if (Money.parse(voucher.changeAmount) > java.math.BigDecimal.ZERO) {
            c.drawText("Change", pad, y, textPaint)
            c.drawText(Money.format(Money.parse(voucher.changeAmount), cur), pageW - pad, y, rightPaint)
            y += 10f
        }
        y += 6f
        c.drawLine(pad, y, pageW - pad, y, linePaint)
        y += 12f
        c.drawText("Thank you for your business!", pageW / 2f, y, centerSub)
        y += 10f
        c.drawText("MAXBOOK • Next-generation business software", pageW / 2f, y, centerSub)

        doc.finishPage(page)
        return writeValidatedPdf(doc, outFile)
    }

    private fun buildTablePdf(
        context: Context,
        outFile: File,
        company: Company,
        docTitle: String,
        docSubtitle: String,
        docRef: String,
        headers: List<String>,
        rows: List<List<String>>,
        footerSummary: String,
        pageW: Int,
        pageH: Int
    ): File {
        val doc = PdfDocument()
        val usableW = pageW - MARGIN_H * 2f
        val colWidths = computeColumnWidths(headers, rows, usableW)
        val numericCols = headers.map { isNumericHeader(it) }

        val firstPageTopOffset = 116f
        val contPageTopOffset = 40f
        val rowHeight = 20f
        val headerRowHeight = 22f
        val summaryLines = if (footerSummary.isNotBlank()) wrapSummaryText(footerSummary, usableW - 18f) else emptyList()
        val summaryHeight = if (summaryLines.isNotEmpty()) (18f + summaryLines.size * 13f) else 0f

        val firstAvail = pageH - MARGIN_TOP - firstPageTopOffset - FOOTER_RESERVED - headerRowHeight
        val contAvail = pageH - MARGIN_TOP - contPageTopOffset - FOOTER_RESERVED - headerRowHeight
        val rowsFirst = max(1, (firstAvail / rowHeight).toInt())
        val rowsCont = max(1, (contAvail / rowHeight).toInt())

        val slices = rebalanceSlicesWithSummary(rows, rowsFirst, rowsCont, summaryHeight, rowHeight, contAvail)
        val totalPages = max(1, slices.size)

        slices.forEachIndexed { pageIdx, sliceRows ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            var y = if (pageIdx == 0) {
                val hdrBottom = drawFirstPageHeader(context, canvas, pageW.toFloat(), company, docTitle, docSubtitle, docRef)
                drawOverviewStrip(
                    canvas = canvas,
                    startX = MARGIN_H,
                    y = hdrBottom + 6f,
                    usableW = usableW,
                    recordCount = rows.size,
                    pageCount = totalPages
                ) + 6f
            } else {
                drawContHeader(canvas, pageW.toFloat(), company.name, docTitle, docRef) + 8f
            }

            if (sliceRows.isNotEmpty() || pageIdx == 0) {
                y = drawTableHeader(canvas, MARGIN_H, y, usableW, colWidths, headers, numericCols)
            }

            if (sliceRows.isEmpty() && pageIdx == 0) {
                val emptyBox = RectF(MARGIN_H, y + 10f, MARGIN_H + usableW, y + 58f)
                val emptyBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAF8F8") }
                val emptyBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E3DADD")
                    style = Paint.Style.STROKE
                    strokeWidth = 0.8f
                }
                canvas.drawRoundRect(emptyBox, 6f, 6f, emptyBg)
                canvas.drawRoundRect(emptyBox, 6f, 6f, emptyBorder)
                val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#6B6064")
                    textSize = 10f
                }
                canvas.drawText("No records matched the selected date range or filter criteria.", MARGIN_H + 14f, y + 38f, emptyPaint)
                y += 66f
            } else {
                sliceRows.forEachIndexed { rIdx, row ->
                    y = drawTableRow(canvas, MARGIN_H, y, usableW, colWidths, row, numericCols, rIdx % 2 == 1)
                }
            }

            if (pageIdx == totalPages - 1 && summaryLines.isNotEmpty()) {
                drawSummaryStrip(canvas, MARGIN_H, y + 8f, usableW, summaryLines)
            }

            drawFooter(context, canvas, pageW.toFloat(), pageH.toFloat(), pageIdx + 1, totalPages)
            doc.finishPage(page)
        }

        return writeValidatedPdf(doc, outFile)
    }

    private fun rebalanceSlicesWithSummary(
        rows: List<List<String>>,
        rowsFirst: Int,
        rowsCont: Int,
        summaryHeight: Float,
        rowHeight: Float,
        contAvail: Float
    ): List<List<List<String>>> {
        if (rows.isEmpty()) return listOf(emptyList())
        val result = mutableListOf<List<List<String>>>()
        var cursor = 0
        var cap = rowsFirst
        while (cursor < rows.size) {
            val end = min(rows.size, cursor + cap)
            result += rows.subList(cursor, end)
            cursor = end
            cap = rowsCont
        }
        // Prevent lonely totals-only overflow if last slice fills the page tightly without room for summary
        if (result.size > 1 && summaryHeight > 0f) {
            val last = result.last()
            val maxWithSummary = max(1, ((contAvail - summaryHeight) / rowHeight).toInt())
            if (last.size > maxWithSummary && last.size > 1) {
                val trim = last.subList(0, maxWithSummary)
                val overflow = last.subList(maxWithSummary, last.size)
                result[result.lastIndex] = trim
                result += overflow
            }
        }
        return result
    }

    private fun computeColumnWidths(headers: List<String>, rows: List<List<String>>, usableW: Float): List<Float> {
        if (headers.isEmpty()) return emptyList()
        val weights = headers.mapIndexed { idx, h ->
            val maxSample = rows.take(25).maxOfOrNull { it.getOrNull(idx)?.length ?: 0 } ?: 0
            val base = max(h.length, min(28, maxSample)).toFloat().coerceAtLeast(6f)
            val bonus = if (!isNumericHeader(h)) 1.35f else 1.0f
            base * bonus
        }
        val sum = weights.sum().coerceAtLeast(1f)
        return weights.map { (it / sum) * usableW }
    }

    private fun drawFirstPageHeader(
        context: Context,
        canvas: Canvas,
        pageW: Float,
        company: Company,
        docTitle: String,
        docSubtitle: String,
        docRef: String
    ): Float {
        val top = MARGIN_TOP
        val accentPaint = Paint().apply { color = Color.parseColor("#D91E2A") }
        canvas.drawRect(MARGIN_H, top, pageW - MARGIN_H, top + 3f, accentPaint)

        // Company logo or MAXBOOK fallback mark
        val logoBox = RectF(MARGIN_H, top + 10f, MARGIN_H + 46f, top + 56f)
        val logoBitmap = decodeCompanyLogo(company.logoBase64)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.maxbook_icon_mark)
        if (logoBitmap != null) {
            val fit = computeFitRect(logoBitmap.width, logoBitmap.height, logoBox)
            canvas.drawBitmap(logoBitmap, null, fit, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1315")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B6064")
            textSize = 8.5f
        }
        val leftX = MARGIN_H + 54f
        canvas.drawText(company.name, leftX, top + 23f, namePaint)
        val contactLine = listOfNotNull(
            company.phoneE164.takeIf { it.isNotBlank() }?.let { PhoneNumberHelper.formatForDisplay(it) },
            company.email.takeIf { it.isNotBlank() },
            company.website.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        if (contactLine.isNotBlank()) {
            canvas.drawText(contactLine, leftX, top + 35f, metaPaint)
        }
        val addrLine = listOfNotNull(
            company.address.takeIf { it.isNotBlank() },
            company.city.takeIf { it.isNotBlank() },
            company.taxId.takeIf { it.isNotBlank() }?.let { "Tax ID: $it" }
        ).joinToString(" • ")
        if (addrLine.isNotBlank()) {
            canvas.drawText(addrLine, leftX, top + 46f, metaPaint)
        }

        // Right-aligned document title + ref
        val titleRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D91E2A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val refRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1315")
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(docTitle.take(44), pageW - MARGIN_H, top + 23f, titleRightPaint)
        canvas.drawText(docRef, pageW - MARGIN_H, top + 36f, refRightPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5A0C14")
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(docSubtitle.take(96), MARGIN_H, top + 74f, subPaint)

        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E3DADD")
            strokeWidth = 1f
        }
        val bottomY = top + 84f
        canvas.drawLine(MARGIN_H, bottomY, pageW - MARGIN_H, bottomY, dividerPaint)
        return bottomY
    }

    private fun drawContHeader(
        canvas: Canvas,
        pageW: Float,
        companyName: String,
        docTitle: String,
        docRef: String
    ): Float {
        val y = MARGIN_TOP + 12f
        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1315")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B6064")
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("$companyName — $docTitle", MARGIN_H, y, leftPaint)
        canvas.drawText(docRef, pageW - MARGIN_H, y, rightPaint)
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E3DADD")
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_H, y + 6f, pageW - MARGIN_H, y + 6f, dividerPaint)
        return y + 8f
    }

    private fun drawTableHeader(
        canvas: Canvas,
        startX: Float,
        y: Float,
        usableW: Float,
        colWidths: List<Float>,
        headers: List<String>,
        numericCols: List<Boolean>
    ): Float {
        val h = 22f
        val bg = Paint().apply { color = Color.parseColor("#5A0C14") }
        canvas.drawRect(startX, y, startX + usableW, y + h, bg)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        var x = startX
        headers.forEachIndexed { idx, header ->
            val cw = colWidths[idx]
            val isNum = numericCols[idx]
            textPaint.textAlign = if (isNum) Paint.Align.RIGHT else Paint.Align.LEFT
            val tx = if (isNum) x + cw - 5f else x + 5f
            val clipped = clipText(header, textPaint, cw - 10f)
            canvas.drawText(clipped, tx, y + 14.5f, textPaint)
            x += cw
        }
        return y + h
    }

    private fun drawTableRow(
        canvas: Canvas,
        startX: Float,
        y: Float,
        usableW: Float,
        colWidths: List<Float>,
        row: List<String>,
        numericCols: List<Boolean>,
        shaded: Boolean
    ): Float {
        val h = 20f
        if (shaded) {
            val bg = Paint().apply { color = Color.parseColor("#FAF8F8") }
            canvas.drawRect(startX, y, startX + usableW, y + h, bg)
        }
        val border = Paint().apply {
            color = Color.parseColor("#ECE4E6")
            strokeWidth = 0.6f
        }
        canvas.drawLine(startX, y + h, startX + usableW, y + h, border)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1315")
            textSize = 8.2f
        }
        var x = startX
        colWidths.forEachIndexed { idx, cw ->
            val raw = row.getOrNull(idx).orEmpty()
            val isNum = numericCols.getOrElse(idx) { false }
            textPaint.textAlign = if (isNum) Paint.Align.RIGHT else Paint.Align.LEFT
            val tx = if (isNum) x + cw - 5f else x + 5f
            val clipped = clipText(raw, textPaint, cw - 10f)
            canvas.drawText(clipped, tx, y + 13.5f, textPaint)
            x += cw
        }
        return y + h
    }

    private fun drawOverviewStrip(
        canvas: Canvas,
        startX: Float,
        y: Float,
        usableW: Float,
        recordCount: Int,
        pageCount: Int
    ): Float {
        val h = 18f
        val rect = RectF(startX, y, startX + usableW, y + h)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAF8F8") }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3DADD")
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        canvas.drawRoundRect(rect, 4f, 4f, bg)
        canvas.drawRoundRect(rect, 4f, 4f, border)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4D4246")
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightPaint = Paint(metaPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Total Line Records: $recordCount", startX + 8f, y + 12f, metaPaint)
        canvas.drawText("Document Length: $pageCount page(s)", startX + usableW - 8f, y + 12f, rightPaint)
        return y + h
    }

    private fun wrapSummaryText(summary: String, maxWidth: Float): List<String> {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val words = summary.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (textPaint.measureText(candidate) <= maxWidth) {
                current.clear()
                current.append(candidate)
            } else {
                if (current.isNotEmpty()) lines += current.toString()
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines.take(4)
    }

    private fun drawSummaryStrip(canvas: Canvas, startX: Float, y: Float, usableW: Float, lines: List<String>) {
        if (lines.isEmpty()) return
        val height = 14f + lines.size * 13f
        val rect = RectF(startX, y, startX + usableW, y + height)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FCECEE") }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D91E2A")
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        canvas.drawRoundRect(rect, 5f, 5f, bg)
        canvas.drawRoundRect(rect, 5f, 5f, border)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5A0C14")
            textSize = 8.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        var lineY = y + 15.5f
        lines.forEach { line ->
            canvas.drawText(clipText(line, textPaint, usableW - 18f), startX + 9f, lineY, textPaint)
            lineY += 13f
        }
    }

    private fun drawFooter(
        context: Context,
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        pageNum: Int,
        totalPages: Int
    ) {
        val lineY = pageH - 26f
        val linePaint = Paint().apply {
            color = Color.parseColor("#E3DADD")
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_H, lineY, pageW - MARGIN_H, lineY, linePaint)

        val mark = BitmapFactory.decodeResource(context.resources, R.drawable.maxbook_icon_mark)
        if (mark != null) {
            val iconBox = RectF(MARGIN_H, lineY + 4f, MARGIN_H + 12f, lineY + 16f)
            canvas.drawBitmap(mark, null, computeFitRect(mark.width, mark.height, iconBox), Paint(Paint.FILTER_BITMAP_FLAG))
        }

        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B6064")
            textSize = 7.8f
        }
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        canvas.drawText("MAXBOOK • Next-generation business software   •   Generated $ts", MARGIN_H + 16f, lineY + 13f, leftPaint)

        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B6064")
            textSize = 7.8f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Page $pageNum of $totalPages", pageW - MARGIN_H, lineY + 13f, rightPaint)
    }

    private fun clipText(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 8f) return ""
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return if (end <= 1) text.take(1) else text.substring(0, end) + "…"
    }

    private fun decodeCompanyLogo(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun exportDir(context: Context): File =
        File(context.cacheDir, "maxbook_pdfs").apply { mkdirs() }

    private fun writeValidatedPdf(doc: PdfDocument, outFile: File): File {
        val baos = ByteArrayOutputStream()
        try {
            doc.writeTo(baos)
        } finally {
            doc.close()
        }
        val bytes = baos.toByteArray()
        require(bytes.size > 100 && bytes.copyOfRange(0, 5).decodeToString() == "%PDF-") {
            "Generated PDF failed %PDF- integrity check"
        }
        FileOutputStream(outFile).use { it.write(bytes) }
        return outFile
    }

    fun isValidPdfFile(file: File): Boolean {
        if (!file.exists() || file.length() <= 100L) return false
        val header = ByteArray(5)
        FileInputStream(file).use { input ->
            if (input.read(header) != 5) return false
        }
        return header.decodeToString() == "%PDF-"
    }

    fun getPdfPageCount(file: File): Int {
        if (!isValidPdfFile(file)) return 0
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                PdfRenderer(descriptor).use { renderer -> renderer.pageCount }
            }
        }.getOrDefault(0)
    }

    fun renderPdfPreviewPages(file: File, maxPages: Int = 40): List<Bitmap> {
        if (!isValidPdfFile(file)) return emptyList()
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        return pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val count = min(renderer.pageCount, maxPages)
                (0 until count).map { idx ->
                    renderer.openPage(idx).use { page ->
                        val desiredScale = when {
                            page.width <= 260 -> 3.2f
                            page.width <= 620 -> 2.4f
                            else -> 2.0f
                        }
                        val maxSide = max(page.width, page.height).toFloat().coerceAtLeast(1f)
                        val clampedScale = min(desiredScale, 2200f / maxSide).coerceAtLeast(1.0f)
                        val targetW = max(1, (page.width * clampedScale).toInt())
                        val targetH = max(1, (page.height * clampedScale).toInt())
                        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }
    }

    fun saveToDownloadsMediaStore(context: Context, pdfFile: File): Result<String> = runCatching {
        require(isValidPdfFile(pdfFile)) { "Invalid PDF file" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, pdfFile.name)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MAXBOOK")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create Downloads entry")
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(pdfFile).use { it.copyTo(out) }
            } ?: error("Unable to open Downloads output stream")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Downloads/MAXBOOK/${pdfFile.name}"
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "MAXBOOK").apply { mkdirs() }
            val dest = File(dir, pdfFile.name)
            pdfFile.copyTo(dest, overwrite = true)
            dest.absolutePath
        }
    }

    fun writePdfToUri(context: Context, pdfFile: File, targetUri: Uri): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            FileInputStream(pdfFile).use { it.copyTo(out) }
        } ?: error("Unable to write to selected file")
    }

    fun fileUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun sharePdf(context: Context, pdfFile: File, subject: String) {
        val uri = fileUri(context, pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openPdfExternal(context: Context, pdfFile: File) {
        val uri = fileUri(context, pdfFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : android.print.PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = android.print.PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                runCatching {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                }.onFailure {
                    callback?.onWriteFailed(it.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
