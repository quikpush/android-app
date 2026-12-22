// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Adb
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quikpush.android.BuildConfig
import com.quikpush.android.R
import com.quikpush.android.settings.AppSettings
import com.quikpush.android.settings.QuietHours
import com.quikpush.android.settings.ThemeMode
import com.quikpush.android.settings.Urls
import com.quikpush.android.util.Share
import com.quikpush.android.util.TimeFormat

/**
 * @brief Which quiet hours bound a time picker edits.
 */
private enum class QuietBound
{
    START,
    END
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenChannels: () -> Unit, viewModel: SettingsViewModel = hiltViewModel())
{
    val context: Context = LocalContext.current
    val settings: AppSettings by viewModel.settings.collectAsStateWithLifecycle()
    val username: String? by viewModel.username.collectAsStateWithLifecycle()
    var editingBound: QuietBound? by remember { mutableStateOf(null) }
    var isChoosingRetention: Boolean by remember { mutableStateOf(false) }
    var isConfirmingLogout: Boolean by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back)) } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Section(stringResource(R.string.settings_section_appearance)) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_theme)) },
                    leadingContent = { Icon(Icons.Default.Contrast, contentDescription = null) },
                    supportingContent = {
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            val modes: List<Pair<ThemeMode, Int>> = listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.DARK to R.string.theme_dark)
                            modes.forEachIndexed { index, (mode, label) ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(index, modes.size)
                                ) { Text(stringResource(label)) }
                            }
                        }
                    },
                    colors = itemColors()
                )
                SwitchItem(
                    icon = Icons.Default.DarkMode,
                    title = stringResource(R.string.settings_pure_black),
                    summary = stringResource(R.string.settings_pure_black_summary),
                    checked = settings.pureBlack,
                    enabled = settings.themeMode != ThemeMode.LIGHT,
                    onCheckedChange = viewModel::setPureBlack
                )
            }

            Section(stringResource(R.string.settings_section_notifications)) {
                ClickItem(Icons.Default.Tag, stringResource(R.string.settings_channels), stringResource(R.string.settings_channels_summary), onOpenChannels)
                ClickItem(Icons.Default.NotificationsActive, stringResource(R.string.settings_system_notifications), stringResource(R.string.settings_system_notifications_summary)) {
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                }
                SwitchItem(
                    icon = Icons.Default.Bedtime,
                    title = stringResource(R.string.settings_quiet_hours),
                    summary = stringResource(R.string.settings_quiet_hours_summary),
                    checked = settings.quietHours.isEnabled,
                    enabled = true,
                    onCheckedChange = { viewModel.setQuietHours(settings.quietHours.copy(isEnabled = it)) }
                )
                if (settings.quietHours.isEnabled)
                {
                    ClickItem(Icons.Default.Schedule, stringResource(R.string.settings_quiet_start), TimeFormat.minuteOfDay(settings.quietHours.startMinute)) { editingBound = QuietBound.START }
                    ClickItem(Icons.Default.Schedule, stringResource(R.string.settings_quiet_end), TimeFormat.minuteOfDay(settings.quietHours.endMinute)) { editingBound = QuietBound.END }
                }
            }

            Section(stringResource(R.string.settings_section_storage)) {
                ClickItem(Icons.Default.History, stringResource(R.string.settings_retention), retentionLabel(settings.retentionDays)) { isChoosingRetention = true }
            }

            Section(stringResource(R.string.settings_section_account)) {
                ListItem(
                    headlineContent = { Text(username ?: "") },
                    supportingContent = { Text(stringResource(R.string.settings_signed_in)) },
                    leadingContent = { Icon(Icons.Default.Person, contentDescription = null) },
                    colors = itemColors()
                )
                ClickItem(Icons.AutoMirrored.Filled.Logout, stringResource(R.string.settings_sign_out), null) { isConfirmingLogout = true }
            }

            Section(stringResource(R.string.settings_section_about)) {
                ClickItem(Icons.Default.Info, stringResource(R.string.app_name), stringResource(R.string.settings_about_summary, BuildConfig.VERSION_NAME)) {
                    Share.openUrl(context, SOURCE_URL)
                }
            }

            if (BuildConfig.DEBUG) {
                Section(stringResource(R.string.settings_section_debug)){
                    SwitchItem(
                        icon = Icons.Default.Adb,
                        title = stringResource(R.string.settings_debug_active),
                        summary = stringResource(R.string.settings_debug_summary),
                        checked = settings.debugServer,
                        enabled = true,
                        onCheckedChange = {viewModel.setDebugServer(it) }
                    )
                    if (settings.debugServer)
                    {
                        InputItem(Icons.Default.Info, "", "", settings.urls.debugServerUrl, { Urls.normalize(it) != null }, viewModel::setDebugServerUrl)
                    }
                }
            }
        }
    }

    val bound: QuietBound? = editingBound
    if (bound != null)
    {
        val initial: Int = if (bound == QuietBound.START) settings.quietHours.startMinute else settings.quietHours.endMinute
        TimePickerDialog(
            title = stringResource(if (bound == QuietBound.START) R.string.settings_quiet_start else R.string.settings_quiet_end),
            initialMinute = initial,
            onDismiss = { editingBound = null },
            onConfirm = { minute ->
                editingBound = null
                val updated: QuietHours = if (bound == QuietBound.START) settings.quietHours.copy(startMinute = minute) else settings.quietHours.copy(endMinute = minute)
                viewModel.setQuietHours(updated)
            }
        )
    }

    if (isChoosingRetention)
    {
        AlertDialog(
            onDismissRequest = { isChoosingRetention = false },
            title = { Text(stringResource(R.string.settings_retention)) },
            text = {
                Column {
                    for (days in AppSettings.RETENTION_CHOICES)
                    {
                        Row(
                            Modifier.fillMaxWidth().selectable(selected = settings.retentionDays == days, role = Role.RadioButton, onClick = {
                                isChoosingRetention = false
                                viewModel.setRetentionDays(days)
                            }).padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = settings.retentionDays == days, onClick = null)
                            Spacer(Modifier.padding(start = 12.dp))
                            Text(retentionLabel(days))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { isChoosingRetention = false }) { Text(stringResource(R.string.action_close)) } }
        )
    }

    if (isConfirmingLogout)
    {
        AlertDialog(
            onDismissRequest = { isConfirmingLogout = false },
            title = { Text(stringResource(R.string.sign_out_title)) },
            text = { Text(stringResource(R.string.sign_out_text)) },
            confirmButton = {
                TextButton(onClick = {
                    isConfirmingLogout = false
                    viewModel.logout()
                }) { Text(stringResource(R.string.settings_sign_out)) }
            },
            dismissButton = { TextButton(onClick = { isConfirmingLogout = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun retentionLabel(days: Int): String
{
    return if (days == 0) stringResource(R.string.retention_forever) else pluralStringResource(R.plurals.retention_days, days, days)
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit)
{
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 28.dp, top = 20.dp, bottom = 8.dp)
    )
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Column(Modifier.padding(vertical = 4.dp)) { content() }
    }
}

@Composable
private fun itemColors() = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent)

@Composable
private fun ClickItem(icon: ImageVector, title: String, summary: String?, onClick: () -> Unit)
{
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = summary?.let { { Text(it) } },
        leadingContent = { Icon(icon, contentDescription = null) },
        colors = itemColors(),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun SwitchItem(icon: ImageVector, title: String, summary: String, checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit)
{
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        colors = itemColors(),
        modifier = Modifier.selectable(selected = checked, enabled = enabled, role = Role.Switch, onClick = { onCheckedChange(!checked) })
    )
}

@Composable
private fun InputItem(icon: ImageVector, title: String, summary: String, initialValue: String, isValid: (String) -> Boolean, onSubmit: (String) -> Unit)
{
    var text: String by remember(initialValue) { mutableStateOf(initialValue) }

    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = {
            TextField(
                value = text,
                onValueChange = { text = it },
                isError = !isValid(text),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (isValid(text))
                    {
                        onSubmit(text)
                        defaultKeyboardAction(ImeAction.Done)
                    }
                })
            )
        },
        colors = itemColors()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(title: String, initialMinute: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit)
{
    val context: Context = LocalContext.current
    val state: TimePickerState = rememberTimePickerState(initialHour = initialMinute / 60, initialMinute = initialMinute % 60, is24Hour = android.text.format.DateFormat.is24HourFormat(context))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.action_ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

private const val SOURCE_URL: String = "https://github.com/quikpush/android-app"
