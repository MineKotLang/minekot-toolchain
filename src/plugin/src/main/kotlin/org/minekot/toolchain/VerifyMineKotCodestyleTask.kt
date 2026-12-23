package org.minekot.toolchain

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import org.minekot.toolchain.i18n.ToolchainCodestyleMessages

/**
 * Verifies repository policies that cannot be observed reliably through parsed Kotlin PSI.
 */
@DisableCachingByDefault(because = "Scans repository files dynamically and has no outputs.")
abstract class VerifyMineKotCodestyleTask : DefaultTask() {
    /** Repository root checked by this task. */
    @get:Internal
    abstract val projectDirectory: DirectoryProperty

    /** Verifies raw source files and repository-level Gradle policy. */
    @TaskAction
    fun verify() {
        val root = projectDirectory.get().asFile
        val violations = buildList {
            root.walkTopDown()
                .onEnter { directory -> directory.name !in ignoredDirectories }
                .filter { file -> file.isFile && file.extension in sourceExtensions }
                .forEach { file -> addAll(file.sourceFileViolations(root)) }
            root.walkTopDown()
                .onEnter { directory -> directory.name !in ignoredDirectories }
                .filter { file -> file.isFile && file.extension.equals(MARKDOWN_EXTENSION, ignoreCase = true) }
                .forEach { file -> addAll(MineKotMarkdownVerifier.violations(file, root)) }
            root.walkTopDown()
                .onEnter { directory -> directory.name !in ignoredDirectories }
                .filter { file -> file.isFile && file.extension in forbiddenGroovyExtensions }
                .forEach { file ->
                    val relativePath = file.relativeTo(root).invariantSeparatorsPath
                    add(ToolchainCodestyleMessages.groovy_forbidden(relativePath))
                }
            root.walkTopDown()
                .onEnter { directory -> directory.name !in ignoredDirectories }
                .filter { file ->
                    file.isFile && file.extension.equals("xml", ignoreCase = true) &&
                            file.nameWithoutExtension.contains("baseline", ignoreCase = true)
                }
                .forEach { file ->
                    val relativePath = file.relativeTo(root).invariantSeparatorsPath
                    add(ToolchainCodestyleMessages.baseline_forbidden(relativePath))
                }
        }
        if (violations.isNotEmpty()) {
            throw GradleException(
                ToolchainCodestyleMessages.violations_header(violations.joinToString(separator = "\n- ")),
            )
        }
    }

    private fun java.io.File.sourceFileViolations(root: java.io.File): List<String> {
        val relativePath = relativeTo(root).invariantSeparatorsPath
        val bytes = readBytes()
        val text = bytes.toString(Charsets.UTF_8)
        return buildList {
            if (bytes.startsWith(utf8Bom)) {
                add(ToolchainCodestyleMessages.source_removeUtf8Bom(relativePath))
            }
            if ('\r' in text) {
                add(ToolchainCodestyleMessages.source_useLf(relativePath))
            }
            if (!text.endsWith('\n') || text.endsWith("\n\n")) {
                add(ToolchainCodestyleMessages.source_singleFinalNewline(relativePath))
            }
        }
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { index -> this[index] == prefix[index] }

    private companion object {
        private val utf8Bom: ByteArray = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        private const val MARKDOWN_EXTENSION: String = "md"
        private val sourceExtensions: Set<String> = setOf("kt", "kts", MARKDOWN_EXTENSION)
        private val ignoredDirectories: Set<String> =
            setOf(".agents", ".codex", ".git", ".gradle", ".idea", ".intellijPlatform", "build", "out")
        private val forbiddenGroovyExtensions: Set<String> = setOf("gradle", "groovy")
    }
}
