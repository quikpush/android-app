// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.channels

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.NotificationsPaused
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quikpush.android.R
import com.quikpush.android.data.Channel
import com.quikpush.android.data.db.ChannelEntity
import com.quikpush.android.notify.NotificationChannels
import com.quikpush.android.util.TimeFormat

/**
 * @brief Channels seen in messages, with mute/snooze and bulk actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelsScreen(onBack: () -> Unit, viewModel: ChannelsViewModel = hiltViewModel())
{
    val channels: List<Channel> by viewModel.channels.collectAsStateWithLifecycle()
    var selected: String? by remember { mutableStateOf(null) }
    var confirmingDelete: String? by remember { mutableStateOf(null) }
    val now: Long = System.currentTimeMillis()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_channels)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back)) } }
            )
        }
    ) { padding ->
        if (channels.isEmpty())
        {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.channels_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            return@Scaffold
        }

        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(channels, key = { it.name }) { channel ->
                val isMuted: Boolean = channel.isMuted(now)
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text(NotificationChannels.displayName(channel.name)) },
                        supportingContent = {
                            Column {
                                Text(pluralStringResource(R.plurals.message_count, channel.total, channel.total))
                                if (isMuted)
                                {
                                    Text(mutedLabel(channel.mutedUntil), color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        },
                        leadingContent = {
                            Icon(
                                if (isMuted) Icons.Default.NotificationsOff else Icons.Default.Notifications,
                                contentDescription = null,
                                tint = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingContent = if (channel.unread > 0) ({ Badge { Text(channel.unread.toString()) } }) else null,
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { selected = channel.name }
                    )
                }
            }
        }
    }

    val sheetChannel: Channel? = channels.firstOrNull { it.name == selected }
    if (sheetChannel != null)
    {
        ChannelSheet(
            channel = sheetChannel,
            isMuted = sheetChannel.isMuted(now),
            onDismiss = { selected = null },
            onMute = { duration ->
                viewModel.mute(sheetChannel.name, duration)
                selected = null
            },
            onUnmute = {
                viewModel.unmute(sheetChannel.name)
                selected = null
            },
            onMarkAllRead = {
                viewModel.markAllRead(sheetChannel.name)
                selected = null
            },
            onDeleteAll = {
                confirmingDelete = sheetChannel.name
                selected = null
            }
        )
    }

    val deleting: String? = confirmingDelete
    if (deleting != null)
    {
        AlertDialog(
            onDismissRequest = { confirmingDelete = null },
            title = { Text(stringResource(R.string.clear_all_title)) },
            text = { Text(stringResource(R.string.clear_channel_text, NotificationChannels.displayName(deleting))) },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = null
                    viewModel.deleteAll(deleting)
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelSheet(channel: Channel, isMuted: Boolean, onDismiss: () -> Unit, onMute: (MuteDuration) -> Unit, onUnmute: () -> Unit, onMarkAllRead: () -> Unit, onDeleteAll: () -> Unit)
{
    val context: Context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            NotificationChannels.displayName(channel.name),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
        )
        if (isMuted)
        {
            SheetItem(Icons.Default.NotificationsActive, stringResource(R.string.channel_unmute), onUnmute)
        }

        SheetItem(Icons.Default.NotificationsPaused, stringResource(R.string.mute_one_hour)) { onMute(MuteDuration.ONE_HOUR) }
        SheetItem(Icons.Default.NotificationsPaused, stringResource(R.string.mute_eight_hours)) { onMute(MuteDuration.EIGHT_HOURS) }
        SheetItem(Icons.Default.NotificationsPaused, stringResource(R.string.mute_until_tomorrow)) { onMute(MuteDuration.UNTIL_TOMORROW) }
        SheetItem(Icons.Default.NotificationsOff, stringResource(R.string.mute_forever)) { onMute(MuteDuration.FOREVER) }
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        SheetItem(Icons.Default.Tune, stringResource(R.string.channel_system_settings)) {
            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }
        SheetItem(Icons.Default.DoneAll, stringResource(R.string.action_mark_all_read), onMarkAllRead)
        SheetItem(Icons.Default.DeleteSweep, stringResource(R.string.channel_delete_messages), onDeleteAll)
        Box(Modifier.size(24.dp))
    }
}

@Composable
private fun SheetItem(icon: ImageVector, title: String, onClick: () -> Unit)
{
    ListItem(
        headlineContent = { Text(title) },
        leadingContent = { Icon(icon, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun mutedLabel(mutedUntil: Long): String
{
    return if (mutedUntil == ChannelEntity.MUTED_FOREVER) stringResource(R.string.channel_muted) else stringResource(R.string.channel_muted_until, TimeFormat.full(mutedUntil))
}
