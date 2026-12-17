// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.notify

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.quikpush.android.data.Message
import com.quikpush.android.data.MessageRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * @brief Alerts again for an urgent message that has not been acknowledged, then schedules the next alert until the
 * message expires.
 */
@HiltWorker
class UrgentRepeatWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted parameters: WorkerParameters,
    private val repository: MessageRepository,
    private val publisher: NotificationPublisher,
    private val scheduler: UrgentRepeatScheduler
) : CoroutineWorker(context, parameters)
{
    override suspend fun doWork(): Result
    {
        val messageId: Long = inputData.getLong(KEY_MESSAGE_ID, -1)
        val retrySeconds: Long = inputData.getLong(KEY_RETRY_SECONDS, 0)
        val expireAt: Long = inputData.getLong(KEY_EXPIRE_AT, 0)
        val message: Message? = repository.getMessage(messageId)
        if (message == null || message.isAcknowledged || System.currentTimeMillis() >= expireAt)
        {
            return Result.success()
        }

        val isPosted: Boolean = publisher.publish(message, isRepeat = true)
        if (isPosted && retrySeconds > 0)
        {
            scheduler.schedule(messageId, retrySeconds, expireAt)
        }

        return Result.success()
    }

    companion object
    {
        const val KEY_MESSAGE_ID: String = "message_id"
        const val KEY_RETRY_SECONDS: String = "retry_seconds"
        const val KEY_EXPIRE_AT: String = "expire_at"
    }
}
