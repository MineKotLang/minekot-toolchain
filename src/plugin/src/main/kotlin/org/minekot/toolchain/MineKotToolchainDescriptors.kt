package org.minekot.toolchain

/**
 * Describes a bundled file that can be written to a consumer project.
 *
 * @property resourcePath Classpath resource path.
 * @property outputPath Consumer project path.
 */
internal data class MineKotResourceDescriptor(
    val resourcePath: String,
    val outputPath: String,
)

/**
 * Describes a codestyle file produced by the toolchain.
 *
 * @property resourcePath Classpath resource path.
 * @property outputPath Consumer project path.
 */
internal data class MineKotCodestyleDescriptor(
    val resourcePath: String,
    val outputPath: String,
)

/**
 * Describes a MineKot published library module.
 *
 * @property path Gradle project path.
 * @property artifactId Published artifact id.
 */
internal data class MineKotLibraryModuleDescriptor(
    val path: String,
    val artifactId: String,
)

internal val mineKotCodestyleDescriptors: List<MineKotCodestyleDescriptor> = listOf(
    MineKotCodestyleDescriptor("codestyle/detekt.yml", "config/detekt/minekot.yml"),
    MineKotCodestyleDescriptor("codestyle/minekot-inspections.yml", "config/minekot-inspections.yml"),
    MineKotCodestyleDescriptor("codestyle/intellij-code-style.xml", ".idea/codeStyles/MineKot.xml"),
)

internal val mineKotLibraryModuleDescriptors: List<MineKotLibraryModuleDescriptor> = listOf(
    MineKotLibraryModuleDescriptor(":plugin:minekot-toolchain-gradle-plugin", "minekot-toolchain-gradle-plugin"),
    MineKotLibraryModuleDescriptor(":libraries:minekot-kotlin", "minekot-kotlin"),
    MineKotLibraryModuleDescriptor(":libraries:minekot-testing", "minekot-testing"),
    MineKotLibraryModuleDescriptor(":libraries:minekot-adventure", "minekot-adventure"),
    MineKotLibraryModuleDescriptor(":libraries:minekot-codegen", "minekot-codegen"),
    MineKotLibraryModuleDescriptor(":libraries:minekot-lang", "minekot-lang"),
)
