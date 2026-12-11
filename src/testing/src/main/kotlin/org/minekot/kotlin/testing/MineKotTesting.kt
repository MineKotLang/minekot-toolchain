package org.minekot.kotlin.testing

import org.junit.jupiter.api.Assertions.assertTrue
import org.minekot.kotlin.io.deleteRecursivelyIfExists
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.isDirectory

/**
 * Asserts that this [Result] succeeded and returns its value.
 *
 * @return Successful value.
 */
fun <Value> Result<Value>.assertSuccess(): Value {
    assertTrue(isSuccess) {
        exceptionOrNull()?.message ?: "Expected successful Result."
    }
    return getOrNull() ?: error("Expected successful Result value.")
}

/**
 * Asserts that this [Result] failed and returns its cause.
 *
 * @return Failure cause.
 */
fun Result<*>.assertFailure(): Throwable {
    assertTrue(isFailure) {
        "Expected failed Result."
    }
    return exceptionOrNull() ?: error("Expected failed Result.")
}

/**
 * Creates a temporary test project directory.
 *
 * @param name Directory name prefix.
 * @return Temporary project directory.
 */
@Throws(IOException::class)
fun createTestProject(name: String = "minekot-test"): Path =
    Files.createTempDirectory(name)

/**
 * Creates a temporary project directory, runs [block], and deletes the directory afterward.
 *
 * @param name Directory name prefix.
 * @param block Operation using the project directory.
 * @return Operation result.
 */
inline fun <Value> useTestProject(name: String = "minekot-test", block: (Path) -> Value): Value {
    val directory = createTestProject(name)
    return try {
        block(directory)
    } finally {
        runCatching { directory.deleteRecursivelyIfExists() }
    }
}

/**
 * Asserts that this path exists.
 *
 * @return This path.
 */
fun Path.assertExists(): Path {
    assertTrue(exists()) {
        "Expected path to exist: ${this}."
    }
    return this
}

/**
 * Asserts that this path is a directory.
 *
 * @return This path.
 */
fun Path.assertDirectory(): Path {
    assertTrue(isDirectory()) {
        "Expected directory: ${this}."
    }
    return this
}

/**
 * Creates a minimal Gradle project fixture in a temporary directory.
 *
 * @param buildFile Build file text.
 * @param settingsFile Settings file text.
 * @return Project directory.
 */
@Throws(IOException::class)
fun createGradleProject(
    buildFile: String,
    settingsFile: String = """pluginManagement { repositories { gradlePluginPortal(); mavenCentral() } }""",
): Path {
    val directory = createTestProject()
    Files.writeString(directory.resolve("settings.gradle.kts"), settingsFile)
    Files.writeString(directory.resolve("build.gradle.kts"), buildFile)
    return directory
}
