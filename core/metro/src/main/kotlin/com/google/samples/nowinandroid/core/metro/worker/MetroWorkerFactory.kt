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

package com.google.samples.nowinandroid.core.metro.worker

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.reflect.KClass

/**
 * A [WorkerFactory] that uses Metro's dependency injection to create worker instances.
 *
 * Workers are registered via multibindings in the dependency graph, allowing for
 * modular worker registration without modifying this core factory.
 */
@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
@Inject
class MetroWorkerFactory(
    private val workerFactories: Map<KClass<out ListenableWorker>, @JvmSuppressWildcards WorkerAssistedFactory<out ListenableWorker>>,
) : WorkerFactory() {

    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? {
        // Find the factory for this worker class
        val factory = workerFactories.entries.find { (workerClass, _) ->
            workerClass.java.name == workerClassName
        }?.value

        return factory?.create(appContext, workerParameters)
    }
}
