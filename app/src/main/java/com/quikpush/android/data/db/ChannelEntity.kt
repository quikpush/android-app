// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * @brief Per-channel settings. Channels themselves come from the messages (ADR 0002); a row exists only once the
 * user changed something.
 * @param name Channel name.
 * @param mutedUntil Epoch milliseconds until which notifications are suppressed; 0 when not muted.
 */
@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val name: String,
    val mutedUntil: Long
)
{
    companion object
    {
        const val MUTED_FOREVER: Long = Long.MAX_VALUE
    }
}

/**
 * @brief Message counts of one channel.
 */
data class ChannelCounts(
    val channel: String,
    val total: Int,
    val unread: Int,
    val lastSentAt: Long
)
