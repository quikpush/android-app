// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quikpush.android.data.Channel
import com.quikpush.android.data.Message
import com.quikpush.android.data.MessageRepository
import com.quikpush.android.data.db.MessageEntity
import com.quikpush.android.notify.NotificationPublisher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel as EventChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * @brief One-off events for the message list (snackbars).
 */
sealed interface MessagesEvent
{
    data class Deleted(val count: Int, val rows: List<MessageEntity>) : MessagesEvent
}

/**
 * @brief Message list: filtering by channel and text, selection, read state and deletion with undo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MessagesViewModel @Inject constructor(
    private val repository: MessageRepository,
    private val publisher: NotificationPublisher
) : ViewModel()
{
    private val _query = MutableStateFlow("")
    private val _channelFilter = MutableStateFlow<String?>(null)
    private val _selection = MutableStateFlow<Set<Long>>(emptySet())
    private val events = EventChannel<MessagesEvent>(EventChannel.BUFFERED)

    val query: StateFlow<String> = _query.asStateFlow()
    val channelFilter: StateFlow<String?> = _channelFilter.asStateFlow()
    val selection: StateFlow<Set<Long>> = _selection.asStateFlow()
    val eventFlow: Flow<MessagesEvent> = events.receiveAsFlow()

    /**
     * @brief Null until the first query returns, so the screen can tell loading from empty.
     */
    val messages: StateFlow<List<Message>?> = combine(_channelFilter, _query) { channel, query -> channel to query }
        .flatMapLatest { (channel, query) -> repository.observeMessages(channel, query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val channels: StateFlow<List<Channel>> = repository.observeChannels().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val unreadCount: StateFlow<Int> = repository.observeUnreadCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    fun setQuery(value: String)
    {
        _query.value = value
    }

    fun setChannelFilter(channel: String?)
    {
        _channelFilter.value = channel
        _selection.value = emptySet()
    }

    fun toggleSelection(id: Long)
    {
        _selection.update { if (id in it) it - id else it + id }
    }

    fun selectAll()
    {
        _selection.value = messages.value?.map { it.id }?.toSet() ?: emptySet()
    }

    fun clearSelection()
    {
        _selection.value = emptySet()
    }

    fun selectedMessages(): List<Message> = messages.value?.filter { it.id in _selection.value } ?: emptyList()

    fun markRead(ids: Collection<Long>)
    {
        viewModelScope.launch {
            val list: List<Long> = ids.toList()
            val channels: List<String> = repository.getMessages(list).map { it.channel }
            repository.markRead(list)
            publisher.dismiss(list, channels)
            _selection.value = emptySet()
        }
    }

    fun markUnread(ids: Collection<Long>)
    {
        viewModelScope.launch {
            repository.markUnread(ids.toList())
            _selection.value = emptySet()
        }
    }

    fun markAllRead()
    {
        viewModelScope.launch {
            val ids: List<Long> = repository.markAllRead(_channelFilter.value)
            publisher.dismiss(ids, channels.value.map { it.name })
        }
    }

    fun delete(ids: Collection<Long>)
    {
        viewModelScope.launch {
            val rows: List<MessageEntity> = repository.delete(ids.toList())
            publisher.dismiss(rows.map { it.id }, rows.map { it.channel })
            _selection.value = emptySet()
            if (rows.isNotEmpty())
            {
                events.send(MessagesEvent.Deleted(rows.size, rows))
            }
        }
    }

    fun undoDelete(rows: List<MessageEntity>)
    {
        viewModelScope.launch { repository.restore(rows) }
    }

    fun clearAll()
    {
        viewModelScope.launch {
            val channel: String? = _channelFilter.value
            val ids: List<Long> = repository.deleteAll(channel)
            if (channel == null)
            {
                publisher.dismissAll()
            }
            else
            {
                publisher.dismiss(ids, listOf(channel))
            }
        }
    }

    private companion object
    {
        const val STOP_TIMEOUT_MILLIS: Long = 5_000
    }
}
