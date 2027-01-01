package com.nexbook.admin.data.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.nexbook.admin.R
import com.nexbook.admin.domain.*
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class AdminDocumentGenerator(private val context: Context) {

    private companion object {
        const val PORTRAIT_W = 595
        const val PORTRAIT_H = 842
        const val LANDSCAPE_W = 842
        const val LANDSCAPE_H = 595
        const val MARGIN_H = 28f
        const val MARGIN_TOP = 26f
        const val FOOTER_RESERVED = 30f

        val BRAND_RED = Color.rgb(217, 30, 42)
        val DEEP_MAROON = Color.rgb(90, 12, 20)
        val INK_DARK = Color.rgb(26, 19, 21)
        val INK_MUTED = Color.rgb(101, 89, 93)
        val ROW_ALT = Color.rgb(250, 246, 247)
        val BORDER_LIGHT = Color.rgb(227, 218, 221)
        val SUMMARY_BG = Color.rgb(252, 236, 238)
    }

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK_DARK
        textSize = 15f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = BRAND_RED
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK_MUTED
        textSize = 9.5f
    }
    private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = DEEP_MAROON
        textSize = 10.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val headerBgPaint = Paint().apply { color = DEEP_MAROON }
    private val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 8.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK_DARK
        textSize = 8.5f
    }
    private val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK_DARK
        textSize = 8.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val altBgPaint = Paint().apply { color = ROW_ALT }
    private val linePaint = Paint().apply {
        color = BORDER_LIGHT
        strokeWidth = 0.8f
    }
    private val redLinePaint = Paint().apply {
        color = BRAND_RED
        strokeWidth = 2.2f
    }
    private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK_MUTED
        textSize = 8f
    }

    private fun exportsDir(): File = File(context.cacheDir, "exports").apply { mkdirs() }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").replace(Regex("_+"), "_").trim('_').ifBlank { "MAXBOOK_Console" }

    private fun loadLogoBitmap(): Bitmap? = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.maxbook_icon_mark)
    }.getOrNull()

    private fun drawBrandedHeader(
        canvas: Canvas,
        pageW: Int,
        docTitle: String,
        subtitle: String,
        rightBadge: String
    ): Float {
        canvas.drawLine(MARGIN_H, MARGIN_TOP, pageW - MARGIN_H, MARGIN_TOP, redLinePaint)
        var xStart = MARGIN_H
        val logo = loadLogoBitmap()
        if (logo != null) {
            val box = RectF(MARGIN_H, MARGIN_TOP + 8f, MARGIN_H + 34f, MARGIN_TOP + 42f)
            val scale = min(box.width() / logo.width.toFloat(), box.height() / logo.height.toFloat())
            val w = logo.width * scale
            val h = logo.height * scale
            val rect = RectF(box.left, box.top + (box.height() - h) / 2f, box.left + w, box.top + (box.height() - h) / 2f + h)
            canvas.drawBitmap(logo, null, rect, null)
            xStart = MARGIN_H + 42f
        }

        canvas.drawText("MAXBOOK CONSOLE", xStart, MARGIN_TOP + 21f, brandPaint)
        canvas.drawText("Platform Billing, Subscriptions & Ledger", xStart, MARGIN_TOP + 34f, subPaint)

        val rightW = titlePaint.measureText(docTitle)
        canvas.drawText(docTitle, pageW - MARGIN_H - rightW, MARGIN_TOP + 21f, titlePaint)
        val badgeW = subPaint.measureText(rightBadge)
        canvas.drawText(rightBadge, pageW - MARGIN_H - badgeW, MARGIN_TOP + 34f, subPaint)

        val yAfter = MARGIN_TOP + 52f
        canvas.drawLine(MARGIN_H, yAfter, pageW - MARGIN_H, yAfter, linePaint)
        if (subtitle.isNotBlank()) {
            canvas.drawText(subtitle, MARGIN_H, yAfter + 14f, subPaint)
            return yAfter + 24f
        }
        return yAfter + 12f
    }

    private fun drawFooter(canvas: Canvas, pageW: Int, pageH: Int, pageNum: Int, totalPages: Int) {
        val yLine = pageH - FOOTER_RESERVED
        canvas.drawLine(MARGIN_H, yLine, pageW - MARGIN_H, yLine, linePaint)
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        canvas.drawText("MAXBOOK CONSOLE • Generated $stamp", MARGIN_H, yLine + 14f, footerPaint)
        val pageLabel = "Page $pageNum of $totalPages"
        canvas.drawText(pageLabel, pageW - MARGIN_H - footerPaint.measureText(pageLabel), yLine + 14f, footerPaint)
    }

    private fun isNumericHeader(header: String): Boolean {
        val h = header.lowercase(Locale.US)
        return listOf("amount", "qty", "rate", "price", "tax", "total", "dr", "cr", "debit", "credit", "balance", "invoiced", "collected", "due", "outstanding")
            .any { h.contains(it) }
    }

    private fun clipText(paint: Paint, text: String, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.length > 1 && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return if (trimmed.length <= 1) text.take(1) else "$trimmed…"
    }

    fun generateInvoicePdf(invoice: AdminInvoice): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PORTRAIT_W, PORTRAIT_H, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawBrandedHeader(
            canvas = canvas,
            pageW = PORTRAIT_W,
            docTitle = invoice.docType.label.uppercase(Locale.US),
            subtitle = "Doc #: ${invoice.docNumber}  •  Status: ${invoice.status.label}",
            rightBadge = "Currency: ${invoice.currencyCode}"
        )

        // Bill To / Metadata Card
        val metaRect = RectF(MARGIN_H, y, PORTRAIT_W - MARGIN_H, y + 66f)
        val metaFill = Paint().apply { color = ROW_ALT }
        canvas.drawRoundRect(metaRect, 6f, 6f, metaFill)
        canvas.drawRoundRect(metaRect, 6f, 6f, Paint().apply {
            color = BORDER_LIGHT
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })

        canvas.drawText("BILLED COUNTERPARTY / TENANT", MARGIN_H + 10f, y + 16f, sectionPaint)
        canvas.drawText(invoice.counterpartyName, MARGIN_H + 10f, y + 32f, cellBoldPaint)
        val contactLine = listOf(invoice.counterpartyPhone, invoice.counterpartyEmail).filter { it.isNotBlank() }.joinToString("  •  ")
        if (contactLine.isNotBlank()) {
            canvas.drawText(contactLine, MARGIN_H + 10f, y + 46f, subPaint)
        }
        if (invoice.planId.isNotBlank()) {
            canvas.drawText("Plan: ${invoice.planId}  •  Tenant: ${invoice.tenantUid.ifBlank { "External" }}", MARGIN_H + 10f, y + 58f, subPaint)
        }

        val rightColX = PORTRAIT_W - MARGIN_H - 165f
        canvas.drawText("Issue Date: ${invoice.issueDateIso}", rightColX, y + 20f, cellPaint)
        canvas.drawText("Due Date: ${invoice.dueDateIso}", rightColX, y + 34f, cellPaint)
        canvas.drawText("Paid: ${AdminMoney.format(invoice.paidAmount, invoice.currencyCode)}", rightColX, y + 48f, cellPaint)
        canvas.drawText("Balance Due: ${AdminMoney.format(invoice.balanceDue, invoice.currencyCode)}", rightColX, y + 60f, cellBoldPaint)

        y += 80f

        // Table Header
        val usableW = PORTRAIT_W - 2 * MARGIN_H
        val colWidths = floatArrayOf(usableW * 0.44f, usableW * 0.12f, usableW * 0.16f, usableW * 0.12f, usableW * 0.16f)
        val headers = listOf("Description", "Qty", "Unit Price", "Tax %", "Line Total")
        canvas.drawRect(MARGIN_H, y, PORTRAIT_W - MARGIN_H, y + 22f, headerBgPaint)
        var x = MARGIN_H
        headers.forEachIndexed { i, h ->
            val alignRight = i > 0
            val tx = if (alignRight) x + colWidths[i] - 6f - headerTextPaint.measureText(h) else x + 6f
            canvas.drawText(h, tx, y + 14.5f, headerTextPaint)
            x += colWidths[i]
        }
        y += 22f

        invoice.lines.forEachIndexed { idx, line ->
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN_H, y, PORTRAIT_W - MARGIN_H, y + 20f, altBgPaint)
            }
            val vals = listOf(
                line.description,
                line.qty,
                AdminMoney.format(line.unitPrice, invoice.currencyCode),
                "${line.taxRatePercent}%",
                AdminMoney.format(line.lineTotal, invoice.currencyCode)
            )
            var cx = MARGIN_H
            vals.forEachIndexed { i, v ->
                val clipped = clipText(cellPaint, v, colWidths[i] - 12f)
                val tx = if (i > 0) cx + colWidths[i] - 6f - cellPaint.measureText(clipped) else cx + 6f
                canvas.drawText(clipped, tx, y + 13.5f, cellPaint)
                cx += colWidths[i]
            }
            canvas.drawLine(MARGIN_H, y + 20f, PORTRAIT_W - MARGIN_H, y + 20f, linePaint)
            y += 20f
        }

        y += 16f
        val totalsBox = RectF(PORTRAIT_W - MARGIN_H - 220f, y, PORTRAIT_W - MARGIN_H, y + 86f)
        canvas.drawRoundRect(totalsBox, 6f, 6f, Paint().apply { color = SUMMARY_BG })
        canvas.drawRoundRect(totalsBox, 6f, 6f, Paint().apply {
            color = BRAND_RED
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })

        fun drawTotalRow(label: String, value: String, rowY: Float, bold: Boolean = false) {
            val p = if (bold) cellBoldPaint else cellPaint
            canvas.drawText(label, totalsBox.left + 12f, rowY, p)
            canvas.drawText(value, totalsBox.right - 12f - p.measureText(value), rowY, p)
        }
        drawTotalRow("Subtotal", AdminMoney.format(invoice.subtotal, invoice.currencyCode), y + 18f)
        drawTotalRow("Tax", AdminMoney.format(invoice.taxAmount, invoice.currencyCode), y + 34f)
        drawTotalRow("Discount", AdminMoney.format(invoice.discountAmount, invoice.currencyCode), y + 50f)
        canvas.drawLine(totalsBox.left + 10f, y + 58f, totalsBox.right - 10f, y + 58f, linePaint)
        drawTotalRow("Total", AdminMoney.format(invoice.totalAmount, invoice.currencyCode), y + 75f, bold = true)

        if (invoice.notes.isNotBlank()) {
            canvas.drawText("Notes: ${invoice.notes}", MARGIN_H, y + 18f, subPaint)
        }

        drawFooter(canvas, PORTRAIT_W, PORTRAIT_H, 1, 1)
        doc.finishPage(page)

        val outFile = File(exportsDir(), "${sanitizeFileName(invoice.docNumber)}_${sanitizeFileName(invoice.counterpartyName)}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateReceiptPdf(payment: AdminPayment): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PORTRAIT_W, PORTRAIT_H, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawBrandedHeader(
            canvas = canvas,
            pageW = PORTRAIT_W,
            docTitle = if (payment.direction == AdminPaymentDirection.RECEIPT_IN) "PAYMENT RECEIPT" else "PAYMENT VOUCHER",
            subtitle = "${payment.receiptNumber}  •  Date: ${payment.paymentDateIso}",
            rightBadge = payment.direction.label
        )

        val box = RectF(MARGIN_H, y, PORTRAIT_W - MARGIN_H, y + 170f)
        canvas.drawRoundRect(box, 8f, 8f, Paint().apply { color = ROW_ALT })
        canvas.drawRoundRect(box, 8f, 8f, Paint().apply {
            color = BORDER_LIGHT
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })

        fun row(label: String, value: String, rowY: Float, bold: Boolean = false) {
            val p = if (bold) cellBoldPaint else cellPaint
            canvas.drawText(label, MARGIN_H + 14f, rowY, subPaint)
            canvas.drawText(value, MARGIN_H + 165f, rowY, p)
        }

        row("Voucher Number", payment.receiptNumber, y + 26f, bold = true)
        row("Counterparty", payment.counterpartyName, y + 48f, bold = true)
        row("Payment Method", payment.methodName, y + 70f)
        row("Linked Invoice", payment.invoiceNumber.ifBlank { "On-Account / General" }, y + 92f)
        row("Reference #", payment.referenceNo.ifBlank { "—" }, y + 114f)
        row("Amount", AdminMoney.format(payment.amount, payment.currencyCode), y + 140f, bold = true)
        if (payment.notes.isNotBlank()) {
            row("Notes", payment.notes, y + 160f)
        }

        drawFooter(canvas, PORTRAIT_W, PORTRAIT_H, 1, 1)
        doc.finishPage(page)

        val outFile = File(exportsDir(), "${sanitizeFileName(payment.receiptNumber)}_${sanitizeFileName(payment.counterpartyName)}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateStatementPdf(
        counterpartyName: String,
        counterpartyEmail: String,
        counterpartyPhone: String,
        invoices: List<AdminInvoice>,
        payments: List<AdminPayment>,
        startIso: String,
        endIso: String
    ): File {
        val rows = mutableListOf<List<String>>()
        invoices.sortedBy { it.issueDateIso }.forEach { inv ->
            rows += listOf(
                inv.issueDateIso,
                inv.docNumber,
                inv.docType.label,
                inv.totalAmount,
                inv.paidAmount,
                AdminMoney.canonical(inv.balanceDue)
            )
        }
        payments.sortedBy { it.paymentDateIso }.forEach { pay ->
            rows += listOf(
                pay.paymentDateIso,
                pay.receiptNumber,
                pay.direction.label,
                if (pay.direction == AdminPaymentDirection.PAYMENT_OUT) pay.amount else "0.00",
                if (pay.direction == AdminPaymentDirection.RECEIPT_IN) pay.amount else "0.00",
                "—"
            )
        }
        val totalInvoiced = invoices.fold(BigDecimal.ZERO) { a, i -> a.add(AdminMoney.parse(i.totalAmount)) }
        val totalPaid = payments.filter { it.direction == AdminPaymentDirection.RECEIPT_IN }
            .fold(BigDecimal.ZERO) { a, p -> a.add(AdminMoney.parse(p.amount)) }
        val balance = totalInvoiced.subtract(totalPaid).max(BigDecimal.ZERO)
        val subtitle = listOfNotNull(
            counterpartyName,
            counterpartyPhone.takeIf { it.isNotBlank() },
            counterpartyEmail.takeIf { it.isNotBlank() },
            "Period: $startIso to $endIso"
        ).joinToString(" • ")

        return generateReportPdf(
            title = "Statement of Account",
            subtitle = subtitle,
            headers = listOf("Date", "Doc #", "Type", "Billed", "Paid / Applied", "Balance Due"),
            rows = rows,
            summaryFooter = "Total Billed: ${AdminMoney.format(totalInvoiced)}  |  Receipts: ${AdminMoney.format(totalPaid)}  |  Net Due: ${AdminMoney.format(balance)}"
        )
    }

    fun generateReportPdf(
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        summaryFooter: String
    ): File {
        val isLandscape = headers.size >= 6 || headers.sumOf { it.length } > 55
        val pageW = if (isLandscape) LANDSCAPE_W else PORTRAIT_W
        val pageH = if (isLandscape) LANDSCAPE_H else PORTRAIT_H
        val usableW = pageW - 2 * MARGIN_H
        val colCount = max(1, headers.size)
        val colW = usableW / colCount.toFloat()

        val rowH = 19f
        val doc = PdfDocument()
        val rowsPerPageEstimate = ((pageH - 170f) / rowH).toInt().coerceAtLeast(8)
        val totalPages = max(1, ((rows.size.coerceAtLeast(1) - 1) / rowsPerPageEstimate) + 1)

        var rowIndex = 0
        var pageNum = 1

        while (pageNum == 1 || rowIndex < rows.size) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            var y = drawBrandedHeader(
                canvas = canvas,
                pageW = pageW,
                docTitle = title,
                subtitle = subtitle,
                rightBadge = "Generated Report"
            )

            // Table Header
            canvas.drawRect(MARGIN_H, y, pageW - MARGIN_H, y + 22f, headerBgPaint)
            headers.forEachIndexed { idx, h ->
                val x = MARGIN_H + idx * colW
                val clipped = clipText(headerTextPaint, h, colW - 8f)
                val tx = if (isNumericHeader(h)) x + colW - 5f - headerTextPaint.measureText(clipped) else x + 5f
                canvas.drawText(clipped, tx, y + 14.5f, headerTextPaint)
            }
            y += 22f

            val maxY = pageH - FOOTER_RESERVED - 38f
            var drewAnyOnPage = false
            while (rowIndex < rows.size && y + rowH <= maxY) {
                val r = rows[rowIndex]
                if (rowIndex % 2 == 1) {
                    canvas.drawRect(MARGIN_H, y, pageW - MARGIN_H, y + rowH, altBgPaint)
                }
                headers.forEachIndexed { colIdx, h ->
                    val valStr = r.getOrElse(colIdx) { "" }
                    val x = MARGIN_H + colIdx * colW
                    val clipped = clipText(cellPaint, valStr, colW - 8f)
                    val tx = if (isNumericHeader(h)) x + colW - 5f - cellPaint.measureText(clipped) else x + 5f
                    canvas.drawText(clipped, tx, y + 13f, cellPaint)
                }
                canvas.drawLine(MARGIN_H, y + rowH, pageW - MARGIN_H, y + rowH, linePaint)
                y += rowH
                rowIndex++
                drewAnyOnPage = true
            }

            if (rowIndex >= rows.size && summaryFooter.isNotBlank()) {
                y += 10f
                if (y + 26f <= pageH - FOOTER_RESERVED) {
                    val sumRect = RectF(MARGIN_H, y, pageW - MARGIN_H, y + 26f)
                    canvas.drawRoundRect(sumRect, 5f, 5f, Paint().apply { color = SUMMARY_BG })
                    canvas.drawRoundRect(sumRect, 5f, 5f, Paint().apply {
                        color = BRAND_RED
                        style = Paint.Style.STROKE
                        strokeWidth = 0.9f
                    })
                    canvas.drawText(clipText(cellBoldPaint, summaryFooter, usableW - 16f), MARGIN_H + 10f, y + 16.5f, cellBoldPaint)
                }
            }

            drawFooter(canvas, pageW, pageH, pageNum, totalPages)
            doc.finishPage(page)
            if (!drewAnyOnPage && rowIndex < rows.size) rowIndex++
            pageNum++
        }

        val outFile = File(exportsDir(), "${sanitizeFileName(title)}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }
}
