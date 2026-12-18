// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.push

import com.quikpush.android.data.Message
import com.quikpush.android.data.MessageRepository
import com.quikpush.android.notify.NotificationPublisher
import javax.inject.Inject
import javax.inject.Singleton

/**
 * @brief Stores an incoming push data map and notifies about it. Shared by the FCM service and the debug receiver.
 */
@Singleton
class PushHandler @Inject constructor(
    private val repository: MessageRepository,
    private val publisher: NotificationPublisher
)
{
    /**
     * @brief Handles one data message.
     * @param data The FCM data map.
     * @return The stored message, or null when the payload was empty or a duplicate.
     */
    suspend fun handle(data: Map<String, String>): Message?
    {
        val now: Long = System.currentTimeMillis()
        val payload: PushPayload = PushPayloadParser.parse(data, now) ?: return null
        val message: Message = repository.insert(payload, now) ?: return null
        val isPosted: Boolean = publisher.publish(message, isRepeat = false)
        if (isPosted)
        {
            publisher.scheduleUrgentRepeat(message, payload.retrySeconds, payload.expireSeconds)
        }

        return message
    }
}
