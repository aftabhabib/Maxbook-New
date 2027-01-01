package com.nexbook.business.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nexbook.business.domain.model.*

@Entity(
    tableName = "companies",
    indices = [Index(value = ["userId"])]
)
data class CompanyEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val legalName: String,
    val businessType: String,
    val taxId: String,
    val registrationNo: String,
    val phoneE164: String,
    val email: String,
    val website: String,
    val address: String,
    val city: String,
    val country: String,
    val currencyCode: String,
    val timezone: String,
    val fyStartDate: String,
    val fyEndDate: String,
    val logoBase64: String,
    val archived: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "accounts",
    indices = [Index(value = ["userId", "companyId"])]
)
data class AccountEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val code: String,
    val name: String,
    val type: String,
    val subType: String,
    val openingBalance: String,
    val systemAccount: Boolean,
    val archived: Boolean,
    val updatedAtEpochMs: Long,
    val accountGroup: String,
    val parentAccountId: String
)

@Entity(
    tableName = "parties",
    indices = [Index(value = ["userId", "companyId"])]
)
data class PartyEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val type: String,
    val phoneE164: String,
    val email: String,
    val address: String,
    val city: String,
    val taxId: String,
    val creditLimit: String,
    val paymentTermsDays: Int,
    val openingBalance: String,
    val openingBalanceReceivable: Boolean,
    val notes: String,
    val archived: Boolean,
    val updatedAtEpochMs: Long,
    val groupId: String,
    val contactPerson: String,
    val whatsappE164: String,
    val shippingAddress: String,
    val state: String,
    val country: String
)

@Entity(
    tableName = "warehouses",
    indices = [Index(value = ["userId", "companyId"])]
)
data class WarehouseEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val code: String,
    val address: String,
    val defaultWarehouse: Boolean,
    val archived: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "items",
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId", "barcode"])]
)
data class ItemEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val sku: String,
    val barcode: String,
    val name: String,
    val category: String,
    val unit: String,
    val salePrice: String,
    val costPrice: String,
    val taxRatePercent: String,
    val reorderPoint: String,
    val openingQty: String,
    val valuationMethod: String,
    val trackBatch: Boolean,
    val defaultWarehouseId: String,
    val imageBase64: String,
    val archived: Boolean,
    val updatedAtEpochMs: Long,
    val itemType: String,
    val itemCode: String,
    val subcategory: String,
    val brandId: String,
    val brandName: String,
    val wholesalePrice: String,
    val discountPercent: String,
    val minStockLevel: String,
    val maxStockLevel: String,
    val serialNumbersJson: String,
    val imeiSupported: Boolean,
    val description: String
)

@Entity(
    tableName = "vouchers",
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId", "dateIso"])]
)
data class VoucherEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val voucherNumber: String,
    val voucherType: String,
    val status: String,
    val dateIso: String,
    val dueDateIso: String,
    val partyId: String,
    val accountId: String,
    val targetAccountId: String,
    val warehouseId: String,
    val targetWarehouseId: String,
    val subtotalAmount: String,
    val discountAmount: String,
    val taxAmount: String,
    val totalAmount: String,
    val notes: String,
    val referenceNo: String,
    val posTransaction: Boolean,
    val registerId: String,
    val shiftId: String,
    val cashierName: String,
    val paymentBreakdownJson: String,
    val paidAmount: String,
    val changeAmount: String,
    val invoiceDiscountAmount: String,
    val returnSourceVoucherId: String,
    val reprintCount: Int,
    val createdByUid: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val paymentModeId: String,
    val priceListId: String
)

@Entity(
    tableName = "voucher_lines",
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["voucherId"])]
)
data class VoucherLineEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val voucherId: String,
    val lineIndex: Int,
    val itemId: String,
    val accountId: String,
    val description: String,
    val quantity: String,
    val unitPrice: String,
    val discountAmount: String,
    val taxRatePercent: String,
    val taxAmount: String,
    val lineTotal: String,
    val debitAmount: String,
    val creditAmount: String,
    val batchCode: String,
    val expiryIso: String
)

@Entity(
    tableName = "journal_entries",
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["voucherId"])]
)
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val voucherId: String,
    val voucherNumber: String,
    val voucherType: String,
    val dateIso: String,
    val description: String,
    val reversed: Boolean,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "journal_lines",
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["accountId"]), Index(value = ["voucherId"])]
)
data class JournalLineEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val journalEntryId: String,
    val voucherId: String,
    val accountId: String,
    val partyId: String,
    val dateIso: String,
    val debitAmount: String,
    val creditAmount: String,
    val memo: String
)

