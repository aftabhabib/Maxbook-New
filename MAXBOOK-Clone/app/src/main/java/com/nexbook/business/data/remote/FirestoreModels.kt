package com.nexbook.business.data.remote

import com.google.firebase.firestore.FieldValue
import com.nexbook.business.domain.model.*
import kotlinx.serialization.json.Json

object FirestoreCollections {
    const val USERS = "users"
    const val COMPANIES = "companies"
    const val ACCOUNTS = "accounts"
    const val PARTIES = "parties"
    const val WAREHOUSES = "warehouses"
    const val ITEMS = "items"
    const val VOUCHERS = "vouchers"
    const val VOUCHER_LINES = "voucherLines"
    const val JOURNAL_ENTRIES = "journalEntries"
    const val JOURNAL_LINES = "journalLines"
    const val STOCK_MOVEMENTS = "stockMovements"
    const val TEAM_MEMBERS = "teamMembers"
    const val AUDIT_LOGS = "auditLogs"
    const val POS_REGISTERS = "posRegisters"
    const val POS_SHIFTS = "posShifts"
    const val REGISTER_CASH_MOVEMENTS = "registerCashMovements"
    const val SUSPENDED_CARTS = "suspendedCarts"
    const val WHATSAPP_TEMPLATES = "whatsappTemplates"
    const val BUSINESS_MASTERS = "businessMasters"
    const val ERP_RECORDS = "erpRecords"
}

object FirestoreMapper {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun toCreateMap(collection: String, payloadJson: String): Map<String, Any> {
        val base = rawMap(collection, payloadJson).toMutableMap()
        base["createdAt"] = FieldValue.serverTimestamp()
        base["updatedAt"] = FieldValue.serverTimestamp()
        return base
    }

