// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.push

import com.quikpush.android.data.Priority

/**
 * @brief A push message decoded from the FCM data map (ADR 0002).
 * @param messageId Sender supplied id used to drop duplicates, or null.
 * @param title Optional title.
 * @param message Body text, may contain basic Markdown.
 * @param priority Priority 1..5.
 * @param channel Channel the message belongs to.
 * @param url Optional link.
 * @param urlTitle Optional label for [url].
 * @param sentAtMillis Time the sender gave, or the receive time.
 * @param retrySeconds How often an urgent message alerts again until acknowledged.
 * @param expireSeconds How long an urgent message keeps alerting.
 * @param extras Keys the app does not interpret, shown in the detail view.
 */
data class PushPayload(
    val messageId: String?,
    val title: String?,
    val message: String,
    val priority: Priority,
    val channel: String,
    val url: String?,
    val urlTitle: String?,
    val sentAtMillis: Long,
    val retrySeconds: Long,
    val expireSeconds: Long,
    val extras: Map<String, String>
)
