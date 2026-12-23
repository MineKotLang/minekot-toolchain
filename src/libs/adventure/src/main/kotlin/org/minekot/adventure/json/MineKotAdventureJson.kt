package org.minekot.adventure.json

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.json.JSONComponentSerializer
import org.minekot.kotlin.common.runCatchingOf

/**
 * Shared JSON serializer for Adventure components.
 */
val AdventureJsonSerializer: JSONComponentSerializer = JSONComponentSerializer.json()

/**
 * Serializes a component to Adventure JSON.
 *
 * @return JSON representation.
 */
fun Component.toAdventureJson(): String =
    AdventureJsonSerializer.serialize(this)

/**
 * Serializes a component to Adventure JSON and captures runtime failures in [Result].
 *
 * @return JSON result.
 */
fun Component.toAdventureJsonResult(): Result<String> =
    runCatchingOf<RuntimeException, String> {
        toAdventureJson()
    }

/**
 * Deserializes Adventure JSON to a component.
 *
 * @param source JSON source.
 * @return Deserialized component.
 */
fun parseAdventureJson(source: String): Component =
    AdventureJsonSerializer.deserialize(source)

/**
 * Deserializes Adventure JSON to a component and captures runtime failures in [Result].
 *
 * @param source JSON source.
 * @return Successful component or captured failure.
 */
fun parseAdventureJsonResult(source: String): Result<Component> =
    runCatchingOf<RuntimeException, Component> {
        parseAdventureJson(source)
    }
