// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.markdown

/**
 * @brief Style of a range of parsed Markdown text.
 */
enum class MarkdownStyle
{
    BOLD,
    ITALIC,
    CODE,
    LINK,
    HEADING_1,
    HEADING_2,
    HEADING_3,
    QUOTE,
    CODE_BLOCK
}

/**
 * @brief A styled range [start, end) of [MarkdownDocument.text].
 * @param url Target of a [MarkdownStyle.LINK], otherwise null.
 */
data class MarkdownSpan(val start: Int, val end: Int, val style: MarkdownStyle, val url: String? = null)

/**
 * @brief Markdown reduced to plain text plus styled ranges, independent of any UI toolkit.
 */
data class MarkdownDocument(val text: String, val spans: List<MarkdownSpan>)

/**
 * @brief A small Markdown subset for message bodies: headings (#, ##, ###), bullets, quotes, fenced code, bold,
 * italic, inline code, [links](https://...) and bare http(s) links. Anything else is shown as typed.
 *
 * Message bodies come from senders, so links are only produced for http and https targets.
 */
object MarkdownParser
{
    private val HEADING: Regex = Regex("^(#{1,3})\\s+(.*)$")
    private val BULLET: Regex = Regex("^\\s*[-*+]\\s+(.*)$")
    private val QUOTE: Regex = Regex("^>\\s?(.*)$")
    private const val FENCE: String = "```"
    private const val BULLET_PREFIX: String = "\u2022 "

    /**
     * @brief Parses [source] into a [MarkdownDocument].
     */
    fun parse(source: String): MarkdownDocument
    {
        val builder = StringBuilder()
        val spans: MutableList<MarkdownSpan> = mutableListOf()
        val lines: List<String> = source.replace("\r\n", "\n").split('\n')
        var index = 0
        while (index < lines.size)
        {
            if (builder.isNotEmpty())
            {
                builder.append('\n')
            }

            val line: String = lines[index]
            if (line.trimStart().startsWith(FENCE))
            {
                index = appendCodeBlock(lines, index + 1, builder, spans)
                continue
            }

            val heading: MatchResult? = HEADING.find(line)
            val bullet: MatchResult? = BULLET.find(line)
            val quote: MatchResult? = QUOTE.find(line)
            when
            {
                heading != null ->
                {
                    val start: Int = builder.length
                    parseInline(heading.groupValues[2], builder, spans)
                    val style: MarkdownStyle = when (heading.groupValues[1].length)
                    {
                        1 -> MarkdownStyle.HEADING_1
                        2 -> MarkdownStyle.HEADING_2
                        else -> MarkdownStyle.HEADING_3
                    }
                    spans.add(MarkdownSpan(start, builder.length, style))
                }
                bullet != null ->
                {
                    builder.append(BULLET_PREFIX)
                    parseInline(bullet.groupValues[1], builder, spans)
                }
                quote != null ->
                {
                    val start: Int = builder.length
                    parseInline(quote.groupValues[1], builder, spans)
                    spans.add(MarkdownSpan(start, builder.length, MarkdownStyle.QUOTE))
                }
                else -> parseInline(line, builder, spans)
            }

            index++
        }

        return MarkdownDocument(builder.toString(), spans.sortedBy { it.start })
    }

    /**
     * @brief The text of [source] without Markdown syntax, for notifications and list previews.
     */
    fun toPlainText(source: String): String = parse(source).text

    private fun appendCodeBlock(lines: List<String>, firstLine: Int, builder: StringBuilder, spans: MutableList<MarkdownSpan>): Int
    {
        val start: Int = builder.length
        var index: Int = firstLine
        var isFirst = true
        while (index < lines.size && !lines[index].trimStart().startsWith(FENCE))
        {
            if (!isFirst)
            {
                builder.append('\n')
            }

            builder.append(lines[index])
            isFirst = false
            index++
        }

        if (builder.length > start)
        {
            spans.add(MarkdownSpan(start, builder.length, MarkdownStyle.CODE_BLOCK))
        }

        // Skip the closing fence when there is one.
        return index + 1
    }

    private fun parseInline(text: String, builder: StringBuilder, spans: MutableList<MarkdownSpan>)
    {
        var index = 0
        while (index < text.length)
        {
            val consumed: Int = parseToken(text, index, builder, spans)
            if (consumed > 0)
            {
                index += consumed
            }
            else
            {
                builder.append(text[index])
                index++
            }
        }
    }

