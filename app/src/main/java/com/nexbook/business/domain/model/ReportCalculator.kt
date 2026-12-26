package com.nexbook.business.domain.model

import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportCalculator {

    fun currentDateIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun inRange(dateIso: String, filter: DateRangeFilter): Boolean =
        dateIso >= filter.startDateIso && dateIso <= filter.endDateIso

    fun computeDashboard(
        company: Company,
        accounts: List<Account>,
        parties: List<Party>,
        items: List<Item>,
        vouchers: List<Voucher>,
        journalLines: List<JournalLine>,
        stockMovements: List<StockMovement>,
        filter: DateRangeFilter = DateRangeFilter(),
        todayIso: String = currentDateIso()
    ): DashboardMetrics {
        val postedVouchers = vouchers.filter { it.status == VoucherStatus.POSTED && inRange(it.dateIso, filter) }
        val totalSales = postedVouchers
            .filter { it.voucherType == VoucherType.SALES_INVOICE }
            .fold(BigDecimal.ZERO) { acc, v -> acc.add(Money.parse(v.totalAmount)) }
            .subtract(
                postedVouchers.filter { it.voucherType == VoucherType.SALES_RETURN }
                    .fold(BigDecimal.ZERO) { acc, v -> acc.add(Money.parse(v.totalAmount)) }
            )
        val totalPurchases = postedVouchers
            .filter { it.voucherType == VoucherType.PURCHASE_INVOICE }
            .fold(BigDecimal.ZERO) { acc, v -> acc.add(Money.parse(v.totalAmount)) }
            .subtract(
                postedVouchers.filter { it.voucherType == VoucherType.PURCHASE_RETURN }
                    .fold(BigDecimal.ZERO) { acc, v -> acc.add(Money.parse(v.totalAmount)) }
            )

        val todayPosted = vouchers.filter { it.status == VoucherStatus.POSTED && it.dateIso == todayIso }
        val todaySalesInvoices = todayPosted.filter { it.voucherType == VoucherType.SALES_INVOICE }
        val todaySalesReturns = todayPosted.filter { it.voucherType == VoucherType.SALES_RETURN }
        val todaySales = todaySalesInvoices
            .fold(BigDecimal.ZERO) { acc, v -> acc.add(Money.parse(v.totalAmount)) }
            .subtract(todaySalesReturns.fold(BigDecimal.ZERO) { acc, v -> acc.add(Money.parse(v.totalAmount)) })
        val todaySalesCount = todaySalesInvoices.size + todaySalesReturns.size

        val todayPurchaseInvoices = todayPosted.filter { it.voucherType == VoucherType.PURCHASE_INVOICE }
        val todayPurchaseReturns = todayPosted.filter { it.voucherType == VoucherType.PURCHASE_RETURN }
        val todayPurchases = todayPurchaseInvoices
            .fold(BigDecimal.ZERO) { acc, v -> acc.add(Money.parse(v.totalAmount)) }
            .subtract(todayPurchaseReturns.fold(BigDecimal.ZERO) { acc, v -> acc.add(Money.parse(v.totalAmount)) })
        val todayPurchasesCount = todayPurchaseInvoices.size + todayPurchaseReturns.size

        val rangeLines = journalLines.filter { inRange(it.dateIso, filter) }
        val linesByAcc = rangeLines.groupBy { it.accountId }
        val allLinesByAcc = journalLines.groupBy { it.accountId }

        var totalIncome = BigDecimal.ZERO
        var totalExpenses = BigDecimal.ZERO
        accounts.forEach { acc ->
            val accLines = linesByAcc[acc.id].orEmpty()
            val dr = accLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
            val cr = accLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)) }
            when (acc.type) {
                AccountType.INCOME -> totalIncome = totalIncome.add(cr.subtract(dr))
                AccountType.EXPENSE -> totalExpenses = totalExpenses.add(dr.subtract(cr))
                else -> Unit
            }
        }
        val netProfit = Money.scale(totalIncome.subtract(totalExpenses))

        val cashAndBankBalance = accounts
            .filter { it.subType == AccountSubType.CASH || it.subType == AccountSubType.BANK }
            .fold(BigDecimal.ZERO) { sum, acc ->
                val accLines = allLinesByAcc[acc.id].orEmpty()
                val dr = accLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
                val cr = accLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)) }
                sum.add(Money.parse(acc.openingBalance)).add(dr).subtract(cr)
            }

        var receivables = BigDecimal.ZERO
        var payables = BigDecimal.ZERO
        parties.filter { !it.archived }.forEach { party ->
            val bal = computePartyBalance(party, accounts, journalLines)
            if (bal > BigDecimal.ZERO) receivables = receivables.add(bal)
            else if (bal < BigDecimal.ZERO) payables = payables.add(bal.abs())
        }

        val stockByItem = stockMovements.groupBy { it.itemId }
        var stockValue = BigDecimal.ZERO
        var lowStockCount = 0
        items.filter { !it.archived && it.itemType == ItemType.GOODS }.forEach { item ->
            val onHand = computeItemQuantity(item, stockByItem[item.id].orEmpty())
            val unitCost = Money.parse(item.costPrice)
            stockValue = stockValue.add(Money.scale(onHand.multiply(unitCost)))
            if (onHand <= Money.parseQty(item.reorderPoint)) {
                lowStockCount++
            }
        }

        val drafts = vouchers.count { it.status == VoucherStatus.DRAFT }

        return DashboardMetrics(
            totalSales = Money.scale(totalSales),
            totalPurchases = Money.scale(totalPurchases),
            netProfit = netProfit,
            cashAndBankBalance = Money.scale(cashAndBankBalance),
            receivablesTotal = Money.scale(receivables),
            payablesTotal = Money.scale(payables),
            stockValue = Money.scale(stockValue),
            totalIncome = Money.scale(totalIncome),
            totalExpenses = Money.scale(totalExpenses),
            lowStockCount = lowStockCount,
            draftVoucherCount = drafts,
            todayDateIso = todayIso,
            todaySales = Money.scale(todaySales),
            todaySalesCount = todaySalesCount,
            todayPurchases = Money.scale(todayPurchases),
            todayPurchasesCount = todayPurchasesCount
        )
    }

    fun computeAccountBalance(account: Account, journalLines: List<JournalLine>): BigDecimal {
        val accLines = journalLines.filter { it.accountId == account.id }
        val dr = accLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
        val cr = accLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)) }
        val opening = Money.parse(account.openingBalance)
        return Money.scale(
            if (account.type.normalDebit) opening.add(dr).subtract(cr)
            else opening.add(cr).subtract(dr)
        )
    }

    /**
     * Positive = Receivable (Customer owes business); Negative = Payable (Business owes supplier)
     */
    fun computePartyBalance(
        party: Party,
        accounts: List<Account>,
        journalLines: List<JournalLine>
    ): BigDecimal {
        val arApIds = accounts
            .filter { it.subType == AccountSubType.RECEIVABLE || it.subType == AccountSubType.PAYABLE }
            .map { it.id }
            .toSet()
        val opening = Money.parse(party.openingBalance).let {
            if (party.openingBalanceReceivable) it else it.negate()
        }
        val partyLines = journalLines.filter { it.partyId == party.id && it.accountId in arApIds }
        val dr = partyLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
        val cr = partyLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)) }
        return Money.scale(opening.add(dr).subtract(cr))
    }

    fun computeItemQuantity(item: Item, movements: List<StockMovement>): BigDecimal {
        val opening = Money.parseQty(item.openingQty)
        val delta = movements.fold(BigDecimal.ZERO) { s, m -> s.add(Money.parseQty(m.quantityDelta)) }
        return Money.scaleQty(opening.add(delta))
    }

    fun buildReport(
        type: ReportType,
        company: Company,
        accounts: List<Account>,
        parties: List<Party>,
        warehouses: List<Warehouse>,
        items: List<Item>,
        vouchers: List<Voucher>,
        voucherLines: List<VoucherLine>,
        journalLines: List<JournalLine>,
        stockMovements: List<StockMovement>,
        filter: DateRangeFilter = DateRangeFilter(),
        selectedPartyId: String? = null,
        selectedAccountId: String? = null,
        selectedItemId: String? = null,
        selectedWarehouseId: String? = null
    ): ReportResult {
        val cur = company.currencyCode
        val partiesById = parties.associateBy { it.id }
        val accountsById = accounts.associateBy { it.id }
        val itemsById = items.associateBy { it.id }
        val warehousesById = warehouses.associateBy { it.id }
        val vouchersById = vouchers.associateBy { it.id }

        val rangeLines = journalLines.filter { inRange(it.dateIso, filter) }
        val rangeVouchers = vouchers.filter { inRange(it.dateIso, filter) && it.status == VoucherStatus.POSTED }
        val rangeMoves = stockMovements.filter { inRange(it.dateIso, filter) }

        val table = when (type) {
            ReportType.TRIAL_BALANCE -> {
                var totalDr = BigDecimal.ZERO
                var totalCr = BigDecimal.ZERO
                val rows = accounts.sortedBy { it.code }.mapNotNull { acc ->
                    val bal = computeAccountBalance(acc, journalLines.filter { it.dateIso <= filter.endDateIso })
                    if (bal.compareTo(BigDecimal.ZERO) == 0 && !acc.systemAccount) return@mapNotNull null
                    val dr = if ((acc.type.normalDebit && bal >= BigDecimal.ZERO) || (!acc.type.normalDebit && bal < BigDecimal.ZERO)) bal.abs() else BigDecimal.ZERO
                    val cr = if ((!acc.type.normalDebit && bal >= BigDecimal.ZERO) || (acc.type.normalDebit && bal < BigDecimal.ZERO)) bal.abs() else BigDecimal.ZERO
                    totalDr = totalDr.add(dr)
                    totalCr = totalCr.add(cr)
                    listOf(acc.code, acc.name, acc.type.label, Money.formatPlain(dr), Money.formatPlain(cr))
                }
                ReportTable(
                    headers = listOf("Code", "Account", "Type", "Dr ($cur)", "Cr ($cur)"),
                    rows = rows,
                    footerSummary = "Total Dr: ${Money.format(totalDr, cur)} | Total Cr: ${Money.format(totalCr, cur)}"
                )
            }

            ReportType.PROFIT_AND_LOSS -> {
                var incTotal = BigDecimal.ZERO
                var expTotal = BigDecimal.ZERO
                val rows = mutableListOf<List<String>>()
                accounts.filter { it.type == AccountType.INCOME }.sortedBy { it.code }.forEach { acc ->
                    val lines = rangeLines.filter { it.accountId == acc.id }
                    val amt = lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)).subtract(Money.parse(l.debitAmount)) }
                    if (amt.compareTo(BigDecimal.ZERO) != 0) {
                        incTotal = incTotal.add(amt)
                        rows += listOf("Income", acc.code, acc.name, Money.format(amt, cur))
                    }
                }
                accounts.filter { it.type == AccountType.EXPENSE }.sortedBy { it.code }.forEach { acc ->
                    val lines = rangeLines.filter { it.accountId == acc.id }
                    val amt = lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)).subtract(Money.parse(l.creditAmount)) }
                    if (amt.compareTo(BigDecimal.ZERO) != 0) {
                        expTotal = expTotal.add(amt)
                        rows += listOf("Expense", acc.code, acc.name, Money.format(amt, cur))
                    }
                }
                val net = Money.scale(incTotal.subtract(expTotal))
                ReportTable(
                    headers = listOf("Category", "Code", "Account", "Amount ($cur)"),
                    rows = rows,
                    footerSummary = "Income: ${Money.format(incTotal, cur)} | Expenses: ${Money.format(expTotal, cur)} | Net Profit: ${Money.format(net, cur)}"
                )
            }

            ReportType.BALANCE_SHEET -> {
                val upToLines = journalLines.filter { it.dateIso <= filter.endDateIso }
                var assetsTotal = BigDecimal.ZERO
                var liabEqTotal = BigDecimal.ZERO
                var netProfit = BigDecimal.ZERO
                val rows = mutableListOf<List<String>>()

                accounts.sortedBy { it.code }.forEach { acc ->
                    val bal = computeAccountBalance(acc, upToLines)
                    when (acc.type) {
                        AccountType.ASSET -> {
                            assetsTotal = assetsTotal.add(bal)
                            rows += listOf("Asset", acc.code, acc.name, Money.format(bal, cur))
                        }
                        AccountType.LIABILITY, AccountType.EQUITY -> {
                            liabEqTotal = liabEqTotal.add(bal)
                            rows += listOf(acc.type.label, acc.code, acc.name, Money.format(bal, cur))
                        }
                        AccountType.INCOME -> netProfit = netProfit.add(bal)
                        AccountType.EXPENSE -> netProfit = netProfit.subtract(bal)
                    }
                }
                liabEqTotal = liabEqTotal.add(netProfit)
                rows += listOf("Equity", "NET", "Current Period Net Profit", Money.format(netProfit, cur))
                ReportTable(
                    headers = listOf("Section", "Code", "Account", "Balance ($cur)"),
                    rows = rows,
                    footerSummary = "Total Assets: ${Money.format(assetsTotal, cur)} | Liabilities + Equity: ${Money.format(liabEqTotal, cur)}"
                )
            }

            ReportType.CASH_FLOW -> {
                val cashBankIds = accounts.filter { it.subType == AccountSubType.CASH || it.subType == AccountSubType.BANK }.map { it.id }.toSet()
                val cbLines = rangeLines.filter { it.accountId in cashBankIds }.sortedBy { it.dateIso }
                var inflows = BigDecimal.ZERO
                var outflows = BigDecimal.ZERO
                val rows = cbLines.map { line ->
                    val dr = Money.parse(line.debitAmount)
                    val cr = Money.parse(line.creditAmount)
                    inflows = inflows.add(dr)
                    outflows = outflows.add(cr)
                    val v = vouchersById[line.voucherId]
                    listOf(line.dateIso, v?.voucherNumber ?: line.voucherId, accountsById[line.accountId]?.name ?: "", Money.formatPlain(dr), Money.formatPlain(cr))
                }
                ReportTable(
                    headers = listOf("Date", "Voucher", "Account", "Inflow ($cur)", "Outflow ($cur)"),
                    rows = rows,
                    footerSummary = "Inflows: ${Money.format(inflows, cur)} | Outflows: ${Money.format(outflows, cur)} | Net Cash Flow: ${Money.format(inflows.subtract(outflows), cur)}"
                )
            }

            ReportType.GENERAL_LEDGER -> {
                val filtered = if (!selectedAccountId.isNullOrBlank()) rangeLines.filter { it.accountId == selectedAccountId } else rangeLines
                var totalDr = BigDecimal.ZERO
                var totalCr = BigDecimal.ZERO
                val rows = filtered.sortedBy { it.dateIso }.map { l ->
                    val dr = Money.parse(l.debitAmount)
                    val cr = Money.parse(l.creditAmount)
                    totalDr = totalDr.add(dr)
                    totalCr = totalCr.add(cr)
                    val v = vouchersById[l.voucherId]
                    listOf(l.dateIso, v?.voucherNumber ?: "", accountsById[l.accountId]?.name ?: "", l.memo, Money.formatPlain(dr), Money.formatPlain(cr))
                }
                ReportTable(
                    headers = listOf("Date", "Voucher", "Account", "Memo", "Dr ($cur)", "Cr ($cur)"),
                    rows = rows,
                    footerSummary = "Entries: ${rows.size} | Dr: ${Money.format(totalDr, cur)} | Cr: ${Money.format(totalCr, cur)}"
                )
            }

            ReportType.DAY_BOOK -> {
                var total = BigDecimal.ZERO
                val rows = rangeVouchers.sortedByDescending { it.dateIso }.map { v ->
                    val amt = Money.parse(v.totalAmount)
                    total = total.add(amt)
                    listOf(v.dateIso, v.voucherNumber, v.voucherType.label, partiesById[v.partyId]?.name ?: "Walk-in / Internal", Money.format(amt, cur))
                }
                ReportTable(
                    headers = listOf("Date", "Voucher #", "Type", "Party / Account", "Amount ($cur)"),
                    rows = rows,
                    footerSummary = "Vouchers: ${rows.size} | Total Volume: ${Money.format(total, cur)}"
                )
            }

            ReportType.CASH_BOOK, ReportType.BANK_BOOK -> {
                val targetSub = if (type == ReportType.CASH_BOOK) AccountSubType.CASH else AccountSubType.BANK
                val targetIds = accounts.filter { it.subType == targetSub }.map { it.id }.toSet()
                var running = accounts.filter { it.id in targetIds }.fold(BigDecimal.ZERO) { s, a -> s.add(Money.parse(a.openingBalance)) }
                val rows = rangeLines.filter { it.accountId in targetIds }.sortedBy { it.dateIso }.map { l ->
                    val dr = Money.parse(l.debitAmount)
                    val cr = Money.parse(l.creditAmount)
                    running = running.add(dr).subtract(cr)
                    val v = vouchersById[l.voucherId]
                    listOf(l.dateIso, v?.voucherNumber ?: "", l.memo, Money.formatPlain(dr), Money.formatPlain(cr), Money.formatPlain(running))
                }
                ReportTable(
                    headers = listOf("Date", "Voucher #", "Particulars", "Receipt ($cur)", "Payment ($cur)", "Balance ($cur)"),
                    rows = rows,
                    footerSummary = "Closing Balance: ${Money.format(running, cur)}"
                )
            }

            ReportType.CUSTOMER_LEDGER, ReportType.SUPPLIER_LEDGER -> {
                val targetTypes = if (type == ReportType.CUSTOMER_LEDGER) setOf(PartyType.CUSTOMER, PartyType.BOTH) else setOf(PartyType.SUPPLIER, PartyType.BOTH)
                val targetParties = if (!selectedPartyId.isNullOrBlank()) {
                    parties.filter { it.id == selectedPartyId }
                } else {
                    parties.filter { !it.archived && it.type in targetTypes }
                }
                val arApIds = accounts.filter { it.subType == AccountSubType.RECEIVABLE || it.subType == AccountSubType.PAYABLE }.map { it.id }.toSet()
                val targetPartyIds = targetParties.map { it.id }.toSet()
                val rows = mutableListOf<List<String>>()
                var netBalance = BigDecimal.ZERO
                if (targetParties.size == 1) {
                    val p = targetParties.first()
                    var running = Money.parse(p.openingBalance).let { if (p.openingBalanceReceivable) it else it.negate() }
                    rows += listOf("Opening", "-", "Opening Balance", "-", "-", Money.formatPlain(running))
                    rangeLines.filter { it.partyId == p.id && it.accountId in arApIds }.sortedBy { it.dateIso }.forEach { l ->
                        val dr = Money.parse(l.debitAmount)
                        val cr = Money.parse(l.creditAmount)
                        running = running.add(dr).subtract(cr)
                        val v = vouchersById[l.voucherId]
                        rows += listOf(l.dateIso, v?.voucherNumber ?: "", l.memo, Money.formatPlain(dr), Money.formatPlain(cr), Money.formatPlain(running))
                    }
                    netBalance = running
                    ReportTable(
                        headers = listOf("Date", "Voucher #", "Particulars", "Dr ($cur)", "Cr ($cur)", "Balance ($cur)"),
                        rows = rows,
                        footerSummary = "Party: ${p.name} | Closing Balance: ${Money.format(netBalance, cur)}"
                    )
                } else {
                    targetParties.sortedBy { it.name }.forEach { p ->
                        val bal = computePartyBalance(p, accounts, journalLines)
                        netBalance = netBalance.add(bal)
                        rows += listOf(p.name, PhoneNumberHelper.formatForDisplay(p.phoneE164).ifBlank { "-" }, p.city.ifBlank { "-" }, Money.format(bal, cur))
                    }
                    ReportTable(
                        headers = listOf("Party", "Phone", "City", "Net Balance ($cur)"),
                        rows = rows,
                        footerSummary = "Parties: ${rows.size} | Net Total: ${Money.format(netBalance, cur)}"
                    )
                }
            }

            ReportType.RECEIVABLES, ReportType.PAYABLES -> {
                val isRec = type == ReportType.RECEIVABLES
                var total = BigDecimal.ZERO
                val rows = parties.filter { !it.archived }.mapNotNull { p ->
                    val bal = computePartyBalance(p, accounts, journalLines)
                    val matched = if (isRec && bal > BigDecimal.ZERO) bal else if (!isRec && bal < BigDecimal.ZERO) bal.abs() else null
                    matched?.let { amt ->
                        total = total.add(amt)
                        listOf(p.name, PhoneNumberHelper.formatForDisplay(p.phoneE164).ifBlank { "-" }, "${p.paymentTermsDays}d", Money.format(amt, cur))
                    }
                }
                ReportTable(
                    headers = listOf("Party", "Phone", "Terms", "Outstanding ($cur)"),
                    rows = rows,
                    footerSummary = "Total ${if (isRec) "Receivables" else "Payables"}: ${Money.format(total, cur)}"
                )
            }

            ReportType.SALES_REGISTER, ReportType.PURCHASE_REGISTER -> {
                val mainType = if (type == ReportType.SALES_REGISTER) VoucherType.SALES_INVOICE else VoucherType.PURCHASE_INVOICE
                val retType = if (type == ReportType.SALES_REGISTER) VoucherType.SALES_RETURN else VoucherType.PURCHASE_RETURN
                var gross = BigDecimal.ZERO
                var taxSum = BigDecimal.ZERO
                val rows = rangeVouchers.filter { it.voucherType == mainType || it.voucherType == retType }.sortedByDescending { it.dateIso }.map { v ->
                    val sign = if (v.voucherType == retType) BigDecimal(-1) else BigDecimal.ONE
                    val amt = Money.parse(v.totalAmount).multiply(sign)
                    val tx = Money.parse(v.taxAmount).multiply(sign)
                    gross = gross.add(amt)
                    taxSum = taxSum.add(tx)
                    listOf(v.dateIso, v.voucherNumber, v.voucherType.label, partiesById[v.partyId]?.name ?: "Walk-in", Money.formatPlain(tx), Money.format(amt, cur))
                }
                ReportTable(
                    headers = listOf("Date", "Voucher #", "Type", "Party", "Tax ($cur)", "Total ($cur)"),
                    rows = rows,
                    footerSummary = "Count: ${rows.size} | Tax: ${Money.format(taxSum, cur)} | Net Total: ${Money.format(gross, cur)}"
                )
            }

            ReportType.ITEM_SALES, ReportType.ITEM_PURCHASES -> {
                val vType = if (type == ReportType.ITEM_SALES) VoucherType.SALES_INVOICE else VoucherType.PURCHASE_INVOICE
                val validVIds = rangeVouchers.filter { it.voucherType == vType }.map { it.id }.toSet()
                val grouped = voucherLines.filter { it.voucherId in validVIds && it.itemId.isNotBlank() }.groupBy { it.itemId }
                var grand = BigDecimal.ZERO
                val rows = grouped.mapNotNull { (itemId, lines) ->
                    val item = itemsById[itemId] ?: return@mapNotNull null
                    val qty = lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parseQty(l.quantity)) }
                    val amt = lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.lineTotal)) }
                    grand = grand.add(amt)
                    listOf(item.sku, item.name, item.unit, Money.formatQty(qty), Money.format(amt, cur))
                }.sortedBy { it[1] }
                ReportTable(
                    headers = listOf("SKU", "Item", "Unit", "Qty", "Amount ($cur)"),
                    rows = rows,
                    footerSummary = "Items: ${rows.size} | Total: ${Money.format(grand, cur)}"
                )
            }

            ReportType.STOCK_SUMMARY, ReportType.LOW_STOCK, ReportType.INVENTORY_VALUATION -> {
                val movesByItem = stockMovements.groupBy { it.itemId }
                var totalValue = BigDecimal.ZERO
                val rows = items.filter { !it.archived && it.itemType == ItemType.GOODS }.sortedBy { it.name }.mapNotNull { item ->
                    val qty = computeItemQuantity(item, movesByItem[item.id].orEmpty())
                    val reorder = Money.parseQty(item.reorderPoint)
                    if (type == ReportType.LOW_STOCK && qty > reorder) return@mapNotNull null
                    val cost = Money.parse(item.costPrice)
                    val value = Money.scale(qty.multiply(cost))
                    totalValue = totalValue.add(value)
                    if (type == ReportType.LOW_STOCK) {
                        listOf(item.sku, item.name, Money.formatQty(qty), Money.formatQty(reorder), Money.format(cost, cur), Money.format(value, cur))
                    } else {
                        listOf(item.sku, item.name, item.category, Money.formatQty(qty), item.unit, Money.format(cost, cur), Money.format(value, cur))
                    }
                }
                val headers = if (type == ReportType.LOW_STOCK) {
                    listOf("SKU", "Item", "On Hand", "Reorder Pt", "Unit Cost", "Value ($cur)")
                } else {
                    listOf("SKU", "Item", "Category", "Qty", "Unit", "Cost ($cur)", "Value ($cur)")
                }
                ReportTable(
                    headers = headers,
                    rows = rows,
                    footerSummary = "Items: ${rows.size} | Total Stock Value: ${Money.format(totalValue, cur)}"
                )
            }

            ReportType.WAREHOUSE_STOCK -> {
                val rows = mutableListOf<List<String>>()
                var totalVal = BigDecimal.ZERO
                val filteredWarehouses = if (!selectedWarehouseId.isNullOrBlank()) warehouses.filter { it.id == selectedWarehouseId } else warehouses
                filteredWarehouses.filter { !it.archived }.forEach { wh ->
                    items.filter { !it.archived && it.itemType == ItemType.GOODS }.forEach { item ->
                        val opening = if (item.defaultWarehouseId == wh.id || (item.defaultWarehouseId.isBlank() && wh.defaultWarehouse)) Money.parseQty(item.openingQty) else BigDecimal.ZERO
                        val whMoves = stockMovements.filter { it.itemId == item.id && it.warehouseId == wh.id }
                        val qty = Money.scaleQty(opening.add(whMoves.fold(BigDecimal.ZERO) { s, m -> s.add(Money.parseQty(m.quantityDelta)) }))
                        if (qty.compareTo(BigDecimal.ZERO) != 0) {
                            val value = Money.scale(qty.multiply(Money.parse(item.costPrice)))
                            totalVal = totalVal.add(value)
                            rows += listOf(wh.name, item.sku, item.name, Money.formatQty(qty), item.unit, Money.format(value, cur))
                        }
                    }
                }
                ReportTable(
                    headers = listOf("Warehouse", "SKU", "Item", "Qty", "Unit", "Value ($cur)"),
                    rows = rows,
                    footerSummary = "Rows: ${rows.size} | Total Value: ${Money.format(totalVal, cur)}"
                )
            }

            ReportType.STOCK_LEDGER -> {
                val moves = if (!selectedItemId.isNullOrBlank()) rangeMoves.filter { it.itemId == selectedItemId } else rangeMoves
                val rows = moves.sortedByDescending { it.dateIso }.map { m ->
                    listOf(
                        m.dateIso,
                        m.voucherNumber,
                        itemsById[m.itemId]?.name ?: m.itemId,
                        warehousesById[m.warehouseId]?.name ?: "Main",
                        m.movementType.label,
                        Money.formatQty(Money.parseQty(m.quantityDelta)),
                        Money.format(Money.parse(m.totalValue), cur)
                    )
                }
                ReportTable(
                    headers = listOf("Date", "Voucher #", "Item", "Warehouse", "Type", "Delta", "Value ($cur)"),
                    rows = rows,
                    footerSummary = "Movements: ${rows.size}"
                )
            }
        }

        return ReportResult(
            reportType = type,
            title = type.title,
            subtitle = type.subtitle,
            currency = cur,
            table = table,
            kpis = mapOf("Rows" to table.rows.size.toString(), "Period" to filter.label)
        )
    }
}
