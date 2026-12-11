package org.minekot.adventure.common

import net.kyori.adventure.text.Component
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MineKotAdventureTest {
    @Test
    fun `plain text and layout helpers format components`() {
        val component = listOf("Mine", "Kot").toLineComponent()

        assertEquals("Mine\nKot", component.toPlainText())
        assertEquals("Mine\nKot", component.toPlainTextResult().getOrThrow())
        assertEquals("Hello!", ("Hello".toComponent() + "!").toPlainText())
        assertEquals("Hello World", ("Hello ".toComponent() + "World".toComponent()).toPlainText())
        assertEquals("Mine Kot", listOf(Component.text("Mine"), Component.text("Kot")).joinWords().toPlainText())
        assertEquals("Key: Value", keyValueComponent("Key", Component.text("Value")).toPlainText())
        assertEquals("- One\n- Two", listOf("One", "Two").toBulletComponent().toPlainText())
    }
}
