package com.nexbook.business.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

data class PostingResult(
    val journalEntry: JournalEntry?,
    val journalLines: List<JournalLine>,
    val stockMovements: List<StockMovement>
)

object AccountingEngine {

    const val CODE_CASH = "1010"
    const val CODE_BANK = "1020"
    const val CODE_RECEIVABLE = "1100"
    const val CODE_INVENTORY = "1200"
    const val CODE_PAYABLE = "2010"
    const val CODE_TAX_PAYABLE = "2100"
    const val CODE_CAPITAL = "3010"
    const val CODE_SALES = "4010"
    const val CODE_COGS = "5010"
    const val CODE_OPERATING_EXPENSE = "5100"

    fun defaultAccounts(userId: String, companyId: String): List<Account> {
        val now = System.currentTimeMillis()
        fun acc(idSuffix: String, code: String, name: String, type: AccountType, subType: AccountSubType) =
            Account(
                id = "${companyId}_acc_$idSuffix",
                userId = userId,
                companyId = companyId,
                code = code,
                name = name,
                type = type,
                subType = subType,
                openingBalance = "0.00",
                systemAccount = true,
                archived = false,
                updatedAtEpochMs = now
            )
        return listOf(
            acc("1010", CODE_CASH, "Cash in Hand", AccountType.ASSET, AccountSubType.CASH),
            acc("1020", CODE_BANK, "Main Bank Account", AccountType.ASSET, AccountSubType.BANK),
            acc("1100", CODE_RECEIVABLE, "Accounts Receivable", AccountType.ASSET, AccountSubType.RECEIVABLE),
            acc("1200", CODE_INVENTORY, "Inventory Stock", AccountType.ASSET, AccountSubType.INVENTORY),
            acc("2010", CODE_PAYABLE, "Accounts Payable", AccountType.LIABILITY, AccountSubType.PAYABLE),
            acc("2100", CODE_TAX_PAYABLE, "Sales Tax / GST Payable", AccountType.LIABILITY, AccountSubType.TAX),
            acc("3010", CODE_CAPITAL, "Owner's Capital", AccountType.EQUITY, AccountSubType.GENERAL),
            acc("4010", CODE_SALES, "Sales Revenue", AccountType.INCOME, AccountSubType.SALES),
            acc("5010", CODE_COGS, "Cost of Goods Sold", AccountType.EXPENSE, AccountSubType.PURCHASE),
            acc("5100", CODE_OPERATING_EXPENSE, "Operating Expenses", AccountType.EXPENSE, AccountSubType.GENERAL)
        )
    }

