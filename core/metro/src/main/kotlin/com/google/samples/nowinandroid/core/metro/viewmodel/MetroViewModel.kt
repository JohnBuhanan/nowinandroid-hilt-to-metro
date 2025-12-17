/*
 * © 2025 Tinder LLC
 */

// Copyright (C) 2025 Zac Sweers
// SPDX-License-Identifier: Apache-2.0
package com.google.samples.nowinandroid.core.metro.viewmodel

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.samples.nowinandroid.core.metro.MetroConfig
import kotlin.reflect.KClass
import kotlin.reflect.cast

//@Composable
//inline fun <reified VM : ViewModel> metroViewModel(
//    viewModelStoreOwner: ViewModelStoreOwner = getViewModelStoreOwner(),
//    key: String? = null,
//): VM {
//    val provider = getViewModelProvider(viewModelStoreOwner)
//    return if (key != null) {
//        provider[key, VM::class.java]
//    } else {
//        provider[VM::class.java]
//    }
//}

@Composable
inline fun <reified VM : ViewModel> metroViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = getViewModelStoreOwner(),
    key: String? = null,
): VM =
    viewModel(
        viewModelStoreOwner = viewModelStoreOwner,
        key = key,
        factory = getMetroViewModelFactory(viewModelStoreOwner),
    )

@Composable
inline fun <reified VM : ViewModel> metroViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = getViewModelStoreOwner(),
    key: String? = null,
    extras: CreationExtras =
        if (viewModelStoreOwner is HasDefaultViewModelProviderFactory) {
            viewModelStoreOwner.defaultViewModelCreationExtras
        } else {
            CreationExtras.Empty
        },
): VM =
    viewModel(
        viewModelStoreOwner = viewModelStoreOwner,
        key = key,
        factory = getMetroViewModelFactory(viewModelStoreOwner),
        extras = extras,
    )

@Composable
inline fun <
    reified VM : ViewModel,
    reified FactoryType : ManualViewModelAssistedFactory,
    > metroViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = getViewModelStoreOwner(),
    key: String? = null,
    extras: CreationExtras =
        if (viewModelStoreOwner is HasDefaultViewModelProviderFactory) {
            viewModelStoreOwner.defaultViewModelCreationExtras
        } else {
            CreationExtras.Empty
        },
    noinline creationCallback: FactoryType.() -> VM,
): VM {
    val factory = getMetroViewModelFactory(viewModelStoreOwner)
    // Capture the reified type before creating the anonymous object
    val factoryClass = FactoryType::class
    return viewModel(
        viewModelStoreOwner = viewModelStoreOwner,
        key = key,
        factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(
                    modelClass: KClass<T>,
                    extras: CreationExtras,
                ): T {
                    val provider =
                        factory.createManuallyAssistedFactory(factoryClass = factoryClass)
                    return modelClass.cast(provider().creationCallback())
                }
            },
        extras = extras,
    )
}

@Composable
fun getViewModelStoreOwner(): ViewModelStoreOwner {
    return LocalContext.current as ViewModelStoreOwner
}

@Composable
fun getViewModelProvider(viewModelStoreOwner: ViewModelStoreOwner): ViewModelProvider {
    val factory = getMetroViewModelFactory(viewModelStoreOwner)
    return ViewModelProvider(viewModelStoreOwner, factory)
}

@Composable
@Suppress("UNCHECKED_CAST")
fun getMetroViewModelFactory(viewModelStoreOwner: ViewModelStoreOwner): MetroViewModelFactory {
    return (viewModelStoreOwner as HasDefaultViewModelProviderFactory)
        .defaultViewModelProviderFactory as MetroViewModelFactory
}

// Wrapper functions that delegate to either Hilt or Metro based on MetroConfig

/**
 * Inject ViewModel composable that delegates to either [hiltViewModel] or [metroViewModel]
 * based on [MetroConfig.USE_METRO].
 */
@Composable
inline fun <reified VM : ViewModel> injectViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = getViewModelStoreOwner(),
    key: String? = null,
): VM {
    return if (MetroConfig.USE_METRO) {
        metroViewModel(viewModelStoreOwner = viewModelStoreOwner, key = key)
    } else {
        hiltViewModel(viewModelStoreOwner = viewModelStoreOwner, key = key)
    }
}

@Composable
inline fun <reified VM : ViewModel> injectViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = getViewModelStoreOwner(),
    key: String? = null,
    extras: CreationExtras =
        if (viewModelStoreOwner is HasDefaultViewModelProviderFactory) {
            viewModelStoreOwner.defaultViewModelCreationExtras
        } else {
            CreationExtras.Empty
        },
): VM {
    return if (MetroConfig.USE_METRO) {
        metroViewModel(
            viewModelStoreOwner = viewModelStoreOwner,
            key = key,
            extras = extras,
        )
    } else {
        // Hilt doesn't expose extras parameter; it uses defaultViewModelCreationExtras automatically
        hiltViewModel(
            viewModelStoreOwner = viewModelStoreOwner,
            key = key,
        )
    }
}

/**
 * Inject assisted ViewModel with manual factory composable that delegates to either
 * [hiltViewModel] or [metroViewModel] based on [MetroConfig.USE_METRO].
 *
 * For Hilt: FactoryType should extend ViewModelProvider.Factory
 * For Metro: FactoryType should extend ManualViewModelAssistedFactory
 */
@Composable
inline fun <
    reified VM : ViewModel,
    reified FactoryType : ManualViewModelAssistedFactory,
    > injectViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = getViewModelStoreOwner(),
    key: String? = null,
    extras: CreationExtras =
        if (viewModelStoreOwner is HasDefaultViewModelProviderFactory) {
            viewModelStoreOwner.defaultViewModelCreationExtras
        } else {
            CreationExtras.Empty
        },
    noinline creationCallback: FactoryType.() -> VM,
): VM {
    return if (MetroConfig.USE_METRO) {
        metroViewModel(
            viewModelStoreOwner = viewModelStoreOwner,
            key = key,
            extras = extras,
            creationCallback = creationCallback,
        )
    } else {
        // Hilt version doesn't support extras parameter
        hiltViewModel<VM, FactoryType>(
            viewModelStoreOwner = viewModelStoreOwner,
            key = key,
            creationCallback = creationCallback,
        )
    }
}
