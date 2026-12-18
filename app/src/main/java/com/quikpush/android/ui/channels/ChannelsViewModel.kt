// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.channels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quikpush.android.data.Channel
import com.quikpush.android.data.MessageRepository
import com.quikpush.android.data.db.ChannelEntity
import com.quikpush.android.notify.NotificationPublisher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * @brief How long to mute a channel.
 */
enum class MuteDuration
{
    ONE_HOUR,
    EIGHT_HOURS,
    UNTIL_TOMORROW,
    FOREVER
}

@HiltViewModel
class ChannelsViewModel @Inject constructor(
    private val repository: MessageRepository,
    private val publisher: NotificationPublisher
) : ViewModel()
{
    val channels: StateFlow<List<Channel>> = repository.observeChannels().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun mute(channel: String, duration: MuteDuration)
    {
        val now: Long = System.currentTimeMillis()
        val until: Long = when (duration)
        {
            MuteDuration.ONE_HOUR -> now + TimeUnit.HOURS.toMillis(1)
            MuteDuration.EIGHT_HOURS -> now + TimeUnit.HOURS.toMillis(8)
            MuteDuration.UNTIL_TOMORROW -> LocalDate.now().plusDays(1).atTime(LocalTime.of(MORNING_HOUR, 0)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            MuteDuration.FOREVER -> ChannelEntity.MUTED_FOREVER
        }
        viewModelScope.launch { repository.setMutedUntil(channel, until) }
    }

    fun unmute(channel: String)
    {
        viewModelScope.launch { repository.setMutedUntil(channel, 0) }
    }

    fun markAllRead(channel: String)
    {
        viewModelScope.launch {
            val ids: List<Long> = repository.markAllRead(channel)
            publisher.dismiss(ids, listOf(channel))
        }
    }

    fun deleteAll(channel: String)
    {
        viewModelScope.launch {
            val ids: List<Long> = repository.deleteAll(channel)
            publisher.dismiss(ids, listOf(channel))
        }
    }

    private companion object
    {
        const val MORNING_HOUR: Int = 8
    }
}