@Entity(
    tableName = "stock_movements",
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["itemId"]), Index(value = ["voucherId"])]
)
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val voucherId: String,
    val voucherNumber: String,
    val itemId: String,
    val warehouseId: String,
    val dateIso: String,
    val movementType: String,
    val quantityDelta: String,
    val unitCost: String,
    val totalValue: String,
    val batchCode: String,
    val expiryIso: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "team_members",
    indices = [Index(value = ["userId", "companyId"])]
)
data class TeamMemberEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val displayName: String,
    val email: String,
    val role: String,
    val active: Boolean,
    val invitedAtEpochMs: Long
)

@Entity(
    tableName = "audit_events",
    indices = [Index(value = ["userId", "companyId"])]
)
data class AuditEventEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val actorUid: String,
    val actorName: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "sync_operations",
    indices = [Index(value = ["userId", "status"])]
)
data class SyncOperationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val collectionName: String,
    val documentId: String,
    val operation: String,
    val payloadJson: String,
    val status: String,
    val retryCount: Int,
    val lastError: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "pos_registers",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class PosRegisterEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val code: String,
    val warehouseId: String,
    val cashAccountId: String,
    val bankAccountId: String,
    val receiptHeader: String,
    val receiptFooter: String,
    val active: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "pos_shifts",
    foreignKeys = [
        ForeignKey(
            entity = PosRegisterEntity::class,
            parentColumns = ["id"],
            childColumns = ["registerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["registerId"])]
)
data class PosShiftEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val registerId: String,
    val cashierUid: String,
    val cashierName: String,
    val status: String,
    val openedAtEpochMs: Long,
    val closedAtEpochMs: Long,
    val openingFloat: String,
    val cashSalesTotal: String,
    val bankSalesTotal: String,
    val cardSalesTotal: String,
    val creditSalesTotal: String,
    val cashRefundsTotal: String,
    val cashInTotal: String,
    val cashOutTotal: String,
    val expectedCash: String,
    val actualCashCounted: String,
    val cashVariance: String,
    val notes: String,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "register_cash_movements",
    foreignKeys = [
        ForeignKey(
            entity = PosShiftEntity::class,
            parentColumns = ["id"],
            childColumns = ["shiftId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["shiftId"])]
)
data class RegisterCashMovementEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val registerId: String,
    val shiftId: String,
    val movementType: String,
    val amount: String,
    val reason: String,
    val createdByName: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "suspended_carts",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class SuspendedCartEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val registerId: String,
    val label: String,
    val partyId: String,
    val itemsJson: String,
    val invoiceDiscount: String,
    val notes: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "whatsapp_templates",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class WhatsAppTemplateEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val reportType: String,
    val title: String,
    val templateBody: String,
    val custom: Boolean,
    val updatedAtEpochMs: Long
)

// --- Business Hub Configuration Master Entities ---

@Entity(
    tableName = "party_groups",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class PartyGroupEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val description: String,
    val defaultDiscountPercent: String,
    val defaultCreditLimit: String,
    val active: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "item_categories",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class ItemCategoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val parentCategoryId: String,
    val parentCategoryName: String,
    val description: String,
    val active: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "units_of_measure",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class UnitOfMeasureEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val symbol: String,
    val baseUnitId: String,
    val conversionFactor: String,
    val active: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "brands",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class BrandEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val manufacturer: String,
    val description: String,
    val active: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "tax_rates",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class TaxRateEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val code: String,
    val ratePercent: String,
    val taxType: String,
    val inclusive: Boolean,
    val active: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "price_lists",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class PriceListEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val code: String,
    val currencyCode: String,
    val adjustmentType: String,
    val percentageAdjustment: String,
    val itemOverridesJson: String,
    val description: String,
    val active: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "payment_modes",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class PaymentModeEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val modeType: String,
    val linkedAccountId: String,
    val instructions: String,
    val active: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "voucher_series",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class VoucherSeriesEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val voucherType: String,
    val name: String,
    val prefix: String,
    val nextNumber: Int,
    val paddingLength: Int,
    val suffix: String,
    val resetPolicy: String,
    val active: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "regional_locations",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId"]), Index(value = ["companyId"])]
)
data class RegionalLocationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val countryName: String,
    val countryCode: String,
    val stateName: String,
    val stateCode: String,
    val currencyCode: String,
    val taxRegionCode: String,
    val active: Boolean,
    val updatedAtEpochMs: Long
)

// --- Mappers ---

fun CompanyEntity.toDomain() = Company(
    id, userId, name, legalName, businessType, taxId, registrationNo, phoneE164, email, website,
    address, city, country, currencyCode, timezone, fyStartDate, fyEndDate, logoBase64, archived,
    createdAtEpochMs, updatedAtEpochMs
)

fun Company.toEntity() = CompanyEntity(
    id, userId, name, legalName, businessType, taxId, registrationNo, phoneE164, email, website,
    address, city, country, currencyCode, timezone, fyStartDate, fyEndDate, logoBase64, archived,
    createdAtEpochMs, updatedAtEpochMs
)

fun AccountEntity.toDomain(): Account {
    val parsedType = enumValueOrDefault(type, AccountType.ASSET)
    val parsedSubType = enumValueOrDefault(subType, AccountSubType.GENERAL)
    val defaultGroup = when (parsedSubType) {
        AccountSubType.CASH -> AccountGroup.CASH
        AccountSubType.BANK -> AccountGroup.BANK
        AccountSubType.RECEIVABLE -> AccountGroup.CUSTOMER_CONTROL
        AccountSubType.PAYABLE -> AccountGroup.SUPPLIER_CONTROL
        else -> when (parsedType) {
            AccountType.ASSET -> AccountGroup.ASSETS
            AccountType.LIABILITY -> AccountGroup.LIABILITIES
            AccountType.EQUITY -> AccountGroup.CAPITAL_EQUITY
            AccountType.INCOME -> AccountGroup.INCOME
            AccountType.EXPENSE -> AccountGroup.EXPENSES
        }
    }
    return Account(
        id, userId, companyId, code, name, parsedType, parsedSubType,
        openingBalance, systemAccount, archived, updatedAtEpochMs,
        enumValueOrDefault(accountGroup, defaultGroup),
        parentAccountId
    )
}

fun Account.toEntity() = AccountEntity(
    id, userId, companyId, code, name, type.name, subType.name, openingBalance,
    systemAccount, archived, updatedAtEpochMs, accountGroup.name, parentAccountId
)

fun PartyEntity.toDomain() = Party(
    id, userId, companyId, name, enumValueOrDefault(type, PartyType.CUSTOMER),
    phoneE164, email, address, city, taxId, creditLimit, paymentTermsDays,
    openingBalance, openingBalanceReceivable, notes, archived, updatedAtEpochMs,
    groupId, contactPerson, whatsappE164, shippingAddress, state, country
)

fun Party.toEntity() = PartyEntity(
    id, userId, companyId, name, type.name, phoneE164, email, address, city, taxId,
    creditLimit, paymentTermsDays, openingBalance, openingBalanceReceivable, notes, archived, updatedAtEpochMs,
    groupId, contactPerson, whatsappE164, shippingAddress, state, country
)

fun WarehouseEntity.toDomain() = Warehouse(
    id, userId, companyId, name, code, address, defaultWarehouse, archived, updatedAtEpochMs
)

fun Warehouse.toEntity() = WarehouseEntity(
    id, userId, companyId, name, code, address, defaultWarehouse, archived, updatedAtEpochMs
)

fun ItemEntity.toDomain() = Item(
    id, userId, companyId, sku, barcode, name, category, unit, salePrice, costPrice,
    taxRatePercent, reorderPoint, openingQty,
    enumValueOrDefault(valuationMethod, ValuationMethod.WEIGHTED_AVG),
    trackBatch, defaultWarehouseId, imageBase64, archived, updatedAtEpochMs,
    enumValueOrDefault(itemType, ItemType.GOODS),
    itemCode, subcategory, brandId, brandName, wholesalePrice, discountPercent,
    minStockLevel, maxStockLevel, serialNumbersJson, imeiSupported, description
)

fun Item.toEntity() = ItemEntity(
    id, userId, companyId, sku, barcode, name, category, unit, salePrice, costPrice,
    taxRatePercent, reorderPoint, openingQty, valuationMethod.name, trackBatch,
    defaultWarehouseId, imageBase64, archived, updatedAtEpochMs,
    itemType.name, itemCode, subcategory, brandId, brandName, wholesalePrice, discountPercent,
    minStockLevel, maxStockLevel, serialNumbersJson, imeiSupported, description
)

fun VoucherEntity.toDomain() = Voucher(
    id, userId, companyId, voucherNumber,
    enumValueOrDefault(voucherType, VoucherType.SALES_INVOICE),
    enumValueOrDefault(status, VoucherStatus.POSTED),
    dateIso, dueDateIso, partyId, accountId, targetAccountId, warehouseId, targetWarehouseId,
    subtotalAmount, discountAmount, taxAmount, totalAmount, notes, referenceNo,
    posTransaction, registerId, shiftId, cashierName, paymentBreakdownJson,
    paidAmount, changeAmount, invoiceDiscountAmount, returnSourceVoucherId, reprintCount,
    createdByUid, createdAtEpochMs, updatedAtEpochMs,
    paymentModeId, priceListId
)

fun Voucher.toEntity() = VoucherEntity(
    id, userId, companyId, voucherNumber, voucherType.name, status.name,
    dateIso, dueDateIso, partyId, accountId, targetAccountId, warehouseId, targetWarehouseId,
    subtotalAmount, discountAmount, taxAmount, totalAmount, notes, referenceNo,
    posTransaction, registerId, shiftId, cashierName, paymentBreakdownJson,
    paidAmount, changeAmount, invoiceDiscountAmount, returnSourceVoucherId, reprintCount,
    createdByUid, createdAtEpochMs, updatedAtEpochMs,
    paymentModeId, priceListId
)

fun VoucherLineEntity.toDomain() = VoucherLine(
    id, userId, companyId, voucherId, lineIndex, itemId, accountId, description,
    quantity, unitPrice, discountAmount, taxRatePercent, taxAmount, lineTotal,
    debitAmount, creditAmount, batchCode, expiryIso
)

fun VoucherLine.toEntity() = VoucherLineEntity(
    id, userId, companyId, voucherId, lineIndex, itemId, accountId, description,
    quantity, unitPrice, discountAmount, taxRatePercent, taxAmount, lineTotal,
    debitAmount, creditAmount, batchCode, expiryIso
)

fun JournalEntryEntity.toDomain() = JournalEntry(
    id, userId, companyId, voucherId, voucherNumber,
    enumValueOrDefault(voucherType, VoucherType.JOURNAL),
    dateIso, description, reversed, createdAtEpochMs
)

fun JournalEntry.toEntity() = JournalEntryEntity(
    id, userId, companyId, voucherId, voucherNumber, voucherType.name, dateIso, description, reversed, createdAtEpochMs
)

fun JournalLineEntity.toDomain() = JournalLine(
    id, userId, companyId, journalEntryId, voucherId, accountId, partyId, dateIso, debitAmount, creditAmount, memo
)

fun JournalLine.toEntity() = JournalLineEntity(
    id, userId, companyId, journalEntryId, voucherId, accountId, partyId, dateIso, debitAmount, creditAmount, memo
)

fun StockMovementEntity.toDomain() = StockMovement(
    id, userId, companyId, voucherId, voucherNumber, itemId, warehouseId, dateIso,
    enumValueOrDefault(movementType, StockMovementType.IN),
    quantityDelta, unitCost, totalValue, batchCode, expiryIso, createdAtEpochMs
)

fun StockMovement.toEntity() = StockMovementEntity(
    id, userId, companyId, voucherId, voucherNumber, itemId, warehouseId, dateIso,
    movementType.name, quantityDelta, unitCost, totalValue, batchCode, expiryIso, createdAtEpochMs
)

fun TeamMemberEntity.toDomain() = TeamMember(
    id, userId, companyId, displayName, email, enumValueOrDefault(role, UserRole.VIEWER), active, invitedAtEpochMs
)

fun TeamMember.toEntity() = TeamMemberEntity(
    id, userId, companyId, displayName, email, role.name, active, invitedAtEpochMs
)

fun AuditEventEntity.toDomain() = AuditEvent(
    id, userId, companyId, actorUid, actorName, action, entityType, entityId, summary, createdAtEpochMs
)

fun AuditEvent.toEntity() = AuditEventEntity(
    id, userId, companyId, actorUid, actorName, action, entityType, entityId, summary, createdAtEpochMs
)

fun SyncOperationEntity.toDomain() = SyncOperation(
    id, userId, companyId, collectionName, documentId, operation, payloadJson,
    enumValueOrDefault(status, SyncStatus.PENDING),
    retryCount, lastError, createdAtEpochMs
)

fun SyncOperation.toEntity() = SyncOperationEntity(
    id, userId, companyId, collectionName, documentId, operation, payloadJson,
    status.name, retryCount, lastError, createdAtEpochMs
)

fun PosRegisterEntity.toDomain() = PosRegister(
    id, userId, companyId, name, code, warehouseId, cashAccountId, bankAccountId,
    receiptHeader, receiptFooter, active, updatedAtEpochMs
)

fun PosRegister.toEntity() = PosRegisterEntity(
    id, userId, companyId, name, code, warehouseId, cashAccountId, bankAccountId,
    receiptHeader, receiptFooter, active, updatedAtEpochMs
)

fun PosShiftEntity.toDomain() = PosShift(
    id, userId, companyId, registerId, cashierUid, cashierName,
    enumValueOrDefault(status, PosShiftStatus.OPEN),
    openedAtEpochMs, closedAtEpochMs, openingFloat, cashSalesTotal, bankSalesTotal,
    cardSalesTotal, creditSalesTotal, cashRefundsTotal, cashInTotal, cashOutTotal,
    expectedCash, actualCashCounted, cashVariance, notes, updatedAtEpochMs
)

fun PosShift.toEntity() = PosShiftEntity(
    id, userId, companyId, registerId, cashierUid, cashierName,
    status.name, openedAtEpochMs, closedAtEpochMs, openingFloat, cashSalesTotal, bankSalesTotal,
    cardSalesTotal, creditSalesTotal, cashRefundsTotal, cashInTotal, cashOutTotal,
    expectedCash, actualCashCounted, cashVariance, notes, updatedAtEpochMs
)

fun RegisterCashMovementEntity.toDomain() = RegisterCashMovement(
    id, userId, companyId, registerId, shiftId,
    enumValueOrDefault(movementType, RegisterCashMovementType.CASH_IN),
    amount, reason, createdByName, createdAtEpochMs
)

fun RegisterCashMovement.toEntity() = RegisterCashMovementEntity(
    id, userId, companyId, registerId, shiftId, movementType.name, amount, reason, createdByName, createdAtEpochMs
)

fun SuspendedCartEntity.toDomain() = SuspendedCart(
    id, userId, companyId, registerId, label, partyId, itemsJson, invoiceDiscount, notes, createdAtEpochMs
)

fun SuspendedCart.toEntity() = SuspendedCartEntity(
    id, userId, companyId, registerId, label, partyId, itemsJson, invoiceDiscount, notes, createdAtEpochMs
)

fun WhatsAppTemplateEntity.toDomain() = WhatsAppReportTemplate(
    id, userId, companyId,
    enumValueOrDefault(reportType, ReportType.PROFIT_AND_LOSS),
    title, templateBody, custom, updatedAtEpochMs
)

fun WhatsAppReportTemplate.toEntity() = WhatsAppTemplateEntity(
    id, userId, companyId, reportType.name, title, templateBody, custom, updatedAtEpochMs
)

fun PartyGroupEntity.toDomain() = PartyGroup(
    id, userId, companyId, name, description, defaultDiscountPercent, defaultCreditLimit, active, updatedAtEpochMs
)

fun PartyGroup.toEntity() = PartyGroupEntity(
    id, userId, companyId, name, description, defaultDiscountPercent, defaultCreditLimit, active, updatedAtEpochMs
)

fun ItemCategoryEntity.toDomain() = ItemCategory(
    id, userId, companyId, name, parentCategoryId, parentCategoryName, description, active, updatedAtEpochMs
)

fun ItemCategory.toEntity() = ItemCategoryEntity(
    id, userId, companyId, name, parentCategoryId, parentCategoryName, description, active, updatedAtEpochMs
)

fun UnitOfMeasureEntity.toDomain() = UnitOfMeasure(
    id, userId, companyId, name, symbol, baseUnitId, conversionFactor, active, updatedAtEpochMs
)

fun UnitOfMeasure.toEntity() = UnitOfMeasureEntity(
    id, userId, companyId, name, symbol, baseUnitId, conversionFactor, active, updatedAtEpochMs
)

fun BrandEntity.toDomain() = Brand(
    id, userId, companyId, name, manufacturer, description, active, updatedAtEpochMs
)

fun Brand.toEntity() = BrandEntity(
    id, userId, companyId, name, manufacturer, description, active, updatedAtEpochMs
)

fun TaxRateEntity.toDomain() = TaxRate(
    id, userId, companyId, name, code, ratePercent, taxType, inclusive, active, updatedAtEpochMs
)

fun TaxRate.toEntity() = TaxRateEntity(
    id, userId, companyId, name, code, ratePercent, taxType, inclusive, active, updatedAtEpochMs
)

fun PriceListEntity.toDomain() = PriceList(
    id, userId, companyId, name, code, currencyCode,
    enumValueOrDefault(adjustmentType, PriceListAdjustmentType.PERCENTAGE),
    percentageAdjustment, itemOverridesJson, description, active, updatedAtEpochMs
)

fun PriceList.toEntity() = PriceListEntity(
    id, userId, companyId, name, code, currencyCode, adjustmentType.name,
    percentageAdjustment, itemOverridesJson, description, active, updatedAtEpochMs
)

fun PaymentModeEntity.toDomain() = PaymentMode(
    id, userId, companyId, name,
    enumValueOrDefault(modeType, PosPaymentMethod.CASH),
    linkedAccountId, instructions, active, updatedAtEpochMs
)

fun PaymentMode.toEntity() = PaymentModeEntity(
    id, userId, companyId, name, modeType.name, linkedAccountId, instructions, active, updatedAtEpochMs
)

fun VoucherSeriesEntity.toDomain() = VoucherSeries(
    id, userId, companyId,
    enumValueOrDefault(voucherType, VoucherType.SALES_INVOICE),
    name, prefix, nextNumber, paddingLength, suffix,
    enumValueOrDefault(resetPolicy, VoucherResetPolicy.YEARLY),
    active, updatedAtEpochMs
)

fun VoucherSeries.toEntity() = VoucherSeriesEntity(
    id, userId, companyId, voucherType.name, name, prefix, nextNumber, paddingLength, suffix,
    resetPolicy.name, active, updatedAtEpochMs
)

fun RegionalLocationEntity.toDomain() = RegionalLocation(
    id, userId, companyId, countryName, countryCode, stateName, stateCode, currencyCode, taxRegionCode, active, updatedAtEpochMs
)

fun RegionalLocation.toEntity() = RegionalLocationEntity(
    id, userId, companyId, countryName, countryCode, stateName, stateCode, currencyCode, taxRegionCode, active, updatedAtEpochMs
)

@Entity(tableName = "cached_business_users")
data class CachedBusinessUserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val businessName: String,
    val contactEmail: String,
    val tenantUid: String,
    val planId: String,
    val status: String,
    val passwordSalt: String,
    val passwordHash: String,
    val expiresAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "cached_subscription_plans")
data class CachedPlanEntity(
    @PrimaryKey val id: String,
    val tier: String,
    val name: String,
    val tagline: String,
    val monthlyPricePkr: Int,
    val monthlyPriceUsd: Int,
    val maxCompanies: Int,
    val maxStaffUsers: Int,
    val maxItems: Int,
    val maxMonthlyVouchers: Int,
    val maxWarehouses: Int,
    val maxPosRegisters: Int,
    val posEnabled: Boolean,
    val thermalPrintingEnabled: Boolean,
    val customWhatsappTemplates: Boolean,
    val csvImportExport: Boolean,
    val backupRestoreEnabled: Boolean,
    val auditTrailEnabled: Boolean,
    val multiBranchSync: Boolean,
    val updatedAtEpochMs: Long,
    val billingCycle: String = "MONTHLY",
    val durationDays: Int = 30,
    val currencyCode: String = "PKR",
    val priceAmount: Int = 0,
    val trialDays: Int = 0,
    val isSystemPlan: Boolean = true,
    val isActive: Boolean = true,
    val maxBranches: Int = -1,
    val crmEnabled: Boolean = true,
    val procurementEnabled: Boolean = true,
    val manufacturingEnabled: Boolean = false,
    val hrPayrollEnabled: Boolean = false,
    val projectsEnabled: Boolean = false,
    val advancedFinanceEnabled: Boolean = true,
    val biAnalyticsEnabled: Boolean = true,
    val automationEnabled: Boolean = false
) {
    fun toDomain() = PlanEntitlement(
        id = id,
        tier = SubscriptionPlanTier.fromRaw(tier),
        name = name,
        tagline = tagline,
        monthlyPricePkr = monthlyPricePkr,
        monthlyPriceUsd = monthlyPriceUsd,
        maxCompanies = maxCompanies,
        maxStaffUsers = maxStaffUsers,
        maxItems = maxItems,
        maxMonthlyVouchers = maxMonthlyVouchers,
        maxWarehouses = maxWarehouses,
        maxPosRegisters = maxPosRegisters,
        posEnabled = posEnabled,
        thermalPrintingEnabled = thermalPrintingEnabled,
        customWhatsappTemplates = customWhatsappTemplates,
        csvImportExport = csvImportExport,
        backupRestoreEnabled = backupRestoreEnabled,
        auditTrailEnabled = auditTrailEnabled,
        multiBranchSync = multiBranchSync,
        updatedAtEpochMs = updatedAtEpochMs,
        billingCycle = billingCycle,
        durationDays = durationDays,
        currencyCode = currencyCode,
        priceAmount = priceAmount,
        trialDays = trialDays,
        isSystemPlan = isSystemPlan,
        isActive = isActive,
        maxBranches = maxBranches,
        crmEnabled = crmEnabled,
        procurementEnabled = procurementEnabled,
        manufacturingEnabled = manufacturingEnabled,
        hrPayrollEnabled = hrPayrollEnabled,
        projectsEnabled = projectsEnabled,
        advancedFinanceEnabled = advancedFinanceEnabled,
        biAnalyticsEnabled = biAnalyticsEnabled,
        automationEnabled = automationEnabled
    )
}

fun PlanEntitlement.toEntity() = CachedPlanEntity(
    id = id,
    tier = tier.id,
    name = name,
    tagline = tagline,
    monthlyPricePkr = monthlyPricePkr,
    monthlyPriceUsd = monthlyPriceUsd,
    maxCompanies = maxCompanies,
    maxStaffUsers = maxStaffUsers,
    maxItems = maxItems,
    maxMonthlyVouchers = maxMonthlyVouchers,
    maxWarehouses = maxWarehouses,
    maxPosRegisters = maxPosRegisters,
    posEnabled = posEnabled,
    thermalPrintingEnabled = thermalPrintingEnabled,
    customWhatsappTemplates = customWhatsappTemplates,
    csvImportExport = csvImportExport,
    backupRestoreEnabled = backupRestoreEnabled,
    auditTrailEnabled = auditTrailEnabled,
    multiBranchSync = multiBranchSync,
    updatedAtEpochMs = updatedAtEpochMs,
    billingCycle = billingCycle,
    durationDays = durationDays,
    currencyCode = currencyCode,
    priceAmount = priceAmount,
    trialDays = trialDays,
    isSystemPlan = isSystemPlan,
    isActive = isActive,
    maxBranches = maxBranches,
    crmEnabled = crmEnabled,
    procurementEnabled = procurementEnabled,
    manufacturingEnabled = manufacturingEnabled,
    hrPayrollEnabled = hrPayrollEnabled,
    projectsEnabled = projectsEnabled,
    advancedFinanceEnabled = advancedFinanceEnabled,
    biAnalyticsEnabled = biAnalyticsEnabled,
    automationEnabled = automationEnabled
)

private val businessSupportJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }

