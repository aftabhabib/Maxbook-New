package com.nexbook.business.domain.erp

import com.nexbook.business.domain.model.*
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DepreciationScheduleSummary(
    val monthlyDepreciation: BigDecimal,
    val elapsedMonths: Int,
    val accumulatedDepreciation: BigDecimal,
    val netBookValue: BigDecimal
)

data class BudgetVsActualRow(
    val budget: BudgetRecord,
    val budgetAmount: BigDecimal,
    val actualAmount: BigDecimal,
    val variance: BigDecimal, // budget - actual (positive = under budget for expense)
    val utilizationPercent: BigDecimal
)

data class AgingBuckets(
    val current0To30: BigDecimal = BigDecimal.ZERO,
    val days31To60: BigDecimal = BigDecimal.ZERO,
    val days61To90: BigDecimal = BigDecimal.ZERO,
    val days90Plus: BigDecimal = BigDecimal.ZERO
) {
    val total: BigDecimal get() = current0To30.add(days31To60).add(days61To90).add(days90Plus)
}

data class ExecutiveRatios(
    val currencyCode: String,
    val cashAndBank: BigDecimal,
    val accountsReceivable: BigDecimal,
    val accountsPayable: BigDecimal,
    val workingCapital: BigDecimal,
    val currentRatio: BigDecimal?, // null if current liabilities == 0
    val revenue: BigDecimal,
    val expenses: BigDecimal,
    val netProfit: BigDecimal,
    val netMarginPercent: BigDecimal?
)

data class MrpShortfallRow(
    val componentName: String,
    val requiredQty: BigDecimal,
    val onHandQty: BigDecimal,
    val shortfallQty: BigDecimal
)

data class ReorderSuggestion(
    val itemId: String,
    val itemName: String,
    val sku: String,
    val onHandQty: BigDecimal,
    val reorderPoint: BigDecimal,
    val suggestedOrderQty: BigDecimal
)

data class LocalInsightAnswer(
    val query: String,
    val facts: List<String>,
    val suggestions: List<String>,
    val scopeNote: String = "Computed locally from your authorized company records. Does not auto-post transactions."
)

object ErpAnalyticsEngine {

    /**
     * Checks if a voucher date (yyyy-MM-dd) falls inside a locked period (<= lockedThroughDateIso).
     */
    fun isDateLocked(dateIso: String, lockedThroughDateIso: String): Boolean {
        val lock = lockedThroughDateIso.trim()
        val d = dateIso.trim()
        if (lock.length < 10 || d.length < 10) return false
        return d.take(10) <= lock.take(10)
    }

    /**
     * Converts an amount between currencies only when an explicit exchange rate exists.
     * Never silently sums mixed currencies.
     */
    fun convertExplicit(
        amount: BigDecimal,
        fromCurrency: String,
        toCurrency: String,
        rates: List<ExchangeRateRecord>
    ): BigDecimal? {
        val f = fromCurrency.trim().uppercase()
        val t = toCurrency.trim().uppercase()
        if (f == t) return Money.scale(amount)
        val direct = rates.filter { it.fromCurrency.equals(f, true) && it.toCurrency.equals(t, true) }
            .maxByOrNull { it.effectiveDateIso }
        if (direct != null) {
            val r = Money.parse(direct.rate)
            if (r > BigDecimal.ZERO) return Money.scale(amount.multiply(r))
        }
        val inverse = rates.filter { it.fromCurrency.equals(t, true) && it.toCurrency.equals(f, true) }
            .maxByOrNull { it.effectiveDateIso }
        if (inverse != null) {
            val r = Money.parse(inverse.rate)
            if (r > BigDecimal.ZERO) {
                return amount.divide(r, 2, RoundingMode.HALF_UP)
            }
        }
        return null
    }

    /**
     * Safely sums monetary records strictly matching the target currency (skips foreign amounts).
     */
    fun sumSameCurrency(
        records: List<Pair<BigDecimal, String>>,
        targetCurrency: String
    ): Pair<BigDecimal, Int> {
        var total = BigDecimal.ZERO
        var excludedForeign = 0
        for ((amt, cur) in records) {
            if (cur.isBlank() || cur.equals(targetCurrency, ignoreCase = true)) {
                total = total.add(amt)
            } else {
                excludedForeign++
            }
        }
        return Money.scale(total) to excludedForeign
    }

