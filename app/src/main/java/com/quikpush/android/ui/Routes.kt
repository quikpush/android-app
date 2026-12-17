// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui

import kotlinx.serialization.Serializable

@Serializable
data object MessagesRoute

@Serializable
data class DetailRoute(val id: Long)

@Serializable
data object SettingsRoute

@Serializable
data object ChannelsRoute
