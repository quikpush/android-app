// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.settings

import com.quikpush.android.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * @brief Theme choice. Stored by [value].
 */
enum class ThemeMode(val value: Int)
{
    SYSTEM(0),
    LIGHT(1),
    DARK(2);

    companion object
    {
        fun fromValue(value: Int): ThemeMode = entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}

/**
 * @brief Settings related to Urls.
 */
data class Urls(
    val pushServer: String = BuildConfig.PUSH_SERVER_URL,
    val authServer: String = BuildConfig.AUTH_SERVER_URL,
    val debugServerUrl: String = DEFAULT_DEBUG_URL
)
{
    companion object
    {
        const val DEFAULT_DEBUG_URL: String = "http://10.0.0.1:8080"

        /**
         * @brief Trims a server URL typed by the user.
         * @return The URL without trailing slashes, or null when it is not a valid http(s) URL.
         */
        fun normalize(url: String): String? = url.trim().trimEnd('/').takeIf { it.toHttpUrlOrNull() != null }
    }
}

/**
 * @brief User settings.
 * @param themeMode Light, dark or follow the system.
 * @param pureBlack Use a black background in dark mode (OLED).
 * @param quietHours Quiet hours schedule.
 * @param retentionDays Messages older than this are deleted; 0 keeps them forever.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pureBlack: Boolean = false,
    val quietHours: QuietHours = QuietHours(),
    val retentionDays: Int = DEFAULT_RETENTION_DAYS,
    val debugServer: Boolean = false,
    val urls: Urls = Urls()
)
{
    companion object
    {
        const val DEFAULT_RETENTION_DAYS: Int = 30
        val RETENTION_CHOICES: List<Int> = listOf(1, 7, 30, 90, 365, 0)
    }
}