    fun toUpdateMap(collection: String, payloadJson: String): Map<String, Any> {
        if (collection == FirestoreCollections.JOURNAL_ENTRIES) {
            val je = json.decodeFromString<JournalEntry>(payloadJson)
            return mapOf(
                "reversed" to je.reversed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
        val base = rawMap(collection, payloadJson).toMutableMap()
        base.remove("userId")
        base.remove("companyId")
        base.remove("createdAt")
        base["updatedAt"] = FieldValue.serverTimestamp()
        return base
    }

    private fun rawMap(collection: String, payloadJson: String): Map<String, Any> = when (collection) {
        FirestoreCollections.COMPANIES -> {
            val c = json.decodeFromString<Company>(payloadJson)
            mapOf(
                "userId" to c.userId,
                "name" to c.name,
                "legalName" to c.legalName,
                "businessType" to c.businessType,
                "taxId" to c.taxId,
                "registrationNo" to c.registrationNo,
                "phoneE164" to c.phoneE164,
                "email" to c.email,
                "website" to c.website,
                "address" to c.address,
                "city" to c.city,
                "country" to c.country,
                "currencyCode" to c.currencyCode,
                "timezone" to c.timezone,
                "fyStartDate" to c.fyStartDate,
                "fyEndDate" to c.fyEndDate,
                "logoBase64" to c.logoBase64,
                "archived" to c.archived,
                "createdAtEpochMs" to c.createdAtEpochMs,
                "updatedAtEpochMs" to c.updatedAtEpochMs
            )
        }
        FirestoreCollections.ACCOUNTS -> {
            val a = json.decodeFromString<Account>(payloadJson)
            mapOf(
                "userId" to a.userId,
                "companyId" to a.companyId,
                "code" to a.code,
                "name" to a.name,
                "type" to a.type.name,
                "subType" to a.subType.name,
                "openingBalance" to a.openingBalance,
                "systemAccount" to a.systemAccount,
                "archived" to a.archived,
                "accountGroup" to a.accountGroup.name,
                "parentAccountId" to a.parentAccountId,
                "updatedAtEpochMs" to a.updatedAtEpochMs
            )
        }
        FirestoreCollections.PARTIES -> {
            val p = json.decodeFromString<Party>(payloadJson)
            mapOf(
                "userId" to p.userId,
                "companyId" to p.companyId,
                "name" to p.name,
                "type" to p.type.name,
                "phoneE164" to p.phoneE164,
                "email" to p.email,
                "address" to p.address,
                "city" to p.city,
                "taxId" to p.taxId,
                "creditLimit" to p.creditLimit,
                "paymentTermsDays" to p.paymentTermsDays,
                "openingBalance" to p.openingBalance,
                "openingBalanceReceivable" to p.openingBalanceReceivable,
                "notes" to p.notes,
                "groupId" to p.groupId,
                "contactPerson" to p.contactPerson,
                "whatsappE164" to p.whatsappE164,
                "shippingAddress" to p.shippingAddress,
                "state" to p.state,
                "country" to p.country,
                "archived" to p.archived,
                "updatedAtEpochMs" to p.updatedAtEpochMs
            )
        }
        FirestoreCollections.WAREHOUSES -> {
            val w = json.decodeFromString<Warehouse>(payloadJson)
            mapOf(
                "userId" to w.userId,
                "companyId" to w.companyId,
                "name" to w.name,
                "code" to w.code,
                "address" to w.address,
                "defaultWarehouse" to w.defaultWarehouse,
                "archived" to w.archived,
                "updatedAtEpochMs" to w.updatedAtEpochMs
            )
        }
        FirestoreCollections.ITEMS -> {
            val i = json.decodeFromString<Item>(payloadJson)
            mapOf(
                "userId" to i.userId,
                "companyId" to i.companyId,
                "sku" to i.sku,
                "barcode" to i.barcode,
                "name" to i.name,
                "category" to i.category,
                "unit" to i.unit,
                "salePrice" to i.salePrice,
                "costPrice" to i.costPrice,
                "taxRatePercent" to i.taxRatePercent,
                "reorderPoint" to i.reorderPoint,
                "openingQty" to i.openingQty,
                "valuationMethod" to i.valuationMethod.name,
                "trackBatch" to i.trackBatch,
                "defaultWarehouseId" to i.defaultWarehouseId,
                "imageBase64" to i.imageBase64,
                "itemType" to i.itemType.name,
                "itemCode" to i.itemCode,
                "subcategory" to i.subcategory,
                "brandId" to i.brandId,
                "brandName" to i.brandName,
                "wholesalePrice" to i.wholesalePrice,
                "discountPercent" to i.discountPercent,
                "minStockLevel" to i.minStockLevel,
                "maxStockLevel" to i.maxStockLevel,
                "serialNumbersJson" to i.serialNumbersJson,
                "imeiSupported" to i.imeiSupported,
                "description" to i.description,
                "archived" to i.archived,
                "updatedAtEpochMs" to i.updatedAtEpochMs
            )
        }
        FirestoreCollections.VOUCHERS -> {
            val v = json.decodeFromString<Voucher>(payloadJson)
            mapOf(
                "userId" to v.userId,
                "companyId" to v.companyId,
                "voucherNumber" to v.voucherNumber,
                "voucherType" to v.voucherType.name,
                "status" to v.status.name,
                "dateIso" to v.dateIso,
                "dueDateIso" to v.dueDateIso,
                "partyId" to v.partyId,
                "accountId" to v.accountId,
                "targetAccountId" to v.targetAccountId,
                "warehouseId" to v.warehouseId,
                "targetWarehouseId" to v.targetWarehouseId,
                "subtotalAmount" to v.subtotalAmount,
                "discountAmount" to v.discountAmount,
                "taxAmount" to v.taxAmount,
                "totalAmount" to v.totalAmount,
                "notes" to v.notes,
                "referenceNo" to v.referenceNo,
                "posTransaction" to v.posTransaction,
                "registerId" to v.registerId,
                "shiftId" to v.shiftId,
                "cashierName" to v.cashierName,
                "paymentBreakdownJson" to v.paymentBreakdownJson,
                "paidAmount" to v.paidAmount,
                "changeAmount" to v.changeAmount,
                "invoiceDiscountAmount" to v.invoiceDiscountAmount,
                "returnSourceVoucherId" to v.returnSourceVoucherId,
                "reprintCount" to v.reprintCount,
                "paymentModeId" to v.paymentModeId,
                "priceListId" to v.priceListId,
                "createdByUid" to v.createdByUid,
                "createdAtEpochMs" to v.createdAtEpochMs,
                "updatedAtEpochMs" to v.updatedAtEpochMs
            )
        }
        FirestoreCollections.VOUCHER_LINES -> {
            val l = json.decodeFromString<VoucherLine>(payloadJson)
            mapOf(
                "userId" to l.userId,
                "companyId" to l.companyId,
                "voucherId" to l.voucherId,
                "lineIndex" to l.lineIndex,
                "itemId" to l.itemId,
                "accountId" to l.accountId,
                "description" to l.description,
                "quantity" to l.quantity,
                "unitPrice" to l.unitPrice,
                "discountAmount" to l.discountAmount,
                "taxRatePercent" to l.taxRatePercent,
                "taxAmount" to l.taxAmount,
                "lineTotal" to l.lineTotal,
                "debitAmount" to l.debitAmount,
                "creditAmount" to l.creditAmount,
                "batchCode" to l.batchCode,
                "expiryIso" to l.expiryIso
            )
        }
        FirestoreCollections.JOURNAL_ENTRIES -> {
            val je = json.decodeFromString<JournalEntry>(payloadJson)
            mapOf(
                "userId" to je.userId,
                "companyId" to je.companyId,
                "voucherId" to je.voucherId,
                "voucherNumber" to je.voucherNumber,
                "voucherType" to je.voucherType.name,
                "dateIso" to je.dateIso,
                "description" to je.description,
                "reversed" to je.reversed,
                "createdAtEpochMs" to je.createdAtEpochMs
            )
        }
        FirestoreCollections.JOURNAL_LINES -> {
            val jl = json.decodeFromString<JournalLine>(payloadJson)
            mapOf(
                "userId" to jl.userId,
                "companyId" to jl.companyId,
                "journalEntryId" to jl.journalEntryId,
                "voucherId" to jl.voucherId,
                "accountId" to jl.accountId,
                "partyId" to jl.partyId,
                "dateIso" to jl.dateIso,
                "debitAmount" to jl.debitAmount,
                "creditAmount" to jl.creditAmount,
                "memo" to jl.memo
            )
        }
        FirestoreCollections.STOCK_MOVEMENTS -> {
            val sm = json.decodeFromString<StockMovement>(payloadJson)
            mapOf(
                "userId" to sm.userId,
                "companyId" to sm.companyId,
                "voucherId" to sm.voucherId,
                "voucherNumber" to sm.voucherNumber,
                "itemId" to sm.itemId,
                "warehouseId" to sm.warehouseId,
                "dateIso" to sm.dateIso,
                "movementType" to sm.movementType.name,
                "quantityDelta" to sm.quantityDelta,
                "unitCost" to sm.unitCost,
                "totalValue" to sm.totalValue,
                "batchCode" to sm.batchCode,
                "expiryIso" to sm.expiryIso,
                "createdAtEpochMs" to sm.createdAtEpochMs
            )
        }
        FirestoreCollections.TEAM_MEMBERS -> {
            val tm = json.decodeFromString<TeamMember>(payloadJson)
            mapOf(
                "userId" to tm.userId,
                "companyId" to tm.companyId,
                "displayName" to tm.displayName,
                "email" to tm.email,
                "role" to tm.role.name,
                "active" to tm.active,
                "invitedAtEpochMs" to tm.invitedAtEpochMs
            )
        }
        FirestoreCollections.AUDIT_LOGS -> {
            val ae = json.decodeFromString<AuditEvent>(payloadJson)
            mapOf(
                "userId" to ae.userId,
                "companyId" to ae.companyId,
                "actorUid" to ae.actorUid,
                "actorName" to ae.actorName,
                "action" to ae.action,
                "entityType" to ae.entityType,
                "entityId" to ae.entityId,
                "summary" to ae.summary,
                "createdAtEpochMs" to ae.createdAtEpochMs
            )
        }
        FirestoreCollections.POS_REGISTERS -> {
            val r = json.decodeFromString<PosRegister>(payloadJson)
            mapOf(
                "userId" to r.userId,
                "companyId" to r.companyId,
                "name" to r.name,
                "code" to r.code,
                "warehouseId" to r.warehouseId,
                "cashAccountId" to r.cashAccountId,
                "bankAccountId" to r.bankAccountId,
                "receiptHeader" to r.receiptHeader,
                "receiptFooter" to r.receiptFooter,
                "active" to r.active,
                "updatedAtEpochMs" to r.updatedAtEpochMs
            )
        }
        FirestoreCollections.POS_SHIFTS -> {
            val s = json.decodeFromString<PosShift>(payloadJson)
            mapOf(
                "userId" to s.userId,
                "companyId" to s.companyId,
                "registerId" to s.registerId,
                "cashierUid" to s.cashierUid,
                "cashierName" to s.cashierName,
                "status" to s.status.name,
                "openedAtEpochMs" to s.openedAtEpochMs,
                "closedAtEpochMs" to s.closedAtEpochMs,
                "openingFloat" to s.openingFloat,
                "cashSalesTotal" to s.cashSalesTotal,
                "bankSalesTotal" to s.bankSalesTotal,
                "cardSalesTotal" to s.cardSalesTotal,
                "creditSalesTotal" to s.creditSalesTotal,
                "cashRefundsTotal" to s.cashRefundsTotal,
                "cashInTotal" to s.cashInTotal,
                "cashOutTotal" to s.cashOutTotal,
                "expectedCash" to s.expectedCash,
                "actualCashCounted" to s.actualCashCounted,
                "cashVariance" to s.cashVariance,
                "notes" to s.notes,
                "updatedAtEpochMs" to s.updatedAtEpochMs
            )
        }
        FirestoreCollections.REGISTER_CASH_MOVEMENTS -> {
            val m = json.decodeFromString<RegisterCashMovement>(payloadJson)
            mapOf(
                "userId" to m.userId,
                "companyId" to m.companyId,
                "registerId" to m.registerId,
                "shiftId" to m.shiftId,
                "movementType" to m.movementType.name,
                "amount" to m.amount,
                "reason" to m.reason,
                "createdByName" to m.createdByName,
                "createdAtEpochMs" to m.createdAtEpochMs
            )
        }
        FirestoreCollections.SUSPENDED_CARTS -> {
            val sc = json.decodeFromString<SuspendedCart>(payloadJson)
            mapOf(
                "userId" to sc.userId,
                "companyId" to sc.companyId,
                "registerId" to sc.registerId,
                "label" to sc.label,
                "partyId" to sc.partyId,
                "itemsJson" to sc.itemsJson,
                "invoiceDiscount" to sc.invoiceDiscount,
                "notes" to sc.notes,
                "createdAtEpochMs" to sc.createdAtEpochMs
            )
        }
        FirestoreCollections.WHATSAPP_TEMPLATES -> {
            val wt = json.decodeFromString<WhatsAppTemplatePayload>(payloadJson)
            mapOf(
                "userId" to wt.userId,
                "companyId" to wt.companyId,
                "reportType" to wt.reportType,
                "title" to wt.title,
                "templateBody" to wt.templateBody,
                "custom" to wt.custom,
                "updatedAtEpochMs" to wt.updatedAtEpochMs
            )
        }
        FirestoreCollections.BUSINESS_MASTERS -> {
            val bm = json.decodeFromString<MasterRecordPayload>(payloadJson)
            mapOf(
                "userId" to bm.userId,
                "companyId" to bm.companyId,
                "masterKind" to bm.masterKind,
                "name" to bm.name,
                "code" to bm.code,
                "active" to bm.active,
                "payloadJson" to bm.payloadJson,
                "updatedAtEpochMs" to bm.updatedAtEpochMs
            )
        }
        FirestoreCollections.ERP_RECORDS -> {
            val er = json.decodeFromString<com.nexbook.business.domain.erp.ErpRecordEnvelope>(payloadJson)
            mapOf(
                "userId" to er.userId,
                "companyId" to er.companyId,
                "branchId" to er.branchId,
                "recordKind" to er.recordKind,
                "title" to er.title,
                "code" to er.code,
                "status" to er.status,
                "payloadJson" to er.payloadJson,
                "updatedAtEpochMs" to er.updatedAtEpochMs
            )
        }
        else -> emptyMap()
    }
}

@kotlinx.serialization.Serializable
data class WhatsAppTemplatePayload(
    val id: String,
    val userId: String,
    val companyId: String,
    val reportType: String,
    val title: String,
    val templateBody: String,
    val custom: Boolean,
    val updatedAtEpochMs: Long
)
