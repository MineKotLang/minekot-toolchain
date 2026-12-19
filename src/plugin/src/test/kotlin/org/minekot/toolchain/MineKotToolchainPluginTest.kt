package org.minekot.toolchain

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.minekot.inspections.loader.RulesVerificationReceipt
import org.minekot.inspections.loader.runtime.ContentAddressedRulesCache
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.time.Instant

class MineKotToolchainPluginTest {
    @Test
    fun `exact verified offline rules materialize stable task output`() {
        val projectDirectory = createProject()
        val userHome = Files.createTempDirectory("minekot-rules-offline-home")
        val release = cacheRulesRelease(userHome)
        writeDynamicRulesBuild(projectDirectory, release.manifestDigest)

        val first = runGradle(
            projectDirectory,
            "resolveMineKotRules",
            "--offline",
            "--configuration-cache",
            "-Duser.home=${userHome}",
        )
        val second = runGradle(
            projectDirectory,
            "resolveMineKotRules",
            "--offline",
            "--configuration-cache",
            "-Duser.home=${userHome}",
        )

        assertEquals(TaskOutcome.SUCCESS, first.task(":resolveMineKotRules")?.outcome)
        assertArrayEquals(
            release.jar,
            projectDirectory.resolve("build/minekot/rules/minekot-rules.jar").toFile().readBytes(),
        )
        assertTrue(second.output.contains("Reusing configuration cache."), second.output)
    }

    @Test
    fun `offline exact rules cache miss fails before detekt`() {
        val projectDirectory = createProject()
        val userHome = Files.createTempDirectory("minekot-rules-empty-home")
        writeDynamicRulesBuild(projectDirectory, "0".repeat(SHA_LENGTH))

        val result = runGradleAndFail(
            projectDirectory,
            "resolveMineKotRules",
            "--offline",
            "-Duser.home=${userHome}",
        )

        assertTrue(result.output.contains("Exact verified rules manifest is absent from offline cache."), result.output)
        assertNull(result.task(":detekt"))
    }

