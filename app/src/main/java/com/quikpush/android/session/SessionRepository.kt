// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.session

import com.quikpush.android.network.ApiException
import com.quikpush.android.network.AuthApi
import com.quikpush.android.network.DeviceApi
import com.quikpush.android.push.PushTokenProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * @brief Result of registering this device with the push server.
 */
sealed interface RegistrationResult
{
    data object Registered : RegistrationResult
    data object PushUnavailable : RegistrationResult
    data object SessionExpired : RegistrationResult
    data class Failed(val reason: String) : RegistrationResult
}

/**
 * @brief Sign in, sign out and device registration (ADR 0003).
 */
@Singleton
class SessionRepository @Inject constructor(
    private val store: SessionStore,
    private val authApi: AuthApi,
    private val deviceApi: DeviceApi,
    private val tokenProvider: PushTokenProvider
)
{
    private val _sessionExpired = MutableStateFlow(false)

    /**
     * @brief The signed in username, or null.
     */
    val username: Flow<String?> = store.username

    /**
     * @brief True after the server rejected the session, until the next sign in.
     */
    val sessionExpired: StateFlow<Boolean> = _sessionExpired.asStateFlow()

    /**
     * @brief Signs in. The device is registered by whoever observes [username] becoming non-null (MainViewModel), the
     * same path as at every app start.
     * @throws ApiException For a rejected login (401) or a server error.
     * @throws IOException When the auth service cannot be reached.
     */
    suspend fun login(username: String, password: CharArray)
    {
        // The HTTP body needs a String; this copy lives only for the duration of the call.
        val response: AuthApi.LoginResponse = authApi.login(username.trim(), String(password))
        val expiresAtMillis: Long = (response.expiresAt ?: 0) * 1000
        store.save(StoredSession(username.trim(), response.sessionToken, expiresAtMillis))
        _sessionExpired.value = false
    }

    /**
     * @brief Unregisters the device and ends the session. Server errors are ignored so the user can always sign out.
     */
    suspend fun logout()
    {
        val session: StoredSession? = store.load()
        if (session != null)
        {
            val deviceToken: String? = store.fcmToken()
            try
            {
                if (deviceToken != null)
                {
                    deviceApi.unregister(session.sessionToken, deviceToken)
                }

                authApi.logout(session.sessionToken)
            }
            catch (exception: IOException)
            {
                // Signing out locally must work offline; the server expires the device and session on its own.
            }
        }

        store.clear()
    }

    /**
     * @brief Called when FCM issues a new token: stores it and registers it if signed in.
     */
    suspend fun onNewPushToken(token: String): RegistrationResult
    {
        store.saveFcmToken(token)
        return registerDevice()
    }

    /**
     * @brief Registers (or refreshes) this device with the push server. Called at every app start.
     */
    suspend fun registerDevice(): RegistrationResult
    {
        val session: StoredSession = store.load() ?: return RegistrationResult.SessionExpired
        val deviceToken: String = tokenProvider.fetchToken() ?: store.fcmToken() ?: return RegistrationResult.PushUnavailable
        store.saveFcmToken(deviceToken)
        return try
        {
            deviceApi.register(session.sessionToken, deviceToken)
            RegistrationResult.Registered
        }
        catch (exception: ApiException)
        {
            if (exception.isUnauthorized)
            {
                expireSession()
                RegistrationResult.SessionExpired
            }
            else
            {
                RegistrationResult.Failed(exception.message ?: exception.statusCode.toString())
            }
        }
        catch (exception: IOException)
        {
            RegistrationResult.Failed(exception.message ?: exception.javaClass.simpleName)
        }
    }

    private suspend fun expireSession()
    {
        store.clear()
        _sessionExpired.value = true
    }
}
