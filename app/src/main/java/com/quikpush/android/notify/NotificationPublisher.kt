// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.notify

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.quikpush.android.R
import com.quikpush.android.data.Message
import com.quikpush.android.data.MessageRepository
import com.quikpush.android.data.Priority
import com.quikpush.android.settings.QuietHours
import com.quikpush.android.settings.SettingsRepository
import com.quikpush.android.ui.MainActivity
import com.quikpush.android.ui.markdown.MarkdownParser
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * @brief Shows, groups and removes message notifications, applying channel mutes, quiet hours and urgent repeats.
 */
@Singleton
class NotificationPublisher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val channels: NotificationChannels,
    private val repository: MessageRepository,
    private val settings: SettingsRepository,
    private val urgentScheduler: UrgentRepeatScheduler
)
{
    private val manager: NotificationManagerCompat = NotificationManagerCompat.from(context)

    /**
     * @brief Shows a notification for [message] unless its channel is muted.
     * @param isRepeat True when an urgent message alerts again.
     * @return Whether a notification was posted.
     */
    suspend fun publish(message: Message, isRepeat: Boolean): Boolean
    {
        val now: Long = System.currentTimeMillis()
        if (!canPost() || repository.getMutedUntil(message.channel) > now)
        {
            return false
        }

        val quietHours: QuietHours = settings.current().quietHours
        val minuteOfDay: Int = LocalTime.now().let { it.hour * 60 + it.minute }
        val isSilent: Boolean = message.priority != Priority.URGENT && quietHours.isQuietAt(minuteOfDay)
        val channelId: String = channels.ensure(message.channel, message.priority)
        val body: String = MarkdownParser.toPlainText(message.body)
        val builder: NotificationCompat.Builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setColor(ContextCompat.getColor(context, R.color.brand))
            .setContentTitle(message.title ?: body.lineSequence().first())
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSubText(NotificationChannels.displayName(message.channel))
            .setWhen(message.sentAt)
            .setShowWhen(true)
            .setAutoCancel(true)
            .setSilent(isSilent)
            .setGroup(NotificationChannels.groupId(message.channel))
            .setCategory(if (message.priority == Priority.URGENT) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(openMessageIntent(message.id))

        val readLabel: Int = if (message.priority == Priority.URGENT) R.string.action_acknowledge else R.string.action_mark_read
        builder.addAction(R.drawable.ic_stat_notify, context.getString(readLabel), actionIntent(NotificationActionReceiver.ACTION_MARK_READ, message.id))
        if (message.url != null)
        {
            builder.addAction(R.drawable.ic_stat_notify, message.urlTitle ?: context.getString(R.string.action_open_link), openUrlIntent(message.id, message.url))
        }

        builder.addAction(R.drawable.ic_stat_notify, context.getString(R.string.action_copy), actionIntent(NotificationActionReceiver.ACTION_COPY, message.id))

        if (isRepeat)
        {
            builder.setOnlyAlertOnce(false)
        }

        notifySafely(notificationId(message.id), builder.build())
        updateSummary(message.channel)
        return true
    }

    /**
     * @brief Starts repeating an urgent message until it is acknowledged (ADR 0002).
     */
    fun scheduleUrgentRepeat(message: Message, retrySeconds: Long, expireSeconds: Long)
    {
        if (message.priority == Priority.URGENT && expireSeconds > 0)
        {
            urgentScheduler.schedule(message.id, retrySeconds, System.currentTimeMillis() + expireSeconds * 1000)
        }
    }

    /**
     * @brief Removes the notifications of messages that were read, acknowledged or deleted, and stops their repeats.
     * @param ids Message ids.
     * @param channelNames Channels whose summaries need updating, or empty to update all.
     */
    suspend fun dismiss(ids: List<Long>, channelNames: Collection<String>)
    {
        for (id in ids)
        {
            manager.cancel(notificationId(id))
            urgentScheduler.cancel(id)
        }

        for (channel in channelNames.toSet())
        {
            updateSummary(channel)
        }
    }

    /**
     * @brief Removes every notification of the app and stops all repeats.
     */
    fun dismissAll()
    {
        manager.cancelAll()
        urgentScheduler.cancelAll()
    }

    private suspend fun updateSummary(channel: String)
    {
        val summaryId: Int = summaryId(channel)
        val unread: Int = repository.unreadCountInChannel(channel)
        if (unread < 2 || !canPost())
        {
            manager.cancel(summaryId)
            return
        }

        val recent: List<Message> = repository.unreadInChannel(channel, SUMMARY_LINES)
        val name: String = NotificationChannels.displayName(channel)
        val style: NotificationCompat.InboxStyle = NotificationCompat.InboxStyle()
            .setSummaryText(context.resources.getQuantityString(R.plurals.unread_count, unread, unread))
        for (message in recent)
        {
            style.addLine(message.title ?: MarkdownParser.toPlainText(message.body))
        }

        val summary: Notification = NotificationCompat.Builder(context, channels.ensure(channel, Priority.DEFAULT))
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setColor(ContextCompat.getColor(context, R.color.brand))
            .setContentTitle(name)
            .setContentText(context.resources.getQuantityString(R.plurals.unread_count, unread, unread))
            .setStyle(style)
            .setNumber(unread)
            .setGroup(NotificationChannels.groupId(channel))
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setAutoCancel(true)
            .setContentIntent(openMessageIntent(null))
            .build()
        notifySafely(summaryId, summary)
    }

    private fun canPost(): Boolean
    {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
        {
            return true
        }

        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    private fun notifySafely(id: Int, notification: Notification)
    {
        try
        {
            manager.notify(id, notification)
        }
        catch (exception: SecurityException)
        {
            // The permission can be revoked between canPost() and here; the message is still stored and listed.
        }
    }

    private fun openMessageIntent(messageId: Long?): PendingIntent
    {
        val intent: Intent = Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (messageId != null)
        {
            intent.putExtra(MainActivity.EXTRA_MESSAGE_ID, messageId)
        }

        return PendingIntent.getActivity(context, messageId?.toInt() ?: 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun openUrlIntent(messageId: Long, url: String): PendingIntent
    {
        val intent: Intent = Intent(context, MainActivity::class.java)
            .setAction(MainActivity.ACTION_OPEN_URL)
            .setData(url.toUri())
            .putExtra(MainActivity.EXTRA_MESSAGE_ID, messageId)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, messageId.toInt(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun actionIntent(action: String, messageId: Long): PendingIntent
    {
        val intent: Intent = Intent(context, NotificationActionReceiver::class.java)
            .setAction(action)
            .putExtra(NotificationActionReceiver.EXTRA_MESSAGE_ID, messageId)
        return PendingIntent.getBroadcast(context, messageId.toInt(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    companion object
    {
        private const val SUMMARY_LINES: Int = 5

        fun notificationId(messageId: Long): Int = messageId.toInt()

        // Message ids are positive, so summaries use negative ids.
        fun summaryId(channel: String): Int = -(abs(channel.hashCode() % 1_000_000) + 1)
    }
}
