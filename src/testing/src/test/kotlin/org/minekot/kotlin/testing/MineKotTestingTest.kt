package org.minekot.kotlin.testing

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.nio.file.Path
import kotlin.io.path.exists

class MineKotTestingTest {
    @Test
    fun `result assertions return values and causes`() {
        assertEquals("minekot", Result.success("minekot").assertSuccess())
        assertTrue(Result.failure<String>(IllegalStateException("boom")).assertFailure() is IllegalStateException)
    }

    @Test
    fun `test project helper cleans up directory`() {
        var created: Path? = null
        useTestProject { directory ->
            created = directory
            directory.assertExists().assertDirectory()
        }

        assertFalse(created!!.exists())
    }

    @Test
    fun `gradle project helper creates build and settings files`() {
        val project = createGradleProject(buildFile = "plugins {}")

        project.resolve("settings.gradle.kts").assertExists()
        project.resolve("build.gradle.kts").assertExists()
    }
}
