package org.minekot.lang

import de.comahe.i18n4k.Locale
import de.comahe.i18n4k.strings.LocalizedString
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import org.minekot.adventure.minimessage.MiniMessageCodec

/**
 * Deserializes this [LocalizedString] for [locale] using [MiniMessage] and optional [resolvers].
 */
fun LocalizedString.toComponent(
    locale: Locale? = null,
    vararg resolvers: TagResolver,
): Component = MiniMessageCodec.deserialize(this(locale), *resolvers)

/**
 * Deserializes this [LocalizedString] for [audience]'s [Audience.localeOrDefault] using [MiniMessage].
 */
fun LocalizedString.toComponent(
    audience: Audience,
    vararg resolvers: TagResolver,
): Component = MiniMessageCodec.deserialize(this(audience.localeOrDefault()), *resolvers)

/**
 * Sends this [LocalizedString] rendered via [MiniMessage] for the receiver's [Audience.localeOrDefault].
 */
fun Audience.sendLocalized(
    message: LocalizedString,
    vararg resolvers: TagResolver,
) {
    sendMessage(message.toComponent(this, *resolvers))
}
