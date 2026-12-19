package org.minekot.toolchain

import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.gradle.api.Action
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.dsl.RepositoryHandler
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.provider.Property
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.compile.JavaCompile
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import java.net.URI

/** Applies MineKot extension conventions, repositories, build, publishing, shadow, dependencies, and CI/CD wiring. */
internal object MineKotToolchainConventions {
    fun configureExtensionConventions(project: Project, extension: MineKotToolchainExtension) {
        val fallbackToolchainVersion = javaClass.`package`.implementationVersion
            ?: MineKotToolchainVersions.toolchainVersion

        extension.dependencyGroup.gradlePropertyConvention(project, "minekotToolchain.dependencyGroup", "org.minekot")
        extension.toolchainVersion.gradlePropertyConvention(
            project,
            "minekotToolchain.toolchainVersion",
            fallbackToolchainVersion,
        )

        extension.build.javaVersion.convention(
            project.providers.gradleProperty("minekotToolchain.build.javaVersion")
                .map { value -> value.toMineKotIntProperty("minekotToolchain.build.javaVersion") }
                .orElse(
                    project.providers.gradleProperty("java.version")
                        .map { value -> value.toMineKotIntProperty("java.version") },
                )
                .orElse(21),
        )
        extension.build.allWarningsAsErrors.gradlePropertyConvention(
            project,
            "minekotToolchain.build.allWarningsAsErrors",
            false,
        )
        extension.build.contextParameters.gradlePropertyConvention(
            project,
            "minekotToolchain.build.contextParameters",
            true,
        )

        extension.repositories.mavenCentral.gradlePropertyConvention(
            project,
            "minekotToolchain.repositories.mavenCentral",
            true,
        )
        extension.repositories.mavenLocal.gradlePropertyConvention(
            project,
            "minekotToolchain.repositories.mavenLocal",
            true,
        )
        extension.repositories.minekotReleases.gradlePropertyConvention(
            project,
            "minekotToolchain.repositories.minekotReleases",
            true,
        )
        extension.repositories.minekotSnapshots.gradlePropertyConvention(
            project,
            "minekotToolchain.repositories.minekotSnapshots",
            true,
        )
        extension.repositories.releasesUrl.gradlePropertyConvention(
            project,
            "minekotToolchain.repositories.releasesUrl",
            DEFAULT_RELEASES_URL,
        )
        extension.repositories.snapshotsUrl.gradlePropertyConvention(
            project,
            "minekotToolchain.repositories.snapshotsUrl",
            DEFAULT_SNAPSHOTS_URL,
        )

        extension.publishing.enabled.gradlePropertyConvention(project, "minekotToolchain.publishing.enabled", false)
        extension.publishing.minekotRepository.gradlePropertyConvention(
            project,
            "minekotToolchain.publishing.minekotRepository",
            true,
        )
        extension.publishing.releasesUrl.gradlePropertyConvention(
            project,
            "minekotToolchain.publishing.releasesUrl",
            DEFAULT_RELEASES_URL,
        )
        extension.publishing.snapshotsUrl.gradlePropertyConvention(
            project,
            "minekotToolchain.publishing.snapshotsUrl",
            DEFAULT_SNAPSHOTS_URL,
        )

        extension.shadow.enabled.gradlePropertyConvention(project, "minekotToolchain.shadow.enabled", false)
        extension.shadow.classifier.gradlePropertyConvention(project, "minekotToolchain.shadow.classifier", "all")
        extension.shadow.mergeServiceFiles.gradlePropertyConvention(
            project,
            "minekotToolchain.shadow.mergeServiceFiles",
            true,
        )

        extension.common.configurationName.gradlePropertyConvention(
            project,
            "minekotToolchain.common.configuration",
            "implementation",
        )
        extension.reflection.configureDependencyConventions(
            project,
            "reflection",
            false,
            "implementation",
        )
        extension.serialization.configureVersionedConventions(
            project,
            "serialization",
            false,
            MineKotToolchainVersions.kotlinxSerialization,
        )
        extension.io.configureVersionedConventions(
            project,
            "io",
            false,
            MineKotToolchainVersions.kotlinxIo,
        )
        extension.coroutines.configureVersionedConventions(
            project,
            "coroutines",
            false,
            MineKotToolchainVersions.kotlinxCoroutines,
        )
        extension.atomic.configureVersionedConventions(
            project,
            "atomic",
            false,
            MineKotToolchainVersions.kotlinxAtomicfu,
        )
        extension.codegen.configureDependencyConventions(
            project,
            "codegen",
            false,
            "implementation",
        )
        extension.testing.configureDependencyConventions(
            project,
            "testing",
            true,
            "testImplementation",
        )
        extension.adventure.configureVersionedConventions(
            project,
            "adventure",
            false,
            MineKotToolchainVersions.adventure,
        )
        extension.lint.enabled.gradlePropertyConvention(project, "minekotToolchain.lint.enabled", true)
        extension.ciCd.enabled.gradlePropertyConvention(project, "minekotToolchain.ciCd.enabled", false)
        extension.ciCd.tagPrefix.gradlePropertyConvention(project, "minekotToolchain.ciCd.tagPrefix", "v")
        extension.lint.autoCorrect.gradlePropertyConvention(project, "minekotToolchain.lint.autoCorrect", true)
        extension.lint.buildUponDefaultConfig.gradlePropertyConvention(
            project,
            "minekotToolchain.lint.buildUponDefaultConfig",
            false,
        )
    }

