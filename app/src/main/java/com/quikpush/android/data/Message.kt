// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.data

/**
 * @brief A stored message as the UI and notifications see it.
 */
data class Message(
    val id: Long,
    val messageId: String?,
    val title: String?,
    val body: String,
    val priority: Priority,
    val channel: String,
    val url: String?,
    val urlTitle: String?,
    val sentAt: Long,
    val receivedAt: Long,
    val isRead: Boolean,
    val isAcknowledged: Boolean,
    val extras: Map<String, String>
)
{
    /**
     * @brief Text used to share or copy the message.
     */
    fun toShareText(): String
    {
        val builder = StringBuilder()
        if (title != null)
        {
            builder.append(title).append("\n\n")
        }

        builder.append(body)
        if (url != null)
        {
            builder.append("\n\n").append(url)
        }

        return builder.toString().trim()
    }
}

/**
 * @brief A channel with its counts and mute state.
 */
data class Channel(
    val name: String,
    val total: Int,
    val unread: Int,
    val lastSentAt: Long,
    val mutedUntil: Long
)
{
    /**
     * @brief Whether notifications for this channel are suppressed at [nowMillis].
     */
    fun isMuted(nowMillis: Long): Boolean = mutedUntil > nowMillis
}
