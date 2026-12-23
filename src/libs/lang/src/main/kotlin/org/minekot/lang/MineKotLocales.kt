package org.minekot.lang

import de.comahe.i18n4k.Locale
import de.comahe.i18n4k.forLocaleTag
import de.comahe.i18n4k.i18n4k
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.identity.Identity

/**
 * Parses a BCP-47 or underscore-delimited locale tag (e.g. `en_US` or `en-US`), or returns `null` if blank.
 */
fun parseLocaleOrNull(tag: String): Locale? {
    val normalized = tag.trim().replace('_', '-')
    if (normalized.isEmpty()) {
        return null
    }
    return forLocaleTag(normalized)
}

/**
 * Returns the [Audience]'s [Identity.LOCALE] pointer if present, or [fallback].
 */
fun Audience.localeOrDefault(fallback: Locale = i18n4k.locale): Locale =
    pointers().get(Identity.LOCALE).orElse(fallback)
