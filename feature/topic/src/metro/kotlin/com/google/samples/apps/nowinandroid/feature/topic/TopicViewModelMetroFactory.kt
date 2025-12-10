/*
 * Copyright 2021 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.samples.apps.nowinandroid.feature.topic

import androidx.lifecycle.viewmodel.CreationExtras
import com.google.samples.nowinandroid.core.metro.viewmodel.ViewModelAssistedFactory
import com.google.samples.nowinandroid.core.metro.viewmodel.ViewModelAssistedFactoryKey
import com.google.samples.nowinandroid.core.metro.viewmodel.ViewModelScope
import dev.zacsweers.metro.ContributesIntoMap

@dev.zacsweers.metro.AssistedFactory
@ViewModelAssistedFactoryKey(TopicViewModel::class)
@ContributesIntoMap(ViewModelScope::class)
fun interface TopicViewModelMetroFactory : ViewModelAssistedFactory {
    val TopicIdKey = object : CreationExtras.Key<String> {}
    override fun create(extras: CreationExtras): TopicViewModel {
        // In a real app, you might extract SavedStateHandle or other extras here
        // For this example, we use a custom key to pass the topic ID
        val topicId = extras[TopicViewModel.TopicIdKey] ?: "default-user"
        return create(topicId)
    }

    fun create(@dev.zacsweers.metro.Assisted topicId: String): TopicViewModel
}
