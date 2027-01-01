package com.nexbook.admin.domain

import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

@Serializable
enum class AdminAccountType(val label: String, val normalDebit: Boolean) {
    ASSET("Asset", true),
    LIABILITY("Liability", false),
    EQUITY("Equity", false),
    INCOME("Income", false),
    EXPENSE("Expense", true);

    companion object {
        fun fromRaw(raw: String?): AdminAccountType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

@Serializable
enum class AdminCounterpartyType(val label: String) {
    TENANT_CUSTOMER("Tenant / Customer"),
    VENDOR_SUPPLIER("Vendor / Supplier"),
    BOTH("Both Customer & Vendor");

    companion object {
        fun fromRaw(raw: String?): AdminCounterpartyType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TENANT_CUSTOMER
    }
}

@Serializable
enum class AdminInvoiceDocType(val label: String, val shortCode: String) {
    SUBSCRIPTION_INVOICE("Subscription Invoice", "SUB"),
    CUSTOMER_INVOICE("Customer Invoice", "INV"),
    VENDOR_BILL("Vendor Bill", "BILL"),
    RENEWAL_NOTICE("Renewal Notice", "REN");

    companion object {
        fun fromRaw(raw: String?): AdminInvoiceDocType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SUBSCRIPTION_INVOICE
    }
}

@Serializable
enum class AdminInvoiceStatus(val label: String) {
    DRAFT("Draft"),
    ISSUED("Issued"),
    PARTIAL("Partial"),
    PAID("Paid"),
    OVERDUE("Overdue"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): AdminInvoiceStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ISSUED
    }
}

@Serializable
enum class AdminPaymentDirection(val label: String) {
    RECEIPT_IN("Receipt In"),
    PAYMENT_OUT("Payment Out");

