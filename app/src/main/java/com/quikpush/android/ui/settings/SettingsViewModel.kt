// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quikpush.android.notify.NotificationPublisher
import com.quikpush.android.notify.RetentionWorker
import com.quikpush.android.session.SessionRepository
import com.quikpush.android.settings.AppSettings
import com.quikpush.android.settings.QuietHours
import com.quikpush.android.settings.SettingsRepository
import com.quikpush.android.settings.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val sessionRepository: SessionRepository,
    private val publisher: NotificationPublisher
) : ViewModel()
{
    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val username: StateFlow<String?> = sessionRepository.username.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setThemeMode(mode: ThemeMode)
    {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setPureBlack(enabled: Boolean)
    {
        viewModelScope.launch { settingsRepository.setPureBlack(enabled) }
    }

    fun setQuietHours(quietHours: QuietHours)
    {
        viewModelScope.launch { settingsRepository.setQuietHours(quietHours) }
    }

    fun setRetentionDays(days: Int)
    {
        viewModelScope.launch {
            settingsRepository.setRetentionDays(days)
            RetentionWorker.runNow(context)
        }
    }

    fun setDebugServerUrl(url: String)
    {
        viewModelScope.launch { settingsRepository.setDebugServerUrl(url) }
    }

    fun logout()
    {
        viewModelScope.launch {
            sessionRepository.logout()
            publisher.dismissAll()
        }
    }

    fun setDebugServer(enabled: Boolean)
    {
        viewModelScope.launch { settingsRepository.setDebugServer(enabled) }
    }
}
