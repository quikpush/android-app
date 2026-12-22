// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.di

import android.content.Context
import androidx.room.Room
import com.quikpush.android.data.db.AppDatabase
import com.quikpush.android.data.db.MessageDao
import com.quikpush.android.network.AuthApi
import com.quikpush.android.network.DeviceApi
import com.quikpush.android.network.JsonHttp
import com.quikpush.android.settings.SettingsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * @brief A scope that lives as long as the process, for work that must outlive a screen or service call.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object AppModule
{
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase
    {
        return Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()
    }

    @Provides
    fun provideMessageDao(database: AppDatabase): MessageDao = database.messageDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient
    {
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideJsonHttp(client: OkHttpClient): JsonHttp = JsonHttp(client)

    @Provides
    @Singleton
    fun provideAuthApi(http: JsonHttp, settings: SettingsRepository): AuthApi = AuthApi(http) { settings.current() }

    @Provides
    @Singleton
    fun provideDeviceApi(@ApplicationContext context: Context, http: JsonHttp, settings: SettingsRepository): DeviceApi = DeviceApi(context, http) { settings.current() }

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
