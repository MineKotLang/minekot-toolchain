package org.minekot.kotlin.serialization

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import org.minekot.kotlin.common.runCatchingOf
import org.minekot.kotlin.common.runCatchingTyped
import org.minekot.kotlin.io.writeTextAtomic
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.readText

/**
 * Shared lenient JSON defaults for MineKot projects.
 */
val MineKotJson: Json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * Strict JSON defaults for config validation.
 */
val StrictMineKotJson: Json = Json {
    prettyPrint = true
    ignoreUnknownKeys = false
    encodeDefaults = true
}

/**
 * Decodes [source] into [Value] and captures serialization failures in [Result].
 *
 * @param source JSON source text.
 * @param json JSON codec.
 * @return Decoded value result.
 */
inline fun <reified Value> decodeJsonResult(
    source: String,
    json: Json = MineKotJson,
): Result<Value> =
    runCatchingTyped(SerializationException::class, IllegalArgumentException::class) {
        json.decodeFromString(serializer<Value>(), source)
    }

/**
 * Encodes [value] to JSON and captures serialization failures in [Result].
 *
 * @param value Value to encode.
 * @param json JSON codec.
 * @return Encoded JSON string result.
 */
inline fun <reified Value> encodeJsonResult(
    value: Value,
    json: Json = MineKotJson,
): Result<String> =
    runCatchingOf<SerializationException, String> {
        json.encodeToString(serializer<Value>(), value)
    }

/**
 * Reads and decodes JSON from this path, capturing IO and serialization failures in [Result].
 *
 * @param serializer Serializer for the value.
 * @param json JSON codec.
 * @return Decoded value result.
 */
fun <Value> Path.readJsonResult(
    serializer: KSerializer<Value>,
    json: Json = MineKotJson,
): Result<Value> =
    runCatchingTyped(
        IOException::class,
        SerializationException::class,
        IllegalArgumentException::class,
    ) {
        json.decodeFromString(serializer, readText())
    }

/**
 * Encodes and atomically writes [value] as JSON to this path, capturing IO and serialization failures in [Result].
 *
 * @param serializer Serializer for the value.
 * @param value Value to write.
 * @param json JSON codec.
 * @return Write result.
 */
fun <Value> Path.writeJsonResult(
    serializer: KSerializer<Value>,
    value: Value,
    json: Json = MineKotJson,
): Result<Unit> =
    runCatchingTyped(IOException::class, SerializationException::class) {
        writeTextAtomic(json.encodeToString(serializer, value))
    }
