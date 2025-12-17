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

package com.google.samples.apps.nowinandroid.core.testing

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

/**
 * A custom runner to set up the instrumented application class for tests.
 *
 * This runner acts like AppComponentFactory for tests - it intercepts Application
 * creation and replaces it with a test-specific Application:
 * - Uses NiaTestApplication (from app metro source set) which initializes Metro test graph
 * - Falls back to [dagger.hilt.android.testing.HiltTestApplication] for Hilt-only tests
 */
//class NiaTestRunner : AndroidJUnitRunner() {
//    override fun newApplication(cl: ClassLoader, name: String, context: Context): Application {
//        // For Metro tests: use NiaTestApplication from app module's metro source set
//        // Using fully qualified string to avoid cross-module dependency issues
//        return super.newApplication(
//            cl,
//            "com.google.samples.apps.nowinandroid.di.NiaTestApplication",
//            context
//        )
//    }
//}
