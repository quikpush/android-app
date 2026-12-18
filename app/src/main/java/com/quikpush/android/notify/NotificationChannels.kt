// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.notify

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.quikpush.android.R
import com.quikpush.android.data.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * @brief Android notification channels: one group per message channel, with one channel per priority inside it
 * (ADR 0002), so users can tune each combination in the system settings.
 */
@Singleton
class NotificationChannels @Inject constructor(@ApplicationContext private val context: Context)
{
    private val manager: NotificationManager = context.getSystemService(NotificationManager::class.java)

    /**
     * @brief Creates the group of [channel] and its priority channels if they do not exist yet.
     * @return The Android channel id for [channel] at [priority].
     */
    fun ensure(channel: String, priority: Priority): String
    {
        val groupId: String = groupId(channel)
        if (manager.getNotificationChannelGroup(groupId) == null)
        {
            manager.createNotificationChannelGroup(NotificationChannelGroup(groupId, displayName(channel)))
        }

        val channelId: String = channelId(channel, priority)
        if (manager.getNotificationChannel(channelId) == null)
        {
            manager.createNotificationChannels(Priority.entries.map { create(channel, it, groupId) })
        }

        return channelId
    }

    private fun create(channel: String, priority: Priority, groupId: String): NotificationChannel
    {
        val importance: Int = when (priority)
        {
            Priority.MIN -> NotificationManager.IMPORTANCE_MIN
            Priority.LOW -> NotificationManager.IMPORTANCE_LOW
            Priority.DEFAULT -> NotificationManager.IMPORTANCE_DEFAULT
            Priority.HIGH -> NotificationManager.IMPORTANCE_HIGH
            Priority.URGENT -> NotificationManager.IMPORTANCE_HIGH
        }
        val name: String = context.getString(priorityLabel(priority))
        val androidChannel = NotificationChannel(channelId(channel, priority), name, importance)
        androidChannel.group = groupId
        androidChannel.description = context.getString(R.string.notification_channel_description, displayName(channel), name)
        androidChannel.setShowBadge(priority != Priority.MIN)
        if (priority == Priority.URGENT)
        {
            val attributes: AudioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            androidChannel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), attributes)
            androidChannel.enableVibration(true)
            androidChannel.vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 600)
            androidChannel.enableLights(true)
            // Only honoured when the user grants Do Not Disturb access to the app.
            androidChannel.setBypassDnd(true)
        }

        return androidChannel
    }

    companion object
    {
        fun groupId(channel: String): String = "group:$channel"

        fun channelId(channel: String, priority: Priority): String = "msg:$channel:${priority.value}"

        fun displayName(channel: String): String = channel.replaceFirstChar { it.titlecase() }

        fun priorityLabel(priority: Priority): Int
        {
            return when (priority)
            {
                Priority.MIN -> R.string.priority_min
                Priority.LOW -> R.string.priority_low
                Priority.DEFAULT -> R.string.priority_default
                Priority.HIGH -> R.string.priority_high
                Priority.URGENT -> R.string.priority_urgent
            }
        }
    }
}
