package com.nexbook.business.data.tools

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.nexbook.business.domain.model.*
import java.io.File
import java.math.BigDecimal

object WhatsAppStatementHelper {

    fun buildPartyStatementMessage(
        company: Company,
        party: Party,
        balance: BigDecimal,
        recentVouchers: List<Voucher>
    ): String {
        return buildPartyStatementFromTemplate(
            preset = PartyStatementPreset.LEDGER_STATEMENT,
            customBody = null,
            savedTemplate = null,
            company = company,
            party = party,
            balance = balance,
            recentVouchers = recentVouchers,
            filter = DateRangeFilter("FY ${company.fyStartDate.take(4)}", company.fyStartDate, company.fyEndDate)
        )
    }

    fun buildPartyStatementFromTemplate(
        preset: PartyStatementPreset,
        customBody: String?,
        savedTemplate: WhatsAppReportTemplate?,
        company: Company,
        party: Party,
        balance: BigDecimal,
        recentVouchers: List<Voucher>,
        filter: DateRangeFilter
    ): String = WhatsAppTemplateRegistry.renderPartyStatement(
        preset = preset,
        customBody = customBody,
        savedTemplate = savedTemplate,
        company = company,
        party = party,
        balance = balance,
        recentVouchers = recentVouchers,
        filter = filter
    )

    fun sendToWhatsApp(
        context: Context,
        phoneRaw: String?,
        message: String,
        pdfAttachment: File? = null
    ) {
        val pkg = resolveWhatsAppPackage(context)
        val digits = PhoneNumberHelper.formatForWhatsAppDigits(phoneRaw)

        if (pdfAttachment != null && PdfDocumentGenerator.isValidPdfFile(pdfAttachment)) {
            val uri = PdfDocumentGenerator.fileUri(context, pdfAttachment)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                if (pkg != null) setPackage(pkg)
                if (digits != null) putExtra("jid", "$digits@s.whatsapp.net")
            }
            runCatching {
                context.startActivity(sendIntent)
                return
            }
        }

        if (digits != null) {
            val waUri = Uri.parse("https://wa.me/$digits?text=${Uri.encode(message)}")
            val viewIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (pkg != null) setPackage(pkg)
            }
            runCatching {
                context.startActivity(viewIntent)
                return
            }
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (pkg != null) setPackage(pkg)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Statement").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun resolveWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            val installed = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
            }.isSuccess
            if (installed) return pkg
        }
        return null
    }
}
