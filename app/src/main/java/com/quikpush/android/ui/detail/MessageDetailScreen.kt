// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.detail

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quikpush.android.R
import com.quikpush.android.data.Message
import com.quikpush.android.notify.NotificationChannels
import com.quikpush.android.ui.markdown.MarkdownText
import com.quikpush.android.ui.messages.ChannelLabel
import com.quikpush.android.ui.theme.priorityColor
import com.quikpush.android.util.Share
import com.quikpush.android.util.TimeFormat

/**
 * @brief Full message: Markdown body with links, the link button, and the raw details.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageDetailScreen(onBack: () -> Unit, viewModel: MessageDetailViewModel = hiltViewModel())
{
    val context: Context = LocalContext.current
    val message: Message? by viewModel.message.collectAsStateWithLifecycle()
    var isConfirmingDelete: Boolean by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back)) } },
                actions = {
                    val current: Message? = message
                    if (current != null)
                    {
                        IconButton(onClick = { Share.copy(context, current.toShareText()) }) { Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.action_copy)) }
                        IconButton(onClick = { Share.share(context, current.toShareText()) }) { Icon(Icons.Default.Share, contentDescription = stringResource(R.string.action_share)) }
                        IconButton(onClick = {
                            viewModel.markUnread()
                            onBack()
                        }) { Icon(Icons.Default.MarkEmailUnread, contentDescription = stringResource(R.string.action_mark_unread)) }
                        IconButton(onClick = { isConfirmingDelete = true }) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete)) }
                    }
                }
            )
        }
    ) { padding ->
        val current: Message = message ?: return@Scaffold
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChannelLabel(current.channel)
                PriorityLabel(current)
                Spacer(Modifier.weight(1f))
                Text(TimeFormat.full(current.sentAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
            SelectionContainer {
                Column {
                    if (current.title != null)
                    {
                        Text(current.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(12.dp))
                    }

                    MarkdownText(current.body, style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface))
                }
            }

            val url: String? = current.url
            if (url != null)
            {
                Spacer(Modifier.height(20.dp))
                FilledTonalButton(onClick = { Share.openUrl(context, url) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(current.urlTitle ?: url, maxLines = 1)
                }
            }

            Spacer(Modifier.height(28.dp))
            DetailsCard(current)
            Spacer(Modifier.height(24.dp))
        }
    }

    if (isConfirmingDelete)
    {
        AlertDialog(
            onDismissRequest = { isConfirmingDelete = false },
            title = { Text(stringResource(R.string.delete_message_title)) },
            confirmButton = {
                TextButton(onClick = {
                    isConfirmingDelete = false
                    viewModel.delete(onBack)
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { isConfirmingDelete = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun PriorityLabel(message: Message)
{
    val color: Color = priorityColor(message.priority)
    Surface(color = color.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
        Text(
            stringResource(NotificationChannels.priorityLabel(message.priority)),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun DetailsCard(message: Message)
{
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.detail_section_details), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            DetailRow(stringResource(R.string.detail_received), TimeFormat.full(message.receivedAt))
            DetailRow(stringResource(R.string.detail_channel), message.channel)
            DetailRow(stringResource(R.string.detail_priority), message.priority.value.toString())
            if (message.messageId != null)
            {
                DetailRow(stringResource(R.string.detail_id), message.messageId)
            }

            if (message.url != null)
            {
                DetailRow(stringResource(R.string.detail_url), message.url)
            }

            if (message.extras.isNotEmpty())
            {
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                for ((key, value) in message.extras)
                {
                    DetailRow(key, value)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String)
{
    SelectionContainer {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.35f))
            Text(value, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(0.65f))
        }
    }
}
