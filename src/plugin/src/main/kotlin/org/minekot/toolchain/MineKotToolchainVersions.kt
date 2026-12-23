package org.minekot.toolchain

import org.minekot.toolchain.i18n.ToolchainResourceMessages
import java.util.*

/**
 * Baseline dependency and toolchain versions generated from `gradle/libs.versions.toml`.
 */
internal object MineKotToolchainVersions {
    private val properties: Properties by lazy {
        Properties().apply {
            val stream = MineKotToolchainVersions::class.java.classLoader
                .getResourceAsStream("minekot-toolchain-versions.properties")
                ?: error(ToolchainResourceMessages.resource_versionsMissing())
            stream.use(::load)
        }
    }

    val toolchainVersion: String get() = properties.getProperty("toolchainVersion")
    val kotlin: String get() = properties.getProperty("kotlin")
    val detekt: String get() = properties.getProperty("detekt")
    val minekotInspections: String get() = properties.getProperty("minekotInspections")
    val kotlinxSerialization: String get() = properties.getProperty("kotlinxSerialization")
    val kotlinxIo: String get() = properties.getProperty("kotlinxIo")
    val kotlinxCoroutines: String get() = properties.getProperty("kotlinxCoroutines")
    val kotlinxAtomicfu: String get() = properties.getProperty("kotlinxAtomicfu")
    val adventure: String get() = properties.getProperty("adventure")
    val i18n4k: String get() = properties.getProperty("i18n4k")
}
