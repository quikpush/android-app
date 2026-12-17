// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.util

import android.content.Context
import android.text.format.DateUtils
import com.quikpush.android.R
import java.text.DateFormat
import java.util.Date

/**
 * @brief Date and time formatting for messages.
 */
object TimeFormat
{
    /**
     * @brief Short relative time such as "5 min. ago", "Just now" under a minute, or a date for older messages.
     */
    fun relative(context: Context, timeMillis: Long, nowMillis: Long): String
    {
        if (nowMillis - timeMillis in 0 until DateUtils.MINUTE_IN_MILLIS)
        {
            return context.getString(R.string.time_just_now)
        }

        return DateUtils.getRelativeTimeSpanString(timeMillis, nowMillis, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()
    }

    /**
     * @brief Full localised date and time.
     */
    fun full(timeMillis: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timeMillis))

    /**
     * @brief Localised time of day for a minute after midnight.
     */
    fun minuteOfDay(minute: Int): String
    {
        val calendar: java.util.Calendar = java.util.Calendar.getInstance()
        calendar.set(java.util.Calendar.HOUR_OF_DAY, minute / 60)
        calendar.set(java.util.Calendar.MINUTE, minute % 60)
        return DateFormat.getTimeInstance(DateFormat.SHORT).format(calendar.time)
    }
}
