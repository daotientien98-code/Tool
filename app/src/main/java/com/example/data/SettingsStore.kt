package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tsgDataStore: DataStore<Preferences> by preferencesDataStore(name = "tsg_decoder_prefs")

data class AppSettings(
    val selectedTableId: String = "",
    val autoRefresh: Boolean = true,
    val pollIntervalSec: Int = 3,
    val apiUrl: String = ApiUrlValidator.DEFAULT_API_URL,
    val bearerToken: String = "",
    val sessionCookie: String = ""
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val SELECTED_TABLE_ID = stringPreferencesKey("tsg_tid")
        val AUTO_REFRESH = booleanPreferencesKey("tsg_auto")
        val POLL_INTERVAL_SEC = intPreferencesKey("tsg_interval_sec")
        val API_URL = stringPreferencesKey("tsg_api_url")
        val BEARER_TOKEN = stringPreferencesKey("tsg_bearer_token")
        val SESSION_COOKIE = stringPreferencesKey("tsg_session_cookie")
    }

    val settingsFlow: Flow<AppSettings> = context.tsgDataStore.data.map { prefs ->
        AppSettings(
            selectedTableId = prefs[Keys.SELECTED_TABLE_ID] ?: "",
            autoRefresh = prefs[Keys.AUTO_REFRESH] ?: true,
            pollIntervalSec = (prefs[Keys.POLL_INTERVAL_SEC] ?: 3).coerceIn(2, 30),
            apiUrl = prefs[Keys.API_URL]?.takeIf { it.isNotBlank() } ?: ApiUrlValidator.DEFAULT_API_URL,
            bearerToken = prefs[Keys.BEARER_TOKEN] ?: "",
            sessionCookie = prefs[Keys.SESSION_COOKIE] ?: ""
        )
    }

    suspend fun setSelectedTableId(id: String) {
        context.tsgDataStore.edit { it[Keys.SELECTED_TABLE_ID] = id }
    }

    suspend fun setAutoRefresh(enabled: Boolean) {
        context.tsgDataStore.edit { it[Keys.AUTO_REFRESH] = enabled }
    }

    suspend fun setPollIntervalSec(seconds: Int) {
        context.tsgDataStore.edit { it[Keys.POLL_INTERVAL_SEC] = seconds.coerceIn(2, 30) }
    }

    suspend fun saveConnectionConfig(apiUrl: String, bearerToken: String) {
        context.tsgDataStore.edit {
            it[Keys.API_URL] = apiUrl.trim()
            it[Keys.BEARER_TOKEN] = bearerToken.trim().removeSurrounding("\"")
        }
    }

    suspend fun saveSessionAuth(cookie: String, token: String?) {
        context.tsgDataStore.edit {
            it[Keys.SESSION_COOKIE] = cookie.trim()
            if (!token.isNullOrBlank()) {
                it[Keys.BEARER_TOKEN] = token.trim().removeSurrounding("\"")
            }
        }
    }

    suspend fun clearAuth() {
        context.tsgDataStore.edit {
            it[Keys.SESSION_COOKIE] = ""
            it[Keys.BEARER_TOKEN] = ""
        }
    }
}
