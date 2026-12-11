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

    inputs.property("toolchainVersion", toolchainVersionValue)
    inputs.property("kotlin", kotlinVersionValue)
    inputs.property("detekt", detektVersionValue)
    inputs.property("minekotInspections", inspectionsVersionValue)
    inputs.property("kotlinxSerialization", serializationVersionValue)
    inputs.property("kotlinxIo", ioVersionValue)
    inputs.property("kotlinxCoroutines", coroutinesVersionValue)
    inputs.property("kotlinxAtomicfu", atomicVersionValue)
    inputs.property("adventure", adventureVersionValue)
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
            """.trimIndent()
        file.writeText("${properties}\n")
    }
}

sourceSets.main.get().resources.srcDir(generateMineKotVersions)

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
