// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quikpush.android.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * @brief Reads and writes [AppSettings] in DataStore.
 */
@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext context: Context)
{
    private val dataStore: DataStore<Preferences> = context.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data.map { preferences -> toSettings(preferences) }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setThemeMode(mode: ThemeMode)
    {
        dataStore.edit { it[THEME_MODE] = mode.value }
    }

    suspend fun setPureBlack(enabled: Boolean)
    {
        dataStore.edit { it[PURE_BLACK] = enabled }
    }

    suspend fun setQuietHours(quietHours: QuietHours)
    {
        dataStore.edit {
            it[QUIET_ENABLED] = quietHours.isEnabled
            it[QUIET_START] = quietHours.startMinute
            it[QUIET_END] = quietHours.endMinute
        }
    }

    suspend fun setRetentionDays(days: Int)
    {
        dataStore.edit { it[RETENTION_DAYS] = days.coerceAtLeast(0) }
    }

    suspend fun setDebugServer(enabled: Boolean)
    {
        dataStore.edit { it[DEBUG_SERVER] = enabled }
    }

    suspend fun setDebugServerUrl(url: String)
    {
        // An invalid URL would make every request throw, also at app start.
        val normalized: String = Urls.normalize(url) ?: return
        dataStore.edit { it[DEBUG_SERVER_URL] = normalized }
    }

    private fun toSettings(preferences: Preferences): AppSettings
    {
        return AppSettings(
            themeMode = ThemeMode.fromValue(preferences[THEME_MODE] ?: ThemeMode.SYSTEM.value),
            pureBlack = preferences[PURE_BLACK] ?: false,
            quietHours = QuietHours(
                isEnabled = preferences[QUIET_ENABLED] ?: false,
                startMinute = preferences[QUIET_START] ?: QuietHours.DEFAULT_START,
                endMinute = preferences[QUIET_END] ?: QuietHours.DEFAULT_END
            ),
            retentionDays = preferences[RETENTION_DAYS] ?: AppSettings.DEFAULT_RETENTION_DAYS,
            debugServer = preferences[DEBUG_SERVER] ?: false,
            urls = Urls(
                pushServer = if(preferences[DEBUG_SERVER] ?: false) {
                    preferences[DEBUG_SERVER_URL] ?: Urls.DEFAULT_DEBUG_URL
                } else {
                    BuildConfig.PUSH_SERVER_URL
                },
                authServer = if(preferences[DEBUG_SERVER] ?: false) {
                    preferences[DEBUG_SERVER_URL] ?: Urls.DEFAULT_DEBUG_URL
                } else {
                    BuildConfig.AUTH_SERVER_URL
                },
                debugServerUrl = preferences[DEBUG_SERVER_URL] ?: Urls.DEFAULT_DEBUG_URL
            )
        )
    }

    private companion object
    {
        val THEME_MODE: Preferences.Key<Int> = intPreferencesKey("theme_mode")
        val PURE_BLACK: Preferences.Key<Boolean> = booleanPreferencesKey("pure_black")
        val QUIET_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("quiet_enabled")
        val QUIET_START: Preferences.Key<Int> = intPreferencesKey("quiet_start")
        val QUIET_END: Preferences.Key<Int> = intPreferencesKey("quiet_end")
        val RETENTION_DAYS: Preferences.Key<Int> = intPreferencesKey("retention_days")

        val DEBUG_SERVER: Preferences.Key<Boolean> = booleanPreferencesKey("debug_server_enabled")

        val DEBUG_SERVER_URL: Preferences.Key<String> = stringPreferencesKey("debug_server_url")
    }
}
