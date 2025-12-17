/*
 * Copyright 2025 The Android Open Source Project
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

package com.google.samples.apps.nowinandroid.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.google.samples.apps.nowinandroid.core.testing.NiaTestApplication
import com.google.samples.nowinandroid.core.metro.MetroConfig
import com.google.samples.nowinandroid.core.metro.test.MetroTest
import dagger.hilt.android.testing.HiltAndroidRule
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * Unified injection rule that automatically works for both Metro and Hilt builds.
 *
 * Usage:
 * ```kotlin
 * class MyTest {
 *     @get:Rule
 *     val injection = InjectionRule(this)
 *
 *     @Inject
 *     lateinit var repository: TopicsRepository
 *
 *     // Injection happens automatically during rule setup
 * }
 * ```
 *
 * The rule automatically detects whether you're running a Metro or Hilt build
 * and uses the appropriate injection mechanism:
 * - Metro builds: Uses Metro's MembersInjector with NiaGraph
 * - Hilt builds: Delegates to HiltAndroidRule
 */
class InjectionRule(private val testInstance: MetroTest) : TestRule {

    private val delegateRule: TestRule by lazy {
        val app = ApplicationProvider.getApplicationContext<Application>()

        if (MetroConfig.USE_METRO) {
            // Metro build: use Metro injection
            MetroInjectionRule(testInstance)
        } else {
            // Hilt build: use HiltAndroidRule
            HiltAndroidRule(testInstance)
        }
    }

    /**
     * Manually trigger injection if needed.
     */
    fun inject() {
        when (val rule = delegateRule) {
            is HiltAndroidRule -> rule.inject()
            is MetroInjectionRule -> rule.inject()
        }
    }

    override fun apply(base: Statement, description: Description): Statement {
        return delegateRule.apply(base, description)
    }

    /**
     * Internal rule for Metro injection.
     * Mirrors HiltAndroidRule's behavior but uses Metro's graph.
     */
    private class MetroInjectionRule(
        private val testInstance: MetroTest,
    ) : TestRule {

        fun inject() {
            val app = ApplicationProvider.getApplicationContext<NiaTestApplication>()
            // Cast to NiaGraph to access testMembersInjector (which is populated in app module)
            val nia = app.appGraph

            nia.testMembersInjector[testInstance::class]!!.injectMembers(testInstance)
        }

        override fun apply(base: Statement, description: Description): Statement {
            return object : Statement() {
                override fun evaluate() {
                    // Run the actual test
                    base.evaluate()
                }
            }
        }
    }
}