@Entity(
    tableName = "support_tickets",
    indices = [Index(value = ["tenantUid"]), Index(value = ["lastActivityAtEpochMs"])]
)
data class SupportTicketEntity(
    @PrimaryKey val id: String,
    val ticketNumber: String,
    val tenantUid: String,
    val businessName: String,
    val username: String,
    val submitterName: String,
    val submitterEmail: String,
    val companyId: String,
    val companyName: String,
    val category: String,
    val priority: String,
    val status: String,
    val subject: String,
    val description: String,
    val assignedAdminUid: String,
    val assignedAdminEmail: String,
    val assignedAdminName: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val lastActivityAtEpochMs: Long,
    val latestMessagePreview: String,
    val latestMessageSenderRole: String,
    val unreadByBusinessCount: Int,
    val unreadByAdminCount: Int,
    val attachmentCount: Int,
    val attachmentsJson: String
) {
    fun toDomain(): SupportTicket {
        val parsedAttachments = runCatching {
            businessSupportJson.decodeFromString<List<SupportAttachment>>(attachmentsJson)
        }.getOrDefault(emptyList())
        return SupportTicket(
            id = id,
            ticketNumber = ticketNumber,
            tenantUid = tenantUid,
            businessName = businessName,
            username = username,
            submitterName = submitterName,
            submitterEmail = submitterEmail,
            companyId = companyId,
            companyName = companyName,
            category = TicketCategory.fromRaw(category),
            priority = TicketPriority.fromRaw(priority),
            status = TicketStatus.fromRaw(status),
            subject = subject,
            description = description,
            assignedAdminUid = assignedAdminUid,
            assignedAdminEmail = assignedAdminEmail,
            assignedAdminName = assignedAdminName,
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs,
            lastActivityAtEpochMs = lastActivityAtEpochMs,
            latestMessagePreview = latestMessagePreview,
            latestMessageSenderRole = latestMessageSenderRole,
            unreadByBusinessCount = unreadByBusinessCount,
            unreadByAdminCount = unreadByAdminCount,
            attachmentCount = attachmentCount,
            attachments = parsedAttachments
        )
    }
}

