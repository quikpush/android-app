// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quikpush.android.settings.AppSettings
import com.quikpush.android.ui.theme.QuikPushTheme
import com.quikpush.android.ui.theme.isDarkTheme
import com.quikpush.android.util.Share
import dagger.hilt.android.AndroidEntryPoint

/**
 * @brief The single activity hosting the Compose UI.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity()
{
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?)
    {
        installSplashScreen().setKeepOnScreenCondition { viewModel.isLoading }
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null)
        {
            handleIntent(intent)
        }

        setContent { Root() }
    }

    override fun onNewIntent(intent: Intent)
    {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    @Composable
    private fun Root()
    {
        val settings: AppSettings = viewModel.settings.collectAsStateWithLifecycle().value ?: AppSettings()
        val darkTheme: Boolean = isDarkTheme(settings.themeMode)
        DisposableEffect(darkTheme) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
            )
            onDispose {}
        }
        QuikPushTheme(darkTheme = darkTheme, pureBlack = settings.pureBlack) {
            AppRoot(viewModel)
        }
    }

    private fun handleIntent(intent: Intent)
    {
        val messageId: Long = intent.getLongExtra(EXTRA_MESSAGE_ID, -1)
        if (intent.action == ACTION_OPEN_URL)
        {
            if (messageId >= 0)
            {
                viewModel.acknowledge(messageId)
            }

            val url: String? = intent.dataString
            if (url != null)
            {
                Share.openUrl(this, url)
            }

            return
        }

        if (messageId >= 0)
        {
            viewModel.openMessage(messageId)
        }
    }

    companion object
    {
        const val EXTRA_MESSAGE_ID: String = "message_id"
        const val ACTION_OPEN_URL: String = "com.quikpush.android.action.OPEN_URL"
    }
}
