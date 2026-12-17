// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.push

import com.quikpush.android.data.Priority

/**
 * @brief Turns the free-form FCM data map into a [PushPayload], following the key schema of ADR 0002.
 *
 * Input comes from whoever holds an API key for the user, so every value is treated as untrusted: lengths are capped,
 * numbers are range checked and only http(s) links are kept.
 */
object PushPayloadParser
{
    const val KEY_ID: String = "id"
    const val KEY_TITLE: String = "title"
    const val KEY_MESSAGE: String = "message"
    const val KEY_PRIORITY: String = "priority"
    const val KEY_CHANNEL: String = "channel"
    const val KEY_TOPIC: String = "topic"
    const val KEY_URL: String = "url"
    const val KEY_URL_TITLE: String = "url_title"
    const val KEY_TIMESTAMP: String = "timestamp"
    const val KEY_RETRY: String = "retry"
    const val KEY_EXPIRE: String = "expire"

    const val DEFAULT_CHANNEL: String = "general"
    const val MAX_CHANNEL_LENGTH: Int = 64
    const val MAX_TITLE_LENGTH: Int = 250
    const val DEFAULT_RETRY_SECONDS: Long = 300
    const val MIN_RETRY_SECONDS: Long = 30
    const val DEFAULT_EXPIRE_SECONDS: Long = 3600
    const val MAX_EXPIRE_SECONDS: Long = 10800

    // Unix seconds below this are treated as seconds, above as milliseconds (the boundary is in the year 33658).
    private const val MILLIS_THRESHOLD: Long = 1_000_000_000_000L

    private val KNOWN_KEYS: Set<String> = setOf(KEY_ID, KEY_TITLE, KEY_MESSAGE, KEY_PRIORITY, KEY_CHANNEL, KEY_TOPIC, KEY_URL, KEY_URL_TITLE, KEY_TIMESTAMP, KEY_RETRY, KEY_EXPIRE)

    // FCM adds these itself (push-server README); they are not part of the sender's data.
    private val RESERVED_PREFIXES: List<String> = listOf("google.", "gcm.")
    private val RESERVED_KEYS: Set<String> = setOf("from", "message_type", "collapse_key")

    /**
     * @brief Parses an FCM data map.
     * @param data The data map of the remote message.
     * @param nowMillis Receive time, used when the payload has no valid timestamp.
     * @return The payload, or null when it has neither a title nor a message.
     */
    fun parse(data: Map<String, String>, nowMillis: Long): PushPayload?
    {
        val title: String? = data[KEY_TITLE]?.trim()?.take(MAX_TITLE_LENGTH)?.ifEmpty { null }
        val message: String = data[KEY_MESSAGE]?.trim() ?: ""
        if (title == null && message.isEmpty())
        {
            return null
        }

        val url: String? = data[KEY_URL]?.trim()?.takeIf { isWebUrl(it) }
        val urlTitle: String? = if (url != null) data[KEY_URL_TITLE]?.trim()?.ifEmpty { null } else null

        return PushPayload(
            messageId = data[KEY_ID]?.trim()?.ifEmpty { null },
            title = title,
            message = message,
            priority = parsePriority(data[KEY_PRIORITY]),
            channel = parseChannel(data[KEY_CHANNEL] ?: data[KEY_TOPIC]),
            url = url,
            urlTitle = urlTitle,
            sentAtMillis = parseTimestamp(data[KEY_TIMESTAMP], nowMillis),
            retrySeconds = (data[KEY_RETRY]?.trim()?.toLongOrNull() ?: DEFAULT_RETRY_SECONDS).coerceAtLeast(MIN_RETRY_SECONDS),
            expireSeconds = (data[KEY_EXPIRE]?.trim()?.toLongOrNull() ?: DEFAULT_EXPIRE_SECONDS).coerceIn(0, MAX_EXPIRE_SECONDS),
            extras = data.filterKeys { isExtraKey(it) }.toSortedMap()
        )
    }

    /**
     * @brief Reads a priority given as a number (1..5) or a name (min, low, default, high, urgent, max).
     * @param raw The raw value, or null.
     * @return The priority, [Priority.DEFAULT] when missing or unknown.
     */
    fun parsePriority(raw: String?): Priority
    {
        val value: String = raw?.trim()?.lowercase() ?: return Priority.DEFAULT
        val number: Int? = value.toIntOrNull()
        if (number != null)
        {
            return Priority.fromValue(number)
        }

        return when (value)
        {
            "min" -> Priority.MIN
            "low" -> Priority.LOW
            "high" -> Priority.HIGH
            "urgent", "max", "emergency" -> Priority.URGENT
            else -> Priority.DEFAULT
        }
    }

    /**
     * @brief Normalises a channel name: trimmed, lower case, capped, and [DEFAULT_CHANNEL] when empty.
     * @param raw The raw channel, or null.
     * @return The channel name.
     */
    fun parseChannel(raw: String?): String
    {
        val channel: String = raw?.trim()?.lowercase()?.take(MAX_CHANNEL_LENGTH) ?: ""
        return channel.ifEmpty { DEFAULT_CHANNEL }
    }

    private fun parseTimestamp(raw: String?, nowMillis: Long): Long
    {
        val value: Long = raw?.trim()?.toLongOrNull() ?: return nowMillis
        if (value <= 0)
        {
            return nowMillis
        }

        return if (value < MILLIS_THRESHOLD) value * 1000 else value
    }

    private fun isWebUrl(value: String): Boolean
    {
        val lower: String = value.lowercase()
        return lower.startsWith("https://") || lower.startsWith("http://")
    }

    private fun isExtraKey(key: String): Boolean
    {
        if (key in KNOWN_KEYS || key in RESERVED_KEYS)
        {
            return false
        }

        return RESERVED_PREFIXES.none { key.startsWith(it) }
    }
}
