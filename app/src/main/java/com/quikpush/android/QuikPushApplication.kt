// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.quikpush.android.notify.RetentionWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * @brief Application entry point: sets up Hilt and WorkManager and schedules the retention clean up.
 */
@HiltAndroidApp
class QuikPushApplication : Application(), Configuration.Provider
{
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate()
    {
        super.onCreate()
        RetentionWorker.schedule(this)
    }
}
