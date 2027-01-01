package com.nexbook.business.domain.model

import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DefaultTemplateSpec(
    val reportType: ReportType,
    val title: String,
    val body: String,
    val extraTokens: List<String> = emptyList()
)

enum class PartyStatementPreset(
    val label: String,
    val subtitle: String
) {
    LEDGER_STATEMENT("Ledger Statement", "Company statement template with recent transactions"),
    PAYMENT_REMINDER("Payment Reminder", "Polite balance due reminder with account terms"),
    BALANCE_CONFIRMATION("Balance Confirmation", "Periodic reconciliation & confirmation summary")
}

object WhatsAppTemplateRegistry {

    val COMMON_TOKENS = listOf(
        "{company_name}",
        "{report_title}",
        "{start_date}",
        "{end_date}",
        "{report_date}",
        "{generated_date}",
        "{currency}",
        "{selected_entity}",
        "{row_count}",
        "{footer_summary}",
        "{top_rows}"
    )

    val PARTY_STATEMENT_TOKENS = listOf(
        "{company_name}",
        "{party_name}",
        "{party_type}",
        "{party_balance}",
        "{balance_status}",
        "{recent_vouchers}",
        "{start_date}",
        "{end_date}",
        "{currency}",
        "{generated_date}",
        "{footer_summary}"
    )

    private val defaultSpecs: Map<ReportType, DefaultTemplateSpec> = ReportType.entries.associateWith { rt ->
        val header = "*{company_name}*\n*{report_title}*"
        val period = "Period: {start_date} to {end_date} ({currency})"
        val extra = when (rt) {
            ReportType.PROFIT_AND_LOSS -> "\n{footer_summary}\n"
            ReportType.BALANCE_SHEET -> "\nAs of: {report_date}\n{footer_summary}\n"
            ReportType.CUSTOMER_LEDGER, ReportType.SUPPLIER_LEDGER -> "\nAccount: {selected_entity}\n{footer_summary}\n"
            ReportType.RECEIVABLES, ReportType.PAYABLES -> "\n{footer_summary}\n"
            ReportType.LOW_STOCK -> "\nReorder Alert ({row_count} items)\n{footer_summary}\n"
            else -> "\nRecords: {row_count}\n{footer_summary}\n"
        }
        val body = """
            $header
            $period$extra
            *Highlights:*
            {top_rows}

            _Generated on {generated_date} via MAXBOOK_
        """.trimIndent()
        DefaultTemplateSpec(
            reportType = rt,
            title = "${rt.title} WhatsApp Summary",
            body = body,
            extraTokens = when (rt) {
                ReportType.CUSTOMER_LEDGER, ReportType.SUPPLIER_LEDGER -> listOf("{selected_entity}")
                else -> emptyList()
            }
        )
    }

    fun defaultTemplateFor(
        userId: String,
        companyId: String,
        reportType: ReportType
    ): WhatsAppReportTemplate {
        val spec = defaultSpecs.getValue(reportType)
        return WhatsAppReportTemplate(
            id = "${companyId}_wt_${reportType.name}",
            userId = userId,
            companyId = companyId,
            reportType = reportType,
            title = spec.title,
            templateBody = spec.body,
            custom = false
        )
    }

    fun defaultTemplates(userId: String, companyId: String): List<WhatsAppReportTemplate> =
        ReportType.entries.map { defaultTemplateFor(userId, companyId, it) }

    fun tokensFor(reportType: ReportType): List<String> =
        (COMMON_TOKENS + defaultSpecs.getValue(reportType).extraTokens).distinct()

    fun defaultPartyPresetBody(
        preset: PartyStatementPreset,
        savedTemplate: WhatsAppReportTemplate? = null
    ): String = when (preset) {
        PartyStatementPreset.LEDGER_STATEMENT -> {
            if (savedTemplate != null && savedTemplate.custom && savedTemplate.templateBody.isNotBlank()) {
                savedTemplate.templateBody
            } else {
                """
                    *{company_name}*
                    *{report_title}* — {party_name} ({party_type})
                    Period: {start_date} to {end_date} ({currency})
                    *Current Balance:* {party_balance} ({balance_status})

                    *Recent Transactions:*
                    {recent_vouchers}

                    _Generated on {generated_date} via MAXBOOK_
                """.trimIndent()
            }
        }
        PartyStatementPreset.PAYMENT_REMINDER -> """
            Dear *{party_name}*,
            Greetings from *{company_name}*.

            This is a friendly reminder regarding your account statement as of {end_date}.
            *Balance Status:* {balance_status}
            *Amount:* {party_balance}

            *Recent Activity:*
            {recent_vouchers}

            Please feel free to reach out for any clarification. Thank you for your business!
            _Sent via MAXBOOK on {generated_date}_
        """.trimIndent()
        PartyStatementPreset.BALANCE_CONFIRMATION -> """
            *{company_name} — Balance Confirmation*
            Party: *{party_name}* ({party_type})
            Statement Period: {start_date} to {end_date}

            As per our books, your closing balance is *{party_balance}* ({balance_status}).

            *Summary:*
            {footer_summary}

            Kindly confirm this balance or notify us of any discrepancies.
            _Generated on {generated_date} via MAXBOOK_
        """.trimIndent()
    }

