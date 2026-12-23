package org.minekot.kotlin.io

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.minekot.kotlin.common.runCatchingOf
import java.nio.file.Files
import kotlin.io.path.*

class MineKotIoTest {
    @Test
    fun `missing text helper preserves existing file`() {
        val path = Files.createTempDirectory("minekot-io").resolve("sample.txt")

        assertTrue(path.writeTextIfMissing("first"))
        assertFalse(path.writeTextIfMissing("second"))
        assertEquals("first", path.readText())
    }

    @Test
    fun `walk helper returns files in deterministic order`() {
        val directory = Files.createTempDirectory("minekot-io")
        directory.resolve("b.txt").writeText("b")
        directory.resolve("a.txt").writeText("a")

        assertEquals(
            listOf(directory.resolve("a.txt"), directory.resolve("b.txt")),
            directory.walkFiles(),
        )
    }

    @Test
    fun `atomic text helper writes and creates parent`() {
        val path = Files.createTempDirectory("minekot-io").resolve("nested/sample.txt")

        path.writeTextAtomic("MineKot")

        assertEquals("MineKot", path.readText())
    }

    @Test
    fun `directory copy preserves existing files`() {
        val root = Files.createTempDirectory("minekot-io")
        val source = root.resolve("source").createDirectories()
        val target = root.resolve("target").createDirectories()
        source.resolve("a.txt").writeText("source")
        target.resolve("a.txt").writeText("target")
        source.resolve("b.txt").writeText("new")

        val copied = source.copyDirectoryMissingOnly(target)

        assertEquals(listOf(target.resolve("b.txt")), copied)
        assertEquals("target", target.resolve("a.txt").readText())
        assertEquals("new", target.resolve("b.txt").readText())
    }

    @Test
    fun `safe resolve rejects traversal`() {
        val root = Files.createTempDirectory("minekot-io")

        assertEquals(
            root.toAbsolutePath().normalize().resolve("nested/file.txt"),
            root.resolveSafe("nested/file.txt"),
        )
        assertTrue(runCatchingOf<IllegalArgumentException, Any> { root.resolveSafe("../outside.txt") }.isFailure)
    }

    @Test
    fun `recursive delete removes nested tree`() {
        val root = Files.createTempDirectory("minekot-io")
        root.resolve("nested").createDirectories()
        root.resolve("nested/file.txt").writeText("MineKot")

        assertTrue(root.isDirectory())
        assertTrue(root.deleteRecursivelyResult().getOrThrow() >= 2)
        assertFalse(root.exists())
    }

    @Test
    fun `url classloader helper loads path`() {
        val path = Files.createTempDirectory("minekot-io").resolve("sample.txt")
        path.writeText("MineKot")

        listOf(path).toUrlClassLoaderResult().getOrThrow().use { loader ->
            assertEquals(1, loader.urLs.size)
        }
    }
}
