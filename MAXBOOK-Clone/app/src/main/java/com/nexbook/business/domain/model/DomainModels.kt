package com.nexbook.business.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Company(
    val id: String,
    val userId: String,
    val name: String,
    val legalName: String = "",
    val businessType: String = "General Trading",
    val taxId: String = "",
    val registrationNo: String = "",
    val phoneE164: String = "",
    val email: String = "",
    val website: String = "",
    val address: String = "",
    val city: String = "",
    val country: String = "Pakistan",
    val currencyCode: String = "PKR",
    val timezone: String = "Asia/Karachi",
    val fyStartDate: String = "2026-07-01",
    val fyEndDate: String = "2027-06-30",
    val logoBase64: String = "",
    val archived: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class Account(
    val id: String,
    val userId: String,
    val companyId: String,
    val code: String,
    val name: String,
    val type: AccountType,
    val subType: AccountSubType = AccountSubType.GENERAL,
    val openingBalance: String = "0.00",
    val systemAccount: Boolean = false,
    val archived: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val accountGroup: AccountGroup = when (subType) {
        AccountSubType.CASH -> AccountGroup.CASH
        AccountSubType.BANK -> AccountGroup.BANK
        AccountSubType.RECEIVABLE -> AccountGroup.CUSTOMER_CONTROL
        AccountSubType.PAYABLE -> AccountGroup.SUPPLIER_CONTROL
        else -> when (type) {
            AccountType.ASSET -> AccountGroup.ASSETS
            AccountType.LIABILITY -> AccountGroup.LIABILITIES
            AccountType.EQUITY -> AccountGroup.CAPITAL_EQUITY
            AccountType.INCOME -> AccountGroup.INCOME
            AccountType.EXPENSE -> AccountGroup.EXPENSES
        }
    },
    val parentAccountId: String = ""
)

@Serializable
data class Party(
    val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val type: PartyType,
    val phoneE164: String = "",
    val email: String = "",
    val address: String = "",
    val city: String = "",
    val taxId: String = "",
    val creditLimit: String = "0.00",
    val paymentTermsDays: Int = 0,
    val openingBalance: String = "0.00",
    val openingBalanceReceivable: Boolean = true,
    val notes: String = "",
    val archived: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val groupId: String = "",
    val contactPerson: String = "",
    val whatsappE164: String = "",
    val shippingAddress: String = "",
    val state: String = "",
    val country: String = ""
)

@Serializable
data class Warehouse(
    val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val code: String = "WH-01",
    val address: String = "",
    val defaultWarehouse: Boolean = false,
    val archived: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class Item(
    val id: String,
    val userId: String,
    val companyId: String,
    val sku: String,
    val barcode: String = "",
    val name: String,
    val category: String = "General",
    val unit: String = "PCS",
    val salePrice: String = "0.00",
    val costPrice: String = "0.00",
    val taxRatePercent: String = "0.00",
    val reorderPoint: String = "5.000",
    val openingQty: String = "0.000",
    val valuationMethod: ValuationMethod = ValuationMethod.WEIGHTED_AVG,
    val trackBatch: Boolean = false,
    val defaultWarehouseId: String = "",
    val imageBase64: String = "",
    val archived: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val itemType: ItemType = ItemType.GOODS,
    val itemCode: String = "",
    val subcategory: String = "",
    val brandId: String = "",
    val brandName: String = "",
    val wholesalePrice: String = "0.00",
    val discountPercent: String = "0.00",
    val minStockLevel: String = "0.000",
    val maxStockLevel: String = "0.000",
    val serialNumbersJson: String = "[]",
    val imeiSupported: Boolean = false,
    val description: String = ""
)

@Serializable
data class PosPaymentSplit(
    val method: PosPaymentMethod,
    val amount: String,
    val accountId: String = "",
    val reference: String = ""
)

@Serializable
data class Voucher(
    val id: String,
    val userId: String,
    val companyId: String,
    val voucherNumber: String,
    val voucherType: VoucherType,
    val status: VoucherStatus = VoucherStatus.POSTED,
    val dateIso: String,
    val dueDateIso: String = "",
    val partyId: String = "",
    val accountId: String = "",
    val targetAccountId: String = "",
    val warehouseId: String = "",
    val targetWarehouseId: String = "",
    val subtotalAmount: String = "0.00",
    val discountAmount: String = "0.00",
    val taxAmount: String = "0.00",
    val totalAmount: String = "0.00",
    val notes: String = "",
    val referenceNo: String = "",
    val posTransaction: Boolean = false,
    val registerId: String = "",
    val shiftId: String = "",
    val cashierName: String = "",
    val paymentBreakdownJson: String = "[]",
    val paidAmount: String = "0.00",
    val changeAmount: String = "0.00",
    val invoiceDiscountAmount: String = "0.00",
    val returnSourceVoucherId: String = "",
    val reprintCount: Int = 0,
    val createdByUid: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val paymentModeId: String = "",
    val priceListId: String = ""
)

@Serializable
data class VoucherLine(
    val id: String,
    val userId: String,
    val companyId: String,
    val voucherId: String,
    val lineIndex: Int,
    val itemId: String = "",
    val accountId: String = "",
    val description: String = "",
    val quantity: String = "1.000",
    val unitPrice: String = "0.00",
    val discountAmount: String = "0.00",
    val taxRatePercent: String = "0.00",
    val taxAmount: String = "0.00",
    val lineTotal: String = "0.00",
    val debitAmount: String = "0.00",
    val creditAmount: String = "0.00",
    val batchCode: String = "",
    val expiryIso: String = ""
)

@Serializable
data class JournalEntry(
    val id: String,
    val userId: String,
    val companyId: String,
    val voucherId: String,
    val voucherNumber: String,
    val voucherType: VoucherType,
    val dateIso: String,
    val description: String = "",
    val reversed: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class JournalLine(
    val id: String,
    val userId: String,
    val companyId: String,
    val journalEntryId: String,
    val voucherId: String,
    val accountId: String,
    val partyId: String = "",
    val dateIso: String,
    val debitAmount: String = "0.00",
    val creditAmount: String = "0.00",
    val memo: String = ""
)

@Serializable
data class StockMovement(
    val id: String,
    val userId: String,
    val companyId: String,
    val voucherId: String,
    val voucherNumber: String,
    val itemId: String,
    val warehouseId: String,
    val dateIso: String,
    val movementType: StockMovementType,
    val quantityDelta: String = "0.000",
    val unitCost: String = "0.00",
    val totalValue: String = "0.00",
    val batchCode: String = "",
    val expiryIso: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class TeamMember(
    val id: String,
    val userId: String,
    val companyId: String,
    val displayName: String,
    val email: String,
    val role: UserRole,
    val active: Boolean = true,
    val invitedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class AuditEvent(
    val id: String,
    val userId: String,
    val companyId: String,
    val actorUid: String,
    val actorName: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class SyncOperation(
    val id: String,
    val userId: String,
    val companyId: String,
    val collectionName: String,
    val documentId: String,
    val operation: String,
    val payloadJson: String = "",
    val status: SyncStatus = SyncStatus.PENDING,
    val retryCount: Int = 0,
    val lastError: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class PosRegister(
    val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val code: String = "REG-01",
    val warehouseId: String = "",
    val cashAccountId: String = "",
    val bankAccountId: String = "",
    val receiptHeader: String = "",
    val receiptFooter: String = "Thank you for your business!",
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class PosShift(
    val id: String,
    val userId: String,
    val companyId: String,
    val registerId: String,
    val cashierUid: String,
    val cashierName: String,
    val status: PosShiftStatus = PosShiftStatus.OPEN,
    val openedAtEpochMs: Long = System.currentTimeMillis(),
    val closedAtEpochMs: Long = 0L,
    val openingFloat: String = "0.00",
    val cashSalesTotal: String = "0.00",
    val bankSalesTotal: String = "0.00",
    val cardSalesTotal: String = "0.00",
    val creditSalesTotal: String = "0.00",
    val cashRefundsTotal: String = "0.00",
    val cashInTotal: String = "0.00",
    val cashOutTotal: String = "0.00",
    val expectedCash: String = "0.00",
    val actualCashCounted: String = "0.00",
    val cashVariance: String = "0.00",
    val notes: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class RegisterCashMovement(
    val id: String,
    val userId: String,
    val companyId: String,
    val registerId: String,
    val shiftId: String,
    val movementType: RegisterCashMovementType,
    val amount: String = "0.00",
    val reason: String = "",
    val createdByName: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class SuspendedCartItem(
    val itemId: String,
    val itemName: String,
    val sku: String,
    val unit: String,
    val quantity: String,
    val unitPrice: String,
    val discountAmount: String = "0.00",
    val taxRatePercent: String = "0.00"
)

@Serializable
data class SuspendedCart(
    val id: String,
    val userId: String,
    val companyId: String,
    val registerId: String = "",
    val label: String = "Held Cart",
    val partyId: String = "",
    val itemsJson: String = "[]",
    val invoiceDiscount: String = "0.00",
    val notes: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class WhatsAppReportTemplate(
    val id: String,
    val userId: String,
    val companyId: String,
    val reportType: ReportType,
    val title: String,
    val templateBody: String,
    val custom: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class DateRangeFilter(
    val label: String = "All Time",
    val startDateIso: String = "2000-01-01",
    val endDateIso: String = "2099-12-31"
)

data class DashboardMetrics(
    val totalSales: java.math.BigDecimal = Money.ZERO,
    val totalPurchases: java.math.BigDecimal = Money.ZERO,
    val netProfit: java.math.BigDecimal = Money.ZERO,
    val cashAndBankBalance: java.math.BigDecimal = Money.ZERO,
    val receivablesTotal: java.math.BigDecimal = Money.ZERO,
    val payablesTotal: java.math.BigDecimal = Money.ZERO,
    val stockValue: java.math.BigDecimal = Money.ZERO,
    val totalIncome: java.math.BigDecimal = Money.ZERO,
    val totalExpenses: java.math.BigDecimal = Money.ZERO,
    val lowStockCount: Int = 0,
    val draftVoucherCount: Int = 0,
    val todayDateIso: String = "",
    val todaySales: java.math.BigDecimal = Money.ZERO,
    val todaySalesCount: Int = 0,
    val todayPurchases: java.math.BigDecimal = Money.ZERO,
    val todayPurchasesCount: Int = 0
)

data class ReportTable(
    val headers: List<String>,
    val rows: List<List<String>>,
    val footerSummary: String = ""
)

data class ReportResult(
    val reportType: ReportType,
    val title: String,
    val subtitle: String,
    val currency: String,
    val table: ReportTable,
    val kpis: Map<String, String> = emptyMap()
)

data class SyncBannerState(
    val status: SyncStatus = SyncStatus.SYNCED,
    val pendingCount: Int = 0,
    val lastSyncedEpochMs: Long = 0L,
    val lastError: String = "",
    val isOnline: Boolean = true
)

// --- Business Hub Configuration & Master Data Models ---

@Serializable
data class PartyGroup(
    val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val description: String = "",
    val defaultDiscountPercent: String = "0.00",
    val defaultCreditLimit: String = "0.00",
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class ItemCategory(
    val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val parentCategoryId: String = "",
    val parentCategoryName: String = "",
    val description: String = "",
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class UnitOfMeasure(
    val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val symbol: String,
    val baseUnitId: String = "",
    val conversionFactor: String = "1.000",
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class Brand(
    val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val manufacturer: String = "",
    val description: String = "",
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class TaxRate(
    val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val code: String = "TAX",
    val ratePercent: String = "0.00",
    val taxType: String = "GST / Sales Tax",
    val inclusive: Boolean = false,
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class PriceList(
    val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val code: String = "RETAIL",
    val currencyCode: String = "PKR",
    val adjustmentType: PriceListAdjustmentType = PriceListAdjustmentType.PERCENTAGE,
    val percentageAdjustment: String = "0.00",
    val itemOverridesJson: String = "{}",
    val description: String = "",
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class PaymentMode(
    val id: String,
    val userId: String,
    val companyId: String,
    val name: String,
    val modeType: PosPaymentMethod = PosPaymentMethod.CASH,
    val linkedAccountId: String = "",
    val instructions: String = "",
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class VoucherSeries(
    val id: String,
    val userId: String,
    val companyId: String,
    val voucherType: VoucherType,
    val name: String,
    val prefix: String,
    val nextNumber: Int = 1,
    val paddingLength: Int = 4,
    val suffix: String = "",
    val resetPolicy: VoucherResetPolicy = VoucherResetPolicy.YEARLY,
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class RegionalLocation(
    val id: String,
    val userId: String,
    val companyId: String,
    val countryName: String,
    val countryCode: String = "PK",
    val stateName: String = "",
    val stateCode: String = "",
    val currencyCode: String = "PKR",
    val taxRegionCode: String = "",
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class MasterRecordPayload(
    val id: String,
    val userId: String,
    val companyId: String,
    val masterKind: String,
    val name: String,
    val code: String = "",
    val active: Boolean = true,
    val payloadJson: String,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

object MasterKind {
    const val PARTY_GROUP = "PARTY_GROUP"
    const val ITEM_CATEGORY = "ITEM_CATEGORY"
    const val UNIT = "UNIT"
    const val BRAND = "BRAND"
    const val TAX_RATE = "TAX_RATE"
    const val PRICE_LIST = "PRICE_LIST"
    const val PAYMENT_MODE = "PAYMENT_MODE"
    const val VOUCHER_SERIES = "VOUCHER_SERIES"
    const val REGIONAL_LOCATION = "REGIONAL_LOCATION"
}

object BusinessMasterDefaults {
    fun defaultPartyGroups(uid: String, companyId: String): List<PartyGroup> = listOf(
        PartyGroup("${companyId}_pg_retail", uid, companyId, "Retail Customers", "Walk-in & consumer retail buyers", "0.00", "25000.00"),
        PartyGroup("${companyId}_pg_wholesale", uid, companyId, "Wholesale Distributors", "Volume trade & B2B buyers", "5.00", "250000.00"),
        PartyGroup("${companyId}_pg_suppliers", uid, companyId, "Preferred Suppliers", "Core inventory & service vendors", "0.00", "0.00")
    )

    fun defaultCategories(uid: String, companyId: String): List<ItemCategory> = listOf(
        ItemCategory("${companyId}_cat_general", uid, companyId, "General", "", "", "General goods & merchandise"),
        ItemCategory("${companyId}_cat_electronics", uid, companyId, "Electronics", "", "", "Devices, accessories & hardware"),
        ItemCategory("${companyId}_cat_groceries", uid, companyId, "Groceries & FMCG", "", "", "Consumer packaged goods"),
        ItemCategory("${companyId}_cat_services", uid, companyId, "Services", "", "", "Consulting, labor & maintenance")
    )

    fun defaultUnits(uid: String, companyId: String): List<UnitOfMeasure> = listOf(
        UnitOfMeasure("${companyId}_uom_pcs", uid, companyId, "Pieces", "PCS", "", "1.000"),
        UnitOfMeasure("${companyId}_uom_kg", uid, companyId, "Kilogram", "KG", "", "1.000"),
        UnitOfMeasure("${companyId}_uom_box", uid, companyId, "Box", "BOX", "${companyId}_uom_pcs", "12.000"),
        UnitOfMeasure("${companyId}_uom_ltr", uid, companyId, "Liter", "LTR", "", "1.000"),
        UnitOfMeasure("${companyId}_uom_hr", uid, companyId, "Service Hour", "HR", "", "1.000")
    )

    fun defaultBrands(uid: String, companyId: String): List<Brand> = listOf(
        Brand("${companyId}_brd_generic", uid, companyId, "Standard House Brand", "In-House", "Default store/house label")
    )

    fun defaultTaxRates(uid: String, companyId: String): List<TaxRate> = listOf(
        TaxRate("${companyId}_tax_zero", uid, companyId, "Exempt / Zero Tax", "EXEMPT", "0.00", "Exempt", false),
        TaxRate("${companyId}_tax_std", uid, companyId, "Standard GST 18%", "GST18", "18.00", "GST / Sales Tax", false),
        TaxRate("${companyId}_tax_red", uid, companyId, "Reduced Rate 5%", "GST5", "5.00", "GST / Sales Tax", false)
    )

    fun defaultPriceLists(uid: String, companyId: String, currencyCode: String): List<PriceList> = listOf(
        PriceList("${companyId}_pl_retail", uid, companyId, "Standard Retail", "RETAIL", currencyCode, PriceListAdjustmentType.PERCENTAGE, "0.00", "{}", "Default customer selling prices"),
        PriceList("${companyId}_pl_wholesale", uid, companyId, "Wholesale Tier (-10%)", "WHOLESALE", currencyCode, PriceListAdjustmentType.PERCENTAGE, "-10.00", "{}", "10% discount or item wholesale rate")
    )

    fun defaultPaymentModes(
        uid: String,
        companyId: String,
        cashAccId: String,
        bankAccId: String
    ): List<PaymentMode> = listOf(
        PaymentMode("${companyId}_pm_cash", uid, companyId, "Cash Drawer", PosPaymentMethod.CASH, cashAccId, "Physical cash register tender"),
        PaymentMode("${companyId}_pm_bank", uid, companyId, "Bank Transfer / IBFT", PosPaymentMethod.BANK, bankAccId, "Direct wire or mobile bank transfer"),
        PaymentMode("${companyId}_pm_card", uid, companyId, "Card / POS Machine", PosPaymentMethod.CARD, bankAccId, "Debit/Credit swipe or tap")
    )

    fun defaultVoucherSeries(uid: String, companyId: String): List<VoucherSeries> =
        VoucherType.entries.map { vt ->
            VoucherSeries(
                id = "${companyId}_vs_${vt.name.lowercase()}",
                userId = uid,
                companyId = companyId,
                voucherType = vt,
                name = "${vt.label} Series",
                prefix = "${vt.prefix}-",
                nextNumber = 1,
                paddingLength = 4,
                suffix = "",
                resetPolicy = VoucherResetPolicy.YEARLY,
                active = true
            )
        }

    fun defaultRegions(uid: String, companyId: String, companyCountry: String, currencyCode: String): List<RegionalLocation> = listOf(
        RegionalLocation("${companyId}_reg_pk_pb", uid, companyId, "Pakistan", "PK", "Punjab", "PB", "PKR", "PRA"),
        RegionalLocation("${companyId}_reg_pk_sd", uid, companyId, "Pakistan", "PK", "Sindh", "SD", "PKR", "SRB"),
        RegionalLocation("${companyId}_reg_ae_dx", uid, companyId, "United Arab Emirates", "AE", "Dubai", "DXB", "AED", "FTA"),
        RegionalLocation("${companyId}_reg_us_ny", uid, companyId, "United States", "US", "New York", "NY", "USD", "US-NY")
    ).let { base ->
        if (companyCountry.isNotBlank() && base.none { it.countryName.equals(companyCountry, ignoreCase = true) }) {
            listOf(
                RegionalLocation(
                    id = "${companyId}_reg_home",
                    userId = uid,
                    companyId = companyId,
                    countryName = companyCountry,
                    countryCode = companyCountry.take(2).uppercase(),
                    stateName = "Main Region",
                    stateCode = "MAIN",
                    currencyCode = currencyCode,
                    taxRegionCode = ""
                )
            ) + base
        } else base
    }
}

