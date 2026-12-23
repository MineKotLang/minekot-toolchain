package org.minekot.adventure.json

import net.kyori.adventure.text.Component
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MineKotAdventureJsonTest {
    @Test
    fun `adventure json helpers round trip and capture failures`() {
        val component = Component.text("MineKot")
        val json = component.toAdventureJson()

        assertEquals(component, parseAdventureJson(json))
        assertEquals(component, parseAdventureJsonResult(json).getOrThrow())
        assertEquals(json, component.toAdventureJsonResult().getOrThrow())
        assertTrue(parseAdventureJsonResult("{").isFailure)
    }
}
