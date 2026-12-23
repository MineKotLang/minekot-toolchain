package org.minekot.kotlin.io

import org.minekot.kotlin.common.runCatchingOf
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*

/**
 * Deletes this path recursively when it exists.
 *
 * @return Number of deleted paths.
 */
@Throws(IOException::class)
fun Path.deleteRecursivelyIfExists(): Int {
    if (!exists()) {
        return 0
    }
    val paths = Files.walk(this).use { stream ->
        stream.sorted(Comparator.reverseOrder()).toList()
    }
    paths.forEach { path ->
        path.deleteIfExists()
    }
    return paths.size
}

/**
 * Deletes this path recursively and captures [IOException] in [Result].
 *
 * @return Deleted path count result.
 */
fun Path.deleteRecursivelyResult(): Result<Int> =
    runCatchingOf<IOException, Int> {
        deleteRecursivelyIfExists()
    }

/**
 * Walks regular files under this path in deterministic sorted order.
 *
 * @return Sorted file paths.
 */
@Throws(IOException::class)
fun Path.walkFiles(): List<Path> =
    if (isDirectory()) {
        walk().filter { path -> !path.isDirectory() }.sortedBy(Path::toString).toList()
    } else {
        emptyList()
    }

/**
 * Copies files from this directory to [targetDirectory] without replacing existing files.
 *
 * @param targetDirectory Target directory.
 * @return Copied target paths.
 */
@Throws(IOException::class)
fun Path.copyDirectoryMissingOnly(targetDirectory: Path): List<Path> {
    val sourceDirectory = this
    return sourceDirectory.walkFiles().mapNotNull { source ->
        val target = targetDirectory.resolve(source.relativeTo(sourceDirectory).toString())
        if (target.exists()) {
            null
        } else {
            target.parent?.createDirectories()
            source.copyTo(target)
            target
        }
    }
}

/**
 * Resolves a child path and rejects traversal outside this directory.
 *
 * @param relative Relative path text.
 * @return Safe resolved child path.
 */
fun Path.resolveSafe(relative: String): Path {
    val root = toAbsolutePath().normalize()
    val child = root.resolve(relative).normalize()
    require(child.startsWith(root)) {
        "Path '${relative}' escapes '${this}'."
    }
    return child
}
