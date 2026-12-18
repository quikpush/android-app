// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

/**
 * @brief The signed in account as stored on the device. The token itself is never kept here in clear.
 */
data class StoredSession(
    val username: String,
    val sessionToken: String,
    val expiresAtMillis: Long
)

/**
 * @brief Persists the session (token encrypted with [TokenCipher]) and the FCM token.
 */
@Singleton
class SessionStore @Inject constructor(@ApplicationContext context: Context, private val cipher: TokenCipher)
{
    private val dataStore: DataStore<Preferences> = context.sessionDataStore

    /**
     * @brief The signed in username, or null when signed out.
     */
    val username: Flow<String?> = dataStore.data.map { preferences ->
        if (preferences[TOKEN] != null) preferences[USERNAME] else null
    }

    /**
     * @brief Loads the session, or null when signed out or the token can no longer be decrypted.
     */
    suspend fun load(): StoredSession?
    {
        val preferences: Preferences = dataStore.data.first()
        val username: String = preferences[USERNAME] ?: return null
        val encrypted: String = preferences[TOKEN] ?: return null
        val token: ByteArray = cipher.decrypt(encrypted) ?: return null
        return StoredSession(username, String(token, Charsets.UTF_8), preferences[EXPIRES_AT] ?: 0)
    }

    suspend fun save(session: StoredSession)
    {
        val encrypted: String = cipher.encrypt(session.sessionToken.toByteArray(Charsets.UTF_8))
        dataStore.edit {
            it[USERNAME] = session.username
            it[TOKEN] = encrypted
            it[EXPIRES_AT] = session.expiresAtMillis
        }
    }

    /**
     * @brief Forgets the session but keeps the FCM token, which belongs to the app install.
     */
    suspend fun clear()
    {
        dataStore.edit {
            it.remove(TOKEN)
            it.remove(EXPIRES_AT)
        }
    }

    suspend fun fcmToken(): String? = dataStore.data.first()[FCM_TOKEN]

    suspend fun saveFcmToken(token: String)
    {
        dataStore.edit { it[FCM_TOKEN] = token }
    }

    private companion object
    {
        val USERNAME: Preferences.Key<String> = stringPreferencesKey("username")
        val TOKEN: Preferences.Key<String> = stringPreferencesKey("token")
        val EXPIRES_AT: Preferences.Key<Long> = longPreferencesKey("expires_at")
        val FCM_TOKEN: Preferences.Key<String> = stringPreferencesKey("fcm_token")
    }
}
