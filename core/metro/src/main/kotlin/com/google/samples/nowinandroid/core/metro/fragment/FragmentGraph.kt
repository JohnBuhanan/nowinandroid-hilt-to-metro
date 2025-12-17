package com.google.samples.nowinandroid.core.metro.fragment

import com.google.samples.nowinandroid.core.metro.activity.ActivityScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension

@GraphExtension(scope = FragmentScope::class)
interface FragmentGraph {

    @ContributesTo(ActivityScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun create(): FragmentGraph
    }
}