package org.minekot.adventure.ansi

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.ansi.ANSIComponentSerializer
import org.minekot.kotlin.common.runCatchingOf

/**
 * Shared ANSI serializer for console output.
 */
val AnsiSerializer: ANSIComponentSerializer = ANSIComponentSerializer.ansi()

/**
 * Serializes a component to ANSI text.
 *
 * @return ANSI string.
 */
fun Component.toAnsi(): String =
    AnsiSerializer.serialize(this)

/**
 * Serializes a component to ANSI text and captures runtime failures in [Result].
 *
 * @return ANSI result.
 */
fun Component.toAnsiResult(): Result<String> =
    runCatchingOf<RuntimeException, String> {
        toAnsi()
    }

/**
 * Removes common ANSI escape sequences from this string.
 *
 * @return Plain string.
 */
fun String.stripAnsi(): String =
    replace(ansiPattern, "")

private val ansiPattern = Regex("\\u001B\\[[;\\d]*m")
