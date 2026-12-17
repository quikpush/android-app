// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.settings

/**
 * @brief A daily quiet period, in minutes after local midnight. During it notifications below urgent priority are
 * posted silently. The period may cross midnight (start after end).
 * @param isEnabled Whether quiet hours apply.
 * @param startMinute Start, 0..1439.
 * @param endMinute End (exclusive), 0..1439.
 */
data class QuietHours(
    val isEnabled: Boolean = false,
    val startMinute: Int = DEFAULT_START,
    val endMinute: Int = DEFAULT_END
)
{
    /**
     * @brief Whether [minuteOfDay] falls in the quiet period.
     * @param minuteOfDay Minutes after local midnight, 0..1439.
     */
    fun isQuietAt(minuteOfDay: Int): Boolean
    {
        if (!isEnabled || startMinute == endMinute)
        {
            return false
        }

        if (startMinute < endMinute)
        {
            return minuteOfDay in startMinute until endMinute
        }

        return minuteOfDay >= startMinute || minuteOfDay < endMinute
    }

    companion object
    {
        const val DEFAULT_START: Int = 22 * 60
        const val DEFAULT_END: Int = 7 * 60
    }
}
