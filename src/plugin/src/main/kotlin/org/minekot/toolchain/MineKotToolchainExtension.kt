package org.minekot.toolchain

import org.gradle.api.Action
import org.gradle.api.NamedDomainObjectProvider
import org.gradle.api.artifacts.Configuration
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.ProjectLayout
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.minekot.toolchain.i18n.ToolchainValidationMessages
import javax.inject.Inject

/**
 * MineKot toolchain Gradle extension.
 */
@Suppress("unused")
abstract class MineKotToolchainExtension @Inject constructor(objects: ObjectFactory) {
    /**
     * Maven group used for MineKot toolchain dependencies.
     */
    val dependencyGroup: Property<String> = objects.property(String::class.java)

    /**
     * Version used for MineKot toolchain dependencies.
     */
    val toolchainVersion: Property<String> = objects.property(String::class.java)

    /**
     * Core MineKot Kotlin utilities. Always enabled.
     */
    val common: RequiredFeatureBlock = objects.requiredFeatureBlock()

    /**
     * Java and Kotlin build conventions.
     */
    val build: BuildFeatureBlock = objects.buildFeatureBlock()

    /**
     * Project repository conventions.
     */
    val repositories: RepositoriesFeatureBlock = objects.repositoriesFeatureBlock()

    /**
     * Maven publishing conventions (opt-in).
     */
    val publishing: PublishingFeatureBlock = objects.publishingFeatureBlock()

    /**
     * Shadow JAR conventions (opt-in).
     */
    val shadow: ShadowFeatureBlock = objects.shadowFeatureBlock()

    /**
     * Kotlin reflection utilities (opt-in).
     */
    val reflection: DependencyFeatureBlock = objects.dependencyFeatureBlock(false)

    /**
     * Kotlinx serialization utilities (opt-in).
     */
    val serialization: VersionedFeatureBlock =
        objects.versionedFeatureBlock(false, MineKotToolchainVersions.kotlinxSerialization)

    /**
     * Kotlinx IO utilities (opt-in).
     */
    val io: VersionedFeatureBlock =
        objects.versionedFeatureBlock(false, MineKotToolchainVersions.kotlinxIo)

    /**
     * Kotlin coroutines utilities (opt-in).
     */
    val coroutines: VersionedFeatureBlock =
        objects.versionedFeatureBlock(false, MineKotToolchainVersions.kotlinxCoroutines)

    /**
     * Atomic utilities (opt-in).
     */
    val atomic: VersionedFeatureBlock =
        objects.versionedFeatureBlock(false, MineKotToolchainVersions.kotlinxAtomicfu)

    /**
     * Code generation and KSP helpers (opt-in).
     */
    val codegen: DependencyFeatureBlock = objects.dependencyFeatureBlock(false)

    /**
     * Test dependencies and helpers.
     */
    val testing: DependencyFeatureBlock =
        objects.dependencyFeatureBlock(true, "testImplementation")

    /**
     * Adventure and MiniMessage dependencies (opt-in).
     */
    val adventure: VersionedFeatureBlock =
        objects.versionedFeatureBlock(false, MineKotToolchainVersions.adventure)

    /**
     * Internationalization and dictionary helpers (`i18n4k` + `minekot-lang`, opt-in).
     */
    val lang: LangFeatureBlock = objects.newInstance(LangFeatureBlock::class.java)

    /**
     * MineKot Detekt and codestyle integration.
     */
    val lint: LintFeatureBlock = objects.lintFeatureBlock(true)

    /**
     * Root-project CI/CD conventions (opt-in).
     */
    val ciCd: CiCdFeatureBlock = objects.ciCdFeatureBlock(false)

    /** Configures common utilities. */
    fun common(action: Action<in RequiredFeatureBlock>) = action.execute(common)

    /** Configures Java and Kotlin build conventions. */
    fun build(action: Action<in BuildFeatureBlock>) = action.execute(build)

    /** Configures project repositories. */
    fun repositories(action: Action<in RepositoriesFeatureBlock>) = action.execute(repositories)

    /** Configures Maven publishing. */
    fun publishing(action: Action<in PublishingFeatureBlock>) = action.execute(publishing)

    /** Configures Shadow JAR. */
    fun shadow(action: Action<in ShadowFeatureBlock>) = action.execute(shadow)

    /** Configures root-project CI/CD conventions. */
    fun ciCd(action: Action<in CiCdFeatureBlock>) = action.execute(ciCd)

