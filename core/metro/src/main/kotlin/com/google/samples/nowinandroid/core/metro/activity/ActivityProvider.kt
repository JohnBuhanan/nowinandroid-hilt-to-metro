package com.google.samples.nowinandroid.core.metro.activity

import android.app.Activity
import dagger.Module
import dagger.Provides
import dagger.hilt.migration.DisableInstallInCheck

/**
 * Interface that must be implemented by the Application class to provide ActivityGraph instances.
 */
// Put a dummy @Module here to protect Hilt KSP compiler
@Module
@DisableInstallInCheck
interface ActivityProvider {
    companion object {
        @Provides
        fun provideActivity(currentActivity: CurrentActivity): Activity =
            currentActivity.instance
    }
}
