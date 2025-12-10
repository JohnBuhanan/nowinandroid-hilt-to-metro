package com.google.samples.apps.nowinandroid.di

import android.app.Activity
import com.google.samples.nowinandroid.core.metro.activity.ActivityScope
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provider
import kotlin.reflect.KClass

@GraphExtension(ActivityScope::class)
interface ActivityGraph : ActivityProvider {
    val activityProviders: Map<KClass<out Activity>, Provider<Activity>>


//
//    val activity: Lazy<Activity>

    @GraphExtension.Factory
    fun interface Factory {
        fun createActivityGraph(): ActivityGraph
    }
}
