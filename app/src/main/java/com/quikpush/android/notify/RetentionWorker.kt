// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.notify

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.quikpush.android.data.MessageRepository
import com.quikpush.android.settings.SettingsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * @brief Deletes messages older than the retention setting. Runs daily and after the setting changes.
 */
@HiltWorker
class RetentionWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted parameters: WorkerParameters,
    private val repository: MessageRepository,
    private val settings: SettingsRepository
) : CoroutineWorker(context, parameters)
{
    override suspend fun doWork(): Result
    {
        val days: Int = settings.current().retentionDays
        if (days > 0)
        {
            repository.deleteOlderThan(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days.toLong()))
        }

        return Result.success()
    }

    companion object
    {
        private const val PERIODIC_NAME: String = "retention"
        private const val NOW_NAME: String = "retention-now"

        /**
         * @brief Schedules the daily run; keeps an existing schedule.
         */
        fun schedule(context: Context)
        {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<RetentionWorker>(1, TimeUnit.DAYS).build())
        }

        /**
         * @brief Runs a clean up now, after the setting changed.
         */
        fun runNow(context: Context)
        {
            WorkManager.getInstance(context).enqueueUniqueWork(NOW_NAME, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<RetentionWorker>().build())
        }
    }
}
