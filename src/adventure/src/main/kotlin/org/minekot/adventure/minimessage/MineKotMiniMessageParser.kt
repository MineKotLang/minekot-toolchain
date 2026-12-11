package org.minekot.adventure.minimessage

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.MiniMessage
import org.minekot.kotlin.common.runCatchingOf

/**
 * Shared MiniMessage codec for user-facing text.
 */
val MiniMessageCodec: MiniMessage = MiniMessage.miniMessage()

/**
 * Parses MiniMessage text to a [Component].
 *
 * @param source MiniMessage source.
 * @return Parsed component.
 */
fun parseMiniMessage(source: String): Component =
    MiniMessageCodec.deserialize(source)

/**
 * Parses MiniMessage text and captures runtime failures in [Result].
 *
 * @param source MiniMessage source.
 * @return Parsed component result.
 */
fun parseMiniMessageResult(source: String): Result<Component> =
    runCatchingOf<RuntimeException, Component> {
        parseMiniMessage(source)
    }

/**
 * Parses this MiniMessage text to a [Component].
 *
 * @return Parsed component.
 */
fun String.parse(): Component =
    parseMiniMessage(this)

/**
 * Parses this MiniMessage text and captures runtime failures in [Result].
 *
 * @return Parsed component result.
 */
fun String.parseResult(): Result<Component> =
    parseMiniMessageResult(this)

/**
 * Parses this MiniMessage text to a [Component].
 *
 * @return Parsed component.
 */
fun String.toMiniMessage(): Component =
    parseMiniMessage(this)

/**
 * Serializes a [Component] to MiniMessage text.
 *
 * @return MiniMessage representation.
 */
fun Component.toMiniMessageString(): String =
    MiniMessageCodec.serialize(this)
