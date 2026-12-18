// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.quikpush.android.data.Priority
import com.quikpush.android.settings.ThemeMode

private val LocalPriorityColors = staticCompositionLocalOf { LightPriorityColors }

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * @brief Whether the app is dark for a [ThemeMode].
 */
@Composable
fun isDarkTheme(mode: ThemeMode): Boolean
{
    return when (mode)
    {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

/**
 * @brief QuikPush Material 3 theme.
 * @param darkTheme Use the dark scheme.
 * @param pureBlack In dark mode, use black surfaces.
 */
@Composable
fun QuikPushTheme(darkTheme: Boolean, pureBlack: Boolean, content: @Composable () -> Unit)
{
    val colors: ColorScheme = when
    {
        darkTheme && pureBlack -> PureBlackColors
        darkTheme -> DarkColors
        else -> LightColors
    }
    val priorityColors: PriorityColors = if (darkTheme) DarkPriorityColors else LightPriorityColors

    CompositionLocalProvider(LocalPriorityColors provides priorityColors) {
        MaterialTheme(colorScheme = colors, typography = AppTypography, shapes = AppShapes, content = content)
    }
}

/**
 * @brief Accent colour of a priority in the current theme.
 */
@Composable
@ReadOnlyComposable
fun priorityColor(priority: Priority): Color
{
    val colors: PriorityColors = LocalPriorityColors.current
    return when (priority)
    {
        Priority.MIN -> colors.min
        Priority.LOW -> colors.low
        Priority.DEFAULT -> colors.default
        Priority.HIGH -> colors.high
        Priority.URGENT -> colors.urgent
    }
}
