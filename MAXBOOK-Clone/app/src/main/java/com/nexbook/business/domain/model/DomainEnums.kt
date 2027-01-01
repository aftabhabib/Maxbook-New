package com.nexbook.business.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

@Serializable
enum class UserRole(val label: String, val summary: String) {
    OWNER("Owner", "Full control over books, team, POS, and backups"),
    ADMIN("Admin", "Operations, team, registers, and accounting control"),
    ACCOUNTANT("Accountant", "Double-entry ledgers, vouchers, reports, and templates"),
    SALES("Sales / Cashier", "Invoices, quotations, party CRM, and POS checkout"),
    INVENTORY("Inventory Manager", "Items, warehouses, stock transfers, and adjustments"),
    VIEWER("Viewer", "Read-only financial & stock reports and PDF exports")
}

enum class Permission(val label: String) {
    VIEW_REPORTS("View Reports"),
    CREATE_VOUCHER("Create Vouchers"),
    EDIT_VOUCHER("Edit Vouchers"),
    REVERSE_VOUCHER("Reverse Vouchers"),
    DELETE_VOUCHER("Delete Vouchers"),
    MANAGE_PARTIES("Manage Parties"),
    MANAGE_INVENTORY("Manage Inventory"),
    MANAGE_ACCOUNTS("Manage Accounts"),
    EXPORT_DOCUMENTS("Export PDF & CSV"),
    BACKUP_RESTORE("Backup & Restore"),
    MANAGE_COMPANY("Manage Company"),
    MANAGE_USERS("Manage Team & Roles"),
    USE_POS("Use POS Terminal"),
    POS_DISCOUNT("Apply POS Discounts"),
    POS_PRICE_OVERRIDE("Override POS Prices"),
    POS_PARTIAL_PAYMENT("POS Partial / Credit Payment"),
    POS_REFUND("Process POS Refunds"),
    MANAGE_REGISTERS("Manage POS Registers & Shifts"),
    MANAGE_WHATSAPP_TEMPLATES("Manage WhatsApp Templates")
}

object RolePermissions {
    private val map: Map<UserRole, Set<Permission>> = mapOf(
        UserRole.OWNER to Permission.entries.toSet(),
        UserRole.ADMIN to Permission.entries.filter { it != Permission.MANAGE_COMPANY }.toSet(),
        UserRole.ACCOUNTANT to setOf(
            Permission.VIEW_REPORTS,
            Permission.CREATE_VOUCHER,
            Permission.EDIT_VOUCHER,
            Permission.REVERSE_VOUCHER,
            Permission.DELETE_VOUCHER,
            Permission.MANAGE_PARTIES,
            Permission.MANAGE_ACCOUNTS,
            Permission.EXPORT_DOCUMENTS,
            Permission.USE_POS,
            Permission.POS_PARTIAL_PAYMENT,
            Permission.POS_REFUND,
            Permission.MANAGE_WHATSAPP_TEMPLATES
        ),
        UserRole.SALES to setOf(
            Permission.VIEW_REPORTS,
            Permission.CREATE_VOUCHER,
            Permission.EDIT_VOUCHER,
            Permission.MANAGE_PARTIES,
            Permission.EXPORT_DOCUMENTS,
            Permission.USE_POS,
            Permission.POS_DISCOUNT,
            Permission.POS_PARTIAL_PAYMENT,
            Permission.POS_REFUND
        ),
        UserRole.INVENTORY to setOf(
            Permission.VIEW_REPORTS,
            Permission.CREATE_VOUCHER,
            Permission.MANAGE_INVENTORY,
            Permission.EXPORT_DOCUMENTS
        ),
        UserRole.VIEWER to setOf(
            Permission.VIEW_REPORTS,
            Permission.EXPORT_DOCUMENTS
        )
    )

    fun permissionsFor(role: UserRole): Set<Permission> = map[role].orEmpty()

    fun hasPermission(role: UserRole, permission: Permission): Boolean =
        permissionsFor(role).contains(permission)

    fun requirePermission(role: UserRole, permission: Permission) {
        if (!hasPermission(role, permission)) {
            throw SecurityException("Role ${role.label} does not have permission: ${permission.label}")
        }
    }
}

@Serializable
enum class AccountType(val label: String, val normalDebit: Boolean) {
    ASSET("Asset", true),
    LIABILITY("Liability", false),
    EQUITY("Equity", false),
    INCOME("Income", false),
    EXPENSE("Expense", true)
}

@Serializable
enum class AccountSubType(val label: String) {
    CASH("Cash"),
    BANK("Bank"),
    RECEIVABLE("Accounts Receivable"),
    PAYABLE("Accounts Payable"),
    INVENTORY("Inventory"),
    TAX("Tax"),
    SALES("Sales Revenue"),
    PURCHASE("Purchases / COGS"),
    GENERAL("General")
}

@Serializable
enum class PartyType(val label: String) {
    CUSTOMER("Customer"),
    SUPPLIER("Supplier"),
    BOTH("Customer & Supplier")
}

