// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.notify

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.quikpush.android.R
import com.quikpush.android.data.Message
import com.quikpush.android.data.MessageRepository
import com.quikpush.android.di.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * @brief Handles the Mark read / Acknowledge and Copy actions of message notifications.
 */
@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver()
{
    @Inject
    lateinit var repository: MessageRepository

    @Inject
    lateinit var publisher: NotificationPublisher

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent)
    {
        val messageId: Long = intent.getLongExtra(EXTRA_MESSAGE_ID, -1)
        if (messageId < 0)
        {
            return
        }

        val pending: PendingResult = goAsync()
        scope.launch {
            try
            {
                val message: Message? = repository.getMessage(messageId)
                if (message != null)
                {
                    when (intent.action)
                    {
                        ACTION_MARK_READ ->
                        {
                            repository.markRead(listOf(messageId))
                            publisher.dismiss(listOf(messageId), listOf(message.channel))
                        }
                        ACTION_COPY -> withContext(Dispatchers.Main) { copy(context, message) }
                    }
                }
            }
            finally
            {
                pending.finish()
            }
        }
    }

    private fun copy(context: Context, message: Message)
    {
        val clipboard: ClipboardManager = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), message.toShareText()))
    }

    companion object
    {
        const val ACTION_MARK_READ: String = "com.quikpush.android.action.MARK_READ"
        const val ACTION_COPY: String = "com.quikpush.android.action.COPY"
        const val EXTRA_MESSAGE_ID: String = "message_id"
    }
}
