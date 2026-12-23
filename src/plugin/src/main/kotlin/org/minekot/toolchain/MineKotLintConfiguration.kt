package org.minekot.toolchain

import dev.detekt.gradle.Detekt
import dev.detekt.gradle.DetektCreateBaselineTask
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Project
import org.minekot.toolchain.i18n.ToolchainTaskMessages
import org.minekot.toolchain.i18n.ToolchainValidationMessages
import java.io.File
import java.net.JarURLConnection
import java.net.URL

/** Configures Detekt linting, `minekot-inspections` dynamic rules resolution, and `mineKotFormat`. */
internal object MineKotLintConfiguration {
    /** Applies Detekt conventions, `minekot-inspections`, and `mineKotFormat` for [project]. */
    fun configure(project: Project, lint: LintFeatureBlock) {
        val extension = project.extensions.getByType(MineKotToolchainExtension::class.java)
        project.pluginManager.apply("dev.detekt")
        val javaVersion = extension.build.javaVersion.get()
        project.extensions.configure(DetektExtension::class.java) {
            it.autoCorrect.set(lint.autoCorrect)
            it.buildUponDefaultConfig.set(lint.buildUponDefaultConfig)
            val configFile =
                lint.configFile.orNull?.asFile
                    ?: project.layout.projectDirectory.file("config/detekt/minekot.yml").asFile.takeIf { file ->
                        file.isFile
                    }
            if (configFile != null) {
                it.config.setFrom(configFile)
            }
        }
        project.tasks.withType(Detekt::class.java).configureEach {
            it.jvmTarget.set(javaVersion.toString())
        }
        val buildRoot = project.layout.buildDirectory.get().asFile.toPath().toAbsolutePath().normalize()
        project.tasks.withType(Detekt::class.java).configureEach { task ->
            task.exclude { details ->
                details.file.toPath().toAbsolutePath().normalize().startsWith(buildRoot)
            }
        }
        project.tasks.named("detekt", Detekt::class.java) {
            it.source(project.buildFile)
        }
        val fullAnalysisTasks = project.tasks.matching { task -> task.name in fullAnalysisTaskNames }
        project.tasks.named("check").configure { check ->
            check.dependsOn(fullAnalysisTasks)
        }
        project.tasks.withType(DetektCreateBaselineTask::class.java).configureEach {
            it.enabled = false
        }
        project.dependencies.add("detektPlugins", project.files(ktlintProviderFiles()))
        configureDynamicRules(project, lint)
        configureMineKotFormat(project)
    }

    private fun configureDynamicRules(project: Project, lint: LintFeatureBlock) {
        if (!lint.rules.enabled.get()) return
        require(lint.rules.version.isPresent == lint.rules.manifestSha256.isPresent) {
            ToolchainValidationMessages.rules_lock_atomic()
        }
        val resolutionService = project.gradle.sharedServices.registerIfAbsent(
            "mineKotRulesResolution",
            MineKotRulesResolutionService::class.java,
        ) {}
        val cacheDirectory = project.layout.dir(
            project.providers.systemProperty("user.home").map { userHome ->
                File(userHome, ".minekot/rules/cache")
            },
        )
        val resolveRules = project.tasks.register("resolveMineKotRules", ResolveMineKotRulesTask::class.java) {
            it.group = null
            it.description = ToolchainTaskMessages.resolveMineKotRules_description()
            it.rulesVersion.set(lint.rules.version.orElse(RulesLockBlock.DEFAULT_VERSION))
            it.manifestSha256.set(
                lint.rules.manifestSha256.orElse(RulesLockBlock.DEFAULT_MANIFEST_SHA256),
            )
            it.offline.set(project.gradle.startParameter.isOffline)
            it.javaVersion.set(project.extensions.getByType(MineKotToolchainExtension::class.java).build.javaVersion)
            it.cacheDirectory.set(cacheDirectory)
            it.outputJar.set(project.layout.buildDirectory.file("minekot/rules/minekot-rules.jar"))
            it.resolutionService.set(resolutionService)
            it.usesService(resolutionService)
        }
        project.dependencies.add(
            "detektPlugins",
            project.files(inspectionAdapterFiles() + inspectionApiFiles()),
        )
        project.dependencies.add("detektPlugins", project.files(resolveRules))
        project.tasks.withType(Detekt::class.java).configureEach { task ->
            task.dependsOn(resolveRules)
        }
    }

    private fun configureMineKotFormat(project: Project) {
        val formatTask = project.tasks.register("mineKotFormatDetekt", Detekt::class.java) {
            it.group = null
            it.description = ToolchainTaskMessages.mineKotFormatDetekt_description()
            it.autoCorrect.set(true)
            it.ignoreFailures.set(true)
            if (project == project.rootProject && project.subprojects.isNotEmpty()) {
                it.source(
                    listOfNotNull(
                        project.buildFile.takeIf { file -> file.isFile },
                        project.file("settings.gradle.kts").takeIf { file -> file.isFile },
                        project.fileTree("src/main") { tree -> tree.include("**/*.kt", "**/*.kts") }
                            .takeIf { project.file("src/main").isDirectory },
                        project.fileTree("src/test") { tree -> tree.include("**/*.kt", "**/*.kts") }
                            .takeIf { project.file("src/test").isDirectory },
                    ),
                )
            } else {
                it.source(project.fileTree("src") { tree -> tree.include("**/*.kt", "**/*.kts") }, project.buildFile)
            }
            it.pluginClasspath.setFrom(project.configurations.getByName("detektPlugins"))
        }
        project.tasks.named("mineKotFormat") {
            it.dependsOn(formatTask)
        }
    }

    private fun ktlintProviderFiles(): List<File> =
        serviceProviderFiles(KTLINT_DETEKT_PROVIDER)

    private fun inspectionAdapterFiles(): List<File> =
        serviceProviderFiles(DYNAMIC_DETEKT_PROVIDER)

    private fun inspectionApiFiles(): List<File> =
        resourceJarFiles(INSPECTION_CATALOG_CLASS)

    private fun serviceProviderFiles(provider: String): List<File> =
        javaClass.classLoader.getResources(DETEKT_PROVIDER_SERVICE)
            .toList()
            .filter { resource -> resource.readText().lineSequence().map(String::trim).any { it == provider } }
            .mapNotNull(::resourceJarFile)
            .distinct()

    private fun resourceJarFiles(path: String): List<File> =
        javaClass.classLoader.getResources(path).toList().mapNotNull(::resourceJarFile).distinct()

    private fun resourceJarFile(resource: URL): File? {
        val connection = resource.openConnection() as? JarURLConnection ?: return null
        return runCatching { File(connection.jarFileURL.toURI()) }.getOrNull()
    }

    private const val DETEKT_PROVIDER_SERVICE = "META-INF/services/dev.detekt.api.RuleSetProvider"
    private const val KTLINT_DETEKT_PROVIDER = "dev.detekt.rules.ktlintwrapper.KtlintWrapperProvider"
    private const val DYNAMIC_DETEKT_PROVIDER = "org.minekot.inspections.detekt.MineKotDetektRuleSetProvider"
    private const val INSPECTION_CATALOG_CLASS = "org/minekot/inspections/core/MineKotInspectionCatalog.class"
    private val fullAnalysisTaskNames: Set<String> = setOf("detektMain", "detektTest")
}
