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

package com.google.samples.nowinandroid.core.metro.application

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import com.google.samples.nowinandroid.core.metro.viewmodel.ViewModelGraphProviderHolder
import com.google.samples.nowinandroid.core.metro.worker.MetroWorkerFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.zacsweers.metro.Provides

interface AppGraph : ViewModelGraphProviderHolder {

    @Provides
    fun provideConfiguration(workerFactory: MetroWorkerFactory): Configuration {
        return Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
    }

    @ApplicationContext
    @Provides
    fun provideApplicationContext(@ApplicationContext application: Application): Context =
        application
}