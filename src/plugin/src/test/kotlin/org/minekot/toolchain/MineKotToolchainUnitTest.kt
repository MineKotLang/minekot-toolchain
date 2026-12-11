package org.minekot.toolchain

import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.writeText

class MineKotToolchainUnitTest {
    @Test
    fun `toolchain versions resource exposes baseline versions`() {
        assertTrue(MineKotToolchainVersions.kotlin.isNotBlank())
        assertTrue(MineKotToolchainVersions.detekt.isNotBlank())
        assertTrue(MineKotToolchainVersions.minekotInspections.isNotBlank())
    }

    @Test
    fun `library module descriptors match consolidated 4 modules`() {
        val artifacts = mineKotLibraryModuleDescriptors.map { it.artifactId }
        assertEquals(
            listOf(
                "minekot-toolchain-gradle-plugin",
                "minekot-kotlin",
                "minekot-testing",
                "minekot-adventure",
                "minekot-codegen",
            ),
            artifacts,
        )
    }

    @Test
    fun `markdown verifier handles inline code anchors, nested fences, and policy violations`(@TempDir root: Path) {
        val doc = root.resolve("README.md")
        val markdown =
            """
            # Using `mineKotFormat`

            See [the format guide](#using-minekotformat) and [click here](#missing).

            ````markdown
            ~~~
            * inner list is inside a 4-backtick fence
            ````

            * bad list
            _bad emphasis_

            | Col A | Col B |
            | --- | :--- |
            | Val A | Val B |
            """.trimIndent()
        doc.writeText("${markdown}\n")

        val violations = MineKotMarkdownVerifier.violations(doc.toFile(), root.toFile())
        assertFalse(violations.any { it.contains("#using-minekotformat") })
        assertFalse(violations.any { it.contains("inner list") })
        assertTrue(violations.any { it.contains("link text must describe its destination") })
        assertTrue(violations.any { it.contains("internal heading link #missing does not exist") })
        assertTrue(violations.any { it.contains("unordered lists must use hyphens") })
        assertTrue(violations.any { it.contains("use asterisks for emphasis") })
        assertTrue(violations.any { it.contains("specify alignment for every Markdown table column") })
    }

    @Test
    fun `loadEnv and requiredProperty helpers read properties and env files`(@TempDir root: Path) {
        val project = ProjectBuilder.builder().withProjectDir(root.toFile()).build()
        val envFile = root.resolve(".env")
        envFile.writeText("MINEKOT_SAMPLE_KEY=\"hello\"\n")

        project.loadEnv(envFile.toFile())
        assertEquals("hello", project.requiredProperty("MINEKOT_SAMPLE_KEY"))
        assertEquals("hello", project.requiredProperty("minekot.sample.key"))
        assertThrows(IllegalStateException::class.java) {
            project.requiredProperty("MISSING_KEY")
        }
    }

    @Test
    fun `cleanFinalArtifacts backs up existing final directory and removes it`(@TempDir root: Path) {
        val project = ProjectBuilder.builder().withProjectDir(root.toFile()).build()
        project.pluginManager.apply("org.minekot.toolchain")

        val finalDir = root.resolve("final")
        Files.createDirectories(finalDir)
        finalDir.resolve("artifact.jar").writeText("jar")

        val task = project.tasks.getByName("cleanFinalArtifacts") as CleanFinalArtifactsTask
        task.clean()

        assertFalse(Files.exists(finalDir))
        assertEquals("jar", Files.readString(root.resolve("final_bak").resolve("artifact.jar")))
    }
}
