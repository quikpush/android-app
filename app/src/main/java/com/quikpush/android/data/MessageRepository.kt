// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.data

import com.quikpush.android.data.db.ChannelCounts
import com.quikpush.android.data.db.ChannelEntity
import com.quikpush.android.data.db.MessageDao
import com.quikpush.android.data.db.MessageEntity
import com.quikpush.android.push.PushPayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * @brief Stores and queries received messages and per-channel settings.
 */
@Singleton
class MessageRepository @Inject constructor(private val dao: MessageDao)
{
    private val json: Json = Json { ignoreUnknownKeys = true }

    /**
     * @brief Observes messages, newest first.
     * @param channel Only this channel, or all when null.
     * @param query Text that the title or body must contain; empty for no filter.
     */
    fun observeMessages(channel: String?, query: String): Flow<List<Message>>
    {
        return dao.observe(channel, toLikePattern(query)).map { rows -> rows.map { toMessage(it) } }
    }

    fun observeMessage(id: Long): Flow<Message?> = dao.observeById(id).map { row -> row?.let { toMessage(it) } }

    fun observeUnreadCount(): Flow<Int> = dao.observeUnreadCount()

    /**
     * @brief Observes every channel that has messages or settings, with counts and mute state.
     */
    fun observeChannels(): Flow<List<Channel>>
    {
        return combine(dao.observeChannelCounts(), dao.observeChannelSettings()) { counts: List<ChannelCounts>, settings: List<ChannelEntity> ->
            val mutedByName: Map<String, Long> = settings.associate { it.name to it.mutedUntil }
            val names: Set<String> = counts.map { it.channel }.toSet() + mutedByName.keys
            names.sorted().map { name ->
                val count: ChannelCounts? = counts.firstOrNull { it.channel == name }
                Channel(name, count?.total ?: 0, count?.unread ?: 0, count?.lastSentAt ?: 0, mutedByName[name] ?: 0)
            }
        }
    }

    /**
     * @brief Stores a received payload.
     * @return The stored message, or null when it duplicates one already stored.
     */
    suspend fun insert(payload: PushPayload, receivedAt: Long): Message?
    {
        val entity = MessageEntity(
            messageId = payload.messageId,
            title = payload.title,
            body = payload.message,
            priority = payload.priority.value,
            channel = payload.channel,
            url = payload.url,
            urlTitle = payload.urlTitle,
            sentAt = payload.sentAtMillis,
            receivedAt = receivedAt,
            extrasJson = json.encodeToString(payload.extras)
        )
        val rowId: Long = dao.insert(entity)
        if (rowId < 0)
        {
            return null
        }

        return toMessage(entity.copy(id = rowId))
    }

    suspend fun getMessage(id: Long): Message? = dao.getById(id)?.let { toMessage(it) }

    suspend fun getMessages(ids: List<Long>): List<Message> = dao.getByIds(ids).map { toMessage(it) }

    suspend fun unreadInChannel(channel: String, limit: Int): List<Message> = dao.unreadInChannel(channel, limit).map { toMessage(it) }

    suspend fun unreadCountInChannel(channel: String): Int = dao.unreadCountInChannel(channel)

    suspend fun markRead(ids: List<Long>) = dao.markRead(ids)

    suspend fun markUnread(ids: List<Long>) = dao.markUnread(ids)

    /**
     * @brief Marks all messages read.
     * @return The ids that were unread.
     */
    suspend fun markAllRead(channel: String?): List<Long>
    {
        val ids: List<Long> = dao.unreadIds(channel)
        dao.markAllRead(channel)
        return ids
    }

    /**
     * @brief Deletes messages and returns their rows so the deletion can be undone.
     */
    suspend fun delete(ids: List<Long>): List<MessageEntity>
    {
        val rows: List<MessageEntity> = dao.getByIds(ids)
        dao.delete(ids)
        return rows
    }

    suspend fun restore(rows: List<MessageEntity>) = dao.restore(rows)

    /**
     * @brief Deletes every message, or every message of a channel.
     * @return The ids that were deleted.
     */
    suspend fun deleteAll(channel: String?): List<Long>
    {
        val ids: List<Long> = dao.ids(channel)
        dao.deleteAll(channel)
        return ids
    }

    suspend fun deleteOlderThan(cutoffMillis: Long): Int = dao.deleteOlderThan(cutoffMillis)

    suspend fun getMutedUntil(channel: String): Long = dao.getChannel(channel)?.mutedUntil ?: 0

    suspend fun setMutedUntil(channel: String, mutedUntil: Long) = dao.upsertChannel(ChannelEntity(channel, mutedUntil))

    private fun toMessage(entity: MessageEntity): Message
    {
        val extras: Map<String, String> = try
        {
            json.decodeFromString<Map<String, String>>(entity.extrasJson)
        }
        catch (exception: IllegalArgumentException)
        {
            // Written by this app, so this only happens if the column was corrupted; show the message without extras.
            emptyMap()
        }

        return Message(
            id = entity.id,
            messageId = entity.messageId,
            title = entity.title,
            body = entity.body,
            priority = Priority.fromValue(entity.priority),
            channel = entity.channel,
            url = entity.url,
            urlTitle = entity.urlTitle,
            sentAt = entity.sentAt,
            receivedAt = entity.receivedAt,
            isRead = entity.isRead,
            isAcknowledged = entity.isAcknowledged,
            extras = extras
        )
    }

    private fun toLikePattern(query: String): String
    {
        val trimmed: String = query.trim()
        if (trimmed.isEmpty())
        {
            return ""
        }

        val escaped: String = trimmed.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        return "%$escaped%"
    }
}