    fun configureCiCd(project: Project, ciCd: CiCdFeatureBlock) {
        require(project == project.rootProject) { "MineKot CI/CD can only be enabled on the root project." }
        val verifyChanges =
            project.tasks.register("verifyMineKotChanges", VerifyMineKotChangesTask::class.java) { task ->
                task.group = "verification"
                task.description = "Verifies typed MineKot changelog fragments."
                task.fragmentsDirectory.set(ciCd.fragmentsDirectory)
                task.categories.set(ciCd.changelogCategories)
            }
        project.tasks.named("check") { task -> task.dependsOn(verifyChanges) }
        project.tasks.register("writeMineKotCiMetadata", WriteMineKotCiMetadataTask::class.java) { task ->
            task.group = "minekot"
            task.description = "Writes stable MineKot CI matrix metadata."
            task.supportedVersions.set(ciCd.supportedVersions)
            task.publicationProjects.set(ciCd.publicationProjects)
            task.tagPrefix.set(ciCd.tagPrefix)
            task.outputFile.set(ciCd.reportDirectory.file("metadata.json"))
        }
        project.tasks.register("prepareMineKotRelease", PrepareMineKotReleaseTask::class.java) { task ->
            task.group = "minekot"
            task.description = "Folds changelog fragments into a checked-in release section."
            task.fragmentsDirectory.set(ciCd.fragmentsDirectory)
            task.categories.set(ciCd.changelogCategories)
            task.changelogFile.set(ciCd.changelogFile)
            task.releaseVersion.set(project.providers.gradleProperty("releaseVersion"))
            task.releaseDate.set(project.providers.gradleProperty("releaseDate"))
        }
        project.tasks.register("verifyMineKotRelease", VerifyMineKotReleaseTask::class.java) { task ->
            task.group = "verification"
            task.description = "Verifies MineKot release tag, branch head, and stable evidence."
            task.releaseTag.set(project.providers.gradleProperty("releaseTag"))
            task.releaseVersion.set(project.providers.gradleProperty("releaseVersion"))
            task.releaseCommit.set(project.providers.gradleProperty("releaseCommit"))
            task.protectedBranchCommit.set(project.providers.gradleProperty("protectedBranchCommit"))
            task.tagPrefix.set(ciCd.tagPrefix)
            task.evidenceDirectory.set(ciCd.evidenceDirectory)
            task.requiredEvidenceItems.set(ciCd.requiredEvidenceItems)
        }
        project.tasks.register("assembleMineKotRelease", AssembleMineKotReleaseTask::class.java) { task ->
            task.group = "build"
            task.description = "Creates verified MineKot release bundle and checksums."
            task.artifactsDirectory.set(ciCd.artifactsDirectory)
            task.expectedArtifacts.set(ciCd.expectedArtifacts)
            task.bundleDirectory.set(ciCd.releaseBundleDirectory)
        }
        project.tasks.register(
            "verifyMineKotRemotePublication",
            VerifyMineKotRemotePublicationTask::class.java,
        ) { task ->
            task.group = "verification"
            task.description = "Rejects partial remote MineKot Maven publications."
            task.repositoryUrl.set(project.providers.gradleProperty("mineKotCiCdRepositoryUrl"))
            task.expectedPaths.set(
                project.providers.gradleProperty("mineKotCiCdRemotePaths").map { value ->
                    value.split(',').map(String::trim).filter(String::isNotEmpty)
                },
            )
            task.username.set(project.providers.environmentVariable("MINEKOT_MAVEN_USERNAME"))
            task.password.set(project.providers.environmentVariable("MINEKOT_MAVEN_PASSWORD"))
            task.reportFile.set(ciCd.reportDirectory.file("remote-publication.json"))
        }
        project.tasks.register("stageMineKotPublication") { task ->
            task.group = "publishing"
            task.description = "Stages selected MineKot Maven publications in the configured static repository."
            task.dependsOn(
                ciCd.publicationProjects.map { paths ->
                    paths.map { path -> "${path}:publishMavenJavaPublicationToStaticRepository" }
                },
            )
        }
        project.tasks.register("publishMineKotPublication") { task ->
            task.group = "publishing"
            task.description = "Publishes selected MineKot Maven publications to the MineKot repository."
            task.dependsOn(
                ciCd.publicationProjects.map { paths ->
                    paths.map { path -> "${path}:publishMavenJavaPublicationToMinekotRepository" }
                },
            )
        }
    }

