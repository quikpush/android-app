// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.data

/**
 * @brief Message priority from the push payload, 1 (min) to 5 (urgent), as in ADR 0002.
 *
 * Stored in the database by [value], never by ordinal.
 */
enum class Priority(val value: Int)
{
    MIN(1),
    LOW(2),
    DEFAULT(3),
    HIGH(4),
    URGENT(5);

    companion object
    {
        /**
         * @brief Maps a stored or received value to a priority.
         * @param value The priority number; out of range values are clamped.
         * @return The matching priority.
         */
        fun fromValue(value: Int): Priority
        {
            val clamped: Int = value.coerceIn(MIN.value, URGENT.value)
            return entries.first { it.value == clamped }
        }
    }
}
