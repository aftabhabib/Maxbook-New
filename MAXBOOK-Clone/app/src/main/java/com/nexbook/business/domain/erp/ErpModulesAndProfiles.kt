package com.nexbook.business.domain.erp

import com.nexbook.business.domain.model.Permission
import com.nexbook.business.domain.model.PlanEntitlement
import com.nexbook.business.domain.model.RolePermissions
import com.nexbook.business.domain.model.UserRole
import kotlinx.serialization.Serializable

@Serializable
enum class ErpModuleId(
    val title: String,
    val shortTitle: String,
    val description: String,
    val isCore: Boolean,
    val requiredPlanKey: String?,
    val requiredPermission: Permission?,
    val dependencies: Set<ErpModuleId> = emptySet()
) {
    CORE_ACCOUNTING(
        title = "Core Accounting",
        shortTitle = "Accounting",
        description = "Double-entry ledger, vouchers, trial balance & financial statements",
        isCore = true,
        requiredPlanKey = null,
        requiredPermission = Permission.VIEW_REPORTS
    ),
    INVENTORY_WAREHOUSE(
        title = "Inventory & Warehouses",
        shortTitle = "Inventory",
        description = "Multi-warehouse stock tracking, valuation & reorder alerts",
        isCore = true,
        requiredPlanKey = null,
        requiredPermission = Permission.MANAGE_INVENTORY
    ),
    POS_RETAIL(
        title = "POS & Retail Counter",
        shortTitle = "POS",
        description = "Fast checkout, barcode scan, shift z-report & thermal receipts",
        isCore = false,
        requiredPlanKey = "posEnabled",
        requiredPermission = Permission.USE_POS,
        dependencies = setOf(CORE_ACCOUNTING, INVENTORY_WAREHOUSE)
    ),
    ADVANCED_FINANCE(
        title = "Advanced Finance",
        shortTitle = "Finance+",
        description = "Branches, cost centers, budgets, fixed assets, loans & period locks",
        isCore = false,
        requiredPlanKey = "advancedFinanceEnabled",
        requiredPermission = Permission.VIEW_REPORTS,
        dependencies = setOf(CORE_ACCOUNTING)
    ),
    MULTI_CURRENCY(
        title = "Multi-Currency & FX",
        shortTitle = "FX Rates",
        description = "Exchange rate registry & explicit currency conversion helpers",
        isCore = false,
        requiredPlanKey = "advancedFinanceEnabled",
        requiredPermission = Permission.MANAGE_ACCOUNTS,
        dependencies = setOf(CORE_ACCOUNTING)
    ),
    CRM_PIPELINE(
        title = "CRM & Sales Pipeline",
        shortTitle = "CRM",
        description = "Leads, opportunities, deal stages & weighted pipeline forecasting",
        isCore = false,
        requiredPlanKey = "crmEnabled",
        requiredPermission = Permission.MANAGE_PARTIES,
        dependencies = setOf(CORE_ACCOUNTING)
    ),
    PROCUREMENT_RFQ(
        title = "Procurement & RFQs",
        shortTitle = "Procure",
        description = "Purchase requisitions, approvals & supplier RFQ quote comparison",
        isCore = false,
        requiredPlanKey = "procurementEnabled",
        requiredPermission = Permission.CREATE_VOUCHER,
        dependencies = setOf(CORE_ACCOUNTING, INVENTORY_WAREHOUSE)
    ),
    MANUFACTURING_BOM(
        title = "Manufacturing & BOM",
        shortTitle = "BOM / MRP",
        description = "Bills of materials, production orders & live stock shortfall checks",
        isCore = false,
        requiredPlanKey = "manufacturingEnabled",
        requiredPermission = Permission.MANAGE_INVENTORY,
        dependencies = setOf(INVENTORY_WAREHOUSE)
    ),
    PROJECTS_SERVICES(
        title = "Projects & Timesheets",
        shortTitle = "Projects",
        description = "Client projects, billable hours, cost budgets & margin tracking",
        isCore = false,
        requiredPlanKey = "projectsEnabled",
        requiredPermission = Permission.VIEW_REPORTS,
        dependencies = setOf(CORE_ACCOUNTING)
    ),
    HR_PAYROLL(
        title = "HR & Payroll",
        shortTitle = "HR / Pay",
        description = "Employees, leave requests & payroll run calculation worksheets",
        isCore = false,
        requiredPlanKey = "hrPayrollEnabled",
        requiredPermission = Permission.MANAGE_USERS,
        dependencies = setOf(CORE_ACCOUNTING)
    ),
    AUTOMATION_APPROVALS(
        title = "Workflows & Approvals",
        shortTitle = "Approvals",
        description = "Rule-based approval queue, audit trail & manual workflow runs",
        isCore = false,
        requiredPlanKey = "automationEnabled",
        requiredPermission = Permission.MANAGE_COMPANY,
        dependencies = setOf(CORE_ACCOUNTING)
    ),
    BI_INSIGHTS(
        title = "BI & Business Insights",
        shortTitle = "BI Q&A",
        description = "Executive ratios, AR/AP aging, reorder alerts & local factual Q&A",
        isCore = false,
        requiredPlanKey = "biAnalyticsEnabled",
        requiredPermission = Permission.VIEW_REPORTS,
        dependencies = setOf(CORE_ACCOUNTING)
    );

    companion object {
        fun fromRaw(raw: String?): ErpModuleId? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }

        val defaultEnabledSet: Set<ErpModuleId> = setOf(
            CORE_ACCOUNTING,
            INVENTORY_WAREHOUSE,
            POS_RETAIL,
            ADVANCED_FINANCE,
            CRM_PIPELINE,
            PROCUREMENT_RFQ,
            BI_INSIGHTS
        )
    }
}

