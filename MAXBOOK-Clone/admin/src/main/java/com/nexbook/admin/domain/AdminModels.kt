package com.nexbook.admin.domain

import kotlinx.serialization.Serializable

@Serializable
enum class AdminThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

@Serializable
enum class SubscriptionPlanTier(
    val id: String,
    val label: String,
    val badge: String,
    val tagline: String
) {
    LITE("LITE", "Lite", "LITE", "Essential bookkeeping & vouchers for solo shops"),
    PRO("PRO", "Pro", "PRO", "POS terminal, barcode, thermal print & 21 reports"),
    MAX("MAX", "Max", "MAX", "Unlimited multi-company ERP, team RBAC & backups");

    companion object {
        fun fromRaw(raw: String?): SubscriptionPlanTier =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: LITE
    }
}

@Serializable
enum class PlanBillingCycle(val label: String, val defaultDays: Int) {
    MONTHLY("Monthly", 30),
    QUARTERLY("Quarterly", 90),
    YEARLY("Yearly", 365),
    CUSTOM("Custom", 30);

    companion object {
        fun fromRaw(raw: String?): PlanBillingCycle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MONTHLY
    }
}

@Serializable
enum class BusinessAccountStatus(val label: String) {
    ACTIVE("Active"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): BusinessAccountStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

@Serializable
data class PlanDefinition(
    val id: String,
    val tier: SubscriptionPlanTier,
    val name: String,
    val tagline: String,
    val monthlyPricePkr: Int,
    val monthlyPriceUsd: Int,
    val maxCompanies: Int,       // -1 = unlimited
    val maxStaffUsers: Int,      // -1 = unlimited
    val maxItems: Int,           // -1 = unlimited
    val maxMonthlyVouchers: Int, // -1 = unlimited
    val maxWarehouses: Int,      // -1 = unlimited
    val maxPosRegisters: Int,    // -1 = unlimited, 0 = disabled
    val posEnabled: Boolean,
    val thermalPrintingEnabled: Boolean,
    val customWhatsappTemplates: Boolean,
    val csvImportExport: Boolean,
    val backupRestoreEnabled: Boolean,
    val auditTrailEnabled: Boolean,
    val multiBranchSync: Boolean,
    val active: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val billingCycle: PlanBillingCycle = PlanBillingCycle.MONTHLY,
    val durationDays: Int = 30,
    val currencyCode: String = "PKR",
    val priceAmount: Int = monthlyPricePkr,
    val trialDays: Int = 0,
    val isSystemPlan: Boolean = id in SYSTEM_PLAN_IDS,
    val sortOrder: Int = when (id) {
        "LITE" -> 1
        "PRO" -> 2
        "MAX" -> 3
        else -> 10
    },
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
    fun formatLimit(limit: Int): String = if (limit < 0) "Unlimited" else limit.toString()

    val effectivePriceLabel: String
        get() {
            val cur = currencyCode.ifBlank { "PKR" }
            val amt = if (priceAmount > 0 || currencyCode != "PKR") priceAmount else monthlyPricePkr
            val suffix = when (billingCycle) {
                PlanBillingCycle.MONTHLY -> "/mo"
                PlanBillingCycle.QUARTERLY -> "/qtr"
                PlanBillingCycle.YEARLY -> "/yr"
                PlanBillingCycle.CUSTOM -> "/${durationDays}d"
            }
            return "$cur $amt$suffix"
        }

    companion object {
        val SYSTEM_PLAN_IDS = setOf("LITE", "PRO", "MAX")
        val SUPPORTED_PLAN_CURRENCIES = listOf("PKR", "USD", "SAR", "AED", "GBP", "EUR")
        private val PLAN_ID_REGEX = Regex("^[A-Z0-9_]{2,32}$")

        fun isValidPlanId(raw: String): Boolean = PLAN_ID_REGEX.matches(raw.trim().uppercase())

        fun normalizePlanId(raw: String): String =
            raw.trim()
                .uppercase()
                .replace(Regex("[^A-Z0-9_]+"), "_")
                .trim('_')
                .take(32)
    }
}

@Serializable
data class BusinessUserAccount(
    val id: String, // normalized usernameLower
    val username: String,
    val displayName: String,
    val businessName: String,
    val contactPhone: String = "",
    val contactEmail: String = "",
    val tenantUid: String,
    val planId: String = SubscriptionPlanTier.LITE.id,
    val status: BusinessAccountStatus = BusinessAccountStatus.ACTIVE,
    val passwordSalt: String,
    val passwordHash: String,
    val expiresAtEpochMs: Long = 0L, // 0 = no expiry
    val notes: String = "",
    val createdByUid: String = "",
    val createdByEmail: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class PlatformAdminMember(
    val uid: String,
    val email: String,
    val displayName: String = "",
    val roleLabel: String = "Platform Admin",
    val active: Boolean = true,
    val addedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class PlatformAdminInvite(
    val emailLower: String,
    val email: String,
    val displayName: String = "",
    val roleLabel: String = "Co-Admin",
    val invitedByUid: String = "",
    val invitedByEmail: String = "",
    val active: Boolean = true,
    val invitedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class SubscriptionHistoryRecord(
    val id: String,
    val tenantUid: String,
    val usernameLower: String,
    val businessName: String,
    val previousPlanId: String = "",
    val newPlanId: String,
    val action: String, // PROVISIONED | PLAN_CHANGED | RENEWED | SUSPENDED | REACTIVATED | EXPIRY_UPDATED
    val amountCharged: String = "0.00",
    val currencyCode: String = "PKR",
    val notes: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class AdminAuditLog(
    val id: String,
    val actorUid: String,
    val actorEmail: String,
    val action: String,
    val targetId: String,
    val summary: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

enum class AdminSyncStatus(val label: String) {
    SYNCED("Cloud Synced"),
    SYNCING("Syncing..."),
    PENDING("Pending Sync"),
    OFFLINE("Offline"),
    ERROR("Sync Retry")
}

data class AdminSyncBannerState(
    val status: AdminSyncStatus = AdminSyncStatus.SYNCED,
    val pendingCount: Int = 0,
    val lastSyncedEpochMs: Long = 0L,
    val lastError: String = "",
    val isOnline: Boolean = true
)

object PlanDefaults {
    fun defaultPlans(now: Long = System.currentTimeMillis()): List<PlanDefinition> = listOf(
        PlanDefinition(
            id = SubscriptionPlanTier.LITE.id,
            tier = SubscriptionPlanTier.LITE,
            name = "Lite",
            tagline = "Starter accounting for single-store proprietors",
            monthlyPricePkr = 2500,
            monthlyPriceUsd = 9,
            maxCompanies = 1,
            maxStaffUsers = 1,
            maxItems = 100,
            maxMonthlyVouchers = 200,
            maxWarehouses = 1,
            maxPosRegisters = 0,
            posEnabled = false,
            thermalPrintingEnabled = false,
            customWhatsappTemplates = false,
            csvImportExport = false,
            backupRestoreEnabled = false,
            auditTrailEnabled = false,
            multiBranchSync = false,
            active = true,
            updatedAtEpochMs = now,
            billingCycle = PlanBillingCycle.MONTHLY,
            durationDays = 30,
            currencyCode = "PKR",
            priceAmount = 2500,
            trialDays = 7,
            isSystemPlan = true,
            sortOrder = 1,
            maxBranches = 1,
            crmEnabled = false,
            procurementEnabled = false,
            manufacturingEnabled = false,
            hrPayrollEnabled = false,
            projectsEnabled = false,
            advancedFinanceEnabled = false,
            biAnalyticsEnabled = true,
            automationEnabled = false
        ),
        PlanDefinition(
            id = SubscriptionPlanTier.PRO.id,
            tier = SubscriptionPlanTier.PRO,
            name = "Pro",
            tagline = "Retail POS, thermal receipts, 21 reports & WhatsApp CRM",
            monthlyPricePkr = 7900,
            monthlyPriceUsd = 29,
            maxCompanies = 3,
            maxStaffUsers = 5,
            maxItems = 2500,
            maxMonthlyVouchers = -1,
            maxWarehouses = 3,
            maxPosRegisters = 2,
            posEnabled = true,
            thermalPrintingEnabled = true,
            customWhatsappTemplates = true,
            csvImportExport = true,
            backupRestoreEnabled = false,
            auditTrailEnabled = false,
            multiBranchSync = true,
            active = true,
            updatedAtEpochMs = now,
            billingCycle = PlanBillingCycle.MONTHLY,
            durationDays = 30,
            currencyCode = "PKR",
            priceAmount = 7900,
            trialDays = 14,
            isSystemPlan = true,
            sortOrder = 2,
            maxBranches = 3,
            crmEnabled = true,
            procurementEnabled = true,
            manufacturingEnabled = false,
            hrPayrollEnabled = false,
            projectsEnabled = true,
            advancedFinanceEnabled = true,
            biAnalyticsEnabled = true,
            automationEnabled = false
        ),
        PlanDefinition(
            id = SubscriptionPlanTier.MAX.id,
            tier = SubscriptionPlanTier.MAX,
            name = "Max",
            tagline = "Unlimited enterprise ERP, full RBAC, backups & audit logs",
            monthlyPricePkr = 19500,
            monthlyPriceUsd = 79,
            maxCompanies = -1,
            maxStaffUsers = -1,
            maxItems = -1,
            maxMonthlyVouchers = -1,
            maxWarehouses = -1,
            maxPosRegisters = -1,
            posEnabled = true,
            thermalPrintingEnabled = true,
            customWhatsappTemplates = true,
            csvImportExport = true,
            backupRestoreEnabled = true,
            auditTrailEnabled = true,
            multiBranchSync = true,
            active = true,
            updatedAtEpochMs = now,
            billingCycle = PlanBillingCycle.MONTHLY,
            durationDays = 30,
            currencyCode = "PKR",
            priceAmount = 19500,
            trialDays = 14,
            isSystemPlan = true,
            sortOrder = 3,
            maxBranches = -1,
            crmEnabled = true,
            procurementEnabled = true,
            manufacturingEnabled = true,
            hrPayrollEnabled = true,
            projectsEnabled = true,
            advancedFinanceEnabled = true,
            biAnalyticsEnabled = true,
            automationEnabled = true
        )
    )
}
