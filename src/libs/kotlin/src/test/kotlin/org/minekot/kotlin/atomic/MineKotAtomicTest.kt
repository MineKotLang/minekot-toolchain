package org.minekot.kotlin.atomic

import kotlinx.atomicfu.atomic
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.minekot.kotlin.common.runCatchingOf

class MineKotAtomicTest {
    @Test
    fun `atomic helper updates value`() {
        val value = atomic("a")

        assertEquals("ab", value.updateAndGet { current -> "${current}b" })
    }

    @Test
    fun `atomic helper returns previous value`() {
        val value = atomic("a")

        assertEquals("a", value.getAndUpdate { current -> "${current}b" })
        assertEquals("ab", value.value)
    }

    @Test
    fun `once gate enters once and can reset`() {
        val gate = OnceGate()

        assertTrue(gate.tryEnter())
        assertFalse(gate.tryEnter())
        assertTrue(gate.isEntered())

        gate.reset()

        assertFalse(gate.isEntered())
        assertTrue(gate.tryEnter())
    }

    @Test
    fun `atomic state holder updates value`() {
        val state = AtomicState(1)

        assertEquals(2, state.update { value -> value + 1 })
        assertEquals(2, state.get())
        state.set(3)
        assertEquals(3, state.get())
    }

    @Test
    fun `close gate closes once and rejects later use`() {
        val gate = CloseGate()

        gate.requireOpen()
        assertTrue(gate.closeOnce())
        assertFalse(gate.closeOnce())
        assertTrue(gate.isClosed())
        assertTrue(runCatchingOf<IllegalStateException, Unit> { gate.requireOpen() }.isFailure)
    }

    @Test
    fun `once value stores first value only`() {
        val value = OnceValue<String>()

        assertTrue(value.setOnce("first"))
        assertFalse(value.setOnce("second"))
        assertEquals("first", value.get())
    }

    @Test
    fun `conditional update returns null when predicate fails`() {
        val value = atomic("a")

        assertEquals("ab", value.updateIf({ current -> current == "a" }) { current -> "${current}b" })
        assertNull(value.updateIf({ current -> current == "a" }) { current -> "${current}b" })
    }
}
