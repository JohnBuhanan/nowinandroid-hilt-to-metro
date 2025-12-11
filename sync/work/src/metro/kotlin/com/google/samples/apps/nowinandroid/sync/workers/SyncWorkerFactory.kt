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

package com.google.samples.apps.nowinandroid.sync.workers

import android.content.Context
import androidx.work.WorkerParameters
import com.google.samples.apps.nowinandroid.core.analytics.AnalyticsHelper
import com.google.samples.apps.nowinandroid.core.data.repository.NewsRepository
import com.google.samples.apps.nowinandroid.core.data.repository.SearchContentsRepository
import com.google.samples.apps.nowinandroid.core.data.repository.TopicsRepository
import com.google.samples.apps.nowinandroid.core.datastore.NiaPreferencesDataSource
import com.google.samples.apps.nowinandroid.core.network.Dispatcher
import com.google.samples.apps.nowinandroid.core.network.NiaDispatchers.IO
import com.google.samples.apps.nowinandroid.sync.status.SyncSubscriber
import com.google.samples.nowinandroid.core.metro.worker.WorkerAssistedFactory
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ClassKey
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Factory for creating SyncWorker instances with Metro dependency injection.
 */
@ContributesIntoMap(AppScope::class)
@ClassKey(SyncWorker::class)
@Inject
internal class SyncWorkerFactory(
    private val niaPreferences: NiaPreferencesDataSource,
    private val topicRepository: TopicsRepository,
    private val newsRepository: NewsRepository,
    private val searchContentsRepository: SearchContentsRepository,
    @Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val analyticsHelper: AnalyticsHelper,
    private val syncSubscriber: SyncSubscriber,
) : WorkerAssistedFactory<SyncWorker> {

    override fun create(appContext: Context, workerParams: WorkerParameters): SyncWorker {
        return SyncWorker(
            appContext = appContext,
            workerParams = workerParams,
            niaPreferences = niaPreferences,
            topicRepository = topicRepository,
            newsRepository = newsRepository,
            searchContentsRepository = searchContentsRepository,
            ioDispatcher = ioDispatcher,
            analyticsHelper = analyticsHelper,
            syncSubscriber = syncSubscriber,
        )
    }
}