@Serializable
enum class IndustryProfileId(
    val displayName: String,
    val tagline: String,
    val recommendedModules: Set<ErpModuleId>,
    val suggestedUnits: List<String>,
    val suggestedAccountsSummary: List<String>,
    val suggestedTermsNote: String
) {
    GENERAL_TRADING(
        displayName = "General Trading & Distribution",
        tagline = "Wholesale, import/export & multi-warehouse trading",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.ADVANCED_FINANCE, ErpModuleId.MULTI_CURRENCY,
            ErpModuleId.CRM_PIPELINE, ErpModuleId.PROCUREMENT_RFQ, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("PCS", "BOX", "CTN", "KG", "DOZ"),
        suggestedAccountsSummary = listOf("Trade Receivables", "Freight & Clearing", "Customs Duty", "Sales Discounts"),
        suggestedTermsNote = "Net 15/30 credit terms recommended. Review before posting opening balances."
    ),
    RETAIL_STORE(
        displayName = "Retail Store / Supermarket",
        tagline = "Fast barcode POS, daily shifts & shelf replenishment",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.POS_RETAIL, ErpModuleId.ADVANCED_FINANCE, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("PCS", "PKT", "BOX", "KG", "LTR"),
        suggestedAccountsSummary = listOf("POS Cash Drawer", "Card Settlement", "Shrinkage / Spoilage", "Store Rent"),
        suggestedTermsNote = "Cash-and-carry counter defaults. Configure shift float before opening register."
    ),
    WHOLESALE_FMCG(
        displayName = "FMCG & Route Distribution",
        tagline = "High-volume credit sales, van stock & aging recovery",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.CRM_PIPELINE, ErpModuleId.PROCUREMENT_RFQ,
            ErpModuleId.ADVANCED_FINANCE, ErpModuleId.AUTOMATION_APPROVALS, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("CTN", "PCS", "CASE", "PAL"),
        suggestedAccountsSummary = listOf("Distributor Receivables", "Rebates & Schemes", "Fuel & Delivery", "Van Maintenance"),
        suggestedTermsNote = "Enable credit approval rules for overdue accounts exceeding limit."
    ),
    MANUFACTURING(
        displayName = "Manufacturing & Assembly",
        tagline = "BOM recipes, production orders & raw material MRP",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.MANUFACTURING_BOM, ErpModuleId.PROCUREMENT_RFQ,
            ErpModuleId.ADVANCED_FINANCE, ErpModuleId.HR_PAYROLL, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("KG", "MTR", "PCS", "SET", "BATCH"),
        suggestedAccountsSummary = listOf("Raw Materials", "Work-in-Progress", "Direct Labor", "Factory Overhead"),
        suggestedTermsNote = "Verify BOM unit costs manually. Production orders do not silently alter ledger."
    ),
    RESTAURANT_CAFE(
        displayName = "Restaurant, Cafe & Bakery",
        tagline = "Counter POS, recipe ingredients & daily shift cash control",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.POS_RETAIL, ErpModuleId.MANUFACTURING_BOM, ErpModuleId.HR_PAYROLL, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("KG", "GM", "LTR", "ML", "PORTION"),
        suggestedAccountsSummary = listOf("Kitchen Ingredients", "Packaging Supplies", "Food Wastage", "Tips & Service"),
        suggestedTermsNote = "Use recipe BOMs for food-cost visibility; tax settings remain user-configured."
    ),
    PHARMACY_MEDICAL(
        displayName = "Pharmacy & Medical Supply",
        tagline = "Batch-aware stock, counter sales & supplier expiry control",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.POS_RETAIL, ErpModuleId.PROCUREMENT_RFQ, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("STRIP", "BOX", "BOTTLE", "PCS", "PACK"),
        suggestedAccountsSummary = listOf("Prescription Sales", "OTC Sales", "Expired Stock Write-off", "Cold Storage"),
        suggestedTermsNote = "Verify local pharmacy regulations externally; app stores batch info as reference."
    ),
    ELECTRONICS_MOBILE(
        displayName = "Electronics & Mobile Shop",
        tagline = "Serial/IMEI items, warranty sales & multi-tier pricing",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.POS_RETAIL, ErpModuleId.CRM_PIPELINE, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("UNIT", "PCS", "SET", "BOX"),
        suggestedAccountsSummary = listOf("Accessories Revenue", "Warranty Claims", "Repair Income", "Display Stock"),
        suggestedTermsNote = "Enable serial/IMEI tracking per SKU in Item Master."
    ),
    APPAREL_TEXTILE(
        displayName = "Apparel, Footwear & Textile",
        tagline = "Seasonal collections, wholesale orders & retail counters",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.POS_RETAIL, ErpModuleId.MANUFACTURING_BOM, ErpModuleId.CRM_PIPELINE, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("PCS", "MTR", "YRD", "SUIT", "PAIR"),
        suggestedAccountsSummary = listOf("Fabric Inventory", "Stitching Expense", "Seasonal Clearance", "Boutique Rent"),
        suggestedTermsNote = "Organize variants using Categories and SKU codes."
    ),
    HARDWARE_BUILDING(
        displayName = "Hardware & Building Materials",
        tagline = "Bulk contractor credit, multi-warehouse yards & RFQ sourcing",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.PROCUREMENT_RFQ, ErpModuleId.CRM_PIPELINE, ErpModuleId.ADVANCED_FINANCE, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("BAG", "TON", "FT", "MTR", "PCS"),
        suggestedAccountsSummary = listOf("Contractor Receivables", "Loading & Unloading", "Yard Storage", "Transport"),
        suggestedTermsNote = "Use separate warehouses for yard vs showroom stock."
    ),
    AUTO_PARTS_WORKSHOP(
        displayName = "Auto Parts & Service Workshop",
        tagline = "Parts inventory, repair jobs & customer billing",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.PROJECTS_SERVICES, ErpModuleId.POS_RETAIL, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("PCS", "SET", "LTR", "HR"),
        suggestedAccountsSummary = listOf("Spare Parts Sales", "Workshop Labor", "Tools & Equipment", "Lubricants"),
        suggestedTermsNote = "Track repair orders as Projects and bill labor via Service items."
    ),
    IT_AGENCY_SERVICES(
        displayName = "IT, Agency & Consulting",
        tagline = "Projects, billable timesheets, retainers & CRM deals",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.CRM_PIPELINE,
            ErpModuleId.PROJECTS_SERVICES, ErpModuleId.HR_PAYROLL,
            ErpModuleId.ADVANCED_FINANCE, ErpModuleId.MULTI_CURRENCY, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("HR", "DAY", "SPRINT", "MONTH"),
        suggestedAccountsSummary = listOf("Consulting Retainers", "Cloud Subscriptions", "Contractor Payouts", "Software Licenses"),
        suggestedTermsNote = "Use Cost Centers per practice area and Multi-Currency for overseas clients."
    ),
    CONSTRUCTION_CONTRACTING(
        displayName = "Construction & Contracting",
        tagline = "Site budgets, subcontractor procurement & project margins",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.PROJECTS_SERVICES, ErpModuleId.PROCUREMENT_RFQ,
            ErpModuleId.ADVANCED_FINANCE, ErpModuleId.AUTOMATION_APPROVALS, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("SQFT", "CUFT", "TON", "DAY", "LOT"),
        suggestedAccountsSummary = listOf("Contract Revenue", "Subcontractor Expense", "Site Materials", "Retention Receivable"),
        suggestedTermsNote = "Create one Cost Center / Project per active construction site."
    ),
    LOGISTICS_FREIGHT(
        displayName = "Logistics, Courier & Fleet",
        tagline = "Fleet costs, multi-branch operations & recurring billing",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.ADVANCED_FINANCE,
            ErpModuleId.CRM_PIPELINE, ErpModuleId.PROJECTS_SERVICES,
            ErpModuleId.HR_PAYROLL, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("TRIP", "KG", "CBM", "KM"),
        suggestedAccountsSummary = listOf("Freight Revenue", "Fuel & Tolls", "Fleet Depreciation", "Driver Wages"),
        suggestedTermsNote = "Register vehicles in Fixed Assets to monitor book value & depreciation."
    ),
    AGRICULTURE_COMMODITIES(
        displayName = "Agriculture & Commodity Trading",
        tagline = "Bulk weight inventory, seasonal procurement & cashbooks",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.PROCUREMENT_RFQ, ErpModuleId.ADVANCED_FINANCE, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("KG", "MT", "BAG", "MUN"),
        suggestedAccountsSummary = listOf("Crop Sales", "Brokerage / Commission", "Storage Rent", "Moisture Loss"),
        suggestedTermsNote = "Configure custom weight units (e.g., MUN/BAG) in Business Hub."
    ),
    ECOMMERCE_OMNICHANNEL(
        displayName = "E-Commerce & Omnichannel",
        tagline = "Multi-warehouse fulfillment, CRM & payout reconciliation",
        recommendedModules = setOf(
            ErpModuleId.CORE_ACCOUNTING, ErpModuleId.INVENTORY_WAREHOUSE,
            ErpModuleId.CRM_PIPELINE, ErpModuleId.PROCUREMENT_RFQ,
            ErpModuleId.MULTI_CURRENCY, ErpModuleId.BI_INSIGHTS
        ),
        suggestedUnits = listOf("PCS", "PACK", "BOX"),
        suggestedAccountsSummary = listOf("Online Sales", "Marketplace Fees", "Courier COD Clearing", "Returns & Refunds"),
        suggestedTermsNote = "Reconcile gateway & COD payouts manually via Bank/Cash vouchers."
    ),
    MULTI_BRANCH_ENTERPRISE(
        displayName = "Multi-Branch Enterprise Group",
        tagline = "Full modular ERP suite with approvals, HR & executive BI",
        recommendedModules = ErpModuleId.entries.toSet(),
        suggestedUnits = listOf("PCS", "BOX", "KG", "HR", "SET"),
        suggestedAccountsSummary = listOf("Inter-Branch Clearing", "Corporate Overhead", "Fixed Assets", "Payroll Payable"),
        suggestedTermsNote = "Assign Branch & Cost Center dimensions consistently; lock closed periods."
    );

    companion object {
        fun fromRaw(raw: String?): IndustryProfileId =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GENERAL_TRADING
    }
}