    fun renderPartyStatement(
        preset: PartyStatementPreset,
        customBody: String?,
        savedTemplate: WhatsAppReportTemplate?,
        company: Company,
        party: Party,
        balance: BigDecimal,
        recentVouchers: List<Voucher>,
        filter: DateRangeFilter
    ): String {
        val cur = company.currencyCode
        val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val statusLabel = when {
            balance > BigDecimal.ZERO -> "Receivable (Due from party)"
            balance < BigDecimal.ZERO -> "Payable (Owed to party)"
            else -> "Settled"
        }
        val formattedBalance = Money.format(balance.abs(), cur)
        val recentText = if (recentVouchers.isEmpty()) {
            "No vouchers recorded in the current view."
        } else {
            recentVouchers.take(8).joinToString("\n") { v ->
                "• ${v.dateIso} | ${v.voucherNumber} (${v.voucherType.label}): ${Money.format(Money.parse(v.totalAmount), cur)}"
            }
        }
        val reportType = if (party.type == PartyType.SUPPLIER) ReportType.SUPPLIER_LEDGER else ReportType.CUSTOMER_LEDGER
        val footerSummary = "Closing Balance: $formattedBalance • $statusLabel (${recentVouchers.size} voucher(s))"

        val templateBody = customBody?.takeIf { it.isNotBlank() }
            ?: defaultPartyPresetBody(preset, savedTemplate)

        val replacements = mapOf(
            "{company_name}" to company.name,
            "{report_title}" to reportType.title,
            "{start_date}" to filter.startDateIso,
            "{end_date}" to filter.endDateIso,
            "{report_date}" to filter.endDateIso,
            "{generated_date}" to nowStr,
            "{currency}" to cur,
            "{selected_entity}" to party.name,
            "{party_name}" to party.name,
            "{party_type}" to party.type.label,
            "{party_balance}" to formattedBalance,
            "{balance_status}" to statusLabel,
            "{row_count}" to recentVouchers.size.toString(),
            "{footer_summary}" to footerSummary,
            "{top_rows}" to recentText,
            "{recent_vouchers}" to recentText
        )

        var output = templateBody
        replacements.forEach { (token, value) ->
            output = output.replace(token, value)
        }
        return output.trim()
    }

    fun render(
        template: WhatsAppReportTemplate,
        report: ReportResult,
        company: Company,
        filter: DateRangeFilter,
        selectedEntityLabel: String = "All"
    ): String {
        val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val topRowsText = if (report.table.rows.isEmpty()) {
            "No records found for this period."
        } else {
            report.table.rows.take(10).joinToString("\n") { row ->
                "• " + row.joinToString(" | ")
            } + if (report.table.rows.size > 10) "\n...and ${report.table.rows.size - 10} more rows (see attached PDF)." else ""
        }

        val replacements = mapOf(
            "{company_name}" to company.name,
            "{report_title}" to report.title,
            "{start_date}" to filter.startDateIso,
            "{end_date}" to filter.endDateIso,
            "{report_date}" to filter.endDateIso,
            "{generated_date}" to nowStr,
            "{currency}" to company.currencyCode,
            "{selected_entity}" to selectedEntityLabel,
            "{row_count}" to report.table.rows.size.toString(),
            "{footer_summary}" to report.table.footerSummary,
            "{top_rows}" to topRowsText,
            "{party_name}" to selectedEntityLabel,
            "{party_type}" to if (report.reportType == ReportType.SUPPLIER_LEDGER) "Supplier" else "Customer",
            "{party_balance}" to report.table.footerSummary,
            "{balance_status}" to report.subtitle,
            "{recent_vouchers}" to topRowsText
        )

        var output = template.templateBody
        replacements.forEach { (token, value) ->
            output = output.replace(token, value)
        }
        return output.trim()
    }
}

