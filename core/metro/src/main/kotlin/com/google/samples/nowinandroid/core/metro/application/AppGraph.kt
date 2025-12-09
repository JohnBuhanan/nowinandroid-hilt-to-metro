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
import androidx.work.ListenableWorker
import com.google.samples.nowinandroid.core.metro.viewmodel.ViewModelGraph
import com.google.samples.nowinandroid.core.metro.worker.WorkerAssistedFactory
import com.google.samples.nowinandroid.core.metro.worker.WorkerGraph
import dagger.hilt.android.qualifiers.ApplicationContext

import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.Provides
import kotlin.reflect.KClass

interface AppGraph : ViewModelGraph.Factory, WorkerGraph {
    /**
     * A multibinding map of worker classes to their assisted factories accessible for
     * [MetroWorkerFactory].
     */
    @Multibinds
    val workerFactories: Map<KClass<out ListenableWorker>, WorkerAssistedFactory<out ListenableWorker>>

    @ApplicationContext
    @Provides
    fun provideApplicationContext(@ApplicationContext application: Application): Context =
        application
}