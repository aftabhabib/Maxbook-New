package com.nexbook.business.domain.model

import kotlinx.serialization.Serializable
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@Serializable
enum class SubscriptionPlanTier(
    val id: String,
    val label: String,
    val badge: String
) {
    LITE("LITE", "Lite", "LITE"),
    PRO("PRO", "Pro", "PRO"),
    MAX("MAX", "Max", "MAX");

    companion object {
        fun fromRaw(raw: String?): SubscriptionPlanTier =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: LITE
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
data class PlanEntitlement(
    val id: String,
    val tier: SubscriptionPlanTier,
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
    val updatedAtEpochMs: Long = 0L,
    val billingCycle: String = "MONTHLY",
    val durationDays: Int = 30,
    val currencyCode: String = "PKR",
    val priceAmount: Int = monthlyPricePkr,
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
    fun formatLimit(limit: Int): String = if (limit < 0) "Unlimited" else limit.toString()
}

object DemoConstants {
    const val DEMO_TENANT_UID = "demo_nexbook_sandbox"
    const val DEMO_USERNAME = "nexbook_demo"
    const val DEMO_COMPANY_ID = "demo_cmp_nexbook"

    fun isDemoUid(uid: String?): Boolean = uid == DEMO_TENANT_UID
}

@Serializable
data class BusinessSession(
    val username: String,
    val usernameLower: String,
    val displayName: String,
    val businessName: String,
    val tenantUid: String,
    val planId: String = SubscriptionPlanTier.LITE.id,
    val status: BusinessAccountStatus = BusinessAccountStatus.ACTIVE,
    val expiresAtEpochMs: Long = 0L,
    val contactEmail: String = "",
    val isDemo: Boolean = false
) {
    val tier: SubscriptionPlanTier get() = SubscriptionPlanTier.fromRaw(planId)
    val isSuspended: Boolean get() = !isDemo && status == BusinessAccountStatus.SUSPENDED
    val isExpired: Boolean get() = !isDemo && expiresAtEpochMs > 0L && System.currentTimeMillis() > expiresAtEpochMs

    companion object {
        fun demoSession(): BusinessSession = BusinessSession(
            username = DemoConstants.DEMO_USERNAME,
            usernameLower = DemoConstants.DEMO_USERNAME,
            displayName = "Demo Explorer",
            businessName = "MAXBOOK DEMO",
            tenantUid = DemoConstants.DEMO_TENANT_UID,
            planId = SubscriptionPlanTier.MAX.id,
            status = BusinessAccountStatus.ACTIVE,
            expiresAtEpochMs = 0L,
            contactEmail = "demo@maxbook.app",
            isDemo = true
        )
    }
}

object PlanDefaults {
    fun forTier(tier: SubscriptionPlanTier): PlanEntitlement = when (tier) {
        SubscriptionPlanTier.LITE -> PlanEntitlement(
            id = "LITE",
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
            billingCycle = "MONTHLY",
            durationDays = 30,
            currencyCode = "PKR",
            priceAmount = 2500,
            trialDays = 0,
            isSystemPlan = true,
            isActive = true,
            maxBranches = 1,
            crmEnabled = false,
            procurementEnabled = false,
            manufacturingEnabled = false,
            hrPayrollEnabled = false,
            projectsEnabled = false,
            advancedFinanceEnabled = false,
            biAnalyticsEnabled = true,
            automationEnabled = false
        )
        SubscriptionPlanTier.PRO -> PlanEntitlement(
            id = "PRO",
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
            billingCycle = "MONTHLY",
            durationDays = 30,
            currencyCode = "PKR",
            priceAmount = 7900,
            trialDays = 7,
            isSystemPlan = true,
            isActive = true,
            maxBranches = 3,
            crmEnabled = true,
            procurementEnabled = true,
            manufacturingEnabled = false,
            hrPayrollEnabled = false,
            projectsEnabled = true,
            advancedFinanceEnabled = true,
            biAnalyticsEnabled = true,
            automationEnabled = false
        )
        SubscriptionPlanTier.MAX -> PlanEntitlement(
            id = "MAX",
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
            billingCycle = "MONTHLY",
            durationDays = 30,
            currencyCode = "PKR",
            priceAmount = 19500,
            trialDays = 14,
            isSystemPlan = true,
            isActive = true,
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
    }

    fun normalizePlanId(planId: String?): String =
        planId?.trim()?.uppercase()?.replace(Regex("[^A-Z0-9_]"), "_")
            ?.trim('_')
            ?.take(32)
            ?.takeIf { it.isNotBlank() }
            ?: SubscriptionPlanTier.LITE.id

    fun forPlanId(planId: String?): PlanEntitlement {
        val clean = normalizePlanId(planId)
        val systemMatch = SubscriptionPlanTier.entries.firstOrNull { it.id == clean }
        if (systemMatch != null) return forTier(systemMatch)
        return forTier(SubscriptionPlanTier.PRO).copy(
            id = clean,
            name = clean.replace('_', ' '),
            tagline = "Custom MAXBOOK subscription plan",
            isSystemPlan = false
        )
    }
}

object BusinessPasswordVerifier {
    private const val PBKDF2_ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256

    fun normalizeUsernameKey(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "")

    fun emailSha256Hex(rawEmail: String): String {
        val norm = rawEmail.trim().lowercase()
        if (!norm.contains("@")) return ""
        val bytes = MessageDigest.getInstance("SHA-256").digest(norm.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String, saltBase64: String, storedHash: String): Boolean {
        if (password.isBlank() || saltBase64.isBlank() || storedHash.isBlank()) return false
        val computed = runCatching {
            val saltBytes = runCatching { java.util.Base64.getDecoder().decode(saltBase64) }
                .getOrElse { saltBase64.toByteArray(Charsets.UTF_8) }
            if (storedHash.startsWith("sha256$")) {
                val digest = MessageDigest.getInstance("SHA-256")
                var current = digest.digest("$saltBase64:$password".toByteArray(Charsets.UTF_8))
                repeat(PBKDF2_ITERATIONS) {
                    current = digest.digest(current)
                }
                "sha256$" + java.util.Base64.getEncoder().encodeToString(current)
            } else {
                val spec = PBEKeySpec(password.toCharArray(), saltBytes, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
                val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                val encoded = factory.generateSecret(spec).encoded
                "pbkdf2$" + java.util.Base64.getEncoder().encodeToString(encoded)
            }
        }.getOrNull() ?: return false

        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }
}
