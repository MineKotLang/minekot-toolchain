package org.minekot.adventure.minimessage

import net.kyori.adventure.text.Component
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.minekot.adventure.common.toPlainText

class MineKotMiniMessageTest {
    @Test
    fun `minimessage helpers parse, serialize, and validate`() {
        val parsed = parseMiniMessage("<green>Hello <name></green>", mapOf("name" to "<red>World"))

        assertEquals("Hello <red>World", parsed.toPlainText())
        assertEquals("wow gray text", "<gray>wow gray text</gray>".parse().toPlainText())
        assertEquals("wow gray text", "<gray>wow gray text</gray>".parseResult().getOrThrow().toPlainText())
        assertEquals("Hi Bob", "<green>Hi <name></green>".parse("name" to "Bob").toPlainText())
        assertEquals(
            "Hi Bob",
            "<green>Hi <name></green>".parse(MiniMessagePlaceholder("name", Component.text("Bob"))).toPlainText(),
        )
        assertTrue("<green>Hi</green>".toMiniMessage().toMiniMessageString().contains("Hi"))
        assertEquals(
            "Hello World",
            parseMiniMessage("<name>", listOf(MiniMessagePlaceholder("name", Component.text("Hello World"))))
                .toPlainText(),
        )
        assertEquals("\\<green>", "<green>".escapeMiniMessage())
        assertEquals(
            "<green>ok</green>",
            "<green>ok</green>".requireNoLegacyColors().requireAllowedMiniMessageTags(setOf("green")),
        )
        assertThrows(IllegalArgumentException::class.java) {
            "§aLegacy".requireNoLegacyColors()
        }
        assertThrows(IllegalArgumentException::class.java) {
            "<red>bad</red>".requireAllowedMiniMessageTags(setOf("green"))
        }
    }
}