fun SupportTicket.toEntity() = SupportTicketEntity(
    id = id,
    ticketNumber = ticketNumber,
    tenantUid = tenantUid,
    businessName = businessName,
    username = username,
    submitterName = submitterName,
    submitterEmail = submitterEmail,
    companyId = companyId,
    companyName = companyName,
    category = category.name,
    priority = priority.name,
    status = status.name,
    subject = subject,
    description = description,
    assignedAdminUid = assignedAdminUid,
    assignedAdminEmail = assignedAdminEmail,
    assignedAdminName = assignedAdminName,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    lastActivityAtEpochMs = lastActivityAtEpochMs,
    latestMessagePreview = latestMessagePreview,
    latestMessageSenderRole = latestMessageSenderRole,
    unreadByBusinessCount = unreadByBusinessCount,
    unreadByAdminCount = unreadByAdminCount,
    attachmentCount = attachmentCount,
    attachmentsJson = businessSupportJson.encodeToString(attachments)
)

@Entity(
    tableName = "support_messages",
    foreignKeys = [
        ForeignKey(
            entity = SupportTicketEntity::class,
            parentColumns = ["id"],
            childColumns = ["ticketId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ticketId", "createdAtEpochMs"]), Index(value = ["tenantUid"])]
)
data class SupportMessageEntity(
    @PrimaryKey val id: String,
    val ticketId: String,
    val tenantUid: String,
    val senderUid: String,
    val senderName: String,
    val senderRole: String,
    val body: String,
    val attachmentsJson: String,
    val createdAtEpochMs: Long,
    val deliveryState: String,
    val readByBusinessAtEpochMs: Long,
    val readByAdminAtEpochMs: Long,
    val errorMessage: String
) {
    fun toDomain(): SupportMessage {
        val parsedAttachments = runCatching {
            businessSupportJson.decodeFromString<List<SupportAttachment>>(attachmentsJson)
        }.getOrDefault(emptyList())
        return SupportMessage(
            id = id,
            ticketId = ticketId,
            senderUid = senderUid,
            senderName = senderName,
            senderRole = SupportSenderRole.fromRaw(senderRole),
            body = body,
            attachments = parsedAttachments,
            createdAtEpochMs = createdAtEpochMs,
            deliveryState = MessageDeliveryState.fromRaw(deliveryState),
            readByBusinessAtEpochMs = readByBusinessAtEpochMs,
            readByAdminAtEpochMs = readByAdminAtEpochMs,
            errorMessage = errorMessage
        )
    }
}

