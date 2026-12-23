package org.minekot.toolchain

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import org.minekot.toolchain.i18n.ToolchainResourceMessages
import java.io.File
import java.net.URL
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.jar.JarFile

/**
 * Writes missing MineKot standard project files.
 */
@DisableCachingByDefault(because = "Small template writer with project-local output.")
abstract class WriteMineKotProjectFilesTask : DefaultTask() {
    /**
     * Directory that receives the project template files.
     */
    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    /**
     * Writes bundled standard project files without replacing existing files.
     */
    @TaskAction
    fun writeProjectFiles() {
        projectResources().forEach { descriptor ->
            writeResourceIfMissing(descriptor.resourcePath, descriptor.outputPath)
        }
    }

    private fun writeResourceIfMissing(resourceName: String, relativePath: String) {
        val target = outputDirectory.file(relativePath).get().asFile
        if (target.exists()) {
            return
        }
        target.writeMineKotText(javaClass.classLoader.readMineKotResourceText(resourceName))
    }

    private fun projectResources(): List<MineKotResourceDescriptor> =
        resourcePaths("project").map { resourcePath ->
            MineKotResourceDescriptor(resourcePath, resourcePath.removePrefix("project/").toOutputPath())
        }

    private fun resourcePaths(root: String): List<String> {
        val resource = javaClass.classLoader.getResource(root)
            ?: throw GradleException(ToolchainResourceMessages.resource_missingDir(root))
        return when (resource.protocol) {
            "file" -> fileResourcePaths(root, resource)
            "jar" -> jarResourcePaths(root, resource)
            else -> throw GradleException(ToolchainResourceMessages.resource_unsupportedProtocol(resource.protocol))
        }
    }

    private fun fileResourcePaths(root: String, resource: URL): List<String> {
        val directory = File(URLDecoder.decode(resource.path, StandardCharsets.UTF_8))
        return directory.walkTopDown()
            .filter(File::isFile)
            .map { file -> "${root}/${file.relativeTo(directory).invariantSeparatorsPath}" }
            .sorted()
            .toList()
    }

    private fun jarResourcePaths(root: String, resource: URL): List<String> {
        val jarPath = resource.path.substringBefore("!").removePrefix("file:")
        return runCatching {
            JarFile(URLDecoder.decode(jarPath, StandardCharsets.UTF_8)).use { jar ->
                jar.entries().asSequence()
                    .map { entry -> entry.name }
                    .filter { name -> name.startsWith("${root}/") && !name.endsWith("/") }
                    .sorted()
                    .toList()
            }
        }.getOrElse { failure ->
            throw failure.asGradleException(ToolchainResourceMessages.resource_scanDirFailed(root))
        }
    }

    private fun String.toOutputPath(): String =
        projectOutputNames[this] ?: this

    private companion object {
        private val projectOutputNames: Map<String, String> = mapOf(
            "gitattributes" to ".gitattributes",
            "license" to "LICENSE",
            "notice" to "NOTICE",
            "readme" to "README.md",
            "changelog" to "CHANGELOG.md",
        )
    }
}