    fun buildPosting(
        voucher: Voucher,
        lines: List<VoucherLine>,
        accounts: List<Account>,
        items: List<Item>,
        paymentSplits: List<PosPaymentSplit> = emptyList()
    ): PostingResult {
        if (!voucher.voucherType.postsToLedger || voucher.status != VoucherStatus.POSTED) {
            return PostingResult(null, emptyList(), emptyList())
        }

        val byCode = accounts.associateBy { it.code }
        val byId = accounts.associateBy { it.id }
        val itemsById = items.associateBy { it.id }

        val cashAcc = byCode[CODE_CASH] ?: accounts.firstOrNull { it.subType == AccountSubType.CASH }
        val bankAcc = byCode[CODE_BANK] ?: accounts.firstOrNull { it.subType == AccountSubType.BANK }
        val arAcc = byCode[CODE_RECEIVABLE] ?: accounts.firstOrNull { it.subType == AccountSubType.RECEIVABLE }
        val invAcc = byCode[CODE_INVENTORY] ?: accounts.firstOrNull { it.subType == AccountSubType.INVENTORY }
        val apAcc = byCode[CODE_PAYABLE] ?: accounts.firstOrNull { it.subType == AccountSubType.PAYABLE }
        val taxAcc = byCode[CODE_TAX_PAYABLE] ?: accounts.firstOrNull { it.subType == AccountSubType.TAX }
        val salesAcc = byCode[CODE_SALES] ?: accounts.firstOrNull { it.subType == AccountSubType.SALES }
        val cogsAcc = byCode[CODE_COGS] ?: accounts.firstOrNull { it.subType == AccountSubType.PURCHASE }
        val opExAcc = byCode[CODE_OPERATING_EXPENSE] ?: accounts.firstOrNull { it.type == AccountType.EXPENSE }

        val journalEntryId = "je_${voucher.id}"
        val jLines = mutableListOf<JournalLine>()
        val stockMoves = mutableListOf<StockMovement>()

        fun addJournalLine(
            accountId: String,
            debit: BigDecimal,
            credit: BigDecimal,
            memo: String = voucher.notes.ifBlank { voucher.voucherType.label },
            partyId: String = voucher.partyId
        ) {
            val d = Money.scale(debit)
            val c = Money.scale(credit)
            if (d.compareTo(BigDecimal.ZERO) == 0 && c.compareTo(BigDecimal.ZERO) == 0) return
            jLines += JournalLine(
                id = "jl_${UUID.randomUUID().toString().take(12)}",
                userId = voucher.userId,
                companyId = voucher.companyId,
                journalEntryId = journalEntryId,
                voucherId = voucher.id,
                accountId = accountId,
                partyId = partyId,
                dateIso = voucher.dateIso,
                debitAmount = Money.toCanonical(d),
                creditAmount = Money.toCanonical(c),
                memo = memo
            )
        }

        val total = Money.parse(voucher.totalAmount)
        val tax = Money.parse(voucher.taxAmount)
        val netBeforeTax = Money.scale(total.subtract(tax).max(BigDecimal.ZERO))

        when (voucher.voucherType) {
            VoucherType.SALES_INVOICE -> {
                require(total > BigDecimal.ZERO) { "Sales invoice total must be positive" }
                val arId = arAcc?.id ?: error("Accounts Receivable account missing")
                val salesId = salesAcc?.id ?: error("Sales Revenue account missing")

                if (paymentSplits.isNotEmpty()) {
                    var settled = BigDecimal.ZERO
                    paymentSplits.forEach { split ->
                        val splitAmt = Money.parse(split.amount)
                        if (splitAmt > BigDecimal.ZERO) {
                            val targetAccId = when (split.method) {
                                PosPaymentMethod.CASH -> split.accountId.ifBlank { cashAcc?.id ?: arId }
                                PosPaymentMethod.BANK, PosPaymentMethod.CARD -> split.accountId.ifBlank { bankAcc?.id ?: cashAcc?.id ?: arId }
                                PosPaymentMethod.CREDIT -> arId
                            }
                            addJournalLine(targetAccId, splitAmt, BigDecimal.ZERO, "${voucher.voucherNumber} (${split.method.label})")
                            settled = settled.add(splitAmt)
                        }
                    }
                    val remaining = Money.scale(total.subtract(settled))
                    if (remaining > BigDecimal.ZERO) {
                        addJournalLine(arId, remaining, BigDecimal.ZERO, "${voucher.voucherNumber} (Credit Balance)")
                    }
                } else {
                    val debitAccountId = voucher.accountId.takeIf { it.isNotBlank() && byId.containsKey(it) } ?: arId
                    addJournalLine(debitAccountId, total, BigDecimal.ZERO)
                }

                addJournalLine(salesId, BigDecimal.ZERO, netBeforeTax)
                if (tax > BigDecimal.ZERO && taxAcc != null) {
                    addJournalLine(taxAcc.id, BigDecimal.ZERO, tax)
                }

                // COGS & Inventory movements (GOODS only)
                var totalCogs = BigDecimal.ZERO
                lines.forEach { line ->
                    val item = itemsById[line.itemId]
                    if (item != null && item.itemType == ItemType.GOODS) {
                        val qty = Money.parseQty(line.quantity)
                        val unitCost = Money.parse(item.costPrice)
                        val lineCogs = Money.scale(qty.multiply(unitCost))
                        totalCogs = totalCogs.add(lineCogs)
                        stockMoves += StockMovement(
                            id = "sm_${UUID.randomUUID().toString().take(12)}",
                            userId = voucher.userId,
                            companyId = voucher.companyId,
                            voucherId = voucher.id,
                            voucherNumber = voucher.voucherNumber,
                            itemId = item.id,
                            warehouseId = voucher.warehouseId.ifBlank { item.defaultWarehouseId },
                            dateIso = voucher.dateIso,
                            movementType = StockMovementType.OUT,
                            quantityDelta = Money.toCanonicalQty(qty.negate()),
                            unitCost = Money.toCanonical(unitCost),
                            totalValue = Money.toCanonical(lineCogs),
                            batchCode = line.batchCode,
                            expiryIso = line.expiryIso
                        )
                    }
                }
                if (totalCogs > BigDecimal.ZERO && cogsAcc != null && invAcc != null) {
                    addJournalLine(cogsAcc.id, totalCogs, BigDecimal.ZERO, "COGS - ${voucher.voucherNumber}")
                    addJournalLine(invAcc.id, BigDecimal.ZERO, totalCogs, "Inventory Issue - ${voucher.voucherNumber}")
                }
            }

            VoucherType.SALES_RETURN -> {
                require(total > BigDecimal.ZERO) { "Sales return total must be positive" }
                val arId = arAcc?.id ?: error("Accounts Receivable account missing")
                val salesId = salesAcc?.id ?: error("Sales Revenue account missing")
                addJournalLine(salesId, netBeforeTax, BigDecimal.ZERO)
                if (tax > BigDecimal.ZERO && taxAcc != null) {
                    addJournalLine(taxAcc.id, tax, BigDecimal.ZERO)
                }

                if (paymentSplits.isNotEmpty()) {
                    var refunded = BigDecimal.ZERO
                    paymentSplits.forEach { split ->
                        val amt = Money.parse(split.amount)
                        if (amt > BigDecimal.ZERO) {
                            val refundAccId = when (split.method) {
                                PosPaymentMethod.CASH -> split.accountId.ifBlank { cashAcc?.id ?: arId }
                                PosPaymentMethod.BANK, PosPaymentMethod.CARD -> split.accountId.ifBlank { bankAcc?.id ?: cashAcc?.id ?: arId }
                                PosPaymentMethod.CREDIT -> arId
                            }
                            addJournalLine(refundAccId, BigDecimal.ZERO, amt, "Refund ${voucher.voucherNumber} (${split.method.label})")
                            refunded = refunded.add(amt)
                        }
                    }
                    val rem = Money.scale(total.subtract(refunded))
                    if (rem > BigDecimal.ZERO) {
                        addJournalLine(arId, BigDecimal.ZERO, rem)
                    }
                } else {
                    val creditAccountId = voucher.accountId.takeIf { it.isNotBlank() && byId.containsKey(it) } ?: arId
                    addJournalLine(creditAccountId, BigDecimal.ZERO, total)
                }

                var totalCogs = BigDecimal.ZERO
                lines.forEach { line ->
                    val item = itemsById[line.itemId]
                    if (item != null && item.itemType == ItemType.GOODS) {
                        val qty = Money.parseQty(line.quantity)
                        val unitCost = Money.parse(item.costPrice)
                        val lineCogs = Money.scale(qty.multiply(unitCost))
                        totalCogs = totalCogs.add(lineCogs)
                        stockMoves += StockMovement(
                            id = "sm_${UUID.randomUUID().toString().take(12)}",
                            userId = voucher.userId,
                            companyId = voucher.companyId,
                            voucherId = voucher.id,
                            voucherNumber = voucher.voucherNumber,
                            itemId = item.id,
                            warehouseId = voucher.warehouseId.ifBlank { item.defaultWarehouseId },
                            dateIso = voucher.dateIso,
                            movementType = StockMovementType.IN,
                            quantityDelta = Money.toCanonicalQty(qty),
                            unitCost = Money.toCanonical(unitCost),
                            totalValue = Money.toCanonical(lineCogs),
                            batchCode = line.batchCode,
                            expiryIso = line.expiryIso
                        )
                    }
                }
                if (totalCogs > BigDecimal.ZERO && cogsAcc != null && invAcc != null) {
                    addJournalLine(invAcc.id, totalCogs, BigDecimal.ZERO, "Stock Return - ${voucher.voucherNumber}")
                    addJournalLine(cogsAcc.id, BigDecimal.ZERO, totalCogs, "COGS Reversal - ${voucher.voucherNumber}")
                }
            }

            VoucherType.PURCHASE_INVOICE -> {
                require(total > BigDecimal.ZERO) { "Purchase invoice total must be positive" }
                val apId = apAcc?.id ?: error("Accounts Payable account missing")
                val invId = invAcc?.id ?: error("Inventory account missing")
                val opExId = opExAcc?.id ?: invId

                var itemNetTotal = BigDecimal.ZERO
                var expenseNetTotal = BigDecimal.ZERO
                lines.forEach { line ->
                    val lineNet = Money.scale(Money.parse(line.lineTotal).subtract(Money.parse(line.taxAmount)).max(BigDecimal.ZERO))
                    val item = itemsById[line.itemId]
                    if (item != null && item.itemType == ItemType.GOODS) {
                        itemNetTotal = itemNetTotal.add(lineNet)
                        val qty = Money.parseQty(line.quantity)
                        val unitCost = if (qty > BigDecimal.ZERO) {
                            lineNet.divide(qty, Money.MONEY_SCALE, RoundingMode.HALF_UP)
                        } else Money.parse(line.unitPrice)
                        stockMoves += StockMovement(
                            id = "sm_${UUID.randomUUID().toString().take(12)}",
                            userId = voucher.userId,
                            companyId = voucher.companyId,
                            voucherId = voucher.id,
                            voucherNumber = voucher.voucherNumber,
                            itemId = item.id,
                            warehouseId = voucher.warehouseId.ifBlank { item.defaultWarehouseId },
                            dateIso = voucher.dateIso,
                            movementType = StockMovementType.IN,
                            quantityDelta = Money.toCanonicalQty(qty),
                            unitCost = Money.toCanonical(unitCost),
                            totalValue = Money.toCanonical(lineNet),
                            batchCode = line.batchCode,
                            expiryIso = line.expiryIso
                        )
                    } else {
                        expenseNetTotal = expenseNetTotal.add(lineNet)
                    }
                }
                if (lines.isEmpty()) {
                    expenseNetTotal = netBeforeTax
                }
                if (itemNetTotal > BigDecimal.ZERO) addJournalLine(invId, itemNetTotal, BigDecimal.ZERO)
                if (expenseNetTotal > BigDecimal.ZERO) addJournalLine(opExId, expenseNetTotal, BigDecimal.ZERO)
                if (tax > BigDecimal.ZERO && taxAcc != null) addJournalLine(taxAcc.id, tax, BigDecimal.ZERO)

                val creditAccId = voucher.accountId.takeIf { it.isNotBlank() && byId.containsKey(it) } ?: apId
                addJournalLine(creditAccId, BigDecimal.ZERO, total)
            }

            VoucherType.PURCHASE_RETURN -> {
                require(total > BigDecimal.ZERO) { "Purchase return total must be positive" }
                val apId = apAcc?.id ?: error("Accounts Payable account missing")
                val invId = invAcc?.id ?: error("Inventory account missing")
                val opExId = opExAcc?.id ?: invId

                val debitAccId = voucher.accountId.takeIf { it.isNotBlank() && byId.containsKey(it) } ?: apId
                addJournalLine(debitAccId, total, BigDecimal.ZERO)

                var itemNetTotal = BigDecimal.ZERO
                var expenseNetTotal = BigDecimal.ZERO
                lines.forEach { line ->
                    val lineNet = Money.scale(Money.parse(line.lineTotal).subtract(Money.parse(line.taxAmount)).max(BigDecimal.ZERO))
                    val item = itemsById[line.itemId]
                    if (item != null && item.itemType == ItemType.GOODS) {
                        itemNetTotal = itemNetTotal.add(lineNet)
                        val qty = Money.parseQty(line.quantity)
                        val unitCost = if (qty > BigDecimal.ZERO) {
                            lineNet.divide(qty, Money.MONEY_SCALE, RoundingMode.HALF_UP)
                        } else Money.parse(line.unitPrice)
                        stockMoves += StockMovement(
                            id = "sm_${UUID.randomUUID().toString().take(12)}",
                            userId = voucher.userId,
                            companyId = voucher.companyId,
                            voucherId = voucher.id,
                            voucherNumber = voucher.voucherNumber,
                            itemId = item.id,
                            warehouseId = voucher.warehouseId.ifBlank { item.defaultWarehouseId },
                            dateIso = voucher.dateIso,
                            movementType = StockMovementType.OUT,
                            quantityDelta = Money.toCanonicalQty(qty.negate()),
                            unitCost = Money.toCanonical(unitCost),
                            totalValue = Money.toCanonical(lineNet),
                            batchCode = line.batchCode,
                            expiryIso = line.expiryIso
                        )
                    } else {
                        expenseNetTotal = expenseNetTotal.add(lineNet)
                    }
                }
                if (lines.isEmpty()) expenseNetTotal = netBeforeTax
                if (itemNetTotal > BigDecimal.ZERO) addJournalLine(invId, BigDecimal.ZERO, itemNetTotal)
                if (expenseNetTotal > BigDecimal.ZERO) addJournalLine(opExId, BigDecimal.ZERO, expenseNetTotal)
                if (tax > BigDecimal.ZERO && taxAcc != null) addJournalLine(taxAcc.id, BigDecimal.ZERO, tax)
            }

            VoucherType.RECEIPT -> {
                require(total > BigDecimal.ZERO) { "Receipt amount must be positive" }
                val debitId = voucher.accountId.takeIf { it.isNotBlank() && byId.containsKey(it) }
                    ?: cashAcc?.id ?: error("Cash account missing")
                val creditId = voucher.targetAccountId.takeIf { it.isNotBlank() && byId.containsKey(it) }
                    ?: arAcc?.id ?: salesAcc?.id ?: error("Counter account missing")
                addJournalLine(debitId, total, BigDecimal.ZERO)
                addJournalLine(creditId, BigDecimal.ZERO, total)
            }

            VoucherType.PAYMENT -> {
                require(total > BigDecimal.ZERO) { "Payment amount must be positive" }
                val creditId = voucher.accountId.takeIf { it.isNotBlank() && byId.containsKey(it) }
                    ?: cashAcc?.id ?: error("Cash/Bank account missing")
                val debitId = voucher.targetAccountId.takeIf { it.isNotBlank() && byId.containsKey(it) }
                    ?: (if (voucher.partyId.isNotBlank()) apAcc?.id else opExAcc?.id)
                    ?: error("Payee/Expense account missing")
                addJournalLine(debitId, total, BigDecimal.ZERO)
                addJournalLine(creditId, BigDecimal.ZERO, total)
            }

            VoucherType.CASH_TRANSFER, VoucherType.BANK_TRANSFER -> {
                require(total > BigDecimal.ZERO) { "Transfer amount must be positive" }
                require(voucher.accountId.isNotBlank() && voucher.targetAccountId.isNotBlank()) {
                    "Both source and destination accounts are required"
                }
                require(voucher.accountId != voucher.targetAccountId) {
                    "Source and destination accounts must be different"
                }
                addJournalLine(voucher.targetAccountId, total, BigDecimal.ZERO, "Transfer In - ${voucher.voucherNumber}", "")
                addJournalLine(voucher.accountId, BigDecimal.ZERO, total, "Transfer Out - ${voucher.voucherNumber}", "")
            }

            VoucherType.JOURNAL -> {
                val sumDr = lines.fold(BigDecimal.ZERO) { acc, l -> acc.add(Money.parse(l.debitAmount)) }
                val sumCr = lines.fold(BigDecimal.ZERO) { acc, l -> acc.add(Money.parse(l.creditAmount)) }
                require(sumDr > BigDecimal.ZERO && Money.scale(sumDr).compareTo(Money.scale(sumCr)) == 0) {
                    "Journal debits ($sumDr) must equal credits ($sumCr) and exceed zero"
                }
                lines.forEach { line ->
                    require(line.accountId.isNotBlank()) { "Every journal line must specify an account" }
                    addJournalLine(
                        accountId = line.accountId,
                        debit = Money.parse(line.debitAmount),
                        credit = Money.parse(line.creditAmount),
                        memo = line.description.ifBlank { voucher.notes }
                    )
                }
            }

            VoucherType.STOCK_ADJUSTMENT -> {
                val invId = invAcc?.id ?: error("Inventory account missing")
                val opExId = opExAcc?.id ?: error("Operating Expense account missing")
                var netAdjValue = BigDecimal.ZERO
                lines.forEach { line ->
                    val item = itemsById[line.itemId]?.takeIf { it.itemType == ItemType.GOODS } ?: return@forEach
                    val qtyDelta = Money.parseQty(line.quantity)
                    val unitCost = Money.parse(line.unitPrice).takeIf { it > BigDecimal.ZERO } ?: Money.parse(item.costPrice)
                    val valDelta = Money.scale(qtyDelta.multiply(unitCost))
                    netAdjValue = netAdjValue.add(valDelta)
                    stockMoves += StockMovement(
                        id = "sm_${UUID.randomUUID().toString().take(12)}",
                        userId = voucher.userId,
                        companyId = voucher.companyId,
                        voucherId = voucher.id,
                        voucherNumber = voucher.voucherNumber,
                        itemId = item.id,
                        warehouseId = voucher.warehouseId.ifBlank { item.defaultWarehouseId },
                        dateIso = voucher.dateIso,
                        movementType = StockMovementType.ADJUSTMENT,
                        quantityDelta = Money.toCanonicalQty(qtyDelta),
                        unitCost = Money.toCanonical(unitCost),
                        totalValue = Money.toCanonical(valDelta.abs()),
                        batchCode = line.batchCode,
                        expiryIso = line.expiryIso
                    )
                }
                if (netAdjValue > BigDecimal.ZERO) {
                    addJournalLine(invId, netAdjValue, BigDecimal.ZERO, "Stock Gain - ${voucher.voucherNumber}", "")
                    addJournalLine(opExId, BigDecimal.ZERO, netAdjValue, "Stock Gain - ${voucher.voucherNumber}", "")
                } else if (netAdjValue < BigDecimal.ZERO) {
                    val absVal = netAdjValue.abs()
                    addJournalLine(opExId, absVal, BigDecimal.ZERO, "Stock Loss - ${voucher.voucherNumber}", "")
                    addJournalLine(invId, BigDecimal.ZERO, absVal, "Stock Loss - ${voucher.voucherNumber}", "")
                }
            }

            VoucherType.STOCK_TRANSFER -> {
                require(voucher.warehouseId.isNotBlank() && voucher.targetWarehouseId.isNotBlank()) {
                    "Source and destination warehouses are required"
                }
                require(voucher.warehouseId != voucher.targetWarehouseId) {
                    "Source and destination warehouses must differ"
                }
                lines.forEach { line ->
                    val item = itemsById[line.itemId]?.takeIf { it.itemType == ItemType.GOODS } ?: return@forEach
                    val qty = Money.parseQty(line.quantity).abs()
                    val unitCost = Money.parse(item.costPrice)
                    val moveVal = Money.scale(qty.multiply(unitCost))
                    stockMoves += StockMovement(
                        id = "sm_${UUID.randomUUID().toString().take(12)}",
                        userId = voucher.userId,
                        companyId = voucher.companyId,
                        voucherId = voucher.id,
                        voucherNumber = voucher.voucherNumber,
                        itemId = item.id,
                        warehouseId = voucher.warehouseId,
                        dateIso = voucher.dateIso,
                        movementType = StockMovementType.TRANSFER,
                        quantityDelta = Money.toCanonicalQty(qty.negate()),
                        unitCost = Money.toCanonical(unitCost),
                        totalValue = Money.toCanonical(moveVal),
                        batchCode = line.batchCode,
                        expiryIso = line.expiryIso
                    )
                    stockMoves += StockMovement(
                        id = "sm_${UUID.randomUUID().toString().take(12)}",
                        userId = voucher.userId,
                        companyId = voucher.companyId,
                        voucherId = voucher.id,
                        voucherNumber = voucher.voucherNumber,
                        itemId = item.id,
                        warehouseId = voucher.targetWarehouseId,
                        dateIso = voucher.dateIso,
                        movementType = StockMovementType.TRANSFER,
                        quantityDelta = Money.toCanonicalQty(qty),
                        unitCost = Money.toCanonical(unitCost),
                        totalValue = Money.toCanonical(moveVal),
                        batchCode = line.batchCode,
                        expiryIso = line.expiryIso
                    )
                }
            }

            VoucherType.QUOTATION -> Unit
        }

        val totalDr = jLines.fold(BigDecimal.ZERO) { acc, l -> acc.add(Money.parse(l.debitAmount)) }
        val totalCr = jLines.fold(BigDecimal.ZERO) { acc, l -> acc.add(Money.parse(l.creditAmount)) }
        check(Money.scale(totalDr).compareTo(Money.scale(totalCr)) == 0) {
            "Unbalanced double-entry posting for ${voucher.voucherNumber}: DR=$totalDr CR=$totalCr"
        }

        val entry = if (jLines.isNotEmpty()) {
            JournalEntry(
                id = journalEntryId,
                userId = voucher.userId,
                companyId = voucher.companyId,
                voucherId = voucher.id,
                voucherNumber = voucher.voucherNumber,
                voucherType = voucher.voucherType,
                dateIso = voucher.dateIso,
                description = voucher.notes.ifBlank { "${voucher.voucherType.label} ${voucher.voucherNumber}" },
                reversed = false
            )
        } else null

        return PostingResult(entry, jLines, stockMoves)
    }