    /** Configures reflection utilities. */
    fun reflection(action: Action<in DependencyFeatureBlock>) = action.execute(reflection)

    /** Configures serialization utilities. */
    fun serialization(action: Action<in VersionedFeatureBlock>) = action.execute(serialization)

    /** Configures IO utilities. */
    fun io(action: Action<in VersionedFeatureBlock>) = action.execute(io)

    /** Configures coroutine utilities. */
    fun coroutines(action: Action<in VersionedFeatureBlock>) = action.execute(coroutines)

    /** Configures atomic utilities. */
    fun atomic(action: Action<in VersionedFeatureBlock>) = action.execute(atomic)

    /** Configures code generation and KSP helpers. */
    fun codegen(action: Action<in DependencyFeatureBlock>) = action.execute(codegen)

    /** Configures testing utilities. */
    fun testing(action: Action<in DependencyFeatureBlock>) = action.execute(testing)

    /** Configures Adventure utilities. */
    fun adventure(action: Action<in VersionedFeatureBlock>) = action.execute(adventure)

    /** Configures internationalization and dictionary utilities. */
    fun lang(action: Action<in LangFeatureBlock>) = action.execute(lang)

    /** Configures lint integration. */
    fun lint(action: Action<in LintFeatureBlock>) = action.execute(lint)
}

/**
 * Non-disableable extension block for a required dependency feature.
 */
@Suppress("unused")
abstract class RequiredFeatureBlock @Inject constructor(objects: ObjectFactory) {
    internal val configurationName: Property<String> = objects.property(String::class.java)

    /** Sets the Gradle dependency configuration used for this feature. */
    fun configuration(configuration: Configuration) {
        configurationName.set(configuration.name)
    }

    /** Sets the Gradle dependency configuration used for this feature. */
    fun configuration(configuration: NamedDomainObjectProvider<Configuration>) {
        configurationName.set(configuration.map { it.name })
    }
}

/**
 * Java and Kotlin build convention options.
 */
abstract class BuildFeatureBlock @Inject constructor(objects: ObjectFactory) {
    /** Java toolchain and Kotlin JVM target version. */
    val javaVersion: Property<Int> = objects.property(Int::class.java)

    /** Whether Kotlin compiler warnings should fail compilation. */
    val allWarningsAsErrors: Property<Boolean> = objects.property(Boolean::class.java)

    /** Whether Kotlin context parameters should be enabled. */
    val contextParameters: Property<Boolean> = objects.property(Boolean::class.java)
}

/**
 * Project repository convention options.
 */
abstract class RepositoriesFeatureBlock @Inject constructor(objects: ObjectFactory) {
    /** Whether Maven Central should be added. */
    val mavenCentral: Property<Boolean> = objects.property(Boolean::class.java)

    /** Whether Maven Local should be added. */
    val mavenLocal: Property<Boolean> = objects.property(Boolean::class.java)

    /** Whether MineKot release repository should be added. */
    val minekotReleases: Property<Boolean> = objects.property(Boolean::class.java)

    /** Whether MineKot snapshot repository should be added. */
    val minekotSnapshots: Property<Boolean> = objects.property(Boolean::class.java)

    /** MineKot release repository URL. */
    val releasesUrl: Property<String> = objects.property(String::class.java)

    /** MineKot snapshot repository URL. */
    val snapshotsUrl: Property<String> = objects.property(String::class.java)
}

/**
 * Maven publishing convention options.
 */
abstract class PublishingFeatureBlock @Inject constructor(objects: ObjectFactory) {
    /** Whether Maven publishing should be configured. */
    val enabled: Property<Boolean> = objects.property(Boolean::class.java)

    /** Whether the MineKot Maven repository should be added. */
    val minekotRepository: Property<Boolean> = objects.property(Boolean::class.java)

    /** Optional static Maven repository output directory. */
    val staticRepositoryDirectory: DirectoryProperty = objects.directoryProperty()

    /** MineKot release publishing repository URL. */
    val releasesUrl: Property<String> = objects.property(String::class.java)

    /** MineKot snapshot publishing repository URL. */
    val snapshotsUrl: Property<String> = objects.property(String::class.java)
}

/**
 * Root-project CI/CD convention options.
 */
abstract class CiCdFeatureBlock @Inject constructor(objects: ObjectFactory) : FeatureBlock(objects) {
    /** Tag prefix used for releases. */
    val tagPrefix: Property<String> = objects.property(String::class.java)

    /** Supported target versions emitted to CI. */
    val supportedVersions: ListProperty<String> = objects.listProperty(String::class.java)

