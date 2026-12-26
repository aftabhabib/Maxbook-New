package com.nexbook.business.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nexbook.business.domain.model.BusinessAccountStatus
import com.nexbook.business.domain.model.BusinessSession
import com.nexbook.business.domain.model.ThemeMode
import com.nexbook.business.domain.model.enumValueOrDefault
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val Context.nexbookPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexbook_prefs")

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageCode: String = "en",
    val appLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val lowStockAlertsEnabled: Boolean = true,
    val supportAlertsEnabled: Boolean = true,
    val tourCompleted: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val dashboardWidgetOrderCsv: String = "",
    val hiddenDashboardWidgetsCsv: String = ""
)

class AppPreferencesStore(private val context: Context) {

    private val store: DataStore<Preferences>
        get() = context.applicationContext.nexbookPrefsDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val LOW_STOCK_ALERTS = booleanPreferencesKey("low_stock_alerts")
        val SUPPORT_ALERTS = booleanPreferencesKey("support_alerts")
        val TOUR_COMPLETED = booleanPreferencesKey("tour_completed")
        val LAST_SYNC_EPOCH_MS = longPreferencesKey("last_sync_epoch_ms")
        val DASHBOARD_WIDGET_ORDER = stringPreferencesKey("dashboard_widget_order")
        val HIDDEN_DASHBOARD_WIDGETS = stringPreferencesKey("hidden_dashboard_widgets")
        val SESSION_USERNAME = stringPreferencesKey("session_username")
        val SESSION_USERNAME_LOWER = stringPreferencesKey("session_username_lower")
        val SESSION_DISPLAY_NAME = stringPreferencesKey("session_display_name")
        val SESSION_BUSINESS_NAME = stringPreferencesKey("session_business_name")
        val SESSION_TENANT_UID = stringPreferencesKey("session_tenant_uid")
        val SESSION_PLAN_ID = stringPreferencesKey("session_plan_id")
        val SESSION_STATUS = stringPreferencesKey("session_status")
        val SESSION_EXPIRES_AT = longPreferencesKey("session_expires_at")
        val SESSION_CONTACT_EMAIL = stringPreferencesKey("session_contact_email")
        val SESSION_IS_DEMO = booleanPreferencesKey("session_is_demo")
        fun activeCompanyKey(uid: String) = stringPreferencesKey("active_company_$uid")
    }

    val preferencesFlow: Flow<AppPreferences> = store.data.map { prefs ->
        AppPreferences(
            themeMode = enumValueOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            hasPinConfigured = !prefs[Keys.PIN_HASH].isNullOrBlank(),
            lowStockAlertsEnabled = prefs[Keys.LOW_STOCK_ALERTS] ?: true,
            supportAlertsEnabled = prefs[Keys.SUPPORT_ALERTS] ?: true,
            tourCompleted = prefs[Keys.TOUR_COMPLETED] ?: false,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_EPOCH_MS] ?: 0L,
            dashboardWidgetOrderCsv = prefs[Keys.DASHBOARD_WIDGET_ORDER].orEmpty(),
            hiddenDashboardWidgetsCsv = prefs[Keys.HIDDEN_DASHBOARD_WIDGETS].orEmpty()
        )
    }

    val sessionFlow: Flow<BusinessSession?> = store.data.map { prefs ->
        val tenantUid = prefs[Keys.SESSION_TENANT_UID].orEmpty()
        val usernameLower = prefs[Keys.SESSION_USERNAME_LOWER].orEmpty()
        if (tenantUid.isBlank() || usernameLower.isBlank()) {
            null
        } else {
            BusinessSession(
                username = prefs[Keys.SESSION_USERNAME] ?: usernameLower,
                usernameLower = usernameLower,
                displayName = prefs[Keys.SESSION_DISPLAY_NAME].orEmpty(),
                businessName = prefs[Keys.SESSION_BUSINESS_NAME].orEmpty(),
                tenantUid = tenantUid,
                planId = prefs[Keys.SESSION_PLAN_ID] ?: "LITE",
                status = BusinessAccountStatus.fromRaw(prefs[Keys.SESSION_STATUS]),
                expiresAtEpochMs = prefs[Keys.SESSION_EXPIRES_AT] ?: 0L,
                contactEmail = prefs[Keys.SESSION_CONTACT_EMAIL].orEmpty(),
                isDemo = prefs[Keys.SESSION_IS_DEMO] ?: false
            )
        }
    }

    suspend fun currentSession(): BusinessSession? = sessionFlow.first()

    suspend fun saveBusinessSession(session: BusinessSession) {
        store.edit {
            it[Keys.SESSION_USERNAME] = session.username
            it[Keys.SESSION_USERNAME_LOWER] = session.usernameLower
            it[Keys.SESSION_DISPLAY_NAME] = session.displayName
            it[Keys.SESSION_BUSINESS_NAME] = session.businessName
            it[Keys.SESSION_TENANT_UID] = session.tenantUid
            it[Keys.SESSION_PLAN_ID] = session.planId
            it[Keys.SESSION_STATUS] = session.status.name
            it[Keys.SESSION_EXPIRES_AT] = session.expiresAtEpochMs
            it[Keys.SESSION_CONTACT_EMAIL] = session.contactEmail
            it[Keys.SESSION_IS_DEMO] = session.isDemo
        }
    }

    suspend fun clearBusinessSession() {
        store.edit {
            it.remove(Keys.SESSION_USERNAME)
            it.remove(Keys.SESSION_USERNAME_LOWER)
            it.remove(Keys.SESSION_DISPLAY_NAME)
            it.remove(Keys.SESSION_BUSINESS_NAME)
            it.remove(Keys.SESSION_TENANT_UID)
            it.remove(Keys.SESSION_PLAN_ID)
            it.remove(Keys.SESSION_STATUS)
            it.remove(Keys.SESSION_EXPIRES_AT)
            it.remove(Keys.SESSION_CONTACT_EMAIL)
            it.remove(Keys.SESSION_IS_DEMO)
        }
    }

    fun observeActiveCompanyId(uid: String): Flow<String> =
        store.data.map { it[Keys.activeCompanyKey(uid)] ?: "" }

    suspend fun setActiveCompanyId(uid: String, companyId: String) {
        store.edit { it[Keys.activeCompanyKey(uid)] = companyId }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguageCode(code: String) {
        store.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setLowStockAlerts(enabled: Boolean) {
        store.edit { it[Keys.LOW_STOCK_ALERTS] = enabled }
    }

    suspend fun setSupportAlerts(enabled: Boolean) {
        store.edit { it[Keys.SUPPORT_ALERTS] = enabled }
    }

    suspend fun setTourCompleted(completed: Boolean) {
        store.edit { it[Keys.TOUR_COMPLETED] = completed }
    }

    suspend fun setLastSyncEpochMs(epochMs: Long) {
        store.edit { it[Keys.LAST_SYNC_EPOCH_MS] = epochMs }
    }

    suspend fun setDashboardLayout(orderCsv: String, hiddenCsv: String) {
        store.edit {
            it[Keys.DASHBOARD_WIDGET_ORDER] = orderCsv
            it[Keys.HIDDEN_DASHBOARD_WIDGETS] = hiddenCsv
        }
    }

    suspend fun configurePin(pin: String, enableAppLock: Boolean, enableBiometric: Boolean) {
        require(pin.length in 4..8 && pin.all { it.isDigit() }) { "PIN must be 4 to 8 digits" }
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.getEncoder().encodeToString(saltBytes)
        val hash = hashPinWithSalt(pin, salt)
        store.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
            it[Keys.APP_LOCK_ENABLED] = enableAppLock
            it[Keys.BIOMETRIC_ENABLED] = enableBiometric
        }
    }

    suspend fun updateAppLockSettings(enableAppLock: Boolean, enableBiometric: Boolean) {
        store.edit {
            it[Keys.APP_LOCK_ENABLED] = enableAppLock
            it[Keys.BIOMETRIC_ENABLED] = enableBiometric
        }
    }

    suspend fun clearPinAndDisableLock() {
        store.edit {
            it.remove(Keys.PIN_HASH)
            it.remove(Keys.PIN_SALT)
            it[Keys.APP_LOCK_ENABLED] = false
            it[Keys.BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = store.data.first()
        val storedHash = prefs[Keys.PIN_HASH] ?: return false
        val salt = prefs[Keys.PIN_SALT]
        val computed = if (!salt.isNullOrBlank()) {
            hashPinWithSalt(pin, salt)
        } else {
            legacySha256("nexbook:$pin")
        }
        return MessageDigest.isEqual(computed.toByteArray(), storedHash.toByteArray())
    }

    private fun hashPinWithSalt(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val first = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        var current = first
        repeat(5000) {
            current = digest.digest(current)
        }
        return current.joinToString("") { "%02x".format(it) }
    }

    private fun legacySha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
