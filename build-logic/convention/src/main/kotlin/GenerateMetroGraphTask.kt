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

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.TypeSpec
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

@CacheableTask
abstract class GenerateMetroGraphTask : DefaultTask() {

    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val appComponentFactoryClass: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val packageNameValue = packageName.get()
        val outputDirValue = outputDir.get().asFile

        // Clear previous output
        outputDirValue.deleteRecursively()
        outputDirValue.mkdirs()

        // Generate MetroGraph.kt
        generateMetroGraphInterface(packageNameValue, outputDirValue)

        // Generate GeneratedMetroAppComponentFactory.kt
        generateFactoryClass(packageNameValue, outputDirValue)

        logger.lifecycle("Generated MetroGraph and GeneratedMetroAppComponentFactory in $outputDirValue")
    }

    private fun generateMetroGraphInterface(packageName: String, outputDir: java.io.File) {
        val metroGraphInterface = buildMetroGraphInterface()
        
        FileSpec.builder(packageName, "MetroGraph")
            .addType(metroGraphInterface)
            .indent("    ")
            .build()
            .writeTo(outputDir)
    }

    private fun buildMetroGraphInterface(): TypeSpec {
        return TypeSpec.interfaceBuilder("MetroGraph")
            .addAnnotation(buildDependencyGraphAnnotation())
            .addFunction(buildProvideContextFunction())
            .build()
    }

    private fun buildDependencyGraphAnnotation(): AnnotationSpec {
        return AnnotationSpec.builder(
            ClassName("dev.zacsweers.metro", "DependencyGraph"),
        )
            .addMember(
                "scope = %T::class",
                ClassName(
                    "com.google.samples.apps.nowinandroid.core.metro.application",
                    "MetroAppScope",
                ),
            )
            .build()
    }

    private fun buildProvideContextFunction(): FunSpec {
        return FunSpec.builder("provideContext")
            .addAnnotation(
                ClassName("dagger.hilt.android.qualifiers", "ApplicationContext"),
            )
            .addAnnotation(
                ClassName("dev.zacsweers.metro", "Provides"),
            )
            .addParameter(
                ParameterSpec.builder(
                    "application",
                    ClassName("android.app", "Application"),
                )
                    .addAnnotation(
                        ClassName("dagger.hilt.android.qualifiers", "ApplicationContext"),
                    )
                    .build(),
            )
            .returns(ClassName("android.content", "Context"))
            .addStatement("return application")
            .addKdoc(
                """
                Due to limitation with ApplicationContext annotation, we have this duplicate Provides below.
                If we simply used a different qualifier like @Named("ApplicationContext"),
                then this would not be required.
                """.trimIndent(),
            )
            .build()
    }

    private fun generateFactoryClass(packageName: String, outputDir: java.io.File) {
        val factoryClass = buildFactoryClass(packageName)
        
        FileSpec.builder(packageName, "GeneratedMetroAppComponentFactory")
            .addType(factoryClass)
            .indent("    ")
            .build()
            .writeTo(outputDir)
    }

    private fun buildFactoryClass(packageName: String): TypeSpec {
        return TypeSpec.classBuilder("GeneratedMetroAppComponentFactory")
            .superclass(
                ClassName(
                    "com.google.samples.apps.nowinandroid.core.metro.application",
                    "MetroAppComponentFactory",
                ),
            )
            .addAnnotation(
                ClassName("androidx.annotation", "Keep"),
            )
            .addFunction(buildCreateAppGraphFunction(packageName))
            .build()
    }

    private fun buildCreateAppGraphFunction(packageName: String): FunSpec {
        return FunSpec.builder("createAppGraph")
            .addModifiers(KModifier.OVERRIDE)
            .addParameter(
                ParameterSpec.builder(
                    "app",
                    ClassName("android.app", "Application"),
                ).build(),
            )
            .returns(
                ClassName(
                    "com.google.samples.apps.nowinandroid.core.metro.application",
                    "AppGraph",
                ),
            )
            .addCode(
                CodeBlock.builder()
                    .add("return (")
                    .add("%M", MemberName("dev.zacsweers.metro", "createGraph"))
                    .add("<%T>()", ClassName(packageName, "MetroGraph"))
                    .add(" as %T", ClassName(
                        "com.google.samples.apps.nowinandroid.core.metro.application",
                        "AppGraph", "Factory"
                    ))
                    .addStatement(").create(app)")
                    .build(),
            )
            .build()
    }
}
