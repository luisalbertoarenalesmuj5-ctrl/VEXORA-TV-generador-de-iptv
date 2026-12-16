package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "vexora_settings")

data class VexoraSettings(
    val hideInactiveLinks: Boolean = false,
    val autoVerifyResults: Boolean = true,
    val verificationTimeoutSeconds: Long = 7L
)

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val HIDE_INACTIVE = booleanPreferencesKey("hide_inactive_links")
        val AUTO_VERIFY = booleanPreferencesKey("auto_verify_results")
        val TIMEOUT_SECONDS = longPreferencesKey("verification_timeout_seconds")
    }

    val settingsFlow: Flow<VexoraSettings> = context.dataStore.data.map { prefs ->
        VexoraSettings(
            hideInactiveLinks = prefs[Keys.HIDE_INACTIVE] ?: false,
            autoVerifyResults = prefs[Keys.AUTO_VERIFY] ?: true,
            verificationTimeoutSeconds = prefs[Keys.TIMEOUT_SECONDS] ?: 7L
        )
    }

    suspend fun setHideInactiveLinks(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_INACTIVE] = hide }
    }

    suspend fun setAutoVerifyResults(autoVerify: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_VERIFY] = autoVerify }
    }

    suspend fun setVerificationTimeoutSeconds(seconds: Long) {
        context.dataStore.edit { it[Keys.TIMEOUT_SECONDS] = seconds.coerceIn(4L, 15L) }
    }
}
