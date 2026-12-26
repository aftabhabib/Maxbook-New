package com.nexbook.business.domain.erp

import kotlinx.serialization.Serializable

object ErpRecordKind {
    const val COMPANY_CONFIG = "COMPANY_CONFIG"
    const val BRANCH = "BRANCH"
    const val COST_CENTER = "COST_CENTER"
    const val BUDGET = "BUDGET"
    const val FIXED_ASSET = "FIXED_ASSET"
    const val RECURRING_RULE = "RECURRING_RULE"
    const val LOAN = "LOAN"
    const val EXCHANGE_RATE = "EXCHANGE_RATE"
    const val CRM_LEAD = "CRM_LEAD"
    const val PURCHASE_REQUISITION = "PURCHASE_REQUISITION"
    const val RFQ_QUOTE = "RFQ_QUOTE"
    const val BOM = "BOM"
    const val PRODUCTION_ORDER = "PRODUCTION_ORDER"
    const val PROJECT = "PROJECT"
    const val TIMESHEET = "TIMESHEET"
    const val EMPLOYEE = "EMPLOYEE"
    const val LEAVE_REQUEST = "LEAVE_REQUEST"
    const val PAYROLL_RUN = "PAYROLL_RUN"
    const val WORKFLOW_RULE = "WORKFLOW_RULE"
    const val APPROVAL_REQUEST = "APPROVAL_REQUEST"
}

/**
 * Sync envelope mirroring MasterRecordPayload for Firestore `/users/{userId}/erpRecords/{recordId}`.
 */