    fun buildReversal(
        voucher: Voucher,
        originalLines: List<JournalLine>,
        originalStockMoves: List<StockMovement>,
        reversalDateIso: String
    ): PostingResult {
        val revEntryId = "je_rev_${voucher.id}_${UUID.randomUUID().toString().take(6)}"
        val reversedLines = originalLines.map { line ->
            line.copy(
                id = "jl_${UUID.randomUUID().toString().take(12)}",
                journalEntryId = revEntryId,
                dateIso = reversalDateIso,
                debitAmount = line.creditAmount,
                creditAmount = line.debitAmount,
                memo = "REVERSAL: ${line.memo}"
            )
        }
        val reversedMoves = originalStockMoves.map { move ->
            val negQty = Money.parseQty(move.quantityDelta).negate()
            move.copy(
                id = "sm_${UUID.randomUUID().toString().take(12)}",
                dateIso = reversalDateIso,
                movementType = StockMovementType.ADJUSTMENT,
                quantityDelta = Money.toCanonicalQty(negQty)
            )
        }
        val entry = if (reversedLines.isNotEmpty()) {
            JournalEntry(
                id = revEntryId,
                userId = voucher.userId,
                companyId = voucher.companyId,
                voucherId = voucher.id,
                voucherNumber = "${voucher.voucherNumber}-REV",
                voucherType = voucher.voucherType,
                dateIso = reversalDateIso,
                description = "Reversal of ${voucher.voucherNumber}",
                reversed = true
            )
        } else null

        return PostingResult(entry, reversedLines, reversedMoves)
    }
}