    fun configureRepositories(project: Project, repositories: RepositoriesFeatureBlock) {
        if (repositories.mavenCentral.get()) {
            project.addRepositoryIfAllowed { it.mavenCentral() }
        }
        if (repositories.mavenLocal.get()) {
            project.addRepositoryIfAllowed { it.mavenLocal() }
        }
        if (repositories.minekotReleases.get()) {
            project.addRepositoryIfAllowed {
                it.maven { repository ->
                    repository.name = "minekotReleases"
                    repository.url = URI.create(repositories.releasesUrl.get())
                }
            }
        }
        if (repositories.minekotSnapshots.get()) {
            project.addRepositoryIfAllowed {
                it.maven { repository ->
                    repository.name = "minekotSnapshots"
                    repository.url = URI.create(repositories.snapshotsUrl.get())
                }
            }
        }
    }

    fun configureBuild(project: Project, build: BuildFeatureBlock) {
        val javaVersion = build.javaVersion.get()
        project.extensions.configure(JavaPluginExtension::class.java) {
            it.withJavadocJar()
        }
        project.tasks.withType(JavaCompile::class.java).configureEach {
            it.options.release.set(javaVersion)
            it.options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
        }
        project.tasks.withType(KotlinCompile::class.java).configureEach {
            it.compilerOptions.jvmTarget.set(JvmTarget.fromTarget(javaVersion.toString()))
            it.compilerOptions.allWarningsAsErrors.set(build.allWarningsAsErrors.get())
        }
    }

    fun configurePublishing(project: Project, publishing: PublishingFeatureBlock) {
        project.pluginManager.apply("maven-publish")
        project.extensions.configure(PublishingExtension::class.java) {
            if (it.publications.findByName("mavenJava") == null) {
                it.publications.create("mavenJava", MavenPublication::class.java) { publication ->
                    publication.from(project.components.getByName("java"))
                }
            }
            it.repositories { repositories ->
                if (publishing.minekotRepository.get()) {
                    repositories.maven { repository ->
                        repository.name = "minekot"
                        repository.url = URI.create(
                            if (project.version.toString().isMineKotSnapshotVersion()) {
                                publishing.snapshotsUrl.get()
                            } else {
                                publishing.releasesUrl.get()
                            },
                        )
                        repository.credentials { credentials ->
                            credentials.username =
                                project.providers.environmentVariable("MINEKOT_MAVEN_USERNAME").orNull
                            credentials.password =
                                project.providers.environmentVariable("MINEKOT_MAVEN_PASSWORD").orNull
                        }
                    }
                }
                publishing.staticRepositoryDirectory.orNull?.asFile?.let { directory ->
                    repositories.maven { repository ->
                        repository.name = "static"
                        repository.url = directory.toURI()
                    }
                }
            }
        }
    }

    fun configureShadow(project: Project, shadow: ShadowFeatureBlock) {
        project.pluginManager.apply("com.gradleup.shadow")
        project.tasks.withType(ShadowJar::class.java).configureEach {
            it.archiveClassifier.set(shadow.classifier)
            it.duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            it.filesMatching(listOf("META-INF/services/**", "META-INF/*.kotlin_module")) { details ->
                details.duplicatesStrategy = DuplicatesStrategy.INCLUDE
            }
            if (shadow.mergeServiceFiles.get()) {
                it.mergeServiceFiles()
            }
        }
    }

