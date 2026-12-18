// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.messages

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quikpush.android.R
import com.quikpush.android.data.Channel
import com.quikpush.android.data.Message
import com.quikpush.android.notify.NotificationChannels
import com.quikpush.android.session.RegistrationResult
import com.quikpush.android.ui.MainViewModel
import com.quikpush.android.util.Share
import kotlinx.coroutines.delay

/**
 * @brief The message list: channel filter, search, selection, swipe to delete and the push status banner.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(mainViewModel: MainViewModel, onOpenMessage: (Long) -> Unit, onOpenSettings: () -> Unit, viewModel: MessagesViewModel = hiltViewModel())
{
    val context: Context = LocalContext.current
    val messages: List<Message>? by viewModel.messages.collectAsStateWithLifecycle()
    val channels: List<Channel> by viewModel.channels.collectAsStateWithLifecycle()
    val unreadCount: Int by viewModel.unreadCount.collectAsStateWithLifecycle()
    val query: String by viewModel.query.collectAsStateWithLifecycle()
    val channelFilter: String? by viewModel.channelFilter.collectAsStateWithLifecycle()
    val selection: Set<Long> by viewModel.selection.collectAsStateWithLifecycle()
    val registration: RegistrationResult? by mainViewModel.registration.collectAsStateWithLifecycle()

    val snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var isSearching: Boolean by rememberSaveable { mutableStateOf(false) }
    var isConfirmingClear: Boolean by remember { mutableStateOf(false) }
    var nowMillis: Long by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hasNotificationPermission: Boolean by remember { mutableStateOf(hasNotificationPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> hasNotificationPermission = granted }

    // Relative times ("5 min ago") stay current while the list is open.
    LaunchedEffect(Unit) {
        while (true)
        {
            delay(30_000)
            nowMillis = System.currentTimeMillis()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val resources: Resources = LocalResources.current
    val deletedText: (Int) -> String = { count -> resources.getQuantityString(R.plurals.messages_deleted, count, count) }
    val undoText: String = stringResource(R.string.action_undo)
    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event)
            {
                is MessagesEvent.Deleted ->
                {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result: SnackbarResult = snackbarHostState.showSnackbar(deletedText(event.count), actionLabel = undoText, withDismissAction = true)
                    if (result == SnackbarResult.ActionPerformed)
                    {
                        viewModel.undoDelete(event.rows)
                    }
                }
            }
        }
    }

    val isSelecting: Boolean = selection.isNotEmpty()
    BackHandler(enabled = isSelecting || isSearching) {
        if (isSelecting)
        {
            viewModel.clearSelection()
        }
        else
        {
            isSearching = false
            viewModel.setQuery("")
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AnimatedContent(targetState = Triple(isSelecting, isSearching, selection.size), label = "topBar") { (selecting, searching, count) ->
                when
                {
                    selecting -> SelectionTopBar(
                        count = count,
                        onClose = viewModel::clearSelection,
                        onSelectAll = viewModel::selectAll,
                        onMarkRead = { viewModel.markRead(selection) },
                        onMarkUnread = { viewModel.markUnread(selection) },
                        onShare = { Share.shareMessages(context, viewModel.selectedMessages()) },
                        onDelete = { viewModel.delete(selection) }
                    )
                    searching -> SearchTopBar(query = query, onQueryChange = viewModel::setQuery, onClose = {
                        isSearching = false
                        viewModel.setQuery("")
                    })
                    else -> MainTopBar(
                        unreadCount = unreadCount,
                        scrollBehavior = scrollBehavior,
                        onSearch = { isSearching = true },
                        onMarkAllRead = viewModel::markAllRead,
                        onClearAll = { isConfirmingClear = true },
                        onOpenSettings = onOpenSettings
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            StatusBanner(
                hasNotificationPermission = hasNotificationPermission,
                registration = registration,
                onRequestPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onRetry = mainViewModel::retryRegistration
            )

            if (channels.size > 1)
            {
                ChannelChips(channels = channels, selected = channelFilter, onSelect = viewModel::setChannelFilter)
            }

            val list: List<Message>? = messages
            when
            {
                list == null -> Box(Modifier.fillMaxSize())
                list.isEmpty() -> EmptyState(isFiltered = query.isNotBlank() || channelFilter != null)
                else -> LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp), modifier = Modifier.fillMaxSize()) {
                    items(list, key = { it.id }) { message ->
                        SwipeToDelete(onDelete = { viewModel.delete(listOf(message.id)) }, modifier = Modifier.animateItem()) {
                            MessageRow(
                                message = message,
                                isSelected = message.id in selection,
                                showChannel = channelFilter == null && channels.size > 1,
                                nowMillis = nowMillis,
                                onClick = {
                                    if (isSelecting)
                                    {
                                        viewModel.toggleSelection(message.id)
                                    }
                                    else
                                    {
                                        onOpenMessage(message.id)
                                    }
                                },
                                onLongClick = { viewModel.toggleSelection(message.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (isConfirmingClear)
    {
        AlertDialog(
            onDismissRequest = { isConfirmingClear = false },
            icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
            title = { Text(stringResource(R.string.clear_all_title)) },
            text = {
                Text(
                    if (channelFilter == null) stringResource(R.string.clear_all_text)
                    else stringResource(R.string.clear_channel_text, NotificationChannels.displayName(channelFilter ?: ""))
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    isConfirmingClear = false
                    viewModel.clearAll()
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { isConfirmingClear = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTopBar(unreadCount: Int, scrollBehavior: TopAppBarScrollBehavior, onSearch: () -> Unit, onMarkAllRead: () -> Unit, onClearAll: () -> Unit, onOpenSettings: () -> Unit)
{
    var isMenuOpen: Boolean by remember { mutableStateOf(false) }
    LargeTopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.app_name))
                if (unreadCount > 0)
                {
                    Spacer(Modifier.size(10.dp))
                    Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                        Text(if (unreadCount > 999) "999+" else unreadCount.toString(), modifier = Modifier.padding(horizontal = 2.dp))
                    }
                }
            }
        },
        actions = {
            IconButton(onClick = onSearch) { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.action_search)) }
            IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings_title)) }
            Box {
                IconButton(onClick = { isMenuOpen = true }) { Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.action_more)) }
                DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_mark_all_read)) },
                        leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null) },
                        onClick = {
                            isMenuOpen = false
                            onMarkAllRead()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_clear_all)) },
                        leadingIcon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
                        onClick = {
                            isMenuOpen = false
                            onClearAll()
                        }
                    )
                }
            }
        },
        scrollBehavior = scrollBehavior
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(count: Int, onClose: () -> Unit, onSelectAll: () -> Unit, onMarkRead: () -> Unit, onMarkUnread: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit)
{
    TopAppBar(
        title = { Text(pluralStringResource(R.plurals.selected_count, count, count)) },
        navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close)) } },
        actions = {
            IconButton(onClick = onSelectAll) { Icon(Icons.Default.SelectAll, contentDescription = stringResource(R.string.action_select_all)) }
            IconButton(onClick = onMarkRead) { Icon(Icons.Default.Drafts, contentDescription = stringResource(R.string.action_mark_read)) }
            IconButton(onClick = onMarkUnread) { Icon(Icons.Default.MarkEmailUnread, contentDescription = stringResource(R.string.action_mark_unread)) }
            IconButton(onClick = onShare) { Icon(Icons.Default.Share, contentDescription = stringResource(R.string.action_share)) }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete)) }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit)
{
    val focusRequester: FocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    TopAppBar(
        navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back)) } },
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
            )
        },
        actions = {
            if (query.isNotEmpty())
            {
                IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_clear)) }
            }
        }
    )
}

@Composable
private fun ChannelChips(channels: List<Channel>, selected: String?, onSelect: (String?) -> Unit)
{
    val now: Long = System.currentTimeMillis()
    LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
        item {
            FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text(stringResource(R.string.channel_all)) })
        }
        items(channels.filter { it.total > 0 }, key = { it.name }) { channel ->
            FilterChip(
                selected = selected == channel.name,
                onClick = { onSelect(if (selected == channel.name) null else channel.name) },
                label = { Text(NotificationChannels.displayName(channel.name)) },
                leadingIcon = if (channel.isMuted(now)) ({ Icon(Icons.Default.NotificationsOff, contentDescription = stringResource(R.string.channel_muted), modifier = Modifier.size(16.dp)) }) else null,
                trailingIcon = if (channel.unread > 0) ({ Badge { Text(channel.unread.toString()) } }) else null
            )
        }
    }
}

@Composable
private fun StatusBanner(hasNotificationPermission: Boolean, registration: RegistrationResult?, onRequestPermission: () -> Unit, onRetry: () -> Unit)
{
    val needsPermission: Boolean = !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val isPushProblem: Boolean = registration is RegistrationResult.PushUnavailable || registration is RegistrationResult.Failed
    AnimatedVisibility(needsPermission || isPushProblem) {
        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (needsPermission) Icons.Default.NotificationsActive else Icons.Default.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                Spacer(Modifier.size(12.dp))
                val text: String = when
                {
                    needsPermission -> stringResource(R.string.banner_notifications_off)
                    registration is RegistrationResult.PushUnavailable -> stringResource(R.string.banner_push_unavailable)
                    registration is RegistrationResult.Failed -> stringResource(R.string.banner_registration_failed)
                    else -> ""
                }
                Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.weight(1f))
                if (needsPermission)
                {
                    TextButton(onClick = onRequestPermission) { Text(stringResource(R.string.action_enable)) }
                }
                else if (registration is RegistrationResult.Failed)
                {
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(isFiltered: Boolean)
{
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Surface(shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(112.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (isFiltered) Icons.Default.Search else Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(52.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(if (isFiltered) R.string.empty_filtered_title else R.string.empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(if (isFiltered) R.string.empty_filtered_text else R.string.empty_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SwipeToDelete(onDelete: () -> Unit, modifier: Modifier, content: @Composable () -> Unit)
{
    val state: SwipeToDismissBoxState = rememberSwipeToDismissBoxState()
    LaunchedEffect(state.currentValue) {
        if (state.currentValue == SwipeToDismissBoxValue.EndToStart)
        {
            onDelete()
        }
    }

    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        modifier = modifier,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp).background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(18.dp)).padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    ) {
        content()
    }
}

private fun hasNotificationPermission(context: Context): Boolean
{
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
    {
        return true
    }

    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}