    /** Allowed changelog fragment categories. */
    val changelogCategories: ListProperty<String> = objects.listProperty(String::class.java)

    /** Expected release artifact file names. */
    val expectedArtifacts: ListProperty<String> = objects.listProperty(String::class.java)

    /** Required stable-release evidence checklist identifiers. */
    val requiredEvidenceItems: ListProperty<String> = objects.listProperty(String::class.java)

    /** Project paths whose Maven publications form the supported library set. */
    val publicationProjects: ListProperty<String> = objects.listProperty(String::class.java)

    /** Directory containing unreleased changelog fragments. */
    val fragmentsDirectory: DirectoryProperty = objects.directoryProperty()

    /** Checked-in full changelog file. */
    val changelogFile: RegularFileProperty = objects.fileProperty()

    /** Directory containing checked-in stable-release evidence. */
    val evidenceDirectory: DirectoryProperty = objects.directoryProperty()

    /** Directory containing release artifacts collected by CI. */
    val artifactsDirectory: DirectoryProperty = objects.directoryProperty()

    /** Verified release bundle output directory. */
    val releaseBundleDirectory: DirectoryProperty = objects.directoryProperty()

    /** CI/CD report output directory. */
    val reportDirectory: DirectoryProperty = objects.directoryProperty()
}

/**
 * Shadow JAR convention options.
 */
abstract class ShadowFeatureBlock @Inject constructor(objects: ObjectFactory) {
    /** Whether Shadow JAR should be configured. */
    val enabled: Property<Boolean> = objects.property(Boolean::class.java)

    /** Classifier used for the shaded artifact. */
    val classifier: Property<String> = objects.property(String::class.java)

    /** Whether service files should be merged. */
    val mergeServiceFiles: Property<Boolean> = objects.property(Boolean::class.java)
}

/**
 * Toggleable extension block.
 */
abstract class FeatureBlock @Inject constructor(objects: ObjectFactory) {
    /** Whether this feature should be configured. */
    val enabled: Property<Boolean> = objects.property(Boolean::class.java)
}

/**
 * Toggleable extension block for a dependency-backed feature.
 */
@Suppress("unused")
abstract class DependencyFeatureBlock @Inject constructor(objects: ObjectFactory) : FeatureBlock(objects) {
    internal val configurationName: Property<String> = objects.property(String::class.java)

    /** Sets the Gradle dependency configuration used for this feature. */
    fun configuration(configuration: Configuration) {
        configurationName.set(configuration.name)
    }

    /** Sets the Gradle dependency configuration used for this feature. */
    fun configuration(configuration: NamedDomainObjectProvider<Configuration>) {
        configurationName.set(configuration.map { it.name })
    }
}

/**
 * Toggleable extension block with the upstream library version and dependency configuration.
 */
abstract class VersionedFeatureBlock @Inject constructor(objects: ObjectFactory) : DependencyFeatureBlock(objects) {
    /** Upstream dependency version used by this feature. */
    val libraryVersion: Property<String> = objects.property(String::class.java)
}

/**
 * Internationalization and dictionary feature options (`minekot-lang` + `i18n4k`).
 */
abstract class LangFeatureBlock @Inject constructor(
    objects: ObjectFactory,
    layout: ProjectLayout,
) : VersionedFeatureBlock(objects) {
    /** Whether `i18n4k` Kotlin bundle accessors should be generated from [i18nDirectory] when present. */
    val generateBundles: Property<Boolean> = objects.property(Boolean::class.java)

    /** Directory containing `.properties` message bundles. */
    val i18nDirectory: DirectoryProperty = objects.directoryProperty()
        .convention(layout.projectDirectory.dir("src/main/i18n"))

    /** Locale tags compiled directly into generated Kotlin objects. */
    val sourceCodeLocales: ListProperty<String> = objects.listProperty(String::class.java)

    /** Optional base package name for generated bundles. */
    val packageName: Property<String> = objects.property(String::class.java)
}

/**
 * MineKot Detekt lint integration options.
 */
abstract class LintFeatureBlock @Inject constructor(objects: ObjectFactory) : FeatureBlock(objects) {
    /** Signed dynamic-rules lock for `minekot-inspections`. */
    val rules: RulesLockBlock = objects.newInstance(RulesLockBlock::class.java)

    /** Whether Detekt should apply auto-corrections when supported. */
    val autoCorrect: Property<Boolean> = objects.property(Boolean::class.java)