@Serializable
data class ErpRecordEnvelope(
    val id: String,
    val userId: String,
    val companyId: String,
    val branchId: String = "",
    val recordKind: String,
    val title: String,
    val code: String = "",
    val status: String = "ACTIVE",
    val payloadJson: String,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class CompanyErpConfig(
    val companyId: String,
    val industryProfile: IndustryProfileId = IndustryProfileId.GENERAL_TRADING,
    val enabledModules: Set<String> = ErpModuleId.defaultEnabledSet.map { it.name }.toSet(),
    val lockedThroughDateIso: String = "", // "" = unlocked
    val accountingBasis: String = "ACCRUAL", // ACCRUAL | CASH
    val activeBranchId: String = "",
    val notes: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun enabledModuleIds(): Set<ErpModuleId> =
        enabledModules.mapNotNull { ErpModuleId.fromRaw(it) }.toSet() +
            setOf(ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE)
}

@Serializable
data class BranchRecord(
    val id: String,
    val name: String,
    val code: String,
    val city: String = "",
    val address: String = "",
    val managerName: String = "",
    val defaultWarehouseId: String = "",
    val isHeadquarters: Boolean = false,
    val active: Boolean = true
)

@Serializable
data class CostCenterRecord(
    val id: String,
    val name: String,
    val code: String,
    val branchId: String = "",
    val department: String = "",
    val managerName: String = "",
    val active: Boolean = true
)

@Serializable
data class BudgetRecord(
    val id: String,
    val name: String,
    val accountId: String,
    val accountName: String,
    val costCenterId: String = "",
    val periodLabel: String, // e.g. "2026-12" or "FY2026"
    val startDateIso: String,
    val endDateIso: String,
    val budgetAmount: String,
    val currencyCode: String = "PKR",
    val status: String = "ACTIVE"
)

@Serializable
enum class DepreciationMethod(val label: String) {
    STRAIGHT_LINE("Straight-Line"),
    DECLINING_BALANCE("Declining Balance")
}

@Serializable
data class FixedAssetRecord(
    val id: String,
    val assetCode: String,
    val name: String,
    val category: String = "Equipment",
    val branchId: String = "",
    val purchaseDateIso: String,
    val purchaseCost: String,
    val salvageValue: String = "0.00",
    val usefulLifeMonths: Int = 60,
    val method: DepreciationMethod = DepreciationMethod.STRAIGHT_LINE,
    val annualDecliningRatePercent: String = "20.00",
    val currencyCode: String = "PKR",
    val status: String = "IN_SERVICE"
)

@Serializable
data class RecurringRuleRecord(
    val id: String,
    val title: String,
    val voucherType: String = "EXPENSE",
    val frequency: String = "MONTHLY", // WEEKLY | MONTHLY | QUARTERLY | YEARLY
    val amount: String,
    val currencyCode: String = "PKR",
    val nextRunDateIso: String,
    val partyOrAccountName: String = "",
    val status: String = "ACTIVE"
)

@Serializable
data class LoanRecord(
    val id: String,
    val lenderName: String,
    val principalAmount: String,
    val annualInterestRatePercent: String = "0.00",
    val remainingBalance: String,
    val installmentAmount: String = "0.00",
    val startDateIso: String,
    val maturityDateIso: String = "",
    val currencyCode: String = "PKR",
    val status: String = "ACTIVE"
)

@Serializable
data class ExchangeRateRecord(
    val id: String,
    val fromCurrency: String,
    val toCurrency: String,
    val rate: String, // 1 fromCurrency = rate toCurrency
    val effectiveDateIso: String,
    val sourceNote: String = "Manual Entry"
)

@Serializable
enum class CrmStage(val label: String, val defaultProbabilityPercent: Int) {
    LEAD("Lead", 15),
    QUALIFIED("Qualified", 35),
    PROPOSAL("Proposal", 60),
    NEGOTIATION("Negotiation", 80),
    WON("Won", 100),
    LOST("Lost", 0);

    companion object {
        fun fromRaw(raw: String?): CrmStage =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LEAD
    }
}

@Serializable
data class CrmLeadRecord(
    val id: String,
    val title: String,
    val contactName: String,
    val phone: String = "",
    val email: String = "",
    val estimatedValue: String = "0.00",
    val currencyCode: String = "PKR",
    val stage: CrmStage = CrmStage.LEAD,
    val probabilityPercent: Int = 15,
    val nextFollowUpDateIso: String = "",
    val notes: String = ""
)

@Serializable
data class PurchaseRequisitionRecord(
    val id: String,
    val reqNumber: String,
    val itemSummary: String,
    val quantity: String = "1",
    val estimatedUnitCost: String = "0.00",
    val estimatedTotal: String = "0.00",
    val currencyCode: String = "PKR",
    val requestedBy: String = "",
    val neededByDateIso: String = "",
    val department: String = "",
    val status: String = "DRAFT", // DRAFT | SUBMITTED | APPROVED | REJECTED
    val notes: String = ""
)

@Serializable
data class RfqQuoteRecord(
    val id: String,
    val rfqCode: String,
    val requisitionId: String = "",
    val supplierName: String,
    val itemSummary: String,
    val quotedPrice: String,
    val currencyCode: String = "PKR",
    val leadTimeDays: Int = 7,
    val paymentTerms: String = "Net 30",
    val selected: Boolean = false,
    val notes: String = ""
)

@Serializable
data class BomComponent(
    val itemId: String,
    val itemName: String,
    val qtyPerUnit: String,
    val unitCostEstimate: String = "0.00"
)

@Serializable
data class BomRecord(
    val id: String,
    val code: String,
    val finishedItemId: String = "",
    val finishedItemName: String,
    val outputQty: String = "1.000",
    val components: List<BomComponent> = emptyList(),
    val laborOverheadEstimate: String = "0.00",
    val notes: String = ""
)

@Serializable
data class ProductionOrderRecord(
    val id: String,
    val orderNumber: String,
    val bomId: String,
    val finishedItemName: String,
    val plannedQty: String,
    val completedQty: String = "0.000",
    val startDateIso: String,
    val dueDateIso: String = "",
    val status: String = "PLANNED", // PLANNED | IN_PROGRESS | COMPLETED | CANCELLED
    val notes: String = ""
)

@Serializable
data class ProjectRecord(
    val id: String,
    val code: String,
    val name: String,
    val clientName: String = "",
    val budgetAmount: String = "0.00",
    val billedAmount: String = "0.00",
    val costAmount: String = "0.00",
    val currencyCode: String = "PKR",
    val startDateIso: String,
    val dueDateIso: String = "",
    val status: String = "ACTIVE" // ACTIVE | ON_HOLD | COMPLETED
)

@Serializable
data class TimesheetRecord(
    val id: String,
    val projectId: String,
    val projectName: String,
    val workerName: String,
    val dateIso: String,
    val hours: String,
    val hourlyRate: String = "0.00",
    val billable: Boolean = true,
    val note: String = ""
)

@Serializable
data class EmployeeRecord(
    val id: String,
    val code: String,
    val fullName: String,
    val designation: String = "",
    val department: String = "",
    val phone: String = "",
    val baseSalaryMonthly: String = "0.00",
    val currencyCode: String = "PKR",
    val joinDateIso: String,
    val active: Boolean = true
)

@Serializable
data class LeaveRequestRecord(
    val id: String,
    val employeeId: String,
    val employeeName: String,
    val leaveType: String = "Annual",
    val startDateIso: String,
    val endDateIso: String,
    val days: Int = 1,
    val status: String = "PENDING", // PENDING | APPROVED | REJECTED
    val reason: String = ""
)

@Serializable
data class PayrollRunRecord(
    val id: String,
    val periodLabel: String, // e.g. "2026-12"
    val employeeCount: Int,
    val grossTotal: String,
    val deductionsTotal: String,
    val netTotal: String,
    val currencyCode: String = "PKR",
    val status: String = "DRAFT", // DRAFT | APPROVED | PAID
    val notes: String = "",
    val disclaimer: String = "Manual calculation worksheet — verify local tax/labor rules externally before disbursing."
)

@Serializable
data class WorkflowRuleRecord(
    val id: String,
    val name: String,
    val triggerEvent: String, // e.g. VOUCHER_OVER_THRESHOLD | PURCHASE_REQUISITION_SUBMITTED | LOW_STOCK_ALERT
    val conditionSummary: String,
    val actionSummary: String,
    val active: Boolean = true,
    val runCount: Int = 0,
    val lastRunSummary: String = ""
)

@Serializable
data class ApprovalRequestRecord(
    val id: String,
    val requestType: String, // REQUISITION | BUDGET | VOUCHER_REVIEW | LEAVE | PAYROLL
    val referenceId: String = "",
    val title: String,
    val requestedBy: String,
    val amountLabel: String = "",
    val status: String = "PENDING", // PENDING | APPROVED | REJECTED
    val reviewerNote: String = "",
    val createdDateIso: String
)
