package org.minekot.adventure.common

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.minekot.kotlin.common.runCatchingOf

/**
 * Shared plain text serializer for Adventure components.
 */
val PlainTextSerializer: PlainTextComponentSerializer = PlainTextComponentSerializer.plainText()

/**
 * Serializes a component to plain text.
 *
 * @return Plain text representation.
 */
fun Component.toPlainText(): String =
    PlainTextSerializer.serialize(this)

/**
 * Serializes a component to plain text and captures runtime failures in [Result].
 *
 * @return Plain text result.
 */
fun Component.toPlainTextResult(): Result<String> =
    runCatchingOf<RuntimeException, String> {
        toPlainText()
    }
