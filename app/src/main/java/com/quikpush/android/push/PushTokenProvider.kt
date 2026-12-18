// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.push

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * @brief Gets this install's FCM registration token.
 */
@Singleton
class PushTokenProvider @Inject constructor(@ApplicationContext private val context: Context)
{
    /**
     * @brief Whether Firebase is configured in this build (app/google-services.json was present).
     */
    val isAvailable: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    /**
     * @brief Fetches the current token.
     * @return The token, or null when Firebase is not configured or Play services cannot issue one.
     */
    suspend fun fetchToken(): String?
    {
        if (!isAvailable)
        {
            return null
        }

        val task: Task<String> = FirebaseMessaging.getInstance().token
        return suspendCancellableCoroutine { continuation ->
            task.addOnCompleteListener { completed ->
                continuation.resume(if (completed.isSuccessful) completed.result else null)
            }
        }
    }
}
