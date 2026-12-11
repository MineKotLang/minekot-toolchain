package org.minekot.kotlin.common

/**
 * Returns this string after validating that it contains non-whitespace content.
 *
 * @param name Human-readable value name used in the failure message.
 * @return This string when it is not blank.
 */
fun String.requireNonBlank(name: String = "value"): String {
    require(isNotBlank()) {
        "${name} must not be blank."
    }
    return this
}

/**
 * Returns this string trimmed after validating that it contains non-whitespace content.
 *
 * @param name Human-readable value name used in the failure message.
 * @return Trimmed string when it is not blank.
 */
fun String.requireTrimmedNonBlank(name: String = "value"): String =
    trim().requireNonBlank(name)

/**
 * Returns this string after validating it as an identifier-like name.
 *
 * @param name Human-readable value name used in the failure message.
 * @return This string when it is valid.
 */
fun String.requireIdentifier(name: String = "value"): String {
    require(identifierPattern.matches(this)) {
        "${name} must use lowercase letters, digits, dots, underscores, or hyphens."
    }
    return this
}

/**
 * Returns this string after validating it as a namespace.
 *
 * @param name Human-readable value name used in the failure message.
 * @return This string when it is valid.
 */
fun String.requireNamespace(name: String = "namespace"): String {
    require(namespacePattern.matches(this)) {
        "${name} must use lowercase letters, digits, underscores, or hyphens."
    }
    return this
}

/**
 * Returns this string after validating it as a key path.
 *
 * @param name Human-readable value name used in the failure message.
 * @return This string when it is valid.
 */
fun String.requireKeyPath(name: String = "path"): String {
    require(keyPathPattern.matches(this)) {
        "${name} must use lowercase letters, digits, dots, underscores, hyphens, or slashes."
    }
    return this
}

/**
 * Returns this string after validating it as a namespaced key (`namespace:path`).
 *
 * @param name Human-readable value name used in the failure message.
 * @return This string when it is valid.
 */
fun String.requireNamespacedKey(name: String = "key"): String {
    val namespace = substringBefore(":", missingDelimiterValue = "")
    val path = substringAfter(":", missingDelimiterValue = "")
    namespace.requireNamespace("${name} namespace")
    path.requireKeyPath("${name} path")
    return this
}

/**
 * Requires that this collection is not empty.
 *
 * @param name Human-readable value name.
 * @return This collection when non-empty.
 */
fun <Value, CollectionType : Collection<Value>> CollectionType.requireNonEmpty(
    name: String = "collection",
): CollectionType {
    require(isNotEmpty()) {
        "${name} must not be empty."
    }
    return this
}

private val identifierPattern: Regex = Regex("[a-z0-9._-]+")
private val namespacePattern: Regex = Regex("[a-z0-9_-]+")
private val keyPathPattern: Regex = Regex("[a-z0-9._/-]+")
