package org.minekot.kotlin.serialization

import kotlinx.serialization.json.*

/**
 * Creates a sorted [JsonObject] from string key-value pairs.
 *
 * @return JSON object.
 */
fun Map<String, String>.toJsonObject(): JsonObject =
    buildJsonObject {
        toSortedMap().forEach { [name, value] ->
            put(name, value)
        }
    }

/**
 * Returns a string primitive field, or null when missing or not a primitive.
 *
 * @param name Field name.
 * @return String field value, or null.
 */
fun JsonObject.stringOrNull(name: String): String? =
    (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
        ?: (this[name] as? JsonPrimitive)?.contentOrNull

/**
 * Returns an int primitive field, or null when missing or non-numeric.
 *
 * @param name Field name.
 * @return Int field value, or null.
 */
fun JsonObject.intOrNull(name: String): Int? =
    this[name]?.jsonPrimitive?.intOrNull

/**
 * Returns a boolean primitive field, or null when missing or non-boolean.
 *
 * @param name Field name.
 * @return Boolean field value, or null.
 */
fun JsonObject.booleanOrNull(name: String): Boolean? =
    this[name]?.jsonPrimitive?.booleanOrNull
