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

/*
 * © 2025 Tinder LLC
 */

package com.google.samples.apps.nowinandroid.di

import android.app.Activity
import android.app.Application
import android.content.Intent
import androidx.annotation.Keep
import androidx.core.app.AppComponentFactory
import com.google.samples.apps.nowinandroid.NiaApplication
import com.google.samples.nowinandroid.core.metro.activity.ActivityRetainedGraph
import com.google.samples.nowinandroid.core.metro.activity.CurrentActivityProvider
import dev.zacsweers.metro.asContribution

/**
 * AppComponentFactory that creates a new ActivityGraph for each activity instance.
 * Provides proper ActivityRetainedScope behavior equivalent to Hilt's ActivityComponent.
 */
@Keep
class MetroAppComponentFactory : AppComponentFactory() {
    private lateinit var appGraphProvider: () -> NiaGraph

    override fun instantiateActivityCompat(
        cl: ClassLoader,
        className: String,
        intent: Intent?,
    ): Activity {
        val appGraph = appGraphProvider()
        val currentActivityProvider = CurrentActivityProvider()
        val activityGraph = appGraph.asContribution<ActivityRetainedGraph.Factory>()
            .create(currentActivityProvider)

        val clazz = Class.forName(className, false, cl).asSubclass(Activity::class.java)
        val provider = activityGraph.activityProviders[clazz.kotlin]
            ?: return super.instantiateActivityCompat(cl, className, intent)

        val activity = provider()
        currentActivityProvider.setInstance(activity)

        return activity
    }

    override fun instantiateApplicationCompat(cl: ClassLoader, className: String): Application {
        val app = super.instantiateApplicationCompat(cl, className)
        appGraphProvider = { (app as NiaApplication).appGraph }
        return app
    }
}
