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

@Composable
inline fun <reified VM : ViewModel> metroViewModel(
    viewModelStoreOwner: ViewModelStoreOwner = LocalContext.current as ViewModelStoreOwner,
    key: String? = null,
): VM {
    val factory = getMetroViewModelProviderFactory(viewModelStoreOwner)
    val provider = ViewModelProvider(viewModelStoreOwner, factory)
    return if (key != null) {
        provider[key, VM::class.java]
    } else {
        provider[VM::class.java]
    }
}

@Suppress("UNCHECKED_CAST")
fun getMetroViewModelProviderFactory(viewModelStoreOwner: ViewModelStoreOwner): MetroViewModelFactory {
    return (viewModelStoreOwner as HasDefaultViewModelProviderFactory)
        .defaultViewModelProviderFactory as MetroViewModelFactory
}
