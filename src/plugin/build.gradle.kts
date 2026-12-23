import de.comahe.i18n4k.forLocaleTag
import de.comahe.i18n4k.generator.GenerationTargetPlatform
import de.comahe.i18n4k.generator.I18n4kGeneratorSettings
import de.comahe.i18n4k.generator.I18n4kProcessor
import de.comahe.i18n4k.messages.formatter.MessageFormatterDefault
import org.gradle.jvm.tasks.Jar

plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-gradle-plugin`
    `maven-publish`
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.kotlin.serialization.gradle.plugin)
    compileOnly(libs.ksp.gradle.plugin)
    implementation(libs.detekt.gradle.plugin)
    implementation(libs.detekt.formatting)
    implementation(libs.shadow.gradle.plugin)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.io.core)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.atomicfu)
    implementation(libs.bundles.adventure)
    implementation(libs.commonmark)
    implementation(libs.commonmark.tables)
    implementation(libs.i18n4k.core)
    implementation(libs.i18n4k.generator)
    implementation(libs.minekot.inspections.detekt)
    implementation(libs.minekot.inspections.core)
    implementation(libs.minekot.inspections.loader)
    implementation(variantOf(libs.minekot.inspections.loader.runtime) { classifier("private") }) {
        isTransitive = false
    }
    testImplementation(gradleTestKit())
    testImplementation(libs.junit.jupiter)
}

val generatedVersionsDir = layout.buildDirectory.dir("generated/resources/minekot")

val generateMineKotVersions = tasks.register("generateMineKotVersions") {
    group = "build"
    description = "Generates MineKot version metadata properties."
    val outputDir = generatedVersionsDir
    val toolchainVersionValue = project.version.toString()
    val kotlinVersionValue = libs.versions.kotlin.get()
    val detektVersionValue = libs.versions.detekt.get()
    val inspectionsVersionValue = libs.versions.minekot.inspections.get()
    val serializationVersionValue = libs.versions.kotlinx.serialization.get()
    val ioVersionValue = libs.versions.kotlinx.io.get()
    val coroutinesVersionValue = libs.versions.kotlinx.coroutines.get()
    val atomicVersionValue = libs.versions.kotlinx.atomicfu.get()
    val adventureVersionValue = libs.versions.adventure.get()
    val i18n4kVersionValue = libs.versions.i18n4k.get()

    inputs.property("toolchainVersion", toolchainVersionValue)
    inputs.property("kotlin", kotlinVersionValue)
    inputs.property("detekt", detektVersionValue)
    inputs.property("minekotInspections", inspectionsVersionValue)
    inputs.property("kotlinxSerialization", serializationVersionValue)
    inputs.property("kotlinxIo", ioVersionValue)
    inputs.property("kotlinxCoroutines", coroutinesVersionValue)
    inputs.property("kotlinxAtomicfu", atomicVersionValue)
    inputs.property("adventure", adventureVersionValue)
    inputs.property("i18n4k", i18n4kVersionValue)
    outputs.dir(outputDir)

    doLast {
        val file = outputDir.get().file("minekot-toolchain-versions.properties").asFile
        file.parentFile.mkdirs()
        val properties = """
            toolchainVersion=${toolchainVersionValue}
            kotlin=${kotlinVersionValue}
            detekt=${detektVersionValue}
            minekotInspections=${inspectionsVersionValue}
            kotlinxSerialization=${serializationVersionValue}
            kotlinxIo=${ioVersionValue}
            kotlinxCoroutines=${coroutinesVersionValue}
            kotlinxAtomicfu=${atomicVersionValue}
            adventure=${adventureVersionValue}
            i18n4k=${i18n4kVersionValue}
            """.trimIndent()
        file.writeText("${properties}\n")
    }
}

sourceSets.main.get().resources.srcDir(generateMineKotVersions)

val i18nInputDir = layout.projectDirectory.dir("src/main/i18n")
val generatedI18nSourcesDir = layout.buildDirectory.dir("generated/sources/i18n4k")
val generatedI18nResourcesDir = layout.buildDirectory.dir("generated/resources/i18n4k")

val generateI18n4kFiles = tasks.register("generateI18n4kFiles") {
    group = "build"
    description = "Generates type-safe i18n4k message bundle accessors."
    val inputDirProvider = i18nInputDir
    val sourcesDirProvider = generatedI18nSourcesDir
    val resourcesDirProvider = generatedI18nResourcesDir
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
            logger = Logging.getLogger("i18n4k"),
        ).execute()
    }
}

sourceSets.main.get().kotlin.srcDir(generateI18n4kFiles.map { generatedI18nSourcesDir })
sourceSets.main.get().resources.srcDir(generateI18n4kFiles.map { generatedI18nResourcesDir })

gradlePlugin {
    plugins {
        create("minekotToolchain") {
            id = "org.minekot.toolchain"
            implementationClass = "org.minekot.toolchain.MineKotToolchainPlugin"
            displayName = "MineKot Toolchain"
            description = "MineKot project conventions, dependencies, CI/CD, publishing, and lint."
        }
    }
}

val pluginJar = tasks.named<Jar>("jar") {
    manifest {
        attributes["Implementation-Version"] = project.version
    }
}

tasks.named<PluginUnderTestMetadata>("pluginUnderTestMetadata") {
    pluginClasspath.setFrom(pluginJar, configurations.runtimeClasspath)
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        artifactId = if (name == "pluginMaven") {
            "minekot-toolchain-gradle-plugin"
        } else {
            artifactId
        }
    }
}
