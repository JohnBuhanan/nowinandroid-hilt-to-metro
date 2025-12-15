/*
 * © 2025 Tinder LLC
 */

// Copyright (C) 2025 Zac Sweers
// SPDX-License-Identifier: Apache-2.0
package com.google.samples.nowinandroid.core.metro.viewmodel

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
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
inline fun <reified VM : ViewModel> assistedMetroViewModel(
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
    > assistedMetroViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = getViewModelStoreOwner(),
    key: String? = null,
    extras: CreationExtras =
        if (viewModelStoreOwner is HasDefaultViewModelProviderFactory) {
            viewModelStoreOwner.defaultViewModelCreationExtras
        } else {
            CreationExtras.Empty
        },
    crossinline createViewModel: FactoryType.() -> VM,
): VM {
    val factory = getMetroViewModelFactory(viewModelStoreOwner)
    return viewModel(
        viewModelStoreOwner = viewModelStoreOwner,
        key = key,
        factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
                    val factoryClass = FactoryType::class
                    val provider = factory.createManuallyAssistedFactory(factoryClass = factoryClass)
                    return modelClass.cast(provider().createViewModel())
                }
            },
        extras = extras,
    )
}

//@Composable
//inline fun <reified VM : ViewModel, reified VMAF : ViewModelAssistedFactory> assistedMetroViewModel(
//    viewModelStoreOwner: ViewModelStoreOwner = getViewModelStoreOwner(),
//    key: String? = null,
//    crossinline factoryProducer: (VMAF) -> VM,
//): VM {
//    val metroFactory = getMetroViewModelFactory(viewModelStoreOwner)
//
//    // Create a custom ViewModelProvider.Factory that wraps the Metro factory lookup
//    val customFactory = object : ViewModelProvider.Factory {
//        @Suppress("UNCHECKED_CAST")
//        override fun <T : ViewModel> create(
//            modelClass: Class<T>,
//            extras: CreationExtras,
//        ): T {
//            // Use the actual CreationExtras passed by the system (includes SavedStateHandle, etc.)
//            val viewModelGraph = metroFactory.viewModelGraph(extras)
//            val factoryProvider = viewModelGraph.assistedFactoryProviders[VM::class]
//                ?: throw IllegalArgumentException("No factory found for ${VM::class}")
//            val factory = factoryProvider() as VMAF
//            return factoryProducer(factory) as T
//        }
//    }
//
//    return if (key != null) {
//        ViewModelProvider(viewModelStoreOwner, customFactory)[key, VM::class.java]
//    } else {
//        ViewModelProvider(viewModelStoreOwner, customFactory)[VM::class.java]
//    }
//}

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
