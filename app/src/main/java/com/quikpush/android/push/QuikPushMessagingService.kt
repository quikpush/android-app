// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.quikpush.android.di.ApplicationScope
import com.quikpush.android.session.SessionRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

/**
 * @brief Receives FCM data messages from the push server and FCM token changes.
 */
@AndroidEntryPoint
class QuikPushMessagingService : FirebaseMessagingService()
{
    @Inject
    lateinit var pushHandler: PushHandler

    @Inject
    lateinit var sessionRepository: SessionRepository

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onMessageReceived(remoteMessage: RemoteMessage)
    {
        // FCM calls this on a background thread and keeps the process alive until it returns, so the message is
        // stored and shown before returning.
        runBlocking { pushHandler.handle(remoteMessage.data) }
    }

    override fun onNewToken(token: String)
    {
        scope.launch { sessionRepository.onNewPushToken(token) }
    }
}
