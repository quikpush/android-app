// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.notify

import com.quikpush.android.settings.QuietHours
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuietHoursTest
{
    @Test
    fun disabledIsNeverQuiet()
    {
        val quietHours = QuietHours(isEnabled = false, startMinute = 0, endMinute = 1439)

        assertFalse(quietHours.isQuietAt(600))
    }

    @Test
    fun periodWithinADay()
    {
        val quietHours = QuietHours(isEnabled = true, startMinute = 13 * 60, endMinute = 15 * 60)

        assertFalse(quietHours.isQuietAt(13 * 60 - 1))
        assertTrue(quietHours.isQuietAt(13 * 60))
        assertTrue(quietHours.isQuietAt(15 * 60 - 1))
        assertFalse(quietHours.isQuietAt(15 * 60))
    }

    @Test
    fun periodCrossingMidnight()
    {
        val quietHours = QuietHours(isEnabled = true, startMinute = 22 * 60, endMinute = 7 * 60)

        assertTrue(quietHours.isQuietAt(23 * 60))
        assertTrue(quietHours.isQuietAt(0))
        assertTrue(quietHours.isQuietAt(6 * 60 + 59))
        assertFalse(quietHours.isQuietAt(7 * 60))
        assertFalse(quietHours.isQuietAt(12 * 60))
        assertTrue(quietHours.isQuietAt(22 * 60))
    }

    @Test
    fun equalStartAndEndIsNeverQuiet()
    {
        val quietHours = QuietHours(isEnabled = true, startMinute = 300, endMinute = 300)

        assertFalse(quietHours.isQuietAt(300))
    }
}
