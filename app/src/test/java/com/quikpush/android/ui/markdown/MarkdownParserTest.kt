// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest
{
    @Test
    fun plainTextIsUnchanged()
    {
        val document: MarkdownDocument = MarkdownParser.parse("Disk usage at 91%")

        assertEquals("Disk usage at 91%", document.text)
        assertTrue(document.spans.isEmpty())
    }

    @Test
    fun boldItalicAndCode()
    {
        val document: MarkdownDocument = MarkdownParser.parse("a **bold** and *it* and `x = 1`")

        assertEquals("a bold and it and x = 1", document.text)
        assertEquals(
            listOf(MarkdownSpan(2, 6, MarkdownStyle.BOLD), MarkdownSpan(11, 13, MarkdownStyle.ITALIC), MarkdownSpan(18, 23, MarkdownStyle.CODE)),
            document.spans
        )
    }

    @Test
    fun snakeCaseIsNotItalic()
    {
        assertEquals("my_var_name", MarkdownParser.parse("my_var_name").text)
    }

    @Test
    fun linksKeepOnlyWebTargets()
    {
        val document: MarkdownDocument = MarkdownParser.parse("see [docs](https://example.com) or [bad](javascript:x)")

        assertEquals("see docs or [bad](javascript:x)", document.text)
        assertEquals(listOf(MarkdownSpan(4, 8, MarkdownStyle.LINK, "https://example.com")), document.spans)
    }

    @Test
    fun bareLinksStopBeforeSentencePunctuation()
    {
        val document: MarkdownDocument = MarkdownParser.parse("Open https://example.com/a?b=1.")

        assertEquals("Open https://example.com/a?b=1.", document.text)
        assertEquals(listOf(MarkdownSpan(5, 30, MarkdownStyle.LINK, "https://example.com/a?b=1")), document.spans)
    }

    @Test
    fun headingsBulletsAndQuotes()
    {
        val document: MarkdownDocument = MarkdownParser.parse("# Title\n- one\n> said")

        assertEquals("Title\n\u2022 one\nsaid", document.text)
        assertEquals(listOf(MarkdownSpan(0, 5, MarkdownStyle.HEADING_1), MarkdownSpan(12, 16, MarkdownStyle.QUOTE)), document.spans)
    }

    @Test
    fun fencedCodeIsKeptVerbatim()
    {
        val document: MarkdownDocument = MarkdownParser.parse("before\n```\n**not bold**\n```\nafter")

        assertEquals("before\n**not bold**\nafter", document.text)
        assertEquals(listOf(MarkdownSpan(7, 19, MarkdownStyle.CODE_BLOCK)), document.spans)
    }

    @Test
    fun unclosedMarkersStayLiteral()
    {
        assertEquals("2 * 3 = 6 and **open", MarkdownParser.parse("2 * 3 = 6 and **open").text)
    }

    @Test
    fun escapedMarkersStayLiteral()
    {
        assertEquals("*not italic*", MarkdownParser.parse("\\*not italic\\*").text)
    }
}