@Serializable
enum class ValuationMethod(val label: String) {
    WEIGHTED_AVG("Weighted Average"),
    FIFO("FIFO")
}

@Serializable
enum class VoucherCategory(val label: String) {
    SALES("Sales"),
    PURCHASES("Purchases"),
    CASH_AND_BANK("Cash & Bank"),
    JOURNAL("Journal & Adj"),
    INVENTORY("Inventory")
}

@Serializable
enum class VoucherType(
    val label: String,
    val prefix: String,
    val category: VoucherCategory,
    val postsToLedger: Boolean = true
) {
    SALES_INVOICE("Sales Invoice", "SINV", VoucherCategory.SALES, true),
    SALES_RETURN("Sales Return", "SRTN", VoucherCategory.SALES, true),
    QUOTATION("Quotation", "QUOT", VoucherCategory.SALES, false),
    PURCHASE_INVOICE("Purchase Invoice", "PINV", VoucherCategory.PURCHASES, true),
    PURCHASE_RETURN("Purchase Return", "PRTN", VoucherCategory.PURCHASES, true),
    RECEIPT("Receipt", "RCPT", VoucherCategory.CASH_AND_BANK, true),
    PAYMENT("Payment", "PYMT", VoucherCategory.CASH_AND_BANK, true),
    CASH_TRANSFER("Cash Transfer", "CTRF", VoucherCategory.CASH_AND_BANK, true),
    BANK_TRANSFER("Bank Transfer", "BTRF", VoucherCategory.CASH_AND_BANK, true),
    JOURNAL("Journal Voucher", "JRNL", VoucherCategory.JOURNAL, true),
    STOCK_ADJUSTMENT("Stock Adjustment", "STKA", VoucherCategory.INVENTORY, true),
    STOCK_TRANSFER("Stock Transfer", "STKT", VoucherCategory.INVENTORY, true)
}

@Serializable
enum class VoucherStatus(val label: String) {
    DRAFT("Draft"),
    POSTED("Posted"),
    CANCELLED("Cancelled"),
    REVERSED("Reversed")
}

@Serializable
enum class PosPaymentMethod(val label: String) {
    CASH("Cash"),
    BANK("Bank"),
    CARD("Card / POS"),
    CREDIT("Customer Credit")
}

@Serializable
enum class PosShiftStatus(val label: String) {
    OPEN("Open"),
    CLOSED("Closed")
}

@Serializable
enum class RegisterCashMovementType(val label: String) {
    CASH_IN("Cash In"),
    CASH_OUT("Cash Out")
}

@Serializable
enum class ReceiptPrintFormat(val label: String, val widthPt: Int) {
    A4_INVOICE("A4 Invoice", 595),
    THERMAL_80MM("80mm Thermal", 227),
    THERMAL_58MM("58mm Thermal", 164)
}

@Serializable
enum class ReportCategory(val label: String) {
    FINANCIAL("Financial"),
    PARTY("Parties"),
    SALES_AND_PURCHASE("Sales & Purchase"),
    INVENTORY("Inventory")
}

@Serializable
enum class ReportType(
    val title: String,
    val subtitle: String,
    val category: ReportCategory
) {
    TRIAL_BALANCE("Trial Balance", "Debit & credit balances across all accounts", ReportCategory.FINANCIAL),
    PROFIT_AND_LOSS("Profit & Loss", "Income, COGS, expenses, and net profit", ReportCategory.FINANCIAL),
    BALANCE_SHEET("Balance Sheet", "Assets, liabilities, and equity snapshot", ReportCategory.FINANCIAL),
    CASH_FLOW("Cash Flow Summary", "Operating, cash & bank inflows and outflows", ReportCategory.FINANCIAL),
    GENERAL_LEDGER("General Ledger", "Detailed account-by-account postings", ReportCategory.FINANCIAL),
    DAY_BOOK("Day Book", "Chronological register of posted vouchers", ReportCategory.FINANCIAL),
    CASH_BOOK("Cash Book", "Cash account receipts, payments & running balance", ReportCategory.FINANCIAL),
    BANK_BOOK("Bank Book", "Bank account deposits, withdrawals & balance", ReportCategory.FINANCIAL),
    CUSTOMER_LEDGER("Customer Ledger", "Customer billing, receipts, returns & balance", ReportCategory.PARTY),
    SUPPLIER_LEDGER("Supplier Ledger", "Supplier bills, payments, returns & balance", ReportCategory.PARTY),
    RECEIVABLES("Receivables Summary", "Outstanding customer balances due", ReportCategory.PARTY),
    PAYABLES("Payables Summary", "Outstanding supplier balances owed", ReportCategory.PARTY),
    SALES_REGISTER("Sales Register", "Invoices, returns, tax, and net sales", ReportCategory.SALES_AND_PURCHASE),
    PURCHASE_REGISTER("Purchase Register", "Bills, returns, tax, and net purchases", ReportCategory.SALES_AND_PURCHASE),
    ITEM_SALES("Item-Wise Sales", "Units sold, revenue, and margin by item", ReportCategory.SALES_AND_PURCHASE),
    ITEM_PURCHASES("Item-Wise Purchases", "Units purchased and spend by item", ReportCategory.SALES_AND_PURCHASE),
    STOCK_SUMMARY("Stock Summary", "On-hand quantity, cost, and value per item", ReportCategory.INVENTORY),
    WAREHOUSE_STOCK("Warehouse Stock", "Stock breakdown across warehouses", ReportCategory.INVENTORY),
    STOCK_LEDGER("Stock Ledger", "Item movement history (IN / OUT / Transfer)", ReportCategory.INVENTORY),
    LOW_STOCK("Low Stock Report", "Items at or below reorder threshold", ReportCategory.INVENTORY),
    INVENTORY_VALUATION("Inventory Valuation", "Asset valuation by item & method", ReportCategory.INVENTORY)
}