sealed interface ModuleAccessResult {
    data object Enabled : ModuleAccessResult
    data class DisabledByCompany(val module: ErpModuleId) : ModuleAccessResult
    data class LockedByPlan(val module: ErpModuleId, val planName: String) : ModuleAccessResult
    data class DeniedByRole(val module: ErpModuleId, val role: UserRole) : ModuleAccessResult
    data class MissingDependency(val module: ErpModuleId, val missing: ErpModuleId) : ModuleAccessResult
}

object ErpEntitlementEvaluator {
    fun isPlanAllowed(module: ErpModuleId, plan: PlanEntitlement): Boolean = when (module.requiredPlanKey) {
        null -> true
        "posEnabled" -> plan.posEnabled
        "crmEnabled" -> plan.crmEnabled
        "procurementEnabled" -> plan.procurementEnabled
        "manufacturingEnabled" -> plan.manufacturingEnabled
        "hrPayrollEnabled" -> plan.hrPayrollEnabled
        "projectsEnabled" -> plan.projectsEnabled
        "advancedFinanceEnabled" -> plan.advancedFinanceEnabled
        "biAnalyticsEnabled" -> plan.biAnalyticsEnabled
        "automationEnabled" -> plan.automationEnabled
        else -> true
    }

    fun evaluate(
        module: ErpModuleId,
        enabledByCompany: Set<ErpModuleId>,
        plan: PlanEntitlement,
        role: UserRole
    ): ModuleAccessResult {
        if (!module.isCore && module !in enabledByCompany) {
            return ModuleAccessResult.DisabledByCompany(module)
        }
        if (!isPlanAllowed(module, plan)) {
            return ModuleAccessResult.LockedByPlan(module, plan.name)
        }
        val reqPerm = module.requiredPermission
        if (reqPerm != null && !RolePermissions.hasPermission(role, reqPerm)) {
            return ModuleAccessResult.DeniedByRole(module, role)
        }
        val missingDep = module.dependencies.firstOrNull { dep ->
            !dep.isCore && (dep !in enabledByCompany || !isPlanAllowed(dep, plan))
        }
        if (missingDep != null) {
            return ModuleAccessResult.MissingDependency(module, missingDep)
        }
        return ModuleAccessResult.Enabled
    }

    fun isEnabled(
        module: ErpModuleId,
        enabledByCompany: Set<ErpModuleId>,
        plan: PlanEntitlement,
        role: UserRole
    ): Boolean = evaluate(module, enabledByCompany, plan, role) is ModuleAccessResult.Enabled
}
