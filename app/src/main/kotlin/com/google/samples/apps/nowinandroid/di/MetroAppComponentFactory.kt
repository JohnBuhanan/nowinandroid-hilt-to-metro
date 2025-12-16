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
import android.os.Bundle
import androidx.annotation.Keep
import androidx.core.app.AppComponentFactory
import com.google.samples.apps.nowinandroid.NiaApplication
import com.google.samples.nowinandroid.core.metro.activity.ActivityRetainedGraph
import com.google.samples.nowinandroid.core.metro.activity.CurrentActivityProvider
import dev.zacsweers.metro.asContribution
import java.util.WeakHashMap

/**
 * Helper interface for ActivityLifecycleCallbacks with default no-op implementations.
 */
interface SimpleActivityLifecycleCallbacks : Application.ActivityLifecycleCallbacks {
    override fun onActivityCreated(activity: Activity, bundle: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityResumed(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, bundle: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}
}

/**
 * AppComponentFactory that manages ActivityRetainedGraph and ActivityGraph lifecycle.
 *
 * - ActivityRetainedGraph: Created when activity is instantiated, survives configuration changes
 * - ActivityGraph: Created in onCreate, destroyed in onDestroy (does NOT survive config changes)
 *
 * Activities are created normally (no constructor injection), and member injection happens
 * in onCreate via the ActivityGraph.
 */
@Keep
class MetroAppComponentFactory : AppComponentFactory() {
    private lateinit var appGraphProvider: () -> NiaGraph
    private val activityRetainedGraphs = WeakHashMap<Activity, ActivityRetainedGraph>()
    private val activityGraphs = WeakHashMap<Activity, ActivityGraph>()

    override fun instantiateActivityCompat(
        cl: ClassLoader,
        className: String,
        intent: Intent?,
    ): Activity {
        // Create activity normally (no constructor injection)
        val activity = super.instantiateActivityCompat(cl, className, intent)

        // Create ActivityRetainedGraph for this activity
        val appGraph = appGraphProvider()
        val activityRetainedGraph = appGraph.asContribution<ActivityRetainedGraph.Factory>()
            .create()

        activityRetainedGraphs[activity] = activityRetainedGraph

        return activity
    }

    override fun instantiateApplicationCompat(cl: ClassLoader, className: String): Application {
        val app = super.instantiateApplicationCompat(cl, className)
        appGraphProvider = { (app as NiaApplication).appGraph }

        // Register global lifecycle callback to manage ActivityGraph lifecycle and member injection
        app.registerActivityLifecycleCallbacks(
            object : SimpleActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, bundle: Bundle?) {
                    // Get the ActivityRetainedGraph for this activity
                    val activityRetainedGraph = activityRetainedGraphs[activity] ?: return

                    // Create ActivityGraph for this activity instance
                    val currentActivityProvider = CurrentActivityProvider()
                    currentActivityProvider.setInstance(activity)
                    val activityGraph =
                        (activityRetainedGraph as com.google.samples.apps.nowinandroid.di.ActivityGraph.Factory)
                            .create(currentActivityProvider)

                    activityGraphs[activity] = activityGraph

                    // Automatically inject into activity (like Hilt's @AndroidEntryPoint)
                    injectActivity(activityGraph, activity)
                }

                override fun onActivityDestroyed(activity: Activity) {
                    // Clean up graphs when activity is destroyed
                    activityGraphs.remove(activity)

                    // Only remove ActivityRetainedGraph on final destroy (not config change)
                    if (activity.isFinishing) {
                        activityRetainedGraphs.remove(activity)
                    }
                }
            },
        )

        return app
    }

    /**
     * Automatically injects dependencies into an activity using reflection.
     * Looks for an inject(ActivityType) method on the ActivityGraph and calls it.
     * This mimics Hilt's @AndroidEntryPoint behavior.
     */
    private fun injectActivity(
        activityGraph: ActivityGraph,
        activity: Activity,
    ) {
        try {
            // Find the inject method that takes this activity's exact type or supertype
            val activityClass = activity::class.java
            val injectMethod = activityGraph::class.java.methods.find { method ->
                method.name == "inject" &&
                    method.parameterCount == 1 &&
                    method.parameterTypes[0].isAssignableFrom(activityClass)
            }

            if (injectMethod != null) {
                android.util.Log.d(
                    "MetroAppComponentFactory",
                    "Found inject method for ${activity::class.simpleName}: $injectMethod",
                )
                injectMethod.invoke(activityGraph, activity)
                android.util.Log.d(
                    "MetroAppComponentFactory",
                    "Successfully injected ${activity::class.simpleName}",
                )
            } else {
                android.util.Log.d(
                    "MetroAppComponentFactory",
                    "No inject method found for ${activity::class.simpleName}. " +
                        "Available methods: ${
                            activityGraph::class.java.methods.filter { it.name == "inject" }
                                .map { it.parameterTypes.contentToString() }
                        }",
                )
            }
        } catch (e: Exception) {
            android.util.Log.e(
                "MetroAppComponentFactory",
                "Failed to inject ${activity::class.simpleName}", e,
            )
        }
    }
}
