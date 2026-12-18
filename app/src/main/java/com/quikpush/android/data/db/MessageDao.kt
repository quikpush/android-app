// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * @brief Access to stored messages and channel settings.
 */
@Dao
interface MessageDao
{
    /**
     * @brief Inserts a message, ignoring it when its messageId is already stored.
     * @return The new row id, or -1 for a duplicate.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restore(messages: List<MessageEntity>)

    @Query(
        """
        SELECT * FROM messages
        WHERE (:channel IS NULL OR channel = :channel)
          AND (:pattern = '' OR title LIKE :pattern ESCAPE '\' OR body LIKE :pattern ESCAPE '\')
        ORDER BY sentAt DESC, id DESC
        """
    )
    fun observe(channel: String?, pattern: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE id = :id")
    fun observeById(id: Long): Flow<MessageEntity?>

    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun getById(id: Long): MessageEntity?

    @Query("SELECT * FROM messages WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE channel = :channel AND isRead = 0 ORDER BY sentAt DESC LIMIT :limit")
    suspend fun unreadInChannel(channel: String, limit: Int): List<MessageEntity>

    @Query("SELECT COUNT(*) FROM messages WHERE channel = :channel AND isRead = 0")
    suspend fun unreadCountInChannel(channel: String): Int

    @Query("SELECT COUNT(*) FROM messages WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT channel, COUNT(*) AS total, SUM(CASE WHEN isRead = 0 THEN 1 ELSE 0 END) AS unread, MAX(sentAt) AS lastSentAt FROM messages GROUP BY channel ORDER BY channel")
    fun observeChannelCounts(): Flow<List<ChannelCounts>>

    @Query("UPDATE messages SET isRead = 1, isAcknowledged = 1 WHERE id IN (:ids)")
    suspend fun markRead(ids: List<Long>)

    @Query("UPDATE messages SET isRead = 0 WHERE id IN (:ids)")
    suspend fun markUnread(ids: List<Long>)

    @Query("UPDATE messages SET isRead = 1, isAcknowledged = 1 WHERE (:channel IS NULL OR channel = :channel)")
    suspend fun markAllRead(channel: String?)

    @Query("SELECT id FROM messages WHERE isRead = 0 AND (:channel IS NULL OR channel = :channel)")
    suspend fun unreadIds(channel: String?): List<Long>

    @Query("DELETE FROM messages WHERE id IN (:ids)")
    suspend fun delete(ids: List<Long>)

    @Query("DELETE FROM messages WHERE (:channel IS NULL OR channel = :channel)")
    suspend fun deleteAll(channel: String?)

    @Query("SELECT id FROM messages WHERE (:channel IS NULL OR channel = :channel)")
    suspend fun ids(channel: String?): List<Long>

    @Query("DELETE FROM messages WHERE sentAt < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long): Int

    @Query("SELECT * FROM channels")
    fun observeChannelSettings(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE name = :name")
    suspend fun getChannel(name: String): ChannelEntity?

    @Upsert
    suspend fun upsertChannel(channel: ChannelEntity)
}
