package com.nexbook.admin.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nexbook.admin.domain.AdminThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.adminPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexbook_admin_prefs")

data class AdminPreferences(
    val themeMode: AdminThemeMode = AdminThemeMode.SYSTEM,
    val supportAlertsEnabled: Boolean = true,
    val lastSyncEpochMs: Long = 0L,
    val languageCode: String = "en",
    val dashboardWidgetOrderCsv: String = "",
    val hiddenDashboardWidgetsCsv: String = ""
)

class AdminPreferencesStore(private val context: Context) {
    private val store: DataStore<Preferences>
        get() = context.applicationContext.adminPrefsDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("admin_theme_mode")
        val SUPPORT_ALERTS = booleanPreferencesKey("admin_support_alerts")
        val LAST_SYNC_EPOCH = longPreferencesKey("admin_last_sync_epoch_ms")
        val LANGUAGE_CODE = stringPreferencesKey("admin_language_code")
        val DASHBOARD_WIDGET_ORDER = stringPreferencesKey("admin_dashboard_widget_order")
        val HIDDEN_DASHBOARD_WIDGETS = stringPreferencesKey("admin_hidden_dashboard_widgets")
    }

    val preferencesFlow: Flow<AdminPreferences> = store.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE]
        val theme = AdminThemeMode.entries.firstOrNull { it.name == rawTheme } ?: AdminThemeMode.SYSTEM
        AdminPreferences(
            themeMode = theme,
            supportAlertsEnabled = prefs[Keys.SUPPORT_ALERTS] ?: true,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_EPOCH] ?: 0L,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            dashboardWidgetOrderCsv = prefs[Keys.DASHBOARD_WIDGET_ORDER].orEmpty(),
            hiddenDashboardWidgetsCsv = prefs[Keys.HIDDEN_DASHBOARD_WIDGETS].orEmpty()
        )
    }

    suspend fun setThemeMode(mode: AdminThemeMode) {
        store.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSupportAlerts(enabled: Boolean) {
        store.edit { it[Keys.SUPPORT_ALERTS] = enabled }
    }

    suspend fun setLastSyncEpochMs(epochMs: Long) {
        store.edit { it[Keys.LAST_SYNC_EPOCH] = epochMs }
    }

    suspend fun setLanguageCode(code: String) {
        store.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setDashboardLayout(orderCsv: String, hiddenCsv: String) {
        store.edit {
            it[Keys.DASHBOARD_WIDGET_ORDER] = orderCsv
            it[Keys.HIDDEN_DASHBOARD_WIDGETS] = hiddenCsv
        }
    }
}