fun SupportMessage.toEntity(tenantUid: String) = SupportMessageEntity(
    id = id,
    ticketId = ticketId,
    tenantUid = tenantUid,
    senderUid = senderUid,
    senderName = senderName,
    senderRole = senderRole.name,
    body = body,
    attachmentsJson = businessSupportJson.encodeToString(attachments),
    createdAtEpochMs = createdAtEpochMs,
    deliveryState = deliveryState.name,
    readByBusinessAtEpochMs = readByBusinessAtEpochMs,
    readByAdminAtEpochMs = readByAdminAtEpochMs,
    errorMessage = errorMessage
)

@Entity(
    tableName = "support_history",
    foreignKeys = [
        ForeignKey(
            entity = SupportTicketEntity::class,
            parentColumns = ["id"],
            childColumns = ["ticketId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ticketId", "createdAtEpochMs"]), Index(value = ["tenantUid"])]
)
data class SupportHistoryEntity(
    @PrimaryKey val id: String,
    val ticketId: String,
    val tenantUid: String,
    val actorUid: String,
    val actorName: String,
    val actorRole: String,
    val eventType: String,
    val fromValue: String,
    val toValue: String,
    val summary: String,
    val createdAtEpochMs: Long
) {
    fun toDomain() = SupportTicketHistory(
        id = id,
        ticketId = ticketId,
        actorUid = actorUid,
        actorName = actorName,
        actorRole = actorRole,
        eventType = eventType,
        fromValue = fromValue,
        toValue = toValue,
        summary = summary,
        createdAtEpochMs = createdAtEpochMs
    )
}