    @Test
    fun `dynamic rules lock configures one exact resolver task`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "dynamic-rules-lock.gradle.kts")

        val result = runGradle(projectDirectory, "printDynamicRulesLock")

        assertTrue(result.output.contains("rulesVersion=1.0.7"))
        assertTrue(result.output.contains("rulesDigest=${"0".repeat(64)}"))
        assertTrue(result.output.contains("resolveTask=true"))
    }

    @Test
    fun `tested dynamic rules lock remains opt in`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "dynamic-rules-default.gradle.kts")

        val result = runGradle(projectDirectory, "printDynamicRulesDefault")

        assertTrue(result.output.contains("rulesEnabled=false"))
        assertTrue(result.output.contains("rulesVersion=1.0.5"))
        assertTrue(
            result.output.contains(
                "rulesDigest=8fcd59e187879079139e165a732978b3a92202a611c7d811e15a454f3cd33d80",
            ),
        )
        assertTrue(result.output.contains("resolveTask=false"))
    }

    @Test
    fun `dynamic rules reject partial lock`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "dynamic-rules-partial.gradle.kts")

        val result = runGradleAndFail(projectDirectory, "help")

        assertTrue(result.output.contains("atomic lint.rules.lock"), result.output)
    }

    @Test
    fun `plugin applies and wires enabled dependencies`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "dependencies-enabled.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotDependencies")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotDependencies")?.outcome)
        assertTrue(result.output.contains("org.minekot:minekot-kotlin"))
        assertTrue(result.output.contains("org.jetbrains.kotlinx:kotlinx-serialization-json"))
        assertFalse(result.output.contains("org.minekot:minekot-adventure"))
    }

    @Test
    fun `plugin wires custom library versions and serialization plugin`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "serialization-custom.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotSerialization")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotSerialization")?.outcome)
        assertTrue(result.output.contains("serializationPlugin=true"))
        assertTrue(result.output.contains("org.jetbrains.kotlinx:kotlinx-serialization-json:9.9.9-minekot-test"))
    }

    @Test
    fun `plugin wires all enabled feature dependencies`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "all-features.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotFeatureDependencies")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotFeatureDependencies")?.outcome)
        assertTrue(result.output.contains("org.minekot:minekot-kotlin"))
        assertTrue(result.output.contains("org.jetbrains.kotlinx:kotlinx-serialization-json:1.1.1-minekot-test"))
        assertTrue(result.output.contains("org.jetbrains.kotlinx:kotlinx-io-core-jvm:2.2.2-minekot-test"))
        assertTrue(result.output.contains("org.jetbrains.kotlinx:kotlinx-io-bytestring-jvm:2.2.2-minekot-test"))
        assertTrue(result.output.contains("org.jetbrains.kotlinx:kotlinx-coroutines-core:3.3.3-minekot-test"))
        assertTrue(result.output.contains("org.jetbrains.kotlinx:atomicfu-jvm:4.4.4-minekot-test"))
        assertTrue(result.output.contains("org.minekot:minekot-codegen"))
        assertTrue(result.output.contains("net.kyori:adventure-api:5.5.5-minekot-test"))
        assertTrue(result.output.contains("net.kyori:adventure-text-minimessage:5.5.5-minekot-test"))
        assertTrue(result.output.contains("org.minekot:minekot-adventure"))
        assertTrue(result.output.contains("org.minekot:minekot-testing"))
    }

    @Test
    fun `plugin honors disabled optional feature toggles`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "disabled-features.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotDisabledFeatures")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotDisabledFeatures")?.outcome)
        assertTrue(result.output.contains("org.minekot:minekot-kotlin"))
        assertTrue(result.output.contains("serializationPlugin=false"))
        assertTrue(result.output.contains("detekt=false"))
        assertFalse(result.output.contains("org.minekot:minekot-testing"))
        assertFalse(result.output.contains("org.minekot:minekot-adventure"))
        assertFalse(result.output.contains("org.minekot:minekot-codegen"))
        assertFalse(result.output.contains("org.jetbrains.kotlinx:kotlinx-serialization-json"))
        assertFalse(result.output.contains("org.jetbrains.kotlinx:kotlinx-io-core-jvm"))
        assertFalse(result.output.contains("org.jetbrains.kotlinx:kotlinx-coroutines-core"))
        assertFalse(result.output.contains("org.jetbrains.kotlinx:atomicfu-jvm"))
        assertFalse(result.output.contains("net.kyori:adventure-api"))
    }

    @Test
    fun `plugin wires build conventions`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "conventions.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotConventions")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotConventions")?.outcome)
        assertTrue(result.output.contains("toolchain=21"))
        assertTrue(result.output.contains("sourcesJar=true"))
        assertTrue(result.output.contains("javadocJar=true"))
        assertTrue(result.output.contains("junit=JUnitPlatformOptions"))
        assertTrue(result.output.contains("codestyle=true"))
        assertTrue(result.output.contains("projectFiles=true"))
        assertTrue(result.output.contains("smoke=true"))
    }

    @Test
    fun `plugin configures kotlin build options`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "build-options.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotBuildOptions")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotBuildOptions")?.outcome)
        assertTrue(result.output.contains("toolchain=17"))
        assertTrue(result.output.contains("jvmTarget=17"))
        assertTrue(result.output.contains("allWarningsAsErrors=true"))
        assertTrue(result.output.contains("contextParameters=false"))
    }

    @Test
    fun `plugin uses gradle properties as conventions`() {
        val projectDirectory = createProject(repositoriesMode = "PREFER_PROJECT")
        writeGradleProperties(
            projectDirectory,
            "minekotToolchain.dependencyGroup=com.example",
            "minekotToolchain.toolchainVersion=9.8.7-test",
            "minekotToolchain.build.javaVersion=17",
            "minekotToolchain.serialization.enabled=false",
            "minekotToolchain.shadow.enabled=true",
            "minekotToolchain.repositories.releasesUrl=https://example.test/releases",
            "minekotToolchain.repositories.snapshotsUrl=https://example.test/snapshots",
        )
        writeBuildFixture(projectDirectory, "properties-conventions.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotPropertyConventions")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotPropertyConventions")?.outcome)
        assertTrue(result.output.contains("com.example:minekot-kotlin:9.8.7-test"))
        assertTrue(result.output.contains("repository=minekotReleases:https://example.test/releases"))
        assertTrue(result.output.contains("repository=minekotSnapshots:https://example.test/snapshots"))
        assertTrue(result.output.contains("toolchain=17"))
        assertTrue(result.output.contains("serialization=false"))
        assertTrue(result.output.contains("shadow=true"))
    }

    @Test
    fun `plugin reports invalid gradle property values`() {
        val projectDirectory = createProject()
        writeGradleProperties(projectDirectory, "minekotToolchain.build.javaVersion=nope")
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")

        val result = runGradleAndFail(projectDirectory, "tasks")

        assertTrue(
            result.output.contains(
                "Gradle property minekotToolchain.build.javaVersion must be an integer, but was 'nope'.",
            ),
        )
    }

    @Test
    fun `plugin wires smoke verification dependencies`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "smoke-dependencies.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotSmokeDependencies")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotSmokeDependencies")?.outcome)
        assertTrue(result.output.contains("dependency=check"))
        assertFalse(result.output.contains("dependency=writeMineKotCodestyle"))
    }

    @Test
    fun `plugin disables up to date checks for check tasks`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")

        runGradle(projectDirectory, "check", "-x", "verifyMineKotCodestyle")
        val result = runGradle(projectDirectory, "check", "-x", "verifyMineKotCodestyle")

        assertEquals(TaskOutcome.SUCCESS, result.task(":check")?.outcome)
    }

    @Test
    fun `plugin exposes deterministic verification tasks only`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")

        val result = runGradle(projectDirectory, "tasks", "--all")

        assertTrue(result.output.contains("verifyMineKotCodestyle"))
        assertFalse(result.output.contains("mineKotReviewPreview"))
        assertFalse(result.output.contains("verifyMineKotSemanticReview"))
    }

    @Test
    fun `check includes full analysis Detekt tasks`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "format.gradle.kts")

        val result = runGradle(projectDirectory, "check", "--dry-run")

        assertTrue(result.output.contains(":detektMain SKIPPED"), result.output)
        assertTrue(result.output.contains(":detektTest SKIPPED"), result.output)
    }

    @Test
    fun `all regular Detekt tasks exclude generated build sources from codestyle findings`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "format.gradle.kts")
        val snippet = """

            kotlin { sourceSets.test { kotlin.srcDir(layout.buildDirectory.dir("generated/ksp/test/kotlin")) } }
            tasks.register<dev.detekt.gradle.Detekt>("detektGeneratedProbe") {
                source(layout.buildDirectory.dir("generated/ksp/test/kotlin"))
            }
            """.trimIndent()
        projectDirectory.resolve("build.gradle.kts").toFile().appendText("${snippet}\n")
        val generatedSource = projectDirectory.resolve("build/generated/ksp/test/kotlin/Generated.kt")
        Files.createDirectories(generatedSource.parent)
        generatedSource.toFile().writeText(
            "internal fun generated(): Unit {\n  println(\"generated\")\n}\n",
        )
        val handwrittenSource = projectDirectory.resolve("src/test/kotlin/Handwritten.kt")
        Files.createDirectories(handwrittenSource.parent)
        handwrittenSource.toFile().writeText("internal fun handwritten(): Unit = Unit\n")

        val result = runGradle(projectDirectory, "detektTest", "detektGeneratedProbe")

        assertEquals(TaskOutcome.SUCCESS, result.task(":detektTest")?.outcome)
        assertEquals(TaskOutcome.NO_SOURCE, result.task(":detektGeneratedProbe")?.outcome)
        assertFalse(result.output.contains("Unexpected indentation"), result.output)
    }

    @Test
    fun `plugin configures project repositories`() {
        val projectDirectory = createProject(repositoriesMode = "PREFER_PROJECT")
        writeBuildFixture(projectDirectory, "repositories.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotRepositories")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotRepositories")?.outcome)
        assertTrue(result.output.contains("minekotReleases"))
        assertTrue(result.output.contains("https://maven2.minekot.org/releases"))
        assertFalse(result.output.contains("minekotSnapshots"))
        assertFalse(result.output.contains("MavenLocal"))
        assertFalse(result.output.contains("MavenRepo"))
    }

    @Test
    fun `plugin configures publishing`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "publishing.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotPublishing")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotPublishing")?.outcome)
        assertTrue(result.output.contains("mavenPublish=true"))
        assertTrue(result.output.contains("publication=mavenJava"))
        assertTrue(result.output.contains("repository=minekot"))
        assertTrue(result.output.contains("repository=static"))
    }

    @Test
    fun `plugin skips publishing when disabled`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "no-publishing.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotNoPublishing")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotNoPublishing")?.outcome)
        assertTrue(result.output.contains("mavenPublish=false"))
    }

    @Test
    fun `plugin configures static publishing repository only`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "static-publishing.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotStaticPublishing")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotStaticPublishing")?.outcome)
        assertTrue(result.output.contains("repository=static"))
        assertFalse(result.output.contains("repository=minekot"))
    }

    @Test
    fun `plugin configures shadow jar`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "shadow.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotShadow")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotShadow")?.outcome)
        assertTrue(result.output.contains("shadow=true"))
        assertTrue(result.output.contains("classifier=bundle"))
        assertTrue(result.output.contains("duplicates=EXCLUDE"))
    }

    @Test
    fun `plugin honors disabled shadow service merge`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "shadow-merge.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotShadowMerge")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotShadowMerge")?.outcome)
        assertTrue(result.output.contains("transformers=0"))
    }

    @Test
    fun `plugin wires lint integration`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "lint.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotLint")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotLint")?.outcome)
        assertTrue(result.output.contains("detekt=true"))
        assertTrue(result.output.contains("autoCorrect=true"))
        assertTrue(result.output.contains("buildUponDefaultConfig=false"))
        assertTrue(result.output.contains("detektPluginFile=detekt-rules-ktlint-wrapper"))
    }

    @Test
    fun `default Detekt detection automatically corrects comment formatting`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "lint.gradle.kts")
        val sourceFile = projectDirectory.resolve("src/main/kotlin/Example.kt")
        Files.createDirectories(sourceFile.parent)
        sourceFile.toFile().writeText("private val answer:Int = 1\n")
        runGradle(projectDirectory, "writeMineKotCodestyle")

        val formatResult = runGradle(projectDirectory, "mineKotFormat")
        assertEquals(TaskOutcome.SUCCESS, formatResult.task(":mineKotFormat")?.outcome)
        assertEquals("private val answer: Int = 1\n", sourceFile.toFile().readText(), formatResult.output)

        val verifyResult = runGradle(projectDirectory, "detektMain")
        assertEquals(TaskOutcome.SUCCESS, verifyResult.task(":detektMain")?.outcome)
    }

    @Test
    fun `plugin disables detekt baseline generation`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "lint.gradle.kts")

        val result = runGradle(projectDirectory, "detektBaseline")

        assertEquals(TaskOutcome.SKIPPED, result.task(":detektBaseline")?.outcome)
        assertFalse(Files.exists(projectDirectory.resolve("detekt-baseline.xml")))
    }

    @Test
    fun `plugin configures lint options`() {
        val projectDirectory = createProject()
        val configFile = projectDirectory.resolve("minekot-detekt.yml")
        configFile.toFile().writeText("minekot:\n    ForbiddenTryCatch:\n        active: true\n")
        writeBuildFixture(projectDirectory, "lint-options.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotLintOptions")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotLintOptions")?.outcome)
        assertTrue(result.output.contains("autoCorrect=true"))
        assertTrue(result.output.contains("buildUponDefaultConfig=false"))
        assertTrue(result.output.contains("config=minekot-detekt.yml"))
    }

    @Test
    fun `plugin writes codestyle files`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")

        val result = runGradle(projectDirectory, "writeMineKotCodestyle")

        assertEquals(TaskOutcome.SUCCESS, result.task(":writeMineKotCodestyle")?.outcome)
        assertTrue(Files.exists(projectDirectory.resolve("config/detekt/minekot.yml")))
        assertTrue(Files.exists(projectDirectory.resolve("config/minekot-inspections.yml")))
        assertTrue(Files.exists(projectDirectory.resolve(".idea/codeStyles/MineKot.xml")))
        assertTrue(Files.exists(projectDirectory.resolve(".idea/workspace.xml")))

        val detektConfig = projectDirectory.resolve("config/detekt/minekot.yml").toFile().readText()
        // MineKot YAML style uses two spaces for each mapping level.
        val configuredMineKotRules = Regex("^ {2}([A-Z][A-Za-z]+):$", RegexOption.MULTILINE)
            .findAll(detektConfig.substringBefore("\nstyle:"))
            .map { match -> match.groupValues[1] }
            .toSet()
        val configuredRuleNames = setOf(
            "ForbiddenTryCatch",
            "StringTemplateBraces",
            "MiniMessageText",
            "MissingKDoc",
            "CoroutinePreference",
            "MagicNumber",
            "ResultHandling",
            "KotlinxPreference",
            "TrailingComma",
            "LineWrapping",
            "ForEachPreference",
            "GradleDslConventions",
            "ImportPolicy",
            "SourceFilePolicy",
            "CommentFormatting",
            "ExplicitScopeInNestedScope",
            "ResolvedApiPreference",
        )
        val inactiveMineKotRules = setOf("ExplicitScopeInNestedScope", "KotlinxPreference")
        val activeMineKotRules = configuredRuleNames - inactiveMineKotRules

        assertEquals(configuredRuleNames, configuredMineKotRules)
        activeMineKotRules.forEach { ruleName ->
            assertTrue(detektConfig.contains("  ${ruleName}:\n    active: true"))
        }
        inactiveMineKotRules.forEach { ruleName ->
            assertTrue(detektConfig.contains("  ${ruleName}:\n    active: false"))
        }
        val autoCorrectableMineKotRules = setOf(
            "StringTemplateBraces",
            "TrailingComma",
            "GradleDslConventions",
            "SourceFilePolicy",
            "CommentFormatting",
            "LineWrapping",
        )
        autoCorrectableMineKotRules.forEach { ruleName ->
            assertTrue(detektConfig.contains("  ${ruleName}:\n    active: true\n    autoCorrect: true"))
        }
        setOf(
            "ResultHandling",
            "KotlinxPreference",
            "ForEachPreference",
            "ImportPolicy",
            "ExplicitScopeInNestedScope",
        ).forEach { ruleName ->
            val ruleConfig = detektConfig.lineSequence()
                .dropWhile { line -> line != "  ${ruleName}:" }
                .drop(1)
                .takeWhile { line -> line.startsWith("    ") }
                .joinToString("\n")
            assertFalse(ruleConfig.contains("autoCorrect: true"))
        }
        assertTrue(detektConfig.contains("maxLineLength: 120"))
        assertTrue(detektConfig.contains("  NewLineAtEndOfFile:\n    active: true"))
        assertTrue(detektConfig.contains("  NoTabs:\n    active: true"))
        assertTrue(detektConfig.contains("  SpacingAfterPackageAndImports:\n    active: true"))
        assertTrue(detektConfig.contains("  MagicNumber:\n    active: false"))
        assertTrue(detektConfig.contains("  WildcardImport:\n    active: false"))
        assertTrue(detektConfig.contains("  SleepInsteadOfDelay:\n    active: false"))
        setOf(
            "Indentation",
            "NoConsecutiveBlankLines",
            "TrailingCommaOnDeclarationSite",
            "Wrapping",
        ).forEach { ruleName ->
            assertTrue(detektConfig.contains("  ${ruleName}:\n    active: false"))
        }

        val sharedPolicy = projectDirectory.resolve("config/minekot-inspections.yml").toFile().readText()
        assertTrue(sharedPolicy.startsWith("# MineKot shared inspection baseline\nschema-version: 1\n"))
        assertEquals(
            EXPECTED_DYNAMIC_RULE_COUNT,
            Regex("^ {2}minekot\\.", RegexOption.MULTILINE).findAll(sharedPolicy).count(),
        )
        assertTrue(
            sharedPolicy.contains(
                "  minekot.codestyle.explicit-scope-in-nested-scope:\n    enabled: false\n    severity: INFO",
            ),
        )
        assertTrue(sharedPolicy.contains("  minekot.codestyle.whitespace-formatting:"))
        assertTrue(sharedPolicy.contains("  minekot.performance.gradle-configuration:"))

        val workspace = projectDirectory.resolve(".idea/workspace.xml").toFile().readText()

        assertTrue(workspace.contains("<component name=\"FormatOnSaveOptions\">"))
        assertTrue(workspace.contains("<component name=\"OptimizeOnSaveOptions\">"))
        assertTrue(workspace.contains("\"code.cleanup.on.save\":\"true\""))
        assertTrue(workspace.contains("\"rearrange.code.on.save\":\"true\""))
        assertTrue(workspace.contains("\"settings.editor.selected.configurable\":\"actions.on.save\""))
        assertTrue(workspace.contains("name=\"CHECK_CODE_CLEANUP_BEFORE_PROJECT_COMMIT\" value=\"true\""))
        assertTrue(workspace.contains("name=\"OPTIMIZE_IMPORTS_BEFORE_PROJECT_COMMIT\" value=\"true\""))
        assertTrue(workspace.contains("name=\"REFORMAT_BEFORE_PROJECT_COMMIT\" value=\"true\""))
        assertTrue(workspace.contains("name=\"REARRANGE_BEFORE_PROJECT_COMMIT\" value=\"true\""))
    }

    @Test
    fun `plugin updates existing intellij workspace settings`() {
        val projectDirectory = createProject()
        val workspacePath = writeExistingWorkspaceFile(projectDirectory)
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")

        val result = runGradle(projectDirectory, "writeMineKotCodestyle")
        val workspace = workspacePath.toFile().readText()

        assertEquals(TaskOutcome.SUCCESS, result.task(":writeMineKotCodestyle")?.outcome)
        assertTrue(workspace.contains("<component name=\"ExistingComponent\">"))
        assertTrue(workspace.contains("name=\"keepMe\" value=\"true\""))
        assertTrue(workspace.contains("\"existing.key\":\"kept\""))
        assertTrue(workspace.contains("\"code.cleanup.on.save\":\"true\""))
        assertTrue(workspace.contains("name=\"REFORMAT_BEFORE_PROJECT_COMMIT\" value=\"true\""))
    }

    @Test
    fun `plugin writes missing project files`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")

        val result = runGradle(projectDirectory, "writeMineKotProjectFiles")

        assertEquals(TaskOutcome.SUCCESS, result.task(":writeMineKotProjectFiles")?.outcome)
        assertTrue(Files.exists(projectDirectory.resolve(".gitattributes")))
        assertTrue(Files.exists(projectDirectory.resolve("README.md")))
        assertTrue(Files.exists(projectDirectory.resolve("CHANGELOG.md")))
        assertTrue(Files.exists(projectDirectory.resolve("NOTICE")))
        assertTrue(Files.exists(projectDirectory.resolve("LICENSE")))
    }

    @Test
    fun `plugin initializes project files and codestyle`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")

        val result = runGradle(projectDirectory, "mineKotInit")

        assertEquals(TaskOutcome.SUCCESS, result.task(":mineKotInit")?.outcome)
        assertTrue(Files.exists(projectDirectory.resolve("LICENSE")))
        assertTrue(Files.exists(projectDirectory.resolve("config/detekt/minekot.yml")))
        assertTrue(Files.exists(projectDirectory.resolve(".idea/workspace.xml")))
    }

    @Test
    fun `plugin exposes descriptor backed lifecycle task dependencies`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "initialize-dependencies.gradle.kts")

        val result = runGradle(projectDirectory, "printMineKotInitializeDependencies")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printMineKotInitializeDependencies")?.outcome)
        assertTrue(result.output.contains("dependency=writeMineKotProjectFiles"))
        assertTrue(result.output.contains("dependency=writeMineKotCodestyle"))
    }

    @Test
    fun `descriptors define real codestyle and library entries`() {
        mineKotCodestyleDescriptors.forEach { descriptor ->
            assertNotNull(javaClass.classLoader.getResource(descriptor.resourcePath))
            assertTrue(descriptor.outputPath.isNotBlank())
        }
        assertTrue(mineKotLibraryModuleDescriptors.any { it.artifactId == "minekot-kotlin" })
        assertTrue(mineKotLibraryModuleDescriptors.any { it.artifactId == "minekot-codegen" })
    }

    @Test
    fun `codestyle verification accepts compliant repository files`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")
        writeGradleProperties(
            projectDirectory,
            "org.gradle.caching=true",
            "org.gradle.parallel=true",
            "org.gradle.configureondemand=true",
        )
        val sourceFile = projectDirectory.resolve("src/main/kotlin/Example.kt")
        Files.createDirectories(sourceFile.parent)
        sourceFile.toFile().writeText("fun main(): Unit = Unit\n")
        val codexMemory = projectDirectory.resolve(".codex/memories/MEMORY.md")
        Files.createDirectories(codexMemory.parent)
        codexMemory.toFile().writeText("# AGENT METADATA\nWrapped\nparagraph.\n")
        val agentMetadata = projectDirectory.resolve(".agents/notes.md")
        Files.createDirectories(agentMetadata.parent)
        agentMetadata.toFile().writeText("# AGENT METADATA\nWrapped\nparagraph.\n")
        val intellijSandbox = projectDirectory.resolve(".intellijPlatform/sandbox/README.md")
        Files.createDirectories(intellijSandbox.parent)
        intellijSandbox.toFile().writeText("Sandbox\nwithout formatting\n")

        val result = runGradle(projectDirectory, "verifyMineKotCodestyle")

        assertEquals(TaskOutcome.SUCCESS, result.task(":verifyMineKotCodestyle")?.outcome)
    }

    @Test
    fun `codestyle verification reports every repository policy violation`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")
        writeGradleProperties(
            projectDirectory,
            "org.gradle.caching=false",
            "org.gradle.parallel=false",
            "org.gradle.configureondemand=false",
        )
        val sourceFile = projectDirectory.resolve("src/main/kotlin/Bad.kt")
        Files.createDirectories(sourceFile.parent)
        Files.write(
            sourceFile,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
                    "fun main(): Unit = Unit\r\n".toByteArray(),
        )
        val noFinalNewlineFile = projectDirectory.resolve("src/main/kotlin/NoFinalNewline.kt")
        noFinalNewlineFile.toFile().writeText("val answer: Int = 42")
        val groovyBuildFile = projectDirectory.resolve("legacy/build.gradle")
        Files.createDirectories(groovyBuildFile.parent)
        groovyBuildFile.toFile().writeText("plugins {}\n")
        projectDirectory.resolve("legacy/Helper.groovy").toFile().writeText("class Helper {}\n")
        val baselineFile = projectDirectory.resolve("config/detekt/MyBaseline.XML")
        Files.createDirectories(baselineFile.parent)
        baselineFile.toFile().writeText("<SmellBaseline/>\n")

        val result = runGradleAndFail(projectDirectory, "verifyMineKotCodestyle")

        assertEquals(TaskOutcome.FAILED, result.task(":verifyMineKotCodestyle")?.outcome)
        assertTrue(result.output.contains("src/main/kotlin/Bad.kt: remove UTF-8 BOM"))
        assertTrue(result.output.contains("src/main/kotlin/Bad.kt: use LF line endings"))
        assertTrue(result.output.contains("src/main/kotlin/NoFinalNewline.kt: end with exactly one newline"))
        assertTrue(result.output.contains("legacy/build.gradle: Groovy is forbidden; use Kotlin instead"))
        assertTrue(result.output.contains("legacy/Helper.groovy: Groovy is forbidden; use Kotlin instead"))
        assertTrue(result.output.contains("config/detekt/MyBaseline.XML: Detekt baseline artifacts are forbidden"))
    }

    @Test
    fun `codestyle verification validates deterministic Markdown rules`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")
        writeGradleProperties(
            projectDirectory,
            "org.gradle.caching=true",
            "org.gradle.parallel=true",
            "org.gradle.configureondemand=true",
        )
        projectDirectory.resolve("README.md").toFile().writeText(
            "# BROKEN TITLE\nText wrapped\nacross lines.\n\n```\nvalue\n```\n\n[link](#missing)\n",
        )

        val result = runGradleAndFail(projectDirectory, "verifyMineKotCodestyle")

        assertTrue(result.output.contains("README.md:1: headings must use sentence case"))
        assertTrue(result.output.contains("paragraph text must not contain hard source wrapping"))
        assertTrue(result.output.contains("fenced code blocks require a language identifier"))
        assertTrue(result.output.contains("link text must describe its destination"))
        assertTrue(result.output.contains("internal heading link #missing does not exist"))
    }

    @Test
    fun `CI CD remains disabled by default`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "default-disabled-lint.gradle.kts")

        val result = runGradle(projectDirectory, "tasks", "--all")

        assertFalse(result.output.contains("writeMineKotCiMetadata"))
        assertFalse(result.output.contains("publishMineKotPublication"))
    }

    @Test
    fun `CI CD writes metadata and validates changelog fragments`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "ci-cd.gradle.kts")
        val fragment = projectDirectory.resolve(".changes/feature/typed-delivery.md")
        Files.createDirectories(fragment.parent)
        fragment.toFile().writeText("Add typed CI/CD delivery tasks.\n")

        val result = runGradle(projectDirectory, "writeMineKotCiMetadata", "verifyMineKotChanges")

        assertEquals(TaskOutcome.SUCCESS, result.task(":writeMineKotCiMetadata")?.outcome)
        assertEquals(TaskOutcome.SUCCESS, result.task(":verifyMineKotChanges")?.outcome)
        val metadata = projectDirectory.resolve("build/reports/minekot/cicd/metadata.json").toFile().readText()
        assertTrue(metadata.contains("1.21.8"))
        assertTrue(metadata.contains("1.21.11"))
    }

    @Test
    fun `CI CD prepares and verifies stable release evidence`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "ci-cd.gradle.kts")
        val fragment = projectDirectory.resolve(".changes/feature/typed-delivery.md")
        Files.createDirectories(fragment.parent)
        fragment.toFile().writeText("Add typed CI/CD delivery tasks.\n")

        val prepared = runGradle(
            projectDirectory,
            "prepareMineKotRelease",
            "-PreleaseVersion=1.2.0",
            "-PreleaseDate=2026-07-22",
        )

        assertEquals(TaskOutcome.SUCCESS, prepared.task(":prepareMineKotRelease")?.outcome)
        assertFalse(fragment.toFile().exists())
        assertTrue(projectDirectory.resolve("CHANGELOG.md").toFile().readText().contains("## 1.2.0 - 2026-07-22"))

        val commit = "0123456789abcdef0123456789abcdef01234567"
        val evidence = projectDirectory.resolve("docs/releases/v1.2.0.md")
        Files.createDirectories(evidence.parent)
        val evidenceContent = """
            # MineKot v1.2.0 release evidence

            Commit: `${commit}`

            - [x] fabric-1.21.8
            - [x] neoforge-1.21.8
            """.trimIndent()
        evidence.toFile().writeText("${evidenceContent}\n")

        val verified = runGradle(
            projectDirectory,
            "verifyMineKotRelease",
            "-PreleaseTag=v1.2.0",
            "-PreleaseVersion=1.2.0",
            "-PreleaseCommit=${commit}",
            "-PprotectedBranchCommit=${commit}",
        )

        assertEquals(TaskOutcome.SUCCESS, verified.task(":verifyMineKotRelease")?.outcome)
    }

    @Test
    fun `CI CD assembles exact artifact bundle with checksums`() {
        val projectDirectory = createProject()
        writeBuildFixture(projectDirectory, "ci-cd.gradle.kts")
        val artifacts = projectDirectory.resolve("build/ci/artifacts")
        Files.createDirectories(artifacts.resolve("paper"))
        Files.createDirectories(artifacts.resolve("velocity"))
        artifacts.resolve("paper/paper.jar").toFile().writeText("paper")
        artifacts.resolve("velocity/velocity.jar").toFile().writeText("velocity")

        val result = runGradle(projectDirectory, "assembleMineKotRelease")

        assertEquals(TaskOutcome.SUCCESS, result.task(":assembleMineKotRelease")?.outcome)
        val bundle = projectDirectory.resolve("build/ci/release")
        assertTrue(bundle.resolve("paper.jar").toFile().isFile)
        assertTrue(bundle.resolve("velocity.jar").toFile().isFile)
        assertTrue(bundle.resolve("SHA256SUMS").toFile().readText().contains("paper.jar"))
        assertTrue(bundle.resolve("manifest.json").toFile().readText().contains("velocity.jar"))
    }

    @Test
    fun `dependency blocks default to implementation and support typesafe Configuration overrides`() {
        val projectDirectory = createProject()
        projectDirectory.resolve("build.gradle.kts").toFile().writeText(
            """
            plugins {
                `java-library`
                id("org.minekot.toolchain")
            }

            val customConfig by configurations.creating

            minekotToolchain {
                common {
                    configuration(configurations.api)
                }
                coroutines {
                    enabled = true
                }
                adventure {
                    enabled = true
                    configuration(configurations.compileOnly)
                }
                codegen {
                    enabled = true
                    configuration(customConfig)
                }
                testing {
                    configuration(configurations.testRuntimeOnly)
                }
            }

            tasks.register("printDependencyConfigurations") {
                val apiDeps = configurations.getByName("api").dependencies.map { it.name }
                val implDeps = configurations.getByName("implementation").dependencies.map { it.name }
                val compileOnlyDeps = configurations.getByName("compileOnly").dependencies.map { it.name }
                val customDeps = configurations.getByName("customConfig").dependencies.map { it.name }
                val testRuntimeDeps = configurations.getByName("testRuntimeOnly").dependencies.map { it.name }
                doLast {
                    println("API=" + apiDeps.joinToString(","))
                    println("IMPL=" + implDeps.joinToString(","))
                    println("COMPILE_ONLY=" + compileOnlyDeps.joinToString(","))
                    println("CUSTOM=" + customDeps.joinToString(","))
                    println("TEST_RUNTIME=" + testRuntimeDeps.joinToString(","))
                }
            }
            """.trimIndent(),
        )

        val result = runGradle(projectDirectory, "printDependencyConfigurations")

        assertEquals(TaskOutcome.SUCCESS, result.task(":printDependencyConfigurations")?.outcome)
        assertTrue(result.output.contains("API=minekot-kotlin"))
        assertTrue(result.output.contains("IMPL=kotlinx-coroutines-core"))
        assertTrue(result.output.contains("COMPILE_ONLY=") && result.output.contains("minekot-adventure"))
        assertTrue(result.output.contains("CUSTOM=minekot-codegen"))
        assertTrue(result.output.contains("TEST_RUNTIME=minekot-testing"))
    }

    private fun createProject(repositoriesMode: String = "FAIL_ON_PROJECT_REPOS"): Path {
        val projectDirectory = Files.createTempDirectory("minekot-toolchain-test")
        writeSettingsFile(projectDirectory, repositoriesMode)
        return projectDirectory
    }

    private fun writeSettingsFile(projectDirectory: Path, repositoriesMode: String) {
        val settings = readFixture("settings.gradle.kts.template")
            .replace("__REPOSITORIES_MODE__", repositoriesMode)
        projectDirectory.resolve("settings.gradle.kts").toFile().writeText(settings)
    }

    private fun writeBuildFixture(projectDirectory: Path, fixtureName: String) {
        val fixture = readFixture("build/${fixtureName}")
        projectDirectory.resolve("build.gradle.kts").toFile().writeText(fixture)
    }

    private fun writeDynamicRulesBuild(projectDirectory: Path, manifestDigest: String) {
        val fixture = readFixture("build/dynamic-rules-lock.gradle.kts")
            .replace("\"0\".repeat(64)", "\"${manifestDigest}\"")
        projectDirectory.resolve("build.gradle.kts").toFile().writeText(fixture)
    }

    private fun cacheRulesRelease(userHome: Path): CachedRulesFixture {
        val jar = "verified offline rules jar".encodeToByteArray()
        val jarDigest = jar.sha256()
        val manifest = """
            {
              "schemaVersion":1,
              "rulesVersion":"${RULES_VERSION}",
              "tag":"v${RULES_VERSION}",
              "commitSha":"${"0".repeat(40)}",
              "publishedAt":"2026-08-13T00:00:00Z",
              "jarName":"minekot-rules-${RULES_VERSION}.jar",
              "jarSize":${jar.size},
              "jarSha256":"${jarDigest}",
              "spiMajor":1,
              "minimumCoreVersion":"1.0.0",
              "maximumCoreVersionExclusive":"2.0.0",
              "minimumJavaVersion":21,
              "kotlinPsiBaseline":"2.4.20",
              "testedHosts":[{
                "hostType":"DETEKT",
                "hostVersion":"2.0.0-alpha.6",
                "kotlinVersion":"2.4.20"
              }],
              "catalogProvider":"org.minekot.rules.MineKotRulesCatalog",
              "configurationSchemaVersion":1
            }
        """.trimIndent().encodeToByteArray()
        val manifestDigest = manifest.sha256()
        val receipt = RulesVerificationReceipt(
            manifestDigest,
            jarDigest,
            Instant.parse("2026-08-13T00:00:00Z"),
            "workflow",
            "issuer",
            "root",
        )
        ContentAddressedRulesCache(userHome.resolve(".minekot/rules/cache"))
            .promote(jar, manifest, receipt)
            .close()
        return CachedRulesFixture(jar, manifestDigest)
    }

    private fun writeGradleProperties(projectDirectory: Path, vararg lines: String) {
        projectDirectory.resolve("gradle.properties").toFile().writeText(lines.joinToString(separator = "\n"))
    }

    private fun writeExistingWorkspaceFile(projectDirectory: Path): Path {
        val workspacePath = projectDirectory.resolve(".idea/workspace.xml")
        Files.createDirectories(workspacePath.parent)
        workspacePath.toFile().writeText(readFixture("existing-workspace.xml"))
        return workspacePath
    }

    private fun runGradle(projectDirectory: Path, vararg arguments: String) =
        GradleRunner.create()
            .withProjectDir(projectDirectory.toFile())
            .withPluginClasspath()
            .withArguments(*arguments, "--stacktrace", "--no-build-cache")
            .build()

    private fun runGradleAndFail(projectDirectory: Path, vararg arguments: String) =
        GradleRunner.create()
            .withProjectDir(projectDirectory.toFile())
            .withPluginClasspath()
            .withArguments(*arguments, "--stacktrace", "--no-build-cache")
            .buildAndFail()

    private fun readFixture(path: String): String {
        return requireNotNull(javaClass.classLoader.getResource("fixtures/${path}")) {
            "Missing test fixture ${path}."
        }.readText()
    }

    private class CachedRulesFixture(val jar: ByteArray, val manifestDigest: String)

    private companion object {
        const val EXPECTED_DYNAMIC_RULE_COUNT = 19
        const val RULES_VERSION = "1.0.7"
        const val SHA_LENGTH = 64
    }
}

private fun ByteArray.sha256(): String = MessageDigest.getInstance("SHA-256")
    .digest(this)
    .joinToString("") { byte -> "%02x".format(byte) }
