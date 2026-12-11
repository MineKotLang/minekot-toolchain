package org.minekot.kotlin.common

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class MineKotCommonTest {
    enum class Mode {
        ENABLED,
        DISABLED,
    }

    @Test
    fun `blank string validation fails`() {
        val result = runCatchingOf<IllegalArgumentException, String> {
            "".requireNonBlank("name")
        }

        assertTrue(result.isFailure)
    }

    @Test
    fun `nullable conversion creates successful result`() {
        assertEquals("minekot", "minekot".toResult("missing").getOrThrow())
    }

    @Test
    fun `typed catching captures only declared recoverable failures`() {
        val result = runCatchingTyped(IOException::class) {
            throw IOException("recoverable")
        }

        assertTrue(result.exceptionOrNull() is IOException)
        assertThrows(IllegalStateException::class.java) {
            runCatchingTyped(IOException::class) {
                throw IllegalStateException("undeclared")
            }
        }
    }

    @Test
    fun `typed catching preserves cancellation and fatal failures`() {
        assertThrows(CancellationException::class.java) {
            runCatchingTyped(Exception::class) {
                throw CancellationException("cancelled")
            }
        }
        assertThrows(LinkageError::class.java) {
            runCatchingTyped(Throwable::class) {
                throw LinkageError("fatal")
            }
        }
    }

    @Test
    fun `typed catching requires a recoverable exception type before execution`() {
        var executed = false

        assertThrows(IllegalArgumentException::class.java) {
            runCatchingTyped {
                executed = true
            }
        }
        assertFalse(executed)
    }

    @Test
    fun `trimmed blank validation returns trimmed text`() {
        assertEquals("minekot", " minekot ".requireTrimmedNonBlank("name"))
    }

    @Test
    fun `result context wraps failure`() {
        val result = Result.failure<String>(IllegalArgumentException("bad")).withContext("context")

        assertEquals("context", result.exceptionOrNull()?.message)
        assertTrue(result.exceptionOrNull() is MineKotFailure)
    }

    @Test
    fun `minekot id validates value`() {
        assertEquals("minekot.core", MineKotId("minekot.core").value)
    }

    @Test
    fun `minekot key parses namespace and path`() {
        val key = MineKotKey.of("minekot", "items/example")

        assertEquals("minekot:items/example", key.value)
        assertEquals("minekot", key.namespace)
        assertEquals("items/example", key.path)
    }

    @Test
    fun `minekot key parse helpers reject invalid input`() {
        assertNull(MineKotKey.parseOrNull("Bad Key"))
        assertTrue(MineKotKey.parseResult("Bad Key").isFailure)
    }

    @Test
    fun `result collection returns values`() {
        val result = listOf(Result.success("mine"), Result.success("kot")).collectResults()

        assertEquals(listOf("mine", "kot"), result.getOrThrow())
    }

    @Test
    fun `uuid and enum parsing helpers return clean results`() {
        val uuid = "550e8400-e29b-41d4-a716-446655440000"
        assertEquals(uuid, uuid.toUuidResult().getOrThrow().toString())
        assertNull("not-a-uuid".toUuidOrNull())
        assertEquals(Mode.ENABLED, "enabled".toEnumResult<Mode>().getOrThrow())
        assertTrue("invalid".toEnumResult<Mode>().isFailure)
    }
}
