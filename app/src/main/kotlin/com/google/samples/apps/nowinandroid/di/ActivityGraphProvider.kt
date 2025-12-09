package com.google.samples.apps.nowinandroid.di

import android.app.Activity

/**
 * Interface that must be implemented by the Application class to provide ActivityGraph instances.
 */
interface ActivityGraphProvider {
    fun createActivityGraph(activity: Activity): ActivityGraph
}