    fun computeDepreciation(
        asset: FixedAssetRecord,
        asOfDateIso: String = LocalDate.now().toString()
    ): DepreciationScheduleSummary {
        val cost = Money.parse(asset.purchaseCost).max(BigDecimal.ZERO)
        val salvage = Money.parse(asset.salvageValue).max(BigDecimal.ZERO).min(cost)
        val depreciable = cost.subtract(salvage).max(BigDecimal.ZERO)
        val lifeMonths = asset.usefulLifeMonths.coerceAtLeast(1)

        val start = runCatching { LocalDate.parse(asset.purchaseDateIso.take(10)) }.getOrNull()
        val asOf = runCatching { LocalDate.parse(asOfDateIso.take(10)) }.getOrDefault(LocalDate.now())
        val elapsed = if (start != null && !asOf.isBefore(start)) {
            ChronoUnit.MONTHS.between(start, asOf).toInt().coerceAtMost(lifeMonths)
        } else 0

        if (depreciable.compareTo(BigDecimal.ZERO) == 0) {
            return DepreciationScheduleSummary(BigDecimal.ZERO, elapsed, BigDecimal.ZERO, Money.scale(cost))
        }

        return when (asset.method) {
            DepreciationMethod.STRAIGHT_LINE -> {
                val monthly = depreciable.divide(BigDecimal(lifeMonths), 6, RoundingMode.HALF_UP)
                val accumulated = Money.scale(monthly.multiply(BigDecimal(elapsed)).min(depreciable))
                val nbv = Money.scale(cost.subtract(accumulated).max(salvage))
                DepreciationScheduleSummary(Money.scale(monthly), elapsed, accumulated, nbv)
            }
            DepreciationMethod.DECLINING_BALANCE -> {
                val annualRate = Money.parse(asset.annualDecliningRatePercent)
                    .divide(BigDecimal(100), 6, RoundingMode.HALF_UP)
                    .coerceIn(BigDecimal.ZERO, BigDecimal.ONE)
                val monthlyRate = annualRate.divide(BigDecimal(12), 8, RoundingMode.HALF_UP)
                var nbv = cost
                var lastMonthly = BigDecimal.ZERO
                repeat(elapsed) {
                    if (nbv > salvage) {
                        val dep = nbv.multiply(monthlyRate).min(nbv.subtract(salvage))
                        nbv = nbv.subtract(dep)
                        lastMonthly = dep
                    } else {
                        lastMonthly = BigDecimal.ZERO
                    }
                }
                if (elapsed == 0) {
                    lastMonthly = nbv.multiply(monthlyRate).min(nbv.subtract(salvage))
                }
                val accumulated = Money.scale(cost.subtract(nbv).min(depreciable))
                DepreciationScheduleSummary(Money.scale(lastMonthly), elapsed, accumulated, Money.scale(nbv))
            }
        }
    }

