/*
 * © 2025 Tinder LLC
 */

// Copyright (C) 2025 Zac Sweers
// SPDX-License-Identifier: Apache-2.0
package com.google.samples.nowinandroid.core.metro.viewmodel

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.google.samples.nowinandroid.core.metro.activity.ActivityRetainedScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.Provider
import dev.zacsweers.metro.Provides
import kotlin.reflect.KClass

interface MetroViewModelMultibindings {
    @Multibinds(allowEmpty = true)
    val viewModelProviders: Map<KClass<out ViewModel>, Provider<ViewModel>>

    @Multibinds(allowEmpty = true)
    val assistedFactoryProviders: Map<KClass<out ViewModel>, Provider<ViewModelAssistedFactory>>

    @Multibinds(allowEmpty = true)
    val manualAssistedFactoryProviders:
        Map<KClass<out ManualViewModelAssistedFactory>, Provider<ManualViewModelAssistedFactory>>
}

@GraphExtension(ViewModelScope::class)
interface ViewModelGraph : MetroViewModelMultibindings {

    @Provides
    fun provideApplication(creationExtras: CreationExtras): Application =
        creationExtras[APPLICATION_KEY]!!

    @Provides
    fun provideSavedStateHandle(creationExtras: CreationExtras): SavedStateHandle =
        creationExtras.createSavedStateHandle()

    @ContributesTo(ActivityRetainedScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun create(@Provides creationExtras: CreationExtras): ViewModelGraph
    }
}
