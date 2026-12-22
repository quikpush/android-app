// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.quikpush.android.settings.AppSettings
import com.quikpush.android.settings.SettingsRepository

/**
 * @brief Client of the auth service login contract defined in ADR 0003.
 * @param http JSON HTTP helper.
 * @param settings Application settings.
 */
class AuthApi(private val http: JsonHttp, private val settings: suspend () -> AppSettings)
{
    /**
     * @brief Exchanges a username and password for a session token.
     * @return The session.
     * @throws ApiException 401 for wrong credentials, other codes for server errors.
     */
    suspend fun login(username: String, password: String): LoginResponse
    {
        val body: String = http.json.encodeToString(LoginRequest(username, password))
        val text: String = http.send("POST", "${settings().urls.authServer}/v1/auth/login", null, body)
        return http.json.decodeFromString<LoginResponse>(text)
    }

    /**
     * @brief Ends a session on the server.
     */
    suspend fun logout(sessionToken: String)
    {
        http.send("POST", "${settings().urls.authServer}/v1/auth/logout", sessionToken, "")
    }

    @Serializable
    private data class LoginRequest(val username: String, val password: String)

    /**
     * @brief Login result.
     * @param sessionToken Opaque bearer token for the push server and auth service.
     * @param expiresAt Expiry in Unix seconds, or null when the server does not say.
     */
    @Serializable
    data class LoginResponse(
        @SerialName("session_token") val sessionToken: String,
        @SerialName("expires_at") val expiresAt: Long? = null
    )
}
