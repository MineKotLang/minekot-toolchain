package org.minekot.toolchain

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JvmVendorSpec
import org.gradle.language.jvm.tasks.ProcessResources
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

/**
 * Applies MineKot build, dependency, publishing, and lint conventions.
 */
class MineKotToolchainPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        if (project != project.rootProject) {
            if (project.group.toString().isEmpty()) {
                project.group = project.rootProject.group
            }
            if (project.version == Project.DEFAULT_VERSION) {
                project.version = project.rootProject.version
            }
            if (project.description == null) {
                project.description = project.rootProject.description
            }
        }

        val extension = project.extensions.create(
            "minekotToolchain",
            MineKotToolchainExtension::class.java,
        )
        extension.ciCd.fragmentsDirectory.convention(project.rootProject.layout.projectDirectory.dir(".changes"))
        extension.ciCd.changelogFile.convention(project.rootProject.layout.projectDirectory.file("CHANGELOG.md"))
        extension.ciCd.evidenceDirectory.convention(project.rootProject.layout.projectDirectory.dir("docs/releases"))
        extension.ciCd.artifactsDirectory.convention(project.rootProject.layout.buildDirectory.dir("ci/artifacts"))
        extension.ciCd.releaseBundleDirectory.convention(project.rootProject.layout.buildDirectory.dir("ci/release"))
        extension.ciCd.reportDirectory.convention(project.rootProject.layout.buildDirectory.dir("reports/minekot/cicd"))
        MineKotToolchainConventions.configureExtensionConventions(project, extension)

        project.pluginManager.apply("java-library")
        project.pluginManager.apply("org.jetbrains.kotlin.jvm")

        project.extensions.configure(JavaPluginExtension::class.java) {
            it.toolchain.languageVersion.convention(
                extension.build.javaVersion.map { javaVersion -> JavaLanguageVersion.of(javaVersion) },
            )
            it.toolchain.vendor.convention(JvmVendorSpec.ADOPTIUM)
            it.withSourcesJar()
        }
        project.tasks.withType(AbstractArchiveTask::class.java).configureEach {
            it.isPreserveFileTimestamps = false
            it.isReproducibleFileOrder = true
        }
        project.tasks.withType(Test::class.java).configureEach {
            it.useJUnitPlatform()
            it.maxParallelForks = Runtime.getRuntime().availableProcessors()
            it.jvmArgs("-Xshare:off", "--enable-native-access=ALL-UNNAMED")
            it.systemProperty("minekot.rootDir", project.rootProject.projectDir.absolutePath)
        }
        project.configurations.configureEach {
            it.resolutionStrategy.cacheDynamicVersionsFor(10, "minutes")
            it.resolutionStrategy.cacheChangingModulesFor(0, "seconds")
        }

        if (project == project.rootProject && project.tasks.findByName("cleanFinalArtifacts") == null) {
            project.tasks.register("cleanFinalArtifacts", CleanFinalArtifactsTask::class.java) {
                it.group = "build"
                it.description = "Backs up and cleans the final artifacts directory."
                it.finalDirectory.set(project.layout.projectDirectory.dir("final"))
                it.backupDirectory.set(project.layout.projectDirectory.dir("final_bak"))
            }
        }

        val writeMineKotCodestyle =
            project.tasks.register("writeMineKotCodestyle", WriteMineKotCodestyleTask::class.java) {
                it.group = null
                it.description = "Writes MineKot codestyle templates into the project root."
                it.outputDirectory.set(project.layout.projectDirectory)
            }
        project.tasks.register("writeMineKotProjectFiles", WriteMineKotProjectFilesTask::class.java) {
            it.group = null
            it.description = "Writes missing MineKot project standard files into the project root."
            it.outputDirectory.set(project.layout.projectDirectory)
        }
        project.tasks.register("mineKotSmokeTest") {
            it.group = "verification"
            it.description = "Runs the MineKot smoke verification task set."
            it.dependsOn("check", "verifyMineKotCodestyle")
        }
        val verifyMineKotCodestyle =
            project.tasks.register("verifyMineKotCodestyle", VerifyMineKotCodestyleTask::class.java) {
                it.group = "verification"
                it.description = "Verifies raw source files and repository-level MineKot codestyle policy."
                it.projectDirectory.set(project.layout.projectDirectory)
            }
        project.tasks.named("check") {
            it.dependsOn(verifyMineKotCodestyle)
        }
        project.tasks.register("mineKotFormat") {
            it.group = "minekot"
            it.description = "Applies deterministic MineKot Detekt auto-corrections."
        }
        project.tasks.withType(ProcessResources::class.java).configureEach {
            it.mustRunAfter(writeMineKotCodestyle)
        }
        project.tasks.withType(KotlinCompile::class.java).configureEach {
            it.mustRunAfter(writeMineKotCodestyle)
        }
        project.tasks.register("mineKotInit") {
            it.group = "minekot"
            it.description = "Writes MineKot project and codestyle files into the project root."
            it.dependsOn("writeMineKotProjectFiles", "writeMineKotCodestyle")
        }

        project.afterEvaluate {
            MineKotToolchainConventions.configureRepositories(project, extension.repositories)
            MineKotToolchainConventions.configureBuild(project, extension.build)
            if (extension.publishing.enabled.get()) {
                MineKotToolchainConventions.configurePublishing(project, extension.publishing)
            }
            if (extension.shadow.enabled.get()) {
                MineKotToolchainConventions.configureShadow(project, extension.shadow)
            }
            MineKotToolchainConventions.configureDependencies(project, extension)
            if (extension.lint.enabled.get()) {
                MineKotLintConfiguration.configure(project, extension.lint)
            }
            if (extension.ciCd.enabled.get()) {
                MineKotToolchainConventions.configureCiCd(project, extension.ciCd)
            }
        }
    }
}
