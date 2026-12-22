// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.network

import android.content.Context
import android.provider.Settings
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.quikpush.android.settings.AppSettings

/**
 * @brief Client of the push server device API (push-server README, `/v1/devices`).
 * @param http JSON HTTP helper.
 * @param settings Application settings.
 */
class DeviceApi(private val context: Context, private val http: JsonHttp, private val settings: suspend () -> AppSettings)
{
    fun getDeviceName() : String?
    {
        val deviceName = Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
        return deviceName
    }

    /**
     * @brief Registers or refreshes this device's FCM token for the signed-in user. Called at every app start so the
     * server does not expire the device.
     */
    suspend fun register(sessionToken: String, deviceToken: String)
    {
        http.send("PUT", "${settings().urls.pushServer}/v1/devices", sessionToken, http.json.encodeToString(DeviceBody(getDeviceName(), deviceToken, PLATFORM)))
    }

    /**
     * @brief Removes this device; a 404 (already gone) counts as success.
     */
    suspend fun unregister(sessionToken: String, deviceToken: String)
    {
        try
        {
            http.send("DELETE", "${settings().urls.pushServer}/v1/devices", sessionToken, http.json.encodeToString(DeviceBody(getDeviceName(), deviceToken, null)))
        }
        catch (exception: ApiException)
        {
            if (exception.statusCode != 404)
            {
                throw exception
            }
        }
    }

    @Serializable
    private data class DeviceBody(
        @SerialName("device_name") val deviceName: String?,
        @SerialName("device_token") val deviceToken: String,
        val platform: String?
    )

    private companion object
    {
        const val PLATFORM: String = "android"
    }
}
