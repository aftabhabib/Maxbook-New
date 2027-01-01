package com.nexbook.admin.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AdminReportPeriod(val label: String) {
    ALL_TIME("All Time"),
    DAILY("Today"),
    WEEKLY("Last 7 Days"),
    MONTHLY("This Month"),
    YEARLY("This Year"),
    CUSTOM("Custom Range");

    fun dateRangeIso(customStartIso: String = "", customEndIso: String = ""): Pair<String, String> {
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val today = df.format(cal.time)
        return when (this) {
            ALL_TIME -> "2000-01-01" to "2099-12-31"
            DAILY -> today to today
            WEEKLY -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                df.format(cal.time) to today
            }
            MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                df.format(cal.time) to today
            }
            YEARLY -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                df.format(cal.time) to today
            }
            CUSTOM -> {
                val s = customStartIso.ifBlank { today }
                val e = customEndIso.ifBlank { today }
                if (s <= e) s to e else e to s
            }
        }
    }
}

data class AdminAccountLedgerLine(
    val dateIso: String,
    val entryNumber: String,
    val memo: String,
    val accountCode: String,
    val accountName: String,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val runningBalance: BigDecimal
)

data class AdminTrialBalanceRow(
    val account: AdminAccount,
    val debitTotal: BigDecimal,
    val creditTotal: BigDecimal
)

data class AdminTrialBalanceReport(
    val rows: List<AdminTrialBalanceRow>,
    val totalDebit: BigDecimal,
    val totalCredit: BigDecimal,
    val isBalanced: Boolean
)

data class AdminProfitAndLossRow(
    val account: AdminAccount,
    val amount: BigDecimal
)

data class AdminProfitAndLossReport(
    val incomeRows: List<AdminProfitAndLossRow>,
    val expenseRows: List<AdminProfitAndLossRow>,
    val totalIncome: BigDecimal,
    val totalExpenses: BigDecimal,
    val netProfit: BigDecimal
)

data class AdminBalanceSheetRow(
    val account: AdminAccount,
    val amount: BigDecimal
)

data class AdminBalanceSheetReport(
    val assets: List<AdminBalanceSheetRow>,
    val liabilities: List<AdminBalanceSheetRow>,
    val equityRows: List<AdminBalanceSheetRow>,
    val retainedEarnings: BigDecimal,
    val totalAssets: BigDecimal,
    val totalLiabilities: BigDecimal,
    val totalEquity: BigDecimal,
    val totalLiabilitiesAndEquity: BigDecimal
)

data class AdminCashFlowSummary(
    val inflows: BigDecimal,
    val outflows: BigDecimal,
    val netCashFlow: BigDecimal,
    val closingCashBalance: BigDecimal
)

data class AdminBusinessRevenueRow(
    val tenantUid: String,
    val username: String,
    val businessName: String,
    val planId: String,
    val invoicedTotal: BigDecimal,
    val collectedTotal: BigDecimal,
    val outstandingTotal: BigDecimal,
    val invoiceCount: Int
)

