// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.markdown

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em

/**
 * @brief Shows a message body rendered from the Markdown subset of [MarkdownParser]. Links open in the browser.
 */
@Composable
fun MarkdownText(source: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodyLarge)
{
    val linkColor: Color = MaterialTheme.colorScheme.primary
    val codeBackground: Color = MaterialTheme.colorScheme.surfaceContainerHighest
    val quoteColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
    val text: AnnotatedString = remember(source, linkColor, codeBackground, quoteColor) {
        toAnnotatedString(MarkdownParser.parse(source), linkColor, codeBackground, quoteColor)
    }
    Text(text = text, modifier = modifier, style = style)
}

private fun toAnnotatedString(document: MarkdownDocument, linkColor: Color, codeBackground: Color, quoteColor: Color): AnnotatedString
{
    return buildAnnotatedString {
        append(document.text)
        for (span in document.spans)
        {
            when (span.style)
            {
                MarkdownStyle.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), span.start, span.end)
                MarkdownStyle.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), span.start, span.end)
                MarkdownStyle.CODE, MarkdownStyle.CODE_BLOCK -> addStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground), span.start, span.end)
                MarkdownStyle.HEADING_1 -> addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 1.4.em), span.start, span.end)
                MarkdownStyle.HEADING_2 -> addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 1.25.em), span.start, span.end)
                MarkdownStyle.HEADING_3 -> addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 1.1.em), span.start, span.end)
                MarkdownStyle.QUOTE -> addStyle(SpanStyle(fontStyle = FontStyle.Italic, color = quoteColor), span.start, span.end)
                MarkdownStyle.LINK ->
                {
                    val url: String = span.url ?: continue
                    val styles = TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
                    addLink(LinkAnnotation.Url(url, styles), span.start, span.end)
                }
            }
        }
    }
}