    /**
     * @return The number of characters consumed, or 0 when no token starts at [index].
     */
    private fun parseToken(text: String, index: Int, builder: StringBuilder, spans: MutableList<MarkdownSpan>): Int
    {
        val current: Char = text[index]
        val previous: Char? = if (index > 0) text[index - 1] else null
        return when
        {
            current == '\\' && index + 1 < text.length && !text[index + 1].isLetterOrDigit() ->
            {
                builder.append(text[index + 1])
                2
            }
            current == '`' -> parseDelimited(text, index, "`", MarkdownStyle.CODE, builder, spans, isNested = false)
            text.startsWith("**", index) -> parseDelimited(text, index, "**", MarkdownStyle.BOLD, builder, spans, isNested = true)
            text.startsWith("__", index) && !isWordChar(previous) -> parseDelimited(text, index, "__", MarkdownStyle.BOLD, builder, spans, isNested = true)
            current == '*' -> parseDelimited(text, index, "*", MarkdownStyle.ITALIC, builder, spans, isNested = true)
            current == '_' && !isWordChar(previous) -> parseDelimited(text, index, "_", MarkdownStyle.ITALIC, builder, spans, isNested = true)
            current == '[' -> parseLink(text, index, builder, spans)
            (current == 'h' || current == 'H') && !isWordChar(previous) -> parseAutoLink(text, index, builder, spans)
            else -> 0
        }
    }

    private fun parseDelimited(text: String, index: Int, delimiter: String, style: MarkdownStyle, builder: StringBuilder, spans: MutableList<MarkdownSpan>, isNested: Boolean): Int
    {
        val contentStart: Int = index + delimiter.length
        val close: Int = text.indexOf(delimiter, contentStart)
        if (close <= contentStart)
        {
            return 0
        }

        val content: String = text.substring(contentStart, close)
        if (content.first().isWhitespace() || content.last().isWhitespace())
        {
            return 0
        }

        val start: Int = builder.length
        if (isNested)
        {
            parseInline(content, builder, spans)
        }
        else
        {
            builder.append(content)
        }

        spans.add(MarkdownSpan(start, builder.length, style))
        return close + delimiter.length - index
    }

    private fun parseLink(text: String, index: Int, builder: StringBuilder, spans: MutableList<MarkdownSpan>): Int
    {
        val labelEnd: Int = text.indexOf("](", index + 1)
        if (labelEnd < 0)
        {
            return 0
        }

        val urlEnd: Int = text.indexOf(')', labelEnd + 2)
        if (urlEnd < 0)
        {
            return 0
        }

        val url: String = text.substring(labelEnd + 2, urlEnd).trim()
        if (!isWebUrl(url))
        {
            return 0
        }

        val start: Int = builder.length
        val label: String = text.substring(index + 1, labelEnd)
        parseInline(label.ifEmpty { url }, builder, spans)
        spans.add(MarkdownSpan(start, builder.length, MarkdownStyle.LINK, url))
        return urlEnd + 1 - index
    }

    private fun parseAutoLink(text: String, index: Int, builder: StringBuilder, spans: MutableList<MarkdownSpan>): Int
    {
        if (!isWebUrl(text.substring(index, minOf(text.length, index + 8))))
        {
            return 0
        }

        var end: Int = index
        while (end < text.length && !text[end].isWhitespace() && text[end] != '<' && text[end] != '>')
        {
            end++
        }

        // Punctuation that ends a sentence is not part of the link.
        while (end > index && text[end - 1] in ".,;:!?)'\"")
        {
            end--
        }

        val url: String = text.substring(index, end)
        if (url.length <= "https://".length)
        {
            return 0
        }

        val start: Int = builder.length
        builder.append(url)
        spans.add(MarkdownSpan(start, builder.length, MarkdownStyle.LINK, url))
        return end - index
    }

    private fun isWordChar(character: Char?): Boolean = character != null && character.isLetterOrDigit()

    private fun isWebUrl(value: String): Boolean
    {
        val lower: String = value.lowercase()
        return lower.startsWith("https://") || lower.startsWith("http://")
    }
}