object AdminAccountingEngine {

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun computeInvoiceLine(
        id: String,
        description: String,
        qtyRaw: String,
        unitPriceRaw: String,
        taxRateRaw: String
    ): AdminInvoiceLine {
        val qty = runCatching { BigDecimal(qtyRaw.trim().replace(",", "")) }
            .getOrDefault(BigDecimal.ONE)
            .max(BigDecimal.ZERO)
        val unitPrice = AdminMoney.parse(unitPriceRaw).max(BigDecimal.ZERO)
        val taxRate = AdminMoney.parse(taxRateRaw).max(BigDecimal.ZERO)

        val subtotal = qty.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP)
        val tax = subtotal.multiply(taxRate)
            .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        val total = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP)

        return AdminInvoiceLine(
            id = id,
            description = description.trim(),
            qty = qty.stripTrailingZeros().toPlainString(),
            unitPrice = AdminMoney.canonical(unitPrice),
            taxRatePercent = AdminMoney.canonical(taxRate),
            lineSubtotal = AdminMoney.canonical(subtotal),
            lineTax = AdminMoney.canonical(tax),
            lineTotal = AdminMoney.canonical(total)
        )
    }

    fun isEntryBalanced(lines: List<AdminJournalLine>): Boolean {
        if (lines.size < 2) return false
        var dr = BigDecimal.ZERO
        var cr = BigDecimal.ZERO
        lines.forEach { l ->
            val d = AdminMoney.parse(l.debit)
            val c = AdminMoney.parse(l.credit)
            if (d < BigDecimal.ZERO || c < BigDecimal.ZERO) return false
            dr = dr.add(d)
            cr = cr.add(c)
        }
        return dr > BigDecimal.ZERO && dr.compareTo(cr) == 0
    }

    fun computeAccountNetBalance(
        account: AdminAccount,
        entries: List<AdminJournalEntry>,
        upToIso: String = "2099-12-31"
    ): BigDecimal {
        var balance = AdminMoney.parse(account.openingBalance)
        entries.asSequence()
            .filter { !it.reversed && it.entryDateIso <= upToIso }
            .forEach { entry ->
                entry.lines.filter { it.accountId == account.id || it.accountCode == account.code }
                    .forEach { line ->
                        val dr = AdminMoney.parse(line.debit)
                        val cr = AdminMoney.parse(line.credit)
                        balance = if (account.type.normalDebit) {
                            balance.add(dr).subtract(cr)
                        } else {
                            balance.add(cr).subtract(dr)
                        }
                    }
            }
        return AdminMoney.scale(balance)
    }

    fun computeGeneralLedger(
        account: AdminAccount,
        entries: List<AdminJournalEntry>,
        startIso: String,
        endIso: String
    ): List<AdminAccountLedgerLine> {
        var running = AdminMoney.parse(account.openingBalance)
        val sorted = entries.filter { !it.reversed && it.entryDateIso <= endIso }
            .sortedWith(compareBy<AdminJournalEntry> { it.entryDateIso }.thenBy { it.createdAtEpochMs })

        val out = mutableListOf<AdminAccountLedgerLine>()
        sorted.forEach { entry ->
            entry.lines.filter { it.accountId == account.id || it.accountCode == account.code }
                .forEach { line ->
                    val dr = AdminMoney.parse(line.debit)
                    val cr = AdminMoney.parse(line.credit)
                    running = if (account.type.normalDebit) {
                        running.add(dr).subtract(cr)
                    } else {
                        running.add(cr).subtract(dr)
                    }
                    if (entry.entryDateIso >= startIso) {
                        out += AdminAccountLedgerLine(
                            dateIso = entry.entryDateIso,
                            entryNumber = entry.entryNumber,
                            memo = line.description.ifBlank { entry.memo },
                            accountCode = account.code,
                            accountName = account.name,
                            debit = dr,
                            credit = cr,
                            runningBalance = AdminMoney.scale(running)
                        )
                    }
                }
        }
        return out
    }

    fun computeTrialBalance(
        accounts: List<AdminAccount>,
        entries: List<AdminJournalEntry>,
        startIso: String,
        endIso: String
    ): AdminTrialBalanceReport {
        val filtered = entries.filter { !it.reversed && it.entryDateIso in startIso..endIso }
        val rows = accounts.sortedBy { it.code }.map { acc ->
            var dr = BigDecimal.ZERO
            var cr = BigDecimal.ZERO
            val opening = AdminMoney.parse(acc.openingBalance)
            if (opening > BigDecimal.ZERO) {
                if (acc.type.normalDebit) dr = dr.add(opening) else cr = cr.add(opening)
            }
            filtered.forEach { entry ->
                entry.lines.filter { it.accountId == acc.id || it.accountCode == acc.code }
                    .forEach { line ->
                        dr = dr.add(AdminMoney.parse(line.debit))
                        cr = cr.add(AdminMoney.parse(line.credit))
                    }
            }
            val netDr: BigDecimal
            val netCr: BigDecimal
            if (dr >= cr) {
                netDr = AdminMoney.scale(dr.subtract(cr))
                netCr = AdminMoney.scale(BigDecimal.ZERO)
            } else {
                netDr = AdminMoney.scale(BigDecimal.ZERO)
                netCr = AdminMoney.scale(cr.subtract(dr))
            }
            AdminTrialBalanceRow(acc, netDr, netCr)
        }
        val totalDr = AdminMoney.scale(rows.fold(BigDecimal.ZERO) { a, r -> a.add(r.debitTotal) })
        val totalCr = AdminMoney.scale(rows.fold(BigDecimal.ZERO) { a, r -> a.add(r.creditTotal) })
        return AdminTrialBalanceReport(
            rows = rows,
            totalDebit = totalDr,
            totalCredit = totalCr,
            isBalanced = totalDr.compareTo(totalCr) == 0
        )
    }

    fun computeProfitAndLoss(
        accounts: List<AdminAccount>,
        entries: List<AdminJournalEntry>,
        startIso: String,
        endIso: String
    ): AdminProfitAndLossReport {
        val periodEntries = entries.filter { !it.reversed && it.entryDateIso in startIso..endIso }
        val incomeRows = accounts.filter { it.type == AdminAccountType.INCOME }
            .sortedBy { it.code }
            .map { acc ->
                val net = periodEntries.flatMap { it.lines }
                    .filter { it.accountId == acc.id || it.accountCode == acc.code }
                    .fold(BigDecimal.ZERO) { sum, l ->
                        sum.add(AdminMoney.parse(l.credit)).subtract(AdminMoney.parse(l.debit))
                    }
                AdminProfitAndLossRow(acc, AdminMoney.scale(net))
            }
        val expenseRows = accounts.filter { it.type == AdminAccountType.EXPENSE }
            .sortedBy { it.code }
            .map { acc ->
                val net = periodEntries.flatMap { it.lines }
                    .filter { it.accountId == acc.id || it.accountCode == acc.code }
                    .fold(BigDecimal.ZERO) { sum, l ->
                        sum.add(AdminMoney.parse(l.debit)).subtract(AdminMoney.parse(l.credit))
                    }
                AdminProfitAndLossRow(acc, AdminMoney.scale(net))
            }
        val totalIncome = AdminMoney.scale(incomeRows.fold(BigDecimal.ZERO) { a, r -> a.add(r.amount) })
        val totalExpenses = AdminMoney.scale(expenseRows.fold(BigDecimal.ZERO) { a, r -> a.add(r.amount) })
        return AdminProfitAndLossReport(
            incomeRows = incomeRows,
            expenseRows = expenseRows,
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            netProfit = AdminMoney.scale(totalIncome.subtract(totalExpenses))
        )
    }

    fun computeBalanceSheet(
        accounts: List<AdminAccount>,
        entries: List<AdminJournalEntry>,
        asOfIso: String
    ): AdminBalanceSheetReport {
        val assets = accounts.filter { it.type == AdminAccountType.ASSET }
            .sortedBy { it.code }
            .map { AdminBalanceSheetRow(it, computeAccountNetBalance(it, entries, asOfIso)) }
        val liabilities = accounts.filter { it.type == AdminAccountType.LIABILITY }
            .sortedBy { it.code }
            .map { AdminBalanceSheetRow(it, computeAccountNetBalance(it, entries, asOfIso)) }
        val equityRows = accounts.filter { it.type == AdminAccountType.EQUITY }
            .sortedBy { it.code }
            .map { AdminBalanceSheetRow(it, computeAccountNetBalance(it, entries, asOfIso)) }

        val pnl = computeProfitAndLoss(accounts, entries, "1900-01-01", asOfIso)
        val totalAssets = AdminMoney.scale(assets.fold(BigDecimal.ZERO) { a, r -> a.add(r.amount) })
        val totalLiabilities = AdminMoney.scale(liabilities.fold(BigDecimal.ZERO) { a, r -> a.add(r.amount) })
        val equityBase = AdminMoney.scale(equityRows.fold(BigDecimal.ZERO) { a, r -> a.add(r.amount) })
        val totalEquity = AdminMoney.scale(equityBase.add(pnl.netProfit))

        return AdminBalanceSheetReport(
            assets = assets,
            liabilities = liabilities,
            equityRows = equityRows,
            retainedEarnings = pnl.netProfit,
            totalAssets = totalAssets,
            totalLiabilities = totalLiabilities,
            totalEquity = totalEquity,
            totalLiabilitiesAndEquity = AdminMoney.scale(totalLiabilities.add(totalEquity))
        )
    }

    fun computeCashFlow(
        accounts: List<AdminAccount>,
        payments: List<AdminPayment>,
        entries: List<AdminJournalEntry>,
        startIso: String,
        endIso: String
    ): AdminCashFlowSummary {
        val periodPayments = payments.filter { it.paymentDateIso in startIso..endIso }
        val inflows = AdminMoney.scale(
            periodPayments.filter { it.direction == AdminPaymentDirection.RECEIPT_IN }
                .fold(BigDecimal.ZERO) { acc, p -> acc.add(AdminMoney.parse(p.amount)) }
        )
        val outflows = AdminMoney.scale(
            periodPayments.filter { it.direction == AdminPaymentDirection.PAYMENT_OUT }
                .fold(BigDecimal.ZERO) { acc, p -> acc.add(AdminMoney.parse(p.amount)) }
        )
        val cashAccounts = accounts.filter { it.subType == "CASH" || it.subType == "BANK" }
        val closingCash = AdminMoney.scale(
            cashAccounts.fold(BigDecimal.ZERO) { acc, a ->
                acc.add(computeAccountNetBalance(a, entries, endIso))
            }
        )
        return AdminCashFlowSummary(
            inflows = inflows,
            outflows = outflows,
            netCashFlow = AdminMoney.scale(inflows.subtract(outflows)),
            closingCashBalance = closingCash
        )
    }

    fun computeBusinessRevenueReport(
        users: List<BusinessUserAccount>,
        invoices: List<AdminInvoice>,
        startIso: String,
        endIso: String
    ): List<AdminBusinessRevenueRow> {
        val filtered = invoices.filter {
            it.status != AdminInvoiceStatus.CANCELLED &&
                it.docType != AdminInvoiceDocType.VENDOR_BILL &&
                it.docType != AdminInvoiceDocType.RENEWAL_NOTICE &&
                it.issueDateIso in startIso..endIso
        }
        val byTenant = filtered.groupBy { it.tenantUid.ifBlank { it.counterpartyName.lowercase(Locale.US) } }
        val userByTenant = users.associateBy { it.tenantUid }

        return byTenant.map { (key, list) ->
            val user = userByTenant[key]
            val first = list.first()
            val invoiced = AdminMoney.scale(list.fold(BigDecimal.ZERO) { acc, i -> acc.add(AdminMoney.parse(i.totalAmount)) })
            val collected = AdminMoney.scale(list.fold(BigDecimal.ZERO) { acc, i -> acc.add(AdminMoney.parse(i.paidAmount)) })
            val outstanding = AdminMoney.scale(invoiced.subtract(collected).max(BigDecimal.ZERO))
            AdminBusinessRevenueRow(
                tenantUid = user?.tenantUid ?: first.tenantUid,
                username = user?.username ?: first.counterpartyName,
                businessName = user?.businessName ?: first.counterpartyName,
                planId = user?.planId ?: first.planId,
                invoicedTotal = invoiced,
                collectedTotal = collected,
                outstandingTotal = outstanding,
                invoiceCount = list.size
            )
        }.sortedByDescending { it.invoicedTotal }
    }
}
