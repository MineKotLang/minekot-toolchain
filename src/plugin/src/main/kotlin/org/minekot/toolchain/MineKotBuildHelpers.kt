package org.minekot.toolchain

import org.gradle.api.Project
import java.io.File
import java.util.*

/** Throws an [IllegalStateException] indicating that required property [name] is missing. */
fun missingProperty(name: String): Nothing =
    throw IllegalStateException("Property '${name}' is missing. Please define it in gradle.properties.")

/** Returns Gradle property [name] as a string or throws via [missingProperty]. */
fun Project.requiredProperty(name: String): String =
    findProperty(name)?.toString() ?: missingProperty(name)

/** Returns Gradle property [name] as an [Int] or throws via [missingProperty]. */
fun Project.requiredIntProperty(name: String): Int =
    requiredProperty(name).toIntOrNull()
        ?: throw IllegalStateException("Property '${name}' must be an integer.")

/** Loads key-value pairs from [file] into extra properties, preferring process environment values. */
fun Project.loadEnv(file: File = rootProject.file(".env")) {
    if (!file.exists()) return
    Properties().apply {
        file.inputStream().use(::load)
    }.forEach { (key, value) ->
        val cleanValue = value.toString().trim().removeSurrounding("\"").removeSurrounding("'")
        val strKey = key.toString()
        val dottedKey = strKey.lowercase().replace('_', '.')
        val finalValue = System.getenv(strKey) ?: cleanValue
        extensions.extraProperties.set(strKey, finalValue)
        extensions.extraProperties.set(dottedKey, finalValue)
    }
}
