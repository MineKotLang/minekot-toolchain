package org.minekot.toolchain

import de.comahe.i18n4k.forLocaleTag
import de.comahe.i18n4k.generator.GenerationTargetPlatform
import de.comahe.i18n4k.generator.I18n4kGeneratorSettings
import de.comahe.i18n4k.generator.I18n4kProcessor
import de.comahe.i18n4k.messages.formatter.MessageFormatterDefault
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.*

/**
 * Generates type-safe `i18n4k` message bundle Kotlin accessors from `.properties` bundles.
 */
@CacheableTask
abstract class GenerateMineKotI18nTask : DefaultTask() {
    /** Input directory containing `i18n4k` `.properties` bundles. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inputDirectory: DirectoryProperty

    /** Optional base package name for generated bundles. */
    @get:Input
    @get:Optional
    abstract val packageName: Property<String>

    /** Locales compiled directly into generated Kotlin objects. */
    @get:Input
    abstract val sourceCodeLocales: ListProperty<String>

    /** Output directory for generated Kotlin source files. */
    @get:OutputDirectory
    abstract val generatedSourcesDirectory: DirectoryProperty

    /** Output directory for generated language resource files. */
    @get:OutputDirectory
    abstract val generatedResourcesDirectory: DirectoryProperty

    /** Executes `i18n4k` code generation. */
    @TaskAction
    fun generate() {
        I18n4kProcessor(
            inputDirectory = inputDirectory.get().asFile,
            packageName = packageName.orNull,
            messageFormatter = MessageFormatterDefault,
            generatorSetting = I18n4kGeneratorSettings(
                generatedSourceDir = generatedSourcesDirectory.get().asFile,
                generatedLanguageFilesDir = generatedResourcesDirectory.get().asFile,
                languageFilesDirAndroidRawResourceStyle = false,
                commentLocale = null,
                sourceCodeLocales = sourceCodeLocales.get().map(::forLocaleTag),
                generationTarget = GenerationTargetPlatform.JVM,
                valueTypesEnabled = false,
                valueTypesMapping = emptyMap(),
                enableJsExportAnnotation = false,
            ),
            logger = logger,
        ).execute()
    }
}
