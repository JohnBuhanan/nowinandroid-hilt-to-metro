package com.google.samples.apps.nowinandroid.di

import android.app.Activity
import com.google.samples.nowinandroid.core.metro.activity.ActivityScope
import com.google.samples.nowinandroid.core.metro.activity.CurrentActivity
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provider
import kotlin.reflect.KClass

@GraphExtension(ActivityScope::class)
interface ActivityGraph {
    val activityProviders: Map<KClass<out Activity>, Provider<Activity>>

//    val currentActivity: CurrentActivity

    @GraphExtension.Factory
    fun interface Factory {
        fun createActivityGraph(): ActivityGraph
    }
}
