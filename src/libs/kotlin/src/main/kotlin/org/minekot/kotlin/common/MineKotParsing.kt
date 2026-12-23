package org.minekot.kotlin.common

import java.util.*

/**
 * Parses this string as a [UUID] or returns null.
 *
 * @return Parsed UUID, or null when invalid.
 */
fun String.toUuidOrNull(): UUID? =
    toUuidResult().getOrNull()

/**
 * Parses this string as a [UUID].
 *
 * @return Parsed UUID result.
 */
fun String.toUuidResult(): Result<UUID> =
    runCatchingOf<IllegalArgumentException, UUID> {
        UUID.fromString(this)
    }.withContext("Invalid UUID '${this}'.")

/**
 * Parses this string as an enum constant, ignoring case.
 *
 * @return Matching enum value, or null.
 */
inline fun <reified Value : Enum<Value>> String.toEnumOrNull(): Value? =
    enumValues<Value>().firstOrNull { value ->
        value.name.equals(this, ignoreCase = true)
    }

/**
 * Parses this string as an enum constant, ignoring case.
 *
 * @return Matching enum result.
 */
inline fun <reified Value : Enum<Value>> String.toEnumResult(): Result<Value> =
    toEnumOrNull<Value>().toResult("Unknown ${Value::class.simpleName} value '${this}'.")
