import de.comahe.i18n4k.forLocaleTag
import de.comahe.i18n4k.generator.GenerationTargetPlatform
import de.comahe.i18n4k.generator.I18n4kGeneratorSettings
import de.comahe.i18n4k.generator.I18n4kProcessor
import de.comahe.i18n4k.messages.formatter.MessageFormatterDefault
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-library`
    `maven-publish`
}

dependencies {
    api(projects.kotlin)
    api(projects.adventure)
    api(libs.i18n4k.core)
    testRuntimeOnly(libs.adventure.gson)
}

val testI18nInputDir = layout.projectDirectory.dir("src/test/resources")
val generatedTestI18nSourcesDir = layout.buildDirectory.dir("generated/sources/testI18n4k")
val generatedTestI18nResourcesDir = layout.buildDirectory.dir("generated/resources/testI18n4k")

val generateTestI18n4kFiles = tasks.register("generateTestI18n4kFiles") {
    group = "build"
    description = "Generates type-safe i18n4k message bundle accessors for tests."
    val inputDirProvider = testI18nInputDir
    val sourcesDirProvider = generatedTestI18nSourcesDir
    val resourcesDirProvider = generatedTestI18nResourcesDir
    inputs.dir(inputDirProvider).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(sourcesDirProvider)
    outputs.dir(resourcesDirProvider)

    doLast {
        I18n4kProcessor(
            inputDirectory = inputDirProvider.asFile,
            packageName = null,
            messageFormatter = MessageFormatterDefault,
            generatorSetting = I18n4kGeneratorSettings(
                generatedSourceDir = sourcesDirProvider.get().asFile,
                generatedLanguageFilesDir = resourcesDirProvider.get().asFile,
                languageFilesDirAndroidRawResourceStyle = false,
                commentLocale = null,
                sourceCodeLocales = listOf(forLocaleTag("en")),
                generationTarget = GenerationTargetPlatform.JVM,
                valueTypesEnabled = false,
                valueTypesMapping = emptyMap(),
                enableJsExportAnnotation = false,
            ),
            logger = Logging.getLogger("i18n4k-test"),
        ).execute()
    }
}

extensions.configure<KotlinJvmProjectExtension> {
    sourceSets.named("test") {
        kotlin.srcDir(generateTestI18n4kFiles.map { generatedTestI18nSourcesDir })
    }
}

sourceSets.named("test") {
    resources.srcDir(generateTestI18n4kFiles.map { generatedTestI18nResourcesDir })
}
