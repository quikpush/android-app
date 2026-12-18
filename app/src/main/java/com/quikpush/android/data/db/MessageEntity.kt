// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * @brief A received message as stored on the device.
 *
 * [messageId] is the sender's id and is unique when present, so a message delivered twice is stored once.
 */
@Entity(tableName = "messages", indices = [Index(value = ["messageId"], unique = true), Index(value = ["channel"]), Index(value = ["sentAt"])])
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageId: String?,
    val title: String?,
    val body: String,
    val priority: Int,
    val channel: String,
    val url: String?,
    val urlTitle: String?,
    val sentAt: Long,
    val receivedAt: Long,
    @ColumnInfo(defaultValue = "0") val isRead: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isAcknowledged: Boolean = false,
    val extrasJson: String
)
