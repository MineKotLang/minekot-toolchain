package org.minekot.adventure.ansi

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MineKotAnsiTest {
    @Test
    fun `ansi serializer and strip helper round trip`() {
        val component = Component.text("MineKot", NamedTextColor.GREEN)
        val ansi = component.toAnsi()

        assertTrue(ansi.contains("MineKot"))
        assertEquals("MineKot", ansi.stripAnsi())
        assertEquals(ansi, component.toAnsiResult().getOrThrow())
    }
}
