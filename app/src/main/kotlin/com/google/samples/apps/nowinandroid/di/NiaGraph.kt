/*
 * © 2025 Tinder LLC
 */

package com.google.samples.apps.nowinandroid.di

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import coil.ImageLoader
import com.google.samples.apps.nowinandroid.NiaApplication
import com.google.samples.apps.nowinandroid.util.ProfileVerifierLogger
import com.google.samples.nowinandroid.core.metro.application.AppGraph
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import javax.inject.Singleton

// This graph is scoped for AppScope and Singleton
@Singleton
@DependencyGraph(scope = AppScope::class)
interface NiaGraph : AppGraph, ActivityGraph.Factory {
    val imageLoader: Lazy<ImageLoader>

    val profileVerifierLogger: ProfileVerifierLogger

    val workManagerConfiguration: Configuration

    fun inject(application: NiaApplication)

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@ApplicationContext @Provides application: Application): NiaGraph
    }

    @ApplicationContext
    @Provides
    fun provideApplicationContextQualified(@ApplicationContext application: Application): Context =
        application
}
