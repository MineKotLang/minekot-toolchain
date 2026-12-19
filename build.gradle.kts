plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

group = providers.gradleProperty("group").get()
version = providers.gradleProperty("version").get()

tasks {
    val check = register("check") {
        group = "verification"
        description = "Runs checks for every MineKot toolchain subproject."
        dependsOn(subprojects.map { subproject -> "${subproject.path}:check" })
        finalizedBy("mineKotSmokeTest")
    }

    register<Exec>("mineKotSmokeTest") {
        group = "verification"
        description = "Runs the standalone MineKot plugin smoke project."
        mustRunAfter(check)
        workingDir = layout.projectDirectory.dir("samples/smoke").asFile
        commandLine(layout.projectDirectory.file("gradlew").asFile.absolutePath, "mineKotSmokeTest", "--no-daemon")
    }
}

@Suppress("AvoidApplyPluginMethod")
subprojects {
    apply(plugin = "convention")

    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        dependencies.add("testImplementation", rootProject.libs.junit.jupiter)
        dependencies.add("testRuntimeOnly", rootProject.libs.junit.platform.launcher)
    }

    if (providers.gradleProperty("minekot.codeql.kotlin24").orNull == "true") {
        tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
            compilerOptions.freeCompilerArgs.add("-Xname-based-destructuring=only-syntax")
        }
    }
}
