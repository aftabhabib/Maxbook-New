package com.nexbook.business.data.tools

import com.nexbook.business.domain.model.*
import java.util.UUID

data class CsvImportResult(
    val importedCount: Int,
    val skippedDuplicates: Int,
    val message: String
)

object CsvImportExportManager {

    private fun escape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    private fun parseCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (inQuotes) {
                if (ch == '"' && i + 1 < line.length && line[i + 1] == '"') {
                    sb.append('"')
                    i++
                } else if (ch == '"') {
                    inQuotes = false
                } else {
                    sb.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        result += sb.toString().trim()
                        sb.clear()
                    }
                    else -> sb.append(ch)
                }
            }
            i++
        }
        result += sb.toString().trim()
        return result
    }

    private const val UTF8_BOM = "\uFEFF"

    fun exportPartiesCsv(parties: List<Party>): String {
        val header = "Name,Type,Phone,Email,City,Address,TaxID,CreditLimit,TermsDays,OpeningBalance,Receivable"
        val rows = parties.map { p ->
            listOf(
                p.name, p.type.name, p.phoneE164, p.email, p.city, p.address,
                p.taxId, p.creditLimit, p.paymentTermsDays.toString(),
                p.openingBalance, p.openingBalanceReceivable.toString()
            ).joinToString(",") { escape(it) }
        }
        return UTF8_BOM + (listOf(header) + rows).joinToString("\n")
    }

    fun exportItemsCsv(items: List<Item>): String {
        val header = "SKU,Barcode,Name,Category,Unit,SalePrice,CostPrice,TaxRatePercent,ReorderPoint,OpeningQty,ValuationMethod"
        val rows = items.map { i ->
            listOf(
                i.sku, i.barcode, i.name, i.category, i.unit, i.salePrice, i.costPrice,
                i.taxRatePercent, i.reorderPoint, i.openingQty, i.valuationMethod.name
            ).joinToString(",") { escape(it) }
        }
        return UTF8_BOM + (listOf(header) + rows).joinToString("\n")
    }

    fun exportAccountsCsv(accounts: List<Account>): String {
        val header = "Code,Name,Type,SubType,OpeningBalance,SystemAccount"
        val rows = accounts.map { a ->
            listOf(
                a.code, a.name, a.type.name, a.subType.name, a.openingBalance, a.systemAccount.toString()
            ).joinToString(",") { escape(it) }
        }
        return UTF8_BOM + (listOf(header) + rows).joinToString("\n")
    }

    fun exportVouchersCsv(vouchers: List<Voucher>, parties: List<Party>): String {
        val partyNames = parties.associate { it.id to it.name }
        val header = "VoucherNumber,Type,Status,Date,Party,Subtotal,Discount,Tax,Total,Notes"
        val rows = vouchers.map { v ->
            listOf(
                v.voucherNumber, v.voucherType.name, v.status.name, v.dateIso,
                partyNames[v.partyId] ?: "", v.subtotalAmount, v.discountAmount,
                v.taxAmount, v.totalAmount, v.notes
            ).joinToString(",") { escape(it) }
        }
        return UTF8_BOM + (listOf(header) + rows).joinToString("\n")
    }

    fun exportErpRecordsCsv(records: List<com.nexbook.business.domain.erp.ErpRecordEnvelope>): String {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
        val header = "ID,RecordKind,Code,Title,Status,BranchID,UpdatedAt,PayloadJSON"
        val rows = records.map { r ->
            val ts = runCatching { fmt.format(java.util.Date(r.updatedAtEpochMs)) }.getOrDefault(r.updatedAtEpochMs.toString())
            listOf(
                r.id, r.recordKind, r.code, r.title, r.status, r.branchId, ts, r.payloadJson
            ).joinToString(",") { escape(it) }
        }
        return UTF8_BOM + (listOf(header) + rows).joinToString("\n")
    }

    fun parsePartiesCsv(
        csvText: String,
        userId: String,
        companyId: String,
        existingParties: List<Party>
    ): Pair<List<Party>, CsvImportResult> {
        val lines = csvText.removePrefix(UTF8_BOM).lines().filter { it.isNotBlank() }
        if (lines.size <= 1) return emptyList<Party>() to CsvImportResult(0, 0, "No data rows found in CSV")

        val existingNames = existingParties.map { it.name.lowercase() }.toMutableSet()
        val parsed = mutableListOf<Party>()
        var skipped = 0

        lines.drop(1).forEach { line ->
            val cols = parseCsvRow(line)
            val name = cols.getOrNull(0).orEmpty().trim()
            if (name.isBlank()) return@forEach
            if (!existingNames.add(name.lowercase())) {
                skipped++
                return@forEach
            }
            val type = enumValueOrDefault(cols.getOrNull(1), PartyType.CUSTOMER)
            val phone = PhoneNumberHelper.normalizeToE164(cols.getOrNull(2)) ?: cols.getOrNull(2).orEmpty()
            parsed += Party(
                id = "pty_${UUID.randomUUID().toString().take(12)}",
                userId = userId,
                companyId = companyId,
                name = name,
                type = type,
                phoneE164 = phone,
                email = cols.getOrNull(3).orEmpty(),
                city = cols.getOrNull(4).orEmpty(),
                address = cols.getOrNull(5).orEmpty(),
                taxId = cols.getOrNull(6).orEmpty(),
                creditLimit = Money.toCanonical(Money.parse(cols.getOrNull(7))),
                paymentTermsDays = cols.getOrNull(8)?.toIntOrNull() ?: 0,
                openingBalance = Money.toCanonical(Money.parse(cols.getOrNull(9))),
                openingBalanceReceivable = cols.getOrNull(10)?.toBooleanStrictOrNull() ?: (type != PartyType.SUPPLIER)
            )
        }
        return parsed to CsvImportResult(
            importedCount = parsed.size,
            skippedDuplicates = skipped,
            message = "Imported ${parsed.size} parties ($skipped duplicate(s) skipped)."
        )
    }

    fun parseItemsCsv(
        csvText: String,
        userId: String,
        companyId: String,
        defaultWarehouseId: String,
        existingItems: List<Item>
    ): Pair<List<Item>, CsvImportResult> {
        val lines = csvText.removePrefix(UTF8_BOM).lines().filter { it.isNotBlank() }
        if (lines.size <= 1) return emptyList<Item>() to CsvImportResult(0, 0, "No data rows found in CSV")

        val existingSkus = existingItems.map { it.sku.lowercase() }.toMutableSet()
        val parsed = mutableListOf<Item>()
        var skipped = 0

        lines.drop(1).forEachIndexed { idx, line ->
            val cols = parseCsvRow(line)
            val name = cols.getOrNull(2).orEmpty().trim()
            if (name.isBlank()) return@forEachIndexed
            val category = cols.getOrNull(3).orEmpty().trim().ifBlank { "General" }
            val rawSku = cols.getOrNull(0).orEmpty().trim()
            val sku = if (rawSku.isNotBlank()) rawSku else SkuGenerator.generateSku(
                name = name,
                category = category,
                existingSkus = existingSkus
            )
            if (!existingSkus.add(sku.lowercase())) {
                skipped++
                return@forEachIndexed
            }
            parsed += Item(
                id = "itm_${UUID.randomUUID().toString().take(12)}",
                userId = userId,
                companyId = companyId,
                sku = sku,
                barcode = cols.getOrNull(1).orEmpty(),
                name = name,
                category = category,
                unit = cols.getOrNull(4).orEmpty().ifBlank { "PCS" },
                salePrice = Money.toCanonical(Money.parse(cols.getOrNull(5))),
                costPrice = Money.toCanonical(Money.parse(cols.getOrNull(6))),
                taxRatePercent = Money.toCanonical(Money.parse(cols.getOrNull(7))),
                reorderPoint = Money.toCanonicalQty(Money.parseQty(cols.getOrNull(8)).let { if (it > java.math.BigDecimal.ZERO) it else Money.parseQty("5") }),
                openingQty = Money.toCanonicalQty(Money.parseQty(cols.getOrNull(9))),
                valuationMethod = enumValueOrDefault(cols.getOrNull(10), ValuationMethod.WEIGHTED_AVG),
                defaultWarehouseId = defaultWarehouseId
            )
        }
        return parsed to CsvImportResult(
            importedCount = parsed.size,
            skippedDuplicates = skipped,
            message = "Imported ${parsed.size} items ($skipped duplicate SKU(s) skipped)."
        )
    }
}
