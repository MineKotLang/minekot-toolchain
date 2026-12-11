package org.minekot.adventure.minimessage

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver

/**
 * MiniMessage placeholder value.
 *
 * @property name Placeholder name.
 * @property component Placeholder component.
 */
data class MiniMessagePlaceholder(
    val name: String,
    val component: Component,
)

/**
 * Parses MiniMessage text to a [Component] with named unparsed placeholders.
 *
 * @param source MiniMessage source.
 * @param placeholders Placeholder values by name.
 * @return Parsed component.
 */
fun parseMiniMessage(source: String, placeholders: Map<String, String>): Component =
    MiniMessageCodec.deserialize(
        source,
        TagResolver.resolver(
            placeholders.toSortedMap().map { [name, value] ->
                Placeholder.unparsed(name, value)
            },
        ),
    )

/**
 * Parses MiniMessage text with component placeholders.
 *
 * @param source MiniMessage source.
 * @param placeholders Component placeholders.
 * @return Parsed component.
 */
fun parseMiniMessage(
    source: String,
    placeholders: Iterable<MiniMessagePlaceholder>,
): Component =
    MiniMessageCodec.deserialize(
        source,
        TagResolver.resolver(
            placeholders.sortedBy(MiniMessagePlaceholder::name).map { placeholder ->
                Placeholder.component(placeholder.name, placeholder.component)
            },
        ),
    )

/**
 * Parses this MiniMessage text to a [Component] with named unparsed placeholders.
 *
 * @param placeholders Placeholder values by name.
 * @return Parsed component.
 */
fun String.parse(placeholders: Map<String, String>): Component =
    parseMiniMessage(this, placeholders)

/**
 * Parses this MiniMessage text to a [Component] with named unparsed placeholders.
 *
 * @param placeholders Placeholder key-value pairs.
 * @return Parsed component.
 */
fun String.parse(vararg placeholders: Pair<String, String>): Component =
    parseMiniMessage(this, placeholders.toMap())

/**
 * Parses this MiniMessage text with component placeholders.
 *
 * @param placeholders Component placeholders.
 * @return Parsed component.
 */
fun String.parse(placeholders: Iterable<MiniMessagePlaceholder>): Component =
    parseMiniMessage(this, placeholders)

/**
 * Parses this MiniMessage text with component placeholders.
 *
 * @param placeholders Component placeholders.
 * @return Parsed component.
 */
fun String.parse(vararg placeholders: MiniMessagePlaceholder): Component =
    parseMiniMessage(this, placeholders.asIterable())

/**
 * Parses this MiniMessage text with custom [TagResolver] instances.
 *
 * @param resolvers Tag resolvers applied during parsing.
 * @return Parsed component.
 */
fun String.parse(vararg resolvers: TagResolver): Component =
    MiniMessageCodec.deserialize(this, TagResolver.resolver(*resolvers))
