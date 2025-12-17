/*
 * Copyright 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.samples.apps.nowinandroid.di

import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkerFactory
import dagger.BindsOptionalOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import java.util.Optional
import javax.inject.Singleton
import kotlin.jvm.optionals.getOrDefault

@Module
@InstallIn(SingletonComponent::class)
@ContributesTo(AppScope::class)
interface WorkManagerModule {
    @BindsOptionalOf
    fun bindOptionalWorkerFactory(): WorkerFactory

    @BindsOptionalOf
    fun bindOptionalHiltWorkerFactory(): HiltWorkerFactory

    companion object {
        @Provides
        @Singleton
        fun provideWorkManagerConfiguration(
            workerFactory: Optional<WorkerFactory>,
            hiltWorkerFactory: Optional<HiltWorkerFactory>,
        ): Configuration {
            return Configuration.Builder()
                .setWorkerFactory(hiltWorkerFactory.getOrDefault(workerFactory.get()))
                .build()
        }
    }
}