fun SupportTicketHistory.toEntity(tenantUid: String) = SupportHistoryEntity(
    id = id,
    ticketId = ticketId,
    tenantUid = tenantUid,
    actorUid = actorUid,
    actorName = actorName,
    actorRole = actorRole,
    eventType = eventType,
    fromValue = fromValue,
    toValue = toValue,
    summary = summary,
    createdAtEpochMs = createdAtEpochMs
)

@Entity(
    tableName = "support_notifications",
    indices = [Index(value = ["recipientUid", "createdAtEpochMs"]), Index(value = ["ticketId"])]
)
data class SupportNotificationEntity(
    @PrimaryKey val id: String,
    val recipientUid: String,
    val ticketId: String,
    val ticketNumber: String,
    val subject: String,
    val eventType: String,
    val messagePreview: String,
    val ticketStatus: String,
    val createdAtEpochMs: Long,
    val isRead: Boolean,
    val readAtEpochMs: Long
) {
    fun toDomain() = SupportNotification(
        id = id,
        recipientUid = recipientUid,
        ticketId = ticketId,
        ticketNumber = ticketNumber,
        subject = subject,
        eventType = SupportNotificationType.fromRaw(eventType),
        messagePreview = messagePreview,
        ticketStatus = TicketStatus.fromRaw(ticketStatus),
        createdAtEpochMs = createdAtEpochMs,
        read = isRead,
        readAtEpochMs = readAtEpochMs
    )
}

