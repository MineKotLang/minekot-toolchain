package org.minekot.adventure.common

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration

/**
 * Joins components with newline separators.
 *
 * @return Joined component.
 */
fun Iterable<Component>.joinLines(): Component =
    Component.join(JoinConfiguration.separator(Component.newline()), this)

/**
 * Joins components with space separators.
 *
 * @return Joined component.
 */
fun Iterable<Component>.joinWords(): Component =
    Component.join(JoinConfiguration.separator(Component.space()), this)

/**
 * Creates a component from text lines joined by newlines.
 *
 * @return Joined line component.
 */
fun Iterable<String>.toLineComponent(): Component =
    map(Component::text).joinLines()

/**
 * Creates a key-value row component (`key: value`).
 *
 * @param key Row key.
 * @param value Row value.
 * @return Row component.
 */
fun keyValueComponent(key: String, value: Component): Component =
    Component.text("${key}: ").append(value)

/**
 * Creates a plain text [Component] from this string.
 *
 * @return Plain text component.
 */
fun String.toComponent(): Component =
    Component.text(this)

/**
 * Appends [other] to this component.
 *
 * @param other Component to append.
 * @return Combined component.
 */
operator fun Component.plus(other: Component): Component =
    append(other)

/**
 * Appends plain [text] to this component.
 *
 * @param text Plain text to append.
 * @return Combined component.
 */
operator fun Component.plus(text: String): Component =
    append(text.toComponent())

/**
 * Creates a bulleted list component from text lines.
 *
 * @return Bullet list component.
 */
fun Iterable<String>.toBulletComponent(): Component =
    map { line -> Component.text("- ${line}") }.joinLines()
