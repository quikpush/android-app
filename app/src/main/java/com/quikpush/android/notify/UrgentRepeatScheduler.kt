// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.notify

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * @brief Schedules the repeated alerts of urgent messages with WorkManager, one unique chain per message.
 */
@Singleton
class UrgentRepeatScheduler @Inject constructor(@ApplicationContext private val context: Context)
{
    /**
     * @brief Schedules the next alert of a message.
     * @param messageId Message id.
     * @param retrySeconds Delay before the next alert.
     * @param expireAtMillis Time after which the message stops alerting.
     */
    fun schedule(messageId: Long, retrySeconds: Long, expireAtMillis: Long)
    {
        val request: OneTimeWorkRequest = OneTimeWorkRequestBuilder<UrgentRepeatWorker>()
            .setInitialDelay(retrySeconds, TimeUnit.SECONDS)
            .setInputData(workDataOf(UrgentRepeatWorker.KEY_MESSAGE_ID to messageId, UrgentRepeatWorker.KEY_RETRY_SECONDS to retrySeconds, UrgentRepeatWorker.KEY_EXPIRE_AT to expireAtMillis))
            .addTag(TAG)
            .build()
        // APPEND_OR_REPLACE lets a running worker queue its successor without cancelling itself.
        WorkManager.getInstance(context).enqueueUniqueWork(workName(messageId), ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    fun cancel(messageId: Long)
    {
        WorkManager.getInstance(context).cancelUniqueWork(workName(messageId))
    }

    fun cancelAll()
    {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG)
    }

    private fun workName(messageId: Long): String = "urgent-$messageId"

    private companion object
    {
        const val TAG: String = "urgent-repeat"
    }
}
