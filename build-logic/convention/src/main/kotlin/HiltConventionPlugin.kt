/*
 * Copyright 2023 The Android Open Source Project
 *
 *   Licensed under the Apache License, Version 2.0 (the "License");
 *   you may not use this file except in compliance with the License.
 *   You may obtain a copy of the License at
 *
 *       https://www.apache.org/licenses/LICENSE-2.0
 *
 *   Unless required by applicable law or agreed to in writing, software
 *   distributed under the License is distributed on an "AS IS" BASIS,
 *   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *   See the License for the specific language governing permissions and
 *   limitations under the License.
 */

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.gradle.api.AndroidBasePlugin
import com.google.samples.apps.nowinandroid.libs
import dev.zacsweers.metro.gradle.MetroGradleSubplugin
import dev.zacsweers.metro.gradle.MetroPluginExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.findByType

class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val useMetro = providers.gradleProperty("useMetro")
                .map { it.toBoolean() }
                .getOrElse(false)

            if (useMetro) {
                metro()
            } else {
                hilt()
            }

            // Add support for Jvm Module, base on org.jetbrains.kotlin.jvm
            pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
                dependencies {
                    "implementation"(libs.findLibrary("hilt.core").get())
                    "implementation"(libs.findLibrary("metro.runtime").get())
                }
            }

            /** Add support for Android modules, based on [AndroidBasePlugin] */
            pluginManager.withPlugin("com.android.base") {
                // Configure conditional source sets for Metro/Hilt
                configureAndroidSourceSets(useMetro)

                dependencies {
                    "implementation"(libs.findLibrary("hilt.android").get())
                    "implementation"(project(":core:metro"))
                }
            }
        }
    }
}

private fun Project.configureAndroidSourceSets(useMetro: Boolean) {
    val kotlinSourceDir = if (useMetro) "src/metro/kotlin" else "src/hilt/kotlin"

    extensions.findByType<LibraryExtension>()?.apply {
        sourceSets {
            getByName("main") {
                java.srcDir(kotlinSourceDir)
            }
            if (useMetro) {
                // Add metro as source set - its manifest will be merged
                getByName("debug").apply {
                    manifest.srcFile("src/metro/AndroidManifest.xml")
                }
                getByName("release").apply {
                    manifest.srcFile("src/metro/AndroidManifest.xml")
                }
            }
        }
    }

    extensions.findByType<ApplicationExtension>()?.apply {
        sourceSets {
            getByName("main") {
                java.srcDir(kotlinSourceDir)
            }
            if (useMetro) {
                // Add metro manifest to debug and release build types
                getByName("debug").apply {
                    manifest.srcFile("src/metro/AndroidManifest.xml")
                }
                getByName("release").apply {
                    manifest.srcFile("src/metro/AndroidManifest.xml")
                }
            }
        }
    }
}

private fun Project.metro() {
    apply<MetroGradleSubplugin>()

    configure<MetroPluginExtension> {
        interop {
            includeDagger()
        }
    }

    pluginManager.withPlugin("com.android.base") {
        // Configure for application modules
        extensions.findByType<ApplicationExtension>()?.apply {
            defaultConfig {
                manifestPlaceholders["appComponentFactory"] =
                    "com.google.samples.apps.nowinandroid.di.MetroAppComponentFactory"
            }

            testBuildType = "debug"
        }

        // Configure for library modules
        extensions.findByType<LibraryExtension>()?.apply {
            defaultConfig {
                manifestPlaceholders["appComponentFactory"] =
                    "com.google.samples.apps.nowinandroid.di.MetroAppComponentFactory"
            }

            testBuildType = "debug"
        }

        // Use androidComponents API for test variant configuration (Application)
        extensions.findByType<ApplicationAndroidComponentsExtension>()?.apply {
            onVariants { variant ->
                variant.androidTest?.manifestPlaceholders?.put(
                    "appComponentFactory",
                    "com.google.samples.apps.nowinandroid.di.MetroAppComponentFactory",
                )
            }
        }

        // Use androidComponents API for test variant configuration (Library)
        extensions.findByType<LibraryAndroidComponentsExtension>()?.apply {
            onVariants { variant ->
                variant.androidTest?.manifestPlaceholders?.put(
                    "appComponentFactory",
                    "com.google.samples.apps.nowinandroid.di.MetroAppComponentFactory",
                )
            }
        }
    }
}

private fun Project.hilt() {
    apply(plugin = "com.google.devtools.ksp")

    pluginManager.withPlugin("com.android.base") {
        apply(plugin = "dagger.hilt.android.plugin")
    }

    dependencies {
        "ksp"(libs.findLibrary("hilt.compiler").get())
    }
}
