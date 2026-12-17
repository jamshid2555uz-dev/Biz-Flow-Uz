package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyCode
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bizflow_prefs")

data class UserPrefs(
    val language: AppLanguage = AppLanguage.UZ,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currency: CurrencyCode = CurrencyCode.UZS,
    val lastSyncedAtMillis: Long = 0L,
    val fcmToken: String = ""
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY = stringPreferencesKey("currency")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
        val FCM_TOKEN = stringPreferencesKey("fcm_token")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = ThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
            currency = CurrencyCode.fromRaw(prefs[Keys.CURRENCY]),
            lastSyncedAtMillis = prefs[Keys.LAST_SYNCED_AT] ?: 0L,
            fcmToken = prefs[Keys.FCM_TOKEN] ?: ""
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun setCurrency(currency: CurrencyCode) {
        context.dataStore.edit { it[Keys.CURRENCY] = currency.name }
    }

    suspend fun setLastSyncedAt(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNCED_AT] = millis }
    }

    suspend fun setFcmToken(token: String) {
        context.dataStore.edit { it[Keys.FCM_TOKEN] = token }
    }
}
