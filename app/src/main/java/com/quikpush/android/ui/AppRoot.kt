// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.quikpush.android.ui.channels.ChannelsScreen
import com.quikpush.android.ui.detail.MessageDetailScreen
import com.quikpush.android.ui.login.LoginScreen
import com.quikpush.android.ui.messages.MessagesScreen
import com.quikpush.android.ui.settings.SettingsScreen

/**
 * @brief Shows the login screen when signed out and the app navigation when signed in.
 */
@Composable
fun AppRoot(mainViewModel: MainViewModel)
{
    val session: SessionUiState by mainViewModel.session.collectAsStateWithLifecycle()
    val sessionExpired: Boolean by mainViewModel.sessionExpired.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Keyed on the state class so a new username does not restart the transition, and each side of the
        // crossfade renders its own state rather than the current one.
        AnimatedContent(targetState = session, contentKey = { it.javaClass }, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "session") { state ->
            when (state)
            {
                SessionUiState.Loading -> Box(Modifier.fillMaxSize())
                SessionUiState.SignedOut -> LoginScreen(isSessionExpired = sessionExpired)
                is SessionUiState.SignedIn -> SignedInNavigation(mainViewModel)
            }
        }
    }
}

@Composable
private fun SignedInNavigation(mainViewModel: MainViewModel)
{
    val navController: NavHostController = rememberNavController()
    val pendingMessageId: Long? by mainViewModel.pendingMessageId.collectAsStateWithLifecycle()
    LaunchedEffect(pendingMessageId) {
        val id: Long = pendingMessageId ?: return@LaunchedEffect
        navController.navigate(DetailRoute(id)) { launchSingleTop = true }
        mainViewModel.consumePendingMessage()
    }

    NavHost(
        navController = navController,
        startDestination = MessagesRoute,
        enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() }
    ) {
        composable<MessagesRoute> {
            MessagesScreen(
                mainViewModel = mainViewModel,
                onOpenMessage = { id -> navController.navigate(DetailRoute(id)) },
                onOpenSettings = { navController.navigate(SettingsRoute) }
            )
        }
        composable<DetailRoute> {
            MessageDetailScreen(onBack = { navController.popBackStack() })
        }
        composable<SettingsRoute> {
            SettingsScreen(onBack = { navController.popBackStack() }, onOpenChannels = { navController.navigate(ChannelsRoute) })
        }
        composable<ChannelsRoute> {
            ChannelsScreen(onBack = { navController.popBackStack() })
        }
    }
}
