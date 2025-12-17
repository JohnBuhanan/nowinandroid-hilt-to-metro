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

import android.app.Application
import android.content.Context
import com.google.samples.nowinandroid.core.metro.application.AppGraph
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.MembersInjector
import dev.zacsweers.metro.Provides
import javax.inject.Singleton

// This graph is scoped for AppScope and Singleton
@Singleton
@DependencyGraph(scope = AppScope::class)
interface NiaGraph : AppGraph {

    val applicationMembersInjectors: MembersInjector<Application>

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@ApplicationContext @Provides application: Application): NiaGraph
    }

    @ApplicationContext
    @Provides
    fun provideApplicationContextQualified(@ApplicationContext application: Application): Context =
        application
}