fun SupportNotification.toEntity() = SupportNotificationEntity(
    id = id,
    recipientUid = recipientUid,
    ticketId = ticketId,
    ticketNumber = ticketNumber,
    subject = subject,
    eventType = eventType.name,
    messagePreview = messagePreview,
    ticketStatus = ticketStatus.name,
    createdAtEpochMs = createdAtEpochMs,
    isRead = read,
    readAtEpochMs = readAtEpochMs
)

@Entity(
    tableName = "erp_records",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "companyId", "recordKind"]), Index(value = ["companyId"])]
)
data class ErpRecordEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val companyId: String,
    val branchId: String,
    val recordKind: String,
    val title: String,
    val code: String,
    val status: String,
    val payloadJson: String,
    val updatedAtEpochMs: Long
) {
    fun toEnvelope() = com.nexbook.business.domain.erp.ErpRecordEnvelope(
        id = id,
        userId = userId,
        companyId = companyId,
        branchId = branchId,
        recordKind = recordKind,
        title = title,
        code = code,
        status = status,
        payloadJson = payloadJson,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

fun com.nexbook.business.domain.erp.ErpRecordEnvelope.toEntity() = ErpRecordEntity(
    id = id,
    userId = userId,
    companyId = companyId,
    branchId = branchId,
    recordKind = recordKind,
    title = title,
    code = code,
    status = status,
    payloadJson = payloadJson,
    updatedAtEpochMs = updatedAtEpochMs
)