    fun configureDependencies(project: Project, extension: MineKotToolchainExtension) {
        val dependencyGroup = extension.dependencyGroup.get()
        val toolchainVersion = extension.toolchainVersion.get()

        project.dependencies.add(
            extension.common.configurationName.get(),
            minekotDependency(dependencyGroup, "minekot-kotlin", toolchainVersion),
        )

        if (extension.serialization.enabled.get()) {
            project.pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
            project.dependencies.add(
                extension.serialization.configurationName.get(),
                "org.jetbrains.kotlinx:kotlinx-serialization-json:${extension.serialization.libraryVersion.get()}",
            )
        }
        if (extension.io.enabled.get()) {
            val ioConfiguration = extension.io.configurationName.get()
            val ioVersion = extension.io.libraryVersion.get()
            project.dependencies.add(ioConfiguration, "org.jetbrains.kotlinx:kotlinx-io-core-jvm:${ioVersion}")
            project.dependencies.add(ioConfiguration, "org.jetbrains.kotlinx:kotlinx-io-bytestring-jvm:${ioVersion}")
        }
        if (extension.coroutines.enabled.get()) {
            project.dependencies.add(
                extension.coroutines.configurationName.get(),
                "org.jetbrains.kotlinx:kotlinx-coroutines-core:${extension.coroutines.libraryVersion.get()}",
            )
        }
        if (extension.atomic.enabled.get()) {
            project.dependencies.add(
                extension.atomic.configurationName.get(),
                "org.jetbrains.kotlinx:atomicfu-jvm:${extension.atomic.libraryVersion.get()}",
            )
        }
        if (extension.codegen.enabled.get()) {
            project.dependencies.add(
                extension.codegen.configurationName.get(),
                minekotDependency(dependencyGroup, "minekot-codegen", toolchainVersion),
            )
        }
        if (extension.adventure.enabled.get()) {
            val adventureConfiguration = extension.adventure.configurationName.get()
            val adventureVersion = extension.adventure.libraryVersion.get()
            adventureModules.forEach { moduleName ->
                project.dependencies.add(adventureConfiguration, "net.kyori:${moduleName}:${adventureVersion}")
            }
            project.dependencies.add(
                adventureConfiguration,
                minekotDependency(dependencyGroup, "minekot-adventure", toolchainVersion),
            )
        }
        if (extension.testing.enabled.get()) {
            project.dependencies.add(
                extension.testing.configurationName.get(),
                minekotDependency(dependencyGroup, "minekot-testing", toolchainVersion),
            )
        }
    }

    private fun minekotDependency(group: String, moduleName: String, version: String): String =
        "${group}:${moduleName}:${version}"

    private fun Project.addRepositoryIfAllowed(action: Action<in RepositoryHandler>) {
        runCatching {
            action.execute(repositories)
        }.let { }
    }

    private fun String.isMineKotSnapshotVersion(): Boolean = endsWith("SNAPSHOT") || "-dev." in this

    private fun DependencyFeatureBlock.configureDependencyConventions(
        project: Project,
        featureName: String,
        enabled: Boolean,
        defaultConfiguration: String,
    ) {
        this.enabled.gradlePropertyConvention(project, "minekotToolchain.${featureName}.enabled", enabled)
        this.configurationName.gradlePropertyConvention(
            project,
            "minekotToolchain.${featureName}.configuration",
            defaultConfiguration,
        )
    }

    private fun VersionedFeatureBlock.configureVersionedConventions(
        project: Project,
        featureName: String,
        enabled: Boolean,
        version: String,
    ) {
        configureDependencyConventions(project, featureName, enabled, "implementation")
        this.libraryVersion.gradlePropertyConvention(project, "minekotToolchain.${featureName}.libraryVersion", version)
    }

    private fun Property<String>.gradlePropertyConvention(project: Project, name: String, defaultValue: String) {
        convention(project.providers.gradleProperty(name).orElse(defaultValue))
    }

    private fun Property<Boolean>.gradlePropertyConvention(project: Project, name: String, defaultValue: Boolean) {
        convention(
            project.providers.gradleProperty(name).map { value -> value.toMineKotBooleanProperty(name) }
                .orElse(defaultValue),
        )
    }

    private fun String.toMineKotBooleanProperty(name: String): Boolean =
        when (lowercase()) {
            "true" -> true
            "false" -> false
            else -> throw GradleException("Gradle property ${name} must be true or false, but was '${this}'.")
        }

    private fun String.toMineKotIntProperty(name: String): Int =
        toIntOrNull() ?: throw GradleException("Gradle property ${name} must be an integer, but was '${this}'.")

    private const val DEFAULT_RELEASES_URL = "https://maven2.minekot.org/releases"
    private const val DEFAULT_SNAPSHOTS_URL = "https://maven2.minekot.org/snapshots"

    private val adventureModules: List<String> = listOf(
        "adventure-api",
        "adventure-text-serializer-ansi",
        "adventure-text-serializer-json",
        "adventure-text-serializer-legacy",
        "adventure-text-minimessage",
        "adventure-text-serializer-plain",
    )
}
