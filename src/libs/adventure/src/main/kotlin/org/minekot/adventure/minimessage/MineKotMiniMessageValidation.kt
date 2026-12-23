package org.minekot.adventure.minimessage

/**
 * Escapes MiniMessage tags in this text.
 *
 * @return Escaped text.
 */
fun String.escapeMiniMessage(): String =
    MiniMessageCodec.escapeTags(this)

/**
 * Requires that this text does not contain legacy color markers (`§` or `&`).
 *
 * @return This string when valid.
 */
fun String.requireNoLegacyColors(): String {
    require(!legacyColorPattern.containsMatchIn(this)) {
        "MiniMessage text must not contain legacy color codes."
    }
    return this
}

/**
 * Requires that all MiniMessage tags in this text are in [allowedTags].
 *
 * @param allowedTags Allowed tag names.
 * @return This string when valid.
 */
fun String.requireAllowedMiniMessageTags(allowedTags: Set<String>): String {
    tagPattern.findAll(this).forEach { match ->
        val tag = match.groupValues[1].substringBefore(":")
        require(tag in allowedTags) {
            "MiniMessage tag '${tag}' is not allowed."
        }
    }
    return this
}

private val legacyColorPattern = Regex("(?i)(§[0-9a-fk-or]|&[0-9a-fk-or])")
private val tagPattern = Regex("</?([a-zA-Z][a-zA-Z0-9_-]*(?::[^>]*)?)>")
