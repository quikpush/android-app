// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.push

import com.quikpush.android.data.Priority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PushPayloadParserTest
{
    private val now: Long = 1_750_000_000_000L

    @Test
    fun parsesAllKnownKeys()
    {
        val data: Map<String, String> = mapOf(
            "id" to "abc-1",
            "title" to "Backup done",
            "message" to "All **good**",
            "priority" to "4",
            "channel" to "Servers",
            "url" to "https://example.com/run/1",
            "url_title" to "Open run",
            "timestamp" to "1700000000",
            "retry" to "60",
            "expire" to "600"
        )

        val payload: PushPayload = PushPayloadParser.parse(data, now) ?: error("expected a payload")

        assertEquals("abc-1", payload.messageId)
        assertEquals("Backup done", payload.title)
        assertEquals("All **good**", payload.message)
        assertEquals(Priority.HIGH, payload.priority)
        assertEquals("servers", payload.channel)
        assertEquals("https://example.com/run/1", payload.url)
        assertEquals("Open run", payload.urlTitle)
        assertEquals(1_700_000_000_000L, payload.sentAtMillis)
        assertEquals(60L, payload.retrySeconds)
        assertEquals(600L, payload.expireSeconds)
        assertEquals(emptyMap<String, String>(), payload.extras)
    }

    @Test
    fun appliesDefaultsWhenOnlyMessageIsGiven()
    {
        val payload: PushPayload = PushPayloadParser.parse(mapOf("message" to "hello"), now) ?: error("expected a payload")

        assertNull(payload.messageId)
        assertNull(payload.title)
        assertEquals(Priority.DEFAULT, payload.priority)
        assertEquals(PushPayloadParser.DEFAULT_CHANNEL, payload.channel)
        assertEquals(now, payload.sentAtMillis)
        assertEquals(PushPayloadParser.DEFAULT_RETRY_SECONDS, payload.retrySeconds)
        assertEquals(PushPayloadParser.DEFAULT_EXPIRE_SECONDS, payload.expireSeconds)
    }

    @Test
    fun returnsNullWithoutTitleOrMessage()
    {
        assertNull(PushPayloadParser.parse(mapOf("priority" to "5"), now))
        assertNull(PushPayloadParser.parse(mapOf("title" to "  ", "message" to ""), now))
    }

    @Test
    fun acceptsTitleWithoutMessage()
    {
        assertNotNull(PushPayloadParser.parse(mapOf("title" to "Ping"), now))
    }

    @Test
    fun readsPriorityNamesAndClampsNumbers()
    {
        assertEquals(Priority.MIN, PushPayloadParser.parsePriority("min"))
        assertEquals(Priority.URGENT, PushPayloadParser.parsePriority("Urgent"))
        assertEquals(Priority.URGENT, PushPayloadParser.parsePriority("max"))
        assertEquals(Priority.URGENT, PushPayloadParser.parsePriority("9"))
        assertEquals(Priority.MIN, PushPayloadParser.parsePriority("-3"))
        assertEquals(Priority.DEFAULT, PushPayloadParser.parsePriority("whatever"))
        assertEquals(Priority.DEFAULT, PushPayloadParser.parsePriority(null))
    }

    @Test
    fun usesTopicWhenChannelIsMissing()
    {
        val payload: PushPayload = PushPayloadParser.parse(mapOf("message" to "m", "topic" to "Alerts"), now) ?: error("expected a payload")

        assertEquals("alerts", payload.channel)
    }

    @Test
    fun dropsNonWebUrlsAndTheirTitles()
    {
        val payload: PushPayload = PushPayloadParser.parse(mapOf("message" to "m", "url" to "javascript:alert(1)", "url_title" to "Click"), now) ?: error("expected a payload")

        assertNull(payload.url)
        assertNull(payload.urlTitle)
    }

    @Test
    fun keepsMillisecondTimestampsAndIgnoresInvalidOnes()
    {
        assertEquals(1_700_000_000_123L, PushPayloadParser.parse(mapOf("message" to "m", "timestamp" to "1700000000123"), now)?.sentAtMillis)
        assertEquals(now, PushPayloadParser.parse(mapOf("message" to "m", "timestamp" to "soon"), now)?.sentAtMillis)
        assertEquals(now, PushPayloadParser.parse(mapOf("message" to "m", "timestamp" to "-5"), now)?.sentAtMillis)
    }

    @Test
    fun boundsRetryAndExpire()
    {
        val payload: PushPayload = PushPayloadParser.parse(mapOf("message" to "m", "retry" to "5", "expire" to "999999"), now) ?: error("expected a payload")

        assertEquals(PushPayloadParser.MIN_RETRY_SECONDS, payload.retrySeconds)
        assertEquals(PushPayloadParser.MAX_EXPIRE_SECONDS, payload.expireSeconds)
    }

    @Test
    fun keepsUnknownKeysButNotFcmReservedOnes()
    {
        val data: Map<String, String> = mapOf("message" to "m", "host" to "web-1", "google.sent_time" to "1", "gcm.n.e" to "1", "from" to "123", "message_type" to "x")

        val payload: PushPayload = PushPayloadParser.parse(data, now) ?: error("expected a payload")

        assertEquals(mapOf("host" to "web-1"), payload.extras)
    }

    @Test
    fun capsChannelLength()
    {
        val payload: PushPayload = PushPayloadParser.parse(mapOf("message" to "m", "channel" to "x".repeat(200)), now) ?: error("expected a payload")

        assertEquals(PushPayloadParser.MAX_CHANNEL_LENGTH, payload.channel.length)
    }
}