    fun computeBudgetVsActual(
        budgets: List<BudgetRecord>,
        accounts: List<Account>,
        journalLines: List<JournalLine>
    ): List<BudgetVsActualRow> {
        val accMap = accounts.associateBy { it.id }
        return budgets.map { b ->
            val accType = accMap[b.accountId]?.type
            val matchedLines = journalLines.filter { jl ->
                jl.accountId == b.accountId &&
                    jl.dateIso >= b.startDateIso &&
                    jl.dateIso <= b.endDateIso
            }
            val debitSum = matchedLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
            val creditSum = matchedLines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)) }
            val actual = when (accType) {
                AccountType.INCOME, AccountType.LIABILITY, AccountType.EQUITY -> creditSum.subtract(debitSum)
                else -> debitSum.subtract(creditSum)
            }.let { Money.scale(it) }
            val budgetAmt = Money.scale(Money.parse(b.budgetAmount))
            val variance = Money.scale(budgetAmt.subtract(actual))
            val pct = if (budgetAmt > BigDecimal.ZERO) {
                actual.multiply(BigDecimal(100)).divide(budgetAmt, 1, RoundingMode.HALF_UP)
            } else BigDecimal.ZERO
            BudgetVsActualRow(b, budgetAmt, actual, variance, pct)
        }
    }

    fun computeAging(
        vouchers: List<Voucher>,
        types: Set<VoucherType>,
        asOfDateIso: String = LocalDate.now().toString()
    ): AgingBuckets {
        val asOf = runCatching { LocalDate.parse(asOfDateIso.take(10)) }.getOrDefault(LocalDate.now())
        var b0 = BigDecimal.ZERO
        var b31 = BigDecimal.ZERO
        var b61 = BigDecimal.ZERO
        var b90 = BigDecimal.ZERO
        vouchers.filter { it.status == VoucherStatus.POSTED && it.voucherType in types }.forEach { v ->
            val openAmt = Money.parse(v.totalAmount).subtract(Money.parse(v.paidAmount)).max(BigDecimal.ZERO)
            if (openAmt <= BigDecimal.ZERO) return@forEach
            val refDateStr = v.dueDateIso.ifBlank { v.dateIso }.take(10)
            val refDate = runCatching { LocalDate.parse(refDateStr) }.getOrDefault(asOf)
            val ageDays = ChronoUnit.DAYS.between(refDate, asOf).coerceAtLeast(0)
            when {
                ageDays <= 30 -> b0 = b0.add(openAmt)
                ageDays <= 60 -> b31 = b31.add(openAmt)
                ageDays <= 90 -> b61 = b61.add(openAmt)
                else -> b90 = b90.add(openAmt)
            }
        }
        return AgingBuckets(Money.scale(b0), Money.scale(b31), Money.scale(b61), Money.scale(b90))
    }

    fun computeExecutiveRatios(
        company: Company,
        accounts: List<Account>,
        journalLines: List<JournalLine>
    ): ExecutiveRatios {
        val linesByAcc = journalLines.groupBy { it.accountId }
        fun balanceOf(acc: Account): BigDecimal {
            val opening = Money.parse(acc.openingBalance)
            val lines = linesByAcc[acc.id].orEmpty()
            val dr = lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.debitAmount)) }
            val cr = lines.fold(BigDecimal.ZERO) { s, l -> s.add(Money.parse(l.creditAmount)) }
            return when (acc.type) {
                AccountType.ASSET, AccountType.EXPENSE -> opening.add(dr).subtract(cr)
                AccountType.LIABILITY, AccountType.EQUITY, AccountType.INCOME -> opening.add(cr).subtract(dr)
            }
        }

        var cashAndBank = BigDecimal.ZERO
        var ar = BigDecimal.ZERO
        var currentAssets = BigDecimal.ZERO
        var ap = BigDecimal.ZERO
        var currentLiabilities = BigDecimal.ZERO
        var revenue = BigDecimal.ZERO
        var expenses = BigDecimal.ZERO

        accounts.forEach { acc ->
            val bal = balanceOf(acc)
            when (acc.type) {
                AccountType.ASSET -> {
                    currentAssets = currentAssets.add(bal)
                    if (acc.subType == AccountSubType.CASH || acc.subType == AccountSubType.BANK) {
                        cashAndBank = cashAndBank.add(bal)
                    } else if (acc.subType == AccountSubType.RECEIVABLE) {
                        ar = ar.add(bal)
                    }
                }
                AccountType.LIABILITY -> {
                    currentLiabilities = currentLiabilities.add(bal)
                    if (acc.subType == AccountSubType.PAYABLE) {
                        ap = ap.add(bal)
                    }
                }
                AccountType.INCOME -> revenue = revenue.add(bal)
                AccountType.EXPENSE -> expenses = expenses.add(bal)
                AccountType.EQUITY -> Unit
            }
        }

        val workingCap = Money.scale(currentAssets.subtract(currentLiabilities))
        val currentRatio = if (currentLiabilities > BigDecimal.ZERO) {
            currentAssets.divide(currentLiabilities, 2, RoundingMode.HALF_UP)
        } else null
        val netProfit = Money.scale(revenue.subtract(expenses))
        val netMargin = if (revenue > BigDecimal.ZERO) {
            netProfit.multiply(BigDecimal(100)).divide(revenue, 1, RoundingMode.HALF_UP)
        } else null

        return ExecutiveRatios(
            currencyCode = company.currencyCode,
            cashAndBank = Money.scale(cashAndBank),
            accountsReceivable = Money.scale(ar),
            accountsPayable = Money.scale(ap),
            workingCapital = workingCap,
            currentRatio = currentRatio,
            revenue = Money.scale(revenue),
            expenses = Money.scale(expenses),
            netProfit = netProfit,
            netMarginPercent = netMargin
        )
    }

    fun computeMrpShortfalls(
        bom: BomRecord,
        plannedQty: BigDecimal,
        items: List<Item>,
        stockMovements: List<StockMovement>
    ): List<MrpShortfallRow> {
        val outputQty = Money.parseQty(bom.outputQty).let { if (it > BigDecimal.ZERO) it else BigDecimal.ONE }
        val multiplier = plannedQty.divide(outputQty, MathContext.DECIMAL64)
        val movesByItem = stockMovements.groupBy { it.itemId }
        val itemsById = items.associateBy { it.id }

        return bom.components.map { comp ->
            val req = Money.parseQty(comp.qtyPerUnit).multiply(multiplier).setScale(3, RoundingMode.HALF_UP)
            val matchedItem = itemsById[comp.itemId]
                ?: items.firstOrNull { it.name.equals(comp.itemName, ignoreCase = true) }
            val onHand = if (matchedItem != null) {
                ReportCalculator.computeItemQuantity(matchedItem, movesByItem[matchedItem.id].orEmpty())
            } else BigDecimal.ZERO
            val shortfall = req.subtract(onHand).max(BigDecimal.ZERO).setScale(3, RoundingMode.HALF_UP)
            MrpShortfallRow(
                componentName = comp.itemName,
                requiredQty = req,
                onHandQty = onHand,
                shortfallQty = shortfall
            )
        }
    }

    fun computeReorderSuggestions(
        items: List<Item>,
        stockMovements: List<StockMovement>
    ): List<ReorderSuggestion> {
        val movesByItem = stockMovements.groupBy { it.itemId }
        return items.filter { !it.archived && it.itemType == ItemType.GOODS }
            .mapNotNull { item ->
                val onHand = ReportCalculator.computeItemQuantity(item, movesByItem[item.id].orEmpty())
                val reorder = Money.parseQty(item.reorderPoint)
                if (onHand <= reorder) {
                    val maxLevel = Money.parseQty(item.maxStockLevel)
                    val target = if (maxLevel > reorder) maxLevel else reorder.multiply(BigDecimal(2)).max(BigDecimal.TEN)
                    val orderQty = target.subtract(onHand).max(BigDecimal.ONE).setScale(3, RoundingMode.HALF_UP)
                    ReorderSuggestion(item.id, item.name, item.sku, onHand, reorder, orderQty)
                } else null
            }
            .sortedByDescending { it.suggestedOrderQty }
    }

    /**
     * Local, permission-scoped Business Insights Q&A engine.
     * Strictly computes factual answers from authorized ledger/inventory/ERP records.
     */
    fun answerLocalQuery(
        query: String,
        company: Company,
        ratios: ExecutiveRatios,
        arAging: AgingBuckets,
        apAging: AgingBuckets,
        reorders: List<ReorderSuggestion>,
        crmLeads: List<CrmLeadRecord>,
        pendingApprovals: Int
    ): LocalInsightAnswer {
        val q = query.trim().lowercase()
        val cur = company.currencyCode
        val facts = mutableListOf<String>()
        val suggestions = mutableListOf<String>()

        when {
            "cash" in q || "liquidity" in q || "ratio" in q || "profit" in q || "revenue" in q || "margin" in q -> {
                facts += "Cash & Bank balance: ${Money.format(ratios.cashAndBank, cur)}"
                facts += "Total Revenue: ${Money.format(ratios.revenue, cur)} | Expenses: ${Money.format(ratios.expenses, cur)}"
                facts += "Net Profit: ${Money.format(ratios.netProfit, cur)}" +
                    (ratios.netMarginPercent?.let { " (${it}% margin)" } ?: "")
                facts += "Working Capital: ${Money.format(ratios.workingCapital, cur)}" +
                    (ratios.currentRatio?.let { " | Current Ratio: ${it}x" } ?: " | Current Ratio: N/A (no current liabilities)")
                if (ratios.netProfit < BigDecimal.ZERO) {
                    suggestions += "Operating expenses exceed revenue. Review Budget vs Actual variances in Finance+."
                }
                if (ratios.accountsReceivable > ratios.cashAndBank) {
                    suggestions += "Receivables exceed cash on hand; prioritize overdue collections."
                }
            }
            "receiv" in q || "aging" in q || "overdue" in q || "collect" in q -> {
                facts += "Total Open AR (posted invoices): ${Money.format(arAging.total, cur)}"
                facts += "AR Aging: 0–30d ${Money.format(arAging.current0To30, cur)} | 31–60d ${Money.format(arAging.days31To60, cur)} | 61–90d ${Money.format(arAging.days61To90, cur)} | 90+d ${Money.format(arAging.days90Plus, cur)}"
                facts += "Total Open AP (posted bills): ${Money.format(apAging.total, cur)}"
                if (arAging.days61To90 > BigDecimal.ZERO || arAging.days90Plus > BigDecimal.ZERO) {
                    suggestions += "Follow up on invoices aged 61+ days using WhatsApp reminders."
                }
            }
            "stock" in q || "reorder" in q || "inventory" in q || "low" in q -> {
                facts += "${reorders.size} active goods item(s) are at or below reorder level."
                reorders.take(5).forEach {
                    facts += "• ${it.itemName} (${it.sku}): On hand ${it.onHandQty}, reorder at ${it.reorderPoint}"
                }
                if (reorders.isNotEmpty()) {
                    suggestions += "Create a Purchase Requisition in Procurement for low-stock items."
                }
            }
            "crm" in q || "lead" in q || "pipeline" in q || "deal" in q -> {
                val activeLeads = crmLeads.filter { it.stage != CrmStage.WON && it.stage != CrmStage.LOST }
                val (pipelineSum, foreignCount) = sumSameCurrency(
                    activeLeads.map { Money.parse(it.estimatedValue) to it.currencyCode },
                    cur
                )
                val (weightedSum, _) = sumSameCurrency(
                    activeLeads.map {
                        val v = Money.parse(it.estimatedValue)
                            .multiply(BigDecimal(it.probabilityPercent.coerceIn(0, 100)))
                            .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
                        v to it.currencyCode
                    },
                    cur
                )
                facts += "${activeLeads.size} open CRM opportunity/ies."
                facts += "Pipeline Total ($cur): ${Money.format(pipelineSum, cur)} | Probability-weighted: ${Money.format(weightedSum, cur)}"
                if (foreignCount > 0) {
                    facts += "Note: $foreignCount foreign-currency deal(s) excluded from $cur sum."
                }
                suggestions += "Review Negotiation-stage deals to convert won opportunities to Quotations/Invoices."
            }
            else -> {
                facts += "Cash & Bank: ${Money.format(ratios.cashAndBank, cur)} | Net Profit: ${Money.format(ratios.netProfit, cur)}"
                facts += "Open AR: ${Money.format(arAging.total, cur)} | Open AP: ${Money.format(apAging.total, cur)}"
                facts += "Low-stock items: ${reorders.size} | Pending approvals: $pendingApprovals | Open CRM deals: ${crmLeads.count { it.stage != CrmStage.WON && it.stage != CrmStage.LOST }}"
                suggestions += "Try asking about 'cash ratio', 'aging overdue', 'low stock reorder', or 'crm pipeline'."
            }
        }
        return LocalInsightAnswer(query = query, facts = facts, suggestions = suggestions)
    }

    /**
     * Evaluates a manual workflow rule strictly against live local/synced records.
     * Never silently posts financial vouchers.
     */
    fun evaluateWorkflowTrigger(
        triggerEvent: String,
        currencyCode: String,
        totalItems: Int,
        reorders: List<ReorderSuggestion>,
        arAging: AgingBuckets,
        pendingApprovals: Int,
        crmLeads: List<CrmLeadRecord>,
        todayIso: String
    ): String = when (triggerEvent.uppercase()) {
        "OVERDUE_AR_CHECK" -> {
            val overdue61 = arAging.days61To90.add(arAging.days90Plus)
            "Overdue AR (61+d): ${Money.format(overdue61, currencyCode)} | Total Open AR: ${Money.format(arAging.total, currencyCode)} ($todayIso)"
        }
        "PENDING_APPROVALS_CHECK" ->
            "$pendingApprovals approval request(s) awaiting review ($todayIso)"
        "HIGH_VALUE_CRM" -> {
            val neg = crmLeads.filter { it.stage == CrmStage.NEGOTIATION }
            val (sum, _) = sumSameCurrency(neg.map { Money.parse(it.estimatedValue) to it.currencyCode }, currencyCode)
            "${neg.size} deal(s) in Negotiation totaling ${Money.format(sum, currencyCode)} ($todayIso)"
        }
        else ->
            "Checked $totalItems items: ${reorders.size} need reorder ($todayIso)"
    }
}
