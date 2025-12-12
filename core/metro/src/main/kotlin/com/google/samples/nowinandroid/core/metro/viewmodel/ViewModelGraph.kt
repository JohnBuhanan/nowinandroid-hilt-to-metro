/*
 * © 2025 Tinder LLC
 */

// Copyright (C) 2025 Zac Sweers
// SPDX-License-Identifier: Apache-2.0
package com.google.samples.nowinandroid.core.metro.viewmodel

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import assistedMetroViewModel
import com.google.samples.nowinandroid.core.metro.application.AppGraph
import dagger.BindsOptionalOf
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Includes
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.Provider
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import metroViewModel
import kotlin.reflect.KClass
import kotlin.reflect.cast

/** Factory for creating [ViewModelGraph] instances with the given [CreationExtras]. */
fun interface ViewModelGraphProvider : ViewModelProvider.Factory {
    fun buildViewModelGraph(extras: CreationExtras): ViewModelGraph
}

/**
 * CompositionLocal for providing the [ViewModelGraphProvider] to the Compose tree. This allows
 * [metroViewModel] and [assistedMetroViewModel] to access the provider.
 */
val LocalViewModelGraphProvider =
    staticCompositionLocalOf<ViewModelGraphProvider> { error("No ViewModelGraphProvider registered") }

/**
 * Base interface for the app-level dependency graph. Contains the [ViewModelGraphProvider] that can
 * be used to create ViewModelGraph instances.
 */
interface ViewModelGraphProviderHolder {
    val viewModelGraphProvider: ViewModelGraphProvider
}

/**
 * Base interface for the ViewModel-scoped dependency graph. Contains the multibindings for both
 * standard ViewModels and assisted ViewModels.
 */
interface ViewModelGraph {
    @Multibinds(allowEmpty = true)
    val viewModelProviders: Map<KClass<out ViewModel>, Provider<ViewModel>>

    @Multibinds(allowEmpty = true)
    val assistedFactoryProviders:
        Map<KClass<out ViewModelAssistedFactory>, Provider<ViewModelAssistedFactory>>
}

@DependencyGraph(ViewModelScope::class)
interface MetroViewModelGraph : ViewModelGraph {
    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Includes appGraph: AppGraph,
            @Provides extras: CreationExtras,
        ): MetroViewModelGraph
    }
}

@Inject
@ContributesBinding(AppScope::class)
class MetroViewModelGraphProvider(private val appGraph: AppGraph) : ViewModelGraphProvider {
    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        val viewModelGraph = buildViewModelGraph(extras)
        val viewModelProvider =
            requireNotNull(viewModelGraph.viewModelProviders[modelClass]) {
                "Unknown model class $modelClass"
            }
        return modelClass.cast(viewModelProvider())
    }

    override fun buildViewModelGraph(extras: CreationExtras): ViewModelGraph =
        createGraphFactory<MetroViewModelGraph.Factory>().create(appGraph, extras)
}