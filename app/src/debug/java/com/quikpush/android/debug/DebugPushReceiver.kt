// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.quikpush.android.di.ApplicationScope
import com.quikpush.android.push.PushHandler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * @brief Debug builds only: feeds a fake push message through the same path as FCM, so the app can be tried without
 * Firebase or a server. Every string extra becomes a data key:
 *
 * `adb shell am broadcast -n com.quikpush.android.debug/com.quikpush.android.debug.DebugPushReceiver --es title Hi --es message "**Hello**" --es priority 4 --es channel servers`
 */
@AndroidEntryPoint
class DebugPushReceiver : BroadcastReceiver()
{
    @Inject
    lateinit var pushHandler: PushHandler

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent)
    {
        val extras: android.os.Bundle = intent.extras ?: return
        val data: Map<String, String> = extras.keySet().mapNotNull { key -> extras.getString(key)?.let { key to it } }.toMap()
        val pending: PendingResult = goAsync()
        scope.launch {
            try
            {
                pushHandler.handle(data)
            }
            finally
            {
                pending.finish()
            }
        }
    }
}