    companion object {
        fun fromRaw(raw: String?): AdminPaymentDirection =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RECEIPT_IN
    }
}

@Serializable
data class AdminAccount(
    val id: String,
    val code: String,
    val name: String,
    val type: AdminAccountType,
    val subType: String = "GENERAL",
    val openingBalance: String = "0.00",
    val systemAccount: Boolean = false,
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class AdminJournalLine(
    val id: String,
    val accountId: String,
    val accountCode: String,
    val accountName: String,
    val debit: String = "0.00",
    val credit: String = "0.00",
    val description: String = ""
)

@Serializable
data class AdminJournalEntry(
    val id: String,
    val entryNumber: String,
    val entryDateIso: String,
    val sourceType: String,
    val sourceId: String = "",
    val memo: String = "",
    val lines: List<AdminJournalLine> = emptyList(),
    val totalDebit: String = "0.00",
    val totalCredit: String = "0.00",
    val reversed: Boolean = false,
    val createdByUid: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class AdminTaxRate(
    val id: String,
    val name: String,
    val code: String,
    val ratePercent: String,
    val isDefault: Boolean = false,
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class AdminCounterparty(
    val id: String,
    val name: String,
    val type: AdminCounterpartyType = AdminCounterpartyType.TENANT_CUSTOMER,
    val tenantUid: String = "",
    val phoneE164: String = "",
    val email: String = "",
    val address: String = "",
    val country: String = "Pakistan",
    val taxId: String = "",
    val openingBalance: String = "0.00",
    val notes: String = "",
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class AdminInvoiceLine(
    val id: String,
    val description: String,
    val qty: String = "1",
    val unitPrice: String = "0.00",
    val taxRatePercent: String = "0.00",
    val lineSubtotal: String = "0.00",
    val lineTax: String = "0.00",
    val lineTotal: String = "0.00"
)

@Serializable
data class AdminInvoice(
    val id: String,
    val docType: AdminInvoiceDocType = AdminInvoiceDocType.SUBSCRIPTION_INVOICE,
    val docNumber: String = "",
    val counterpartyId: String = "",
    val counterpartyName: String,
    val counterpartyPhone: String = "",
    val counterpartyEmail: String = "",
    val tenantUid: String = "",
    val planId: String = "",
    val issueDateIso: String = "",
    val dueDateIso: String = "",
    val currencyCode: String = "PKR",
    val lines: List<AdminInvoiceLine> = emptyList(),
    val subtotal: String = "0.00",
    val taxAmount: String = "0.00",
    val discountAmount: String = "0.00",
    val totalAmount: String = "0.00",
    val paidAmount: String = "0.00",
    val status: AdminInvoiceStatus = AdminInvoiceStatus.ISSUED,
    val notes: String = "",
    val journalEntryId: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    val balanceDue: BigDecimal
        get() = AdminMoney.parse(totalAmount)
            .subtract(AdminMoney.parse(paidAmount))
            .max(BigDecimal.ZERO)
}

@Serializable
data class AdminPayment(
    val id: String,
    val receiptNumber: String = "",
    val direction: AdminPaymentDirection = AdminPaymentDirection.RECEIPT_IN,
    val counterpartyId: String = "",
    val counterpartyName: String,
    val invoiceId: String = "",
    val invoiceNumber: String = "",
    val paymentDateIso: String = "",
    val methodAccountId: String = "acc_cash",
    val methodName: String = "Cash in Hand",
    val currencyCode: String = "PKR",
    val amount: String = "0.00",
    val referenceNo: String = "",
    val notes: String = "",
    val journalEntryId: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

object AdminMoney {
    fun parse(raw: String?): BigDecimal {
        if (raw.isNullOrBlank()) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        val cleaned = raw.trim().replace(",", "")
        return runCatching { BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP) }
            .getOrDefault(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
    }

    fun scale(value: BigDecimal): BigDecimal = value.setScale(2, RoundingMode.HALF_UP)

    fun canonical(value: BigDecimal): String = scale(value).toPlainString()

    fun symbol(currencyCode: String): String = when (currencyCode.uppercase(Locale.US)) {
        "PKR" -> "Rs."
        "USD" -> "$"
        "SAR" -> "SAR"
        "AED" -> "AED"
        "GBP" -> "£"
        "EUR" -> "€"
        else -> currencyCode.uppercase(Locale.US)
    }

    fun format(amount: BigDecimal, currencyCode: String = "PKR"): String {
        val df = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
        val scaled = scale(amount)
        val sign = if (scaled < BigDecimal.ZERO) "-" else ""
        return "$sign${symbol(currencyCode)} ${df.format(scaled.abs())}"
    }

    fun format(raw: String?, currencyCode: String = "PKR"): String = format(parse(raw), currencyCode)
}

object AdminAccountingDefaults {
    fun defaultAccounts(now: Long = System.currentTimeMillis()): List<AdminAccount> = listOf(
        AdminAccount("acc_cash", "1010", "Cash in Hand", AdminAccountType.ASSET, "CASH", "0.00", true, true, now),
        AdminAccount("acc_bank", "1020", "Platform Operating Bank", AdminAccountType.ASSET, "BANK", "0.00", true, true, now),
        AdminAccount("acc_ar", "1100", "Subscription & Customer Receivables", AdminAccountType.ASSET, "RECEIVABLE", "0.00", true, true, now),
        AdminAccount("acc_ap", "2010", "Vendor Accounts Payable", AdminAccountType.LIABILITY, "PAYABLE", "0.00", true, true, now),
        AdminAccount("acc_tax", "2100", "Tax / VAT Payable", AdminAccountType.LIABILITY, "TAX", "0.00", true, true, now),
        AdminAccount("acc_equity", "3010", "Owner Equity & Retained Capital", AdminAccountType.EQUITY, "EQUITY", "0.00", true, true, now),
        AdminAccount("acc_sub_rev", "4010", "Subscription Revenue", AdminAccountType.INCOME, "SUBSCRIPTION", "0.00", true, true, now),
        AdminAccount("acc_svc_rev", "4020", "Onboarding & Custom Services", AdminAccountType.INCOME, "SERVICES", "0.00", true, true, now),
        AdminAccount("acc_cogs", "5010", "Infrastructure & Cloud Hosting", AdminAccountType.EXPENSE, "HOSTING", "0.00", true, true, now),
        AdminAccount("acc_ops_exp", "5100", "Operating & Support Expense", AdminAccountType.EXPENSE, "GENERAL", "0.00", true, true, now)
    )

    fun defaultTaxRates(now: Long = System.currentTimeMillis()): List<AdminTaxRate> = listOf(
        AdminTaxRate("tax_zero", "Zero / Exempt", "ZERO", "0.00", isDefault = true, active = true, updatedAtEpochMs = now),
        AdminTaxRate("tax_gst18", "Standard GST 18%", "GST18", "18.00", isDefault = false, active = true, updatedAtEpochMs = now),
        AdminTaxRate("tax_vat15", "VAT 15%", "VAT15", "15.00", isDefault = false, active = true, updatedAtEpochMs = now)
    )
}
