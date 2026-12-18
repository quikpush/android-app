// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quikpush.android.data.Message
import com.quikpush.android.data.MessageRepository
import com.quikpush.android.notify.NotificationPublisher
import com.quikpush.android.session.RegistrationResult
import com.quikpush.android.session.SessionRepository
import com.quikpush.android.settings.AppSettings
import com.quikpush.android.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * @brief Session state shown by the root of the UI.
 */
sealed interface SessionUiState
{
    data object Loading : SessionUiState
    data object SignedOut : SessionUiState
    data class SignedIn(val username: String) : SessionUiState
}

/**
 * @brief App-wide state: theme, session, device registration and messages opened from notifications.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val sessionRepository: SessionRepository,
    private val messageRepository: MessageRepository,
    private val publisher: NotificationPublisher
) : ViewModel()
{
    private val _registration = MutableStateFlow<RegistrationResult?>(null)
    private val _pendingMessageId = MutableStateFlow<Long?>(null)

    val settings: StateFlow<AppSettings?> = settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val session: StateFlow<SessionUiState> = sessionRepository.username
        .map { name -> if (name == null) SessionUiState.SignedOut else SessionUiState.SignedIn(name) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionUiState.Loading)

    val sessionExpired: StateFlow<Boolean> = sessionRepository.sessionExpired

    /**
     * @brief Result of the last device registration, or null while it runs or when signed out.
     */
    val registration: StateFlow<RegistrationResult?> = _registration.asStateFlow()

    /**
     * @brief A message to open, set when the app is started from a notification.
     */
    val pendingMessageId: StateFlow<Long?> = _pendingMessageId.asStateFlow()

    val isLoading: Boolean
        get() = settings.value == null || session.value == SessionUiState.Loading

    init
    {
        // Register at every start and after every sign in (push-server README: this also keeps the device alive).
        viewModelScope.launch {
            sessionRepository.username.distinctUntilChanged().collect { name ->
                _registration.value = null
                if (name != null)
                {
                    _registration.value = sessionRepository.registerDevice()
                }
            }
        }
    }

    fun retryRegistration()
    {
        viewModelScope.launch {
            _registration.value = null
            _registration.value = sessionRepository.registerDevice()
        }
    }

    fun openMessage(id: Long)
    {
        _pendingMessageId.value = id
    }

    fun consumePendingMessage()
    {
        _pendingMessageId.value = null
    }

    /**
     * @brief Marks a message read from a notification action that opened the app.
     */
    fun acknowledge(id: Long)
    {
        viewModelScope.launch {
            val message: Message = messageRepository.getMessage(id) ?: return@launch
            messageRepository.markRead(listOf(id))
            publisher.dismiss(listOf(id), listOf(message.channel))
        }
    }
}
