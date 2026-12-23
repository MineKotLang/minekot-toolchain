package org.minekot.kotlin.io

import org.minekot.kotlin.common.runCatchingOf
import java.io.IOException
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.*

/**
 * Writes UTF-8 [text] atomically via a unique sibling temporary file, creating parent directories if needed.
 *
 * @param text Text to write.
 */
@Throws(IOException::class)
fun Path.writeTextAtomic(text: String) {
    parent?.createDirectories()
    val temporary = createTempFile(directory = parent, prefix = ".${fileName}-", suffix = ".tmp")
    try {
        temporary.writeText(text, Charsets.UTF_8)
        moveReplacing(temporary, this)
    } finally {
        temporary.deleteIfExists()
    }
}

/**
 * Writes UTF-8 [text] only when this path does not already exist.
 *
 * @param text Text to write.
 * @return True when the text was written.
 */
@Throws(IOException::class)
fun Path.writeTextIfMissing(text: String): Boolean {
    if (exists()) {
        return false
    }
    parent?.createDirectories()
    writeText(text, Charsets.UTF_8)
    return true
}

/**
 * Moves [source] to [target], replacing the target and preferring an atomic move.
 *
 * @param source Source path.
 * @param target Target path.
 */
@Throws(IOException::class)
fun moveReplacing(source: Path, target: Path) {
    runCatchingOf<IOException, Path> {
        source.moveTo(target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }.getOrElse {
        source.moveTo(target, StandardCopyOption.REPLACE_EXISTING)
    }
}

/**
 * Creates a [URLClassLoader] from these paths, capturing IO errors in [Result].
 *
 * @param parent Parent class loader.
 * @return URL class loader result.
 */
fun Iterable<Path>.toUrlClassLoaderResult(
    parent: ClassLoader = Thread.currentThread().contextClassLoader,
): Result<URLClassLoader> =
    runCatchingOf<IOException, URLClassLoader> {
        val urls = map { path -> path.toUri().toURL() }.toTypedArray()
        URLClassLoader(urls, parent)
    }

/**
 * Copies classpath resource [resourcePath] to this path if missing.
 *
 * @param resourcePath Classpath resource path.
 * @param classLoader Class loader containing the resource.
 * @return True when the file was created.
 */
@Throws(IOException::class)
fun Path.copyResourceIfMissing(
    resourcePath: String,
    classLoader: ClassLoader = Thread.currentThread().contextClassLoader,
): Boolean {
    if (exists()) {
        return false
    }
    val stream = classLoader.getResourceAsStream(resourcePath)
        ?: throw IOException("Missing classpath resource '${resourcePath}'.")
    parent?.createDirectories()
    stream.use { input ->
        Files.copy(input, this)
    }
    return true
}
