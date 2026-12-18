// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * @brief The app's Room database.
 */
@Database(entities = [MessageEntity::class, ChannelEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase()
{
    abstract fun messageDao(): MessageDao

    companion object
    {
        const val NAME: String = "quikpush.db"
    }
}
