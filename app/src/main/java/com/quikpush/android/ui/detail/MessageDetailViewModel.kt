// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.quikpush.android.data.Message
import com.quikpush.android.data.MessageRepository
import com.quikpush.android.notify.NotificationPublisher
import com.quikpush.android.ui.DetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * @brief One message. Opening it marks it read and acknowledges an urgent message.
 */
@HiltViewModel
class MessageDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MessageRepository,
    private val publisher: NotificationPublisher
) : ViewModel()
{
    private val messageId: Long = savedStateHandle.toRoute<DetailRoute>().id

    val message: StateFlow<Message?> = repository.observeMessage(messageId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init
    {
        viewModelScope.launch {
            val current: Message = repository.getMessage(messageId) ?: return@launch
            repository.markRead(listOf(messageId))
            publisher.dismiss(listOf(messageId), listOf(current.channel))
        }
    }

    fun markUnread()
    {
        viewModelScope.launch { repository.markUnread(listOf(messageId)) }
    }

    fun delete(onDeleted: () -> Unit)
    {
        viewModelScope.launch {
            repository.delete(listOf(messageId))
            onDeleted()
        }
    }
}
