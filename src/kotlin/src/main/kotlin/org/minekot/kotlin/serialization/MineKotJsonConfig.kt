package org.minekot.kotlin.serialization

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.minekot.kotlin.common.runCatchingTyped
import org.minekot.kotlin.io.writeTextIfMissing
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText

/**
 * JSON object migration between config versions.
 *
 * @property fromVersion Source version.
 * @property toVersion Target version.
 * @property transform Object transform.
 */
data class JsonMigration(
    val fromVersion: Int,
    val toVersion: Int,
    val transform: (JsonObject) -> JsonObject,
)

/**
 * Reads config or writes and returns [defaultValue] when the file does not exist.
 *
 * @param serializer Serializer for the value.
 * @param defaultValue Default config value.
 * @param json JSON codec.
 * @return Existing or default config value.
 */
fun <Value> Path.readJsonConfig(
    serializer: KSerializer<Value>,
    defaultValue: Value,
    json: Json = MineKotJson,
): Value {
    if (!exists()) {
        writeTextIfMissing(json.encodeToString(serializer, defaultValue))
        return defaultValue
    }
    return json.decodeFromString(serializer, readText())
}

/**
 * Reads config or writes [defaultValue] when missing, capturing IO and serialization failures in [Result].
 *
 * @param serializer Serializer for the value.
 * @param defaultValue Default config value.
 * @param strict Whether unknown keys fail reads.
 * @return Existing or default config result.
 */
fun <Value> Path.readJsonConfigResult(
    serializer: KSerializer<Value>,
    defaultValue: Value,
    strict: Boolean = false,
): Result<Value> =
    readJsonConfigResult(
        serializer = serializer,
        defaultValue = defaultValue,
        json = if (strict) StrictMineKotJson else MineKotJson,
    )

/**
 * Reads config or writes [defaultValue] when missing, capturing IO and serialization failures in [Result].
 *
 * @param serializer Serializer for the value.
 * @param defaultValue Default config value.
 * @param json JSON codec.
 * @return Existing or default config result.
 */
fun <Value> Path.readJsonConfigResult(
    serializer: KSerializer<Value>,
    defaultValue: Value,
    json: Json,
): Result<Value> =
    runCatchingTyped(
        IOException::class,
        SerializationException::class,
        IllegalArgumentException::class,
    ) {
        readJsonConfig(serializer, defaultValue, json)
    }

/**
 * Runs sequential JSON config migrations from [currentVersion] to [targetVersion].
 *
 * @param currentVersion Current object version.
 * @param targetVersion Desired version.
 * @param migrations Available migrations.
 * @return Migrated object result.
 */
fun JsonObject.migrateJsonConfig(
    currentVersion: Int,
    targetVersion: Int,
    migrations: Iterable<JsonMigration>,
): Result<JsonObject> =
    runCatchingTyped(IllegalStateException::class, IllegalArgumentException::class) {
        var version = currentVersion
        var current = this
        val bySource = migrations.associateBy(JsonMigration::fromVersion)
        while (version < targetVersion) {
            val migration = bySource[version] ?: error("Missing migration from version ${version}.")
            check(migration.toVersion > version) {
                "Migration from version ${version} must advance version, got ${migration.toVersion}."
            }
            current = migration.transform(current)
            version = migration.toVersion
        }
        current
    }