    /** Whether Detekt should merge MineKot config with Detekt defaults. */
    val buildUponDefaultConfig: Property<Boolean> = objects.property(Boolean::class.java)

    /** Optional Detekt config file. */
    val configFile: RegularFileProperty = objects.fileProperty()

    /** Configures the `minekot-inspections` rules lock. */
    fun rules(action: Action<in RulesLockBlock>) = action.execute(rules)
}

/** Atomic version and signed-manifest lock for dynamic MineKot rules. */
@Suppress("unused")
abstract class RulesLockBlock @Inject constructor(objects: ObjectFactory) {
    /** Whether `minekot-inspections` dynamic rules resolution is enabled. */
    val enabled: Property<Boolean> = objects.property(Boolean::class.java).convention(false)

    /** Exact rules release version without tag prefix. */
    val version: Property<String> = objects.property(String::class.java)

    /** Exact lowercase SHA-256 of the signed release manifest. */
    val manifestSha256: Property<String> = objects.property(String::class.java)

    /** Selects one exact rules release atomically. */
    fun lock(version: String, manifestSha256: String) {
        require(version.matches(Regex("1\\.0\\.[0-9]+"))) {
            ToolchainValidationMessages.rules_version_invalid(version)
        }
        require(manifestSha256.matches(Regex("[0-9a-f]{64}"))) {
            ToolchainValidationMessages.rules_manifestSha256_invalid()
        }
        this.version.set(version)
        this.manifestSha256.set(manifestSha256)
        enabled.set(true)
    }

    companion object {
        /** Rules generation verified with this toolchain source revision. */
        const val DEFAULT_VERSION = "1.0.5"

        /** Signed manifest digest for [DEFAULT_VERSION]. */
        const val DEFAULT_MANIFEST_SHA256 = "8fcd59e187879079139e165a732978b3a92202a611c7d811e15a454f3cd33d80"
    }
}

private fun ObjectFactory.requiredFeatureBlock(): RequiredFeatureBlock =
    newInstance(RequiredFeatureBlock::class.java).apply {
        configurationName.convention("implementation")
    }

private fun ObjectFactory.dependencyFeatureBlock(
    enabled: Boolean,
    defaultConfiguration: String = "implementation",
): DependencyFeatureBlock =
    newInstance(DependencyFeatureBlock::class.java).apply {
        this.enabled.convention(enabled)
        configurationName.convention(defaultConfiguration)
    }

private fun ObjectFactory.buildFeatureBlock(): BuildFeatureBlock =
    newInstance(BuildFeatureBlock::class.java).apply {
        javaVersion.convention(21)
        allWarningsAsErrors.convention(false)
        contextParameters.convention(true)
    }

private fun ObjectFactory.repositoriesFeatureBlock(): RepositoriesFeatureBlock =
    newInstance(RepositoriesFeatureBlock::class.java).apply {
        mavenCentral.convention(true)
        mavenLocal.convention(true)
        minekotReleases.convention(true)
        minekotSnapshots.convention(true)
    }

private fun ObjectFactory.publishingFeatureBlock(): PublishingFeatureBlock =
    newInstance(PublishingFeatureBlock::class.java).apply {
        enabled.convention(false)
        minekotRepository.convention(true)
    }

private fun ObjectFactory.shadowFeatureBlock(): ShadowFeatureBlock =
    newInstance(ShadowFeatureBlock::class.java).apply {
        enabled.convention(false)
        classifier.convention("all")
        mergeServiceFiles.convention(true)
    }

private fun ObjectFactory.ciCdFeatureBlock(enabled: Boolean): CiCdFeatureBlock =
    newInstance(CiCdFeatureBlock::class.java).apply {
        this.enabled.convention(enabled)
        tagPrefix.convention("v")
        changelogCategories.convention(
            listOf(
                "breaking",
                "dependency",
                "deprecation",
                "documentation",
                "feature",
                "fix",
                "internal",
                "security",
            ),
        )
    }

private fun ObjectFactory.versionedFeatureBlock(enabled: Boolean, version: String): VersionedFeatureBlock =
    newInstance(VersionedFeatureBlock::class.java).apply {
        this.enabled.convention(enabled)
        this.configurationName.convention("implementation")
        libraryVersion.convention(version)
    }

private fun ObjectFactory.lintFeatureBlock(enabled: Boolean): LintFeatureBlock =
    newInstance(LintFeatureBlock::class.java).apply {
        this.enabled.convention(enabled)
        autoCorrect.convention(true)
        buildUponDefaultConfig.convention(false)
    }