@Serializable
enum class SyncStatus(val label: String) {
    PENDING("Pending Sync"),
    SYNCING("Syncing"),
    SYNCED("Synced"),
    OFFLINE("Offline"),
    ERROR("Sync Retry Needed")
}

@Serializable
enum class StockMovementType(val label: String) {
    IN("Stock In"),
    OUT("Stock Out"),
    ADJUSTMENT("Adjustment"),
    TRANSFER("Transfer")
}

enum class PdfOrientation {
    AUTO,
    PORTRAIT,
    LANDSCAPE
}

@Serializable
enum class ItemType(val label: String) {
    GOODS("Goods"),
    SERVICE("Service")
}

@Serializable
enum class HubMainTab(val label: String) {
    PARTIES("Parties"),
    ITEMS("Items"),
    ACCOUNTS("Accounts"),
    MASTERS("Masters / Setup")
}

@Serializable
enum class MasterCategoryGroup(val label: String) {
    PARTY_MANAGEMENT("Party Management"),
    INVENTORY_MANAGEMENT("Inventory Management"),
    PRICING_AND_TAX("Pricing & Tax"),
    WAREHOUSE_MANAGEMENT("Warehouse Management"),
    FINANCIAL_CONFIGURATION("Financial Configuration"),
    REGIONAL_CONFIGURATION("Regional Configuration")
}

@Serializable
enum class MasterSection(
    val title: String,
    val singularTitle: String,
    val group: MasterCategoryGroup,
    val subtitle: String
) {
    PARTY_GROUPS("Party Groups", "Party Group", MasterCategoryGroup.PARTY_MANAGEMENT, "Customer & supplier tiers and credit rules"),
    ITEM_CATEGORIES("Item Categories", "Category", MasterCategoryGroup.INVENTORY_MANAGEMENT, "Product categories & subcategories"),
    UNITS("Units of Measurement", "Unit", MasterCategoryGroup.INVENTORY_MANAGEMENT, "PCS, KG, BOX & unit conversions"),
    BRANDS("Brands", "Brand", MasterCategoryGroup.INVENTORY_MANAGEMENT, "Manufacturers & product lines"),
    TAX_RATES("Tax Rates", "Tax Rate", MasterCategoryGroup.PRICING_AND_TAX, "GST, VAT & sales tax percentages"),
    PRICE_LISTS("Price Lists", "Price List", MasterCategoryGroup.PRICING_AND_TAX, "Wholesale, retail & seasonal pricing"),
    WAREHOUSES("Warehouses / Godowns", "Warehouse", MasterCategoryGroup.WAREHOUSE_MANAGEMENT, "Storage locations & stock hubs"),
    PAYMENT_MODES("Payment Modes", "Payment Mode", MasterCategoryGroup.FINANCIAL_CONFIGURATION, "Cash, bank, card & digital tenders"),
    VOUCHER_SERIES("Voucher Series", "Voucher Series", MasterCategoryGroup.FINANCIAL_CONFIGURATION, "Auto-numbering prefixes & sequences"),
    REGIONAL_LOCATIONS("States & Countries", "State / Country", MasterCategoryGroup.REGIONAL_CONFIGURATION, "Countries, states & tax regions")
}

@Serializable
enum class AccountGroup(val label: String) {
    ASSETS("Assets"),
    LIABILITIES("Liabilities"),
    CAPITAL_EQUITY("Capital & Equity"),
    INCOME("Income"),
    EXPENSES("Expenses"),
    CASH("Cash Accounts"),
    BANK("Bank Accounts"),
    CUSTOMER_CONTROL("Customer Control"),
    SUPPLIER_CONTROL("Supplier Control")
}

@Serializable
enum class VoucherResetPolicy(val label: String) {
    NEVER("Continuous"),
    YEARLY("Fiscal Year"),
    MONTHLY("Monthly")
}

@Serializable
enum class PriceListAdjustmentType(val label: String) {
    PERCENTAGE("Percentage Discount / Markup"),
    FIXED_OVERRIDE("Custom Item Rates")
}

inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
}
