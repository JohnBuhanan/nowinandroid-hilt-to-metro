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

package com.google.samples.nowinandroid.di

import android.app.Application
import android.content.Context
import com.google.samples.apps.nowinandroid.core.metro.application.MetroAppScope
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

// This is a dummy MetroGraph.
// Metro won't process a Dependency graph if it's not in the app or the androidTest sourceset.
// This one serves as a placeholder in MetroAppComponentFactory and then gets overridden
// by the generated ones.
@DependencyGraph(scope = MetroAppScope::class)
interface MetroGraph {
    /**
     * Due to limitation with ApplicationContext annotation, we have this duplicate Provides below.
     * If we simply used a different qualifier like @Named("ApplicationContext"),
     * then this would not be required.
     */
    @ApplicationContext
    @Provides
    fun provideContext(@ApplicationContext application: Application): Context = application
}
