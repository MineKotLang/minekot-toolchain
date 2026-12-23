package org.minekot.lang

import de.comahe.i18n4k.forLocaleTag
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.identity.Identity
import net.kyori.adventure.pointer.Pointers
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.writeText

class MineKotLangTest {
    @Test
    fun `parses locale tags and reads audience locale`() {
        assertNull(parseLocaleOrNull("   "))
        assertEquals(forLocaleTag("en-US"), parseLocaleOrNull("en_US"))

        val germanAudience = object : Audience {
            override fun pointers(): Pointers = Pointers.builder()
                .withStatic(Identity.LOCALE, forLocaleTag("de"))
                .build()
        }
        assertEquals(forLocaleTag("de"), germanAudience.localeOrDefault())
        assertEquals(forLocaleTag("en"), Audience.empty().localeOrDefault(forLocaleTag("en")))
    }

    @Test
    fun `renders localized string via minimessage and audience locale`() {
        val captured = mutableListOf<Component>()
        val audience = object : Audience {
            override fun pointers(): Pointers = Pointers.builder()
                .withStatic(Identity.LOCALE, forLocaleTag("en"))
                .build()

            override fun sendMessage(message: Component) {
                captured.add(message)
            }
        }

        audience.sendLocalized(MineKotLangTestMessages.greeting, Placeholder.unparsed("name", "Alex"))
        assertEquals(1, captured.size)
        assertEquals("Hello, Alex!", PlainTextComponentSerializer.plainText().serialize(captured.single()))
    }

    @Test
    fun `resolves dynamic keys and reloads external overrides`(@TempDir tempDir: Path) {
        assertEquals("Hello, <name>!", MineKotDictionary.resolve(MineKotLangOverrideMessages, "greeting"))
        assertEquals(
            "Item 42",
            MineKotDictionary.resolve(MineKotLangOverrideMessages, "item", parameters = arrayOf(42)),
        )
        assertNull(MineKotDictionary.resolve(MineKotLangOverrideMessages, "missing"))

        val overrideFile = tempDir.resolve("MineKotLangOverrideMessages_en.properties")
        overrideFile.writeText("greeting = Welcome, <name>!\n")

        val handle = MineKotDictionary.registerOverrides(
            MineKotLangOverrideMessages,
            tempDir,
            listOf(forLocaleTag("en")),
        )
        assertEquals("Welcome, <name>!", MineKotLangOverrideMessages.greeting(forLocaleTag("en")))
        assertEquals("Item 7", MineKotLangOverrideMessages.item(7, forLocaleTag("en")))

        overrideFile.writeText("greeting = Hey, <name>!\n")
        handle.reload()
        assertEquals("Hey, <name>!", MineKotLangOverrideMessages.greeting(forLocaleTag("en")))
    }
}
