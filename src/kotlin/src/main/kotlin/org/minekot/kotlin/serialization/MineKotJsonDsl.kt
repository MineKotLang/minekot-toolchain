package org.minekot.kotlin.serialization

import kotlinx.serialization.json.*
import kotlinx.serialization.serializer

/**
 * DSL marker for MineKot JSON builders, preventing scope leakage across nested objects and arrays.
 */
@DslMarker
@Target(AnnotationTarget.CLASS, AnnotationTarget.TYPE, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
annotation class JsonDsl

/**
 * Builds a [JsonObject] using the MineKot [JsonDsl].
 *
 * @param json JSON codec used when encoding `@Serializable` values.
 * @param block Builder block.
 * @return Constructed [JsonObject].
 */
inline fun buildJson(
    json: Json = MineKotJson,
    block: JsonObjectBuilder.() -> Unit,
): JsonObject =
    JsonObjectBuilder(json).apply(block).build()

/**
 * Builds a [JsonArray] using the MineKot [JsonDsl].
 *
 * @param json JSON codec used when encoding `@Serializable` values.
 * @param block Builder block.
 * @return Constructed [JsonArray].
 */
inline fun buildJsonArray(
    json: Json = MineKotJson,
    block: JsonArrayBuilder.() -> Unit,
): JsonArray =
    JsonArrayBuilder(json).apply(block).build()

/**
 * Base class for reusable, structured JSON documents modeled after Kommon's `AbstractCommand`.
 *
 * @property json JSON codec used when encoding `@Serializable` values.
 */
abstract class AbstractJsonDocument(val json: Json = MineKotJson) {
    /**
     * Populates this document's root JSON object.
     *
     * @param builder Root [JsonObjectBuilder].
     */
    abstract fun build(builder: JsonObjectBuilder)

    /**
     * Builds and returns the [JsonObject] representation of this document.
     *
     * @return Constructed [JsonObject].
     */
    fun toJsonObject(): JsonObject =
        buildJson(json) {
            build(this)
        }

    /**
     * Serializes this document to a JSON string using [json].
     *
     * @return JSON string.
     */
    fun toJsonString(): String =
        json.encodeToString(JsonObject.serializer(), toJsonObject())
}

/**
 * Declarative builder for [JsonObject] supporting indexer assignments (`key["name"] = ...`, `str["name"] = "..."`)
 * and nested object/array blocks (`obj("name") { ... }`, `array("name") { ... }`).
 *
 * @property json JSON codec used when encoding `@Serializable` values.
 */
@JsonDsl
class JsonObjectBuilder(val json: Json = MineKotJson) {
    @PublishedApi
    internal val entries = linkedMapOf<String, JsonElement>()

    /**
     * General-purpose key indexer supporting primitives, nulls, collections, arrays, [JsonElement],
     * and `@Serializable` objects.
     */
    val key: AnySlot = AnySlot()

    /**
     * Alias for [key] when emphasizing untyped/nullable assignments.
     */
    val any: AnySlot
        get() = key

    /**
     * String-typed key indexer (`str["name"] = "value"`).
     */
    val str: TypedSlot<String?> = TypedSlot { value ->
        value?.let(::JsonPrimitive) ?: JsonNull
    }

    /**
     * Number-typed key indexer (`num["count"] = 42`).
     */
    val num: TypedSlot<Number?> = TypedSlot { value ->
        value?.let(::JsonPrimitive) ?: JsonNull
    }

    /**
     * Boolean-typed key indexer (`bool["enabled"] = true`).
     */
    val bool: TypedSlot<Boolean?> = TypedSlot { value ->
        value?.let(::JsonPrimitive) ?: JsonNull
    }

    /**
     * Assigns a [JsonElement] directly to [name].
     */
    operator fun set(name: String, element: JsonElement?) {
        entries[name] = element ?: JsonNull
    }

    /**
     * Adds a nested JSON object under [name].
     */
    inline fun obj(name: String, block: JsonObjectBuilder.() -> Unit) {
        this[name] = JsonObjectBuilder(json).apply(block).build()
    }

    /**
     * Adds a nested JSON array under [name].
     */
    inline fun array(name: String, block: JsonArrayBuilder.() -> Unit) {
        this[name] = JsonArrayBuilder(json).apply(block).build()
    }

    /**
     * Builds a nested [JsonObject] for assignment (`key["nested"] = obj { ... }`).
     */
    inline fun obj(block: JsonObjectBuilder.() -> Unit): JsonObject =
        JsonObjectBuilder(json).apply(block).build()

    /**
     * Builds a nested [JsonArray] for assignment (`key["items"] = array { ... }`).
     */
    inline fun array(block: JsonArrayBuilder.() -> Unit): JsonArray =
        JsonArrayBuilder(json).apply(block).build()

    /**
     * Builds the resulting [JsonObject].
     */
    fun build(): JsonObject =
        JsonObject(entries.toMap())

    /**
     * Converts an arbitrary supported or `@Serializable` [value] into a [JsonElement].
     */
    inline fun <reified Value> encodeValue(value: Value): JsonElement =
        when (value) {
            null -> JsonNull
            is JsonElement -> value
            is String -> JsonPrimitive(value)
            is Number -> JsonPrimitive(value)
            is Boolean -> JsonPrimitive(value)
            is Enum<*> -> JsonPrimitive(value.name)
            is Array<*> -> JsonArray(value.map { item -> toUntypedJsonElement(item, json) })
            is Iterable<*> -> JsonArray(value.map { item -> toUntypedJsonElement(item, json) })
            is Map<*, *> -> JsonObject(
                value.entries.associate { [mapKey, mapValue] ->
                    mapKey.toString() to toUntypedJsonElement(mapValue, json)
                },
            )

            else -> json.encodeToJsonElement(serializer<Value>(), value)
        }

    /**
     * Typed indexer slot for [JsonObjectBuilder].
     */
    inner class TypedSlot<Value>(private val converter: (Value) -> JsonElement) {
        /** Assigns [value] under [name]. */
        operator fun set(name: String, value: Value) {
            entries[name] = converter(value)
        }
    }

    /**
     * Untyped/reified indexer slot for [JsonObjectBuilder].
     */
    inner class AnySlot {
        /** Assigns [value] (primitive, null, collection, [JsonElement], or `@Serializable`) under [name]. */
        inline operator fun <reified Value> set(name: String, value: Value) {
            this@JsonObjectBuilder[name] = encodeValue(value)
        }
    }
}

/**
 * Declarative builder for [JsonArray] supporting unary `+` elements, `add(value)`, and nested `obj`/`array` blocks.
 *
 * @property json JSON codec used when encoding `@Serializable` values.
 */
@JsonDsl
class JsonArrayBuilder(val json: Json = MineKotJson) {
    @PublishedApi
    internal val elements = mutableListOf<JsonElement>()

    /** Appends a [JsonElement] (or [JsonNull] when null). */
    operator fun JsonElement?.unaryPlus() {
        elements.add(this ?: JsonNull)
    }

    /** Appends a [String] (or [JsonNull] when null). */
    operator fun String?.unaryPlus() {
        elements.add(this?.let(::JsonPrimitive) ?: JsonNull)
    }

    /** Appends a [Boolean] (or [JsonNull] when null). */
    operator fun Boolean?.unaryPlus() {
        elements.add(this?.let(::JsonPrimitive) ?: JsonNull)
    }

    /** Appends a supported value or `@Serializable` object to this array. */
    inline fun <reified Value> add(value: Value) {
        elements.add(
            when (value) {
                null -> JsonNull
                is JsonElement -> value
                is String -> JsonPrimitive(value)
                is Number -> JsonPrimitive(value)
                is Boolean -> JsonPrimitive(value)
                is Enum<*> -> JsonPrimitive(value.name)
                else -> json.encodeToJsonElement(serializer<Value>(), value)
            },
        )
    }

    /** Appends a nested JSON object to this array. */
    inline fun obj(block: JsonObjectBuilder.() -> Unit) {
        elements.add(JsonObjectBuilder(json).apply(block).build())
    }

    /** Appends a nested JSON array to this array. */
    inline fun array(block: JsonArrayBuilder.() -> Unit) {
        elements.add(JsonArrayBuilder(json).apply(block).build())
    }

    /** Builds the resulting [JsonArray]. */
    fun build(): JsonArray =
        JsonArray(elements.toList())
}

@PublishedApi
internal fun toUntypedJsonElement(value: Any?, json: Json): JsonElement =
    when (value) {
        null -> JsonNull
        is JsonElement -> value
        is String -> JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        is Boolean -> JsonPrimitive(value)
        is Enum<*> -> JsonPrimitive(value.name)
        is Array<*> -> JsonArray(value.map { item -> toUntypedJsonElement(item, json) })
        is Iterable<*> -> JsonArray(value.map { item -> toUntypedJsonElement(item, json) })
        is Map<*, *> -> JsonObject(
            value.entries.associate { [mapKey, mapValue] ->
                mapKey.toString() to toUntypedJsonElement(mapValue, json)
            },
        )

        else -> throw IllegalArgumentException(
            "Unsupported nested untyped JSON value of type ${value::class.qualifiedName}; " +
                    "assign it directly via key[...] or add(...) with a concrete type.",
        )
    }
