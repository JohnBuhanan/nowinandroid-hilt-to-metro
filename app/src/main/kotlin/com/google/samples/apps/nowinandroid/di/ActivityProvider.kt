package com.google.samples.apps.nowinandroid.di

import android.app.Activity
import dagger.Provides

/**
 * Interface that must be implemented by the Application class to provide ActivityGraph instances.
 */
interface ActivityProvider {
    val currentActivity: CurrentActivity

    @Provides
    fun provideActivity(currentActivity: CurrentActivity): Activity =
        currentActivity.instance
}
