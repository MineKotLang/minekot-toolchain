package org.minekot.toolchain

import org.gradle.api.GradleException
import org.minekot.toolchain.i18n.ToolchainResourceMessages
import java.io.File

internal fun ClassLoader.readMineKotResourceText(resourcePath: String): String =
    runCatching {
        getResource(resourcePath)?.readText()
            ?: throw GradleException(ToolchainResourceMessages.resource_missing(resourcePath))
    }.getOrElse { failure ->
        throw failure.asGradleException(ToolchainResourceMessages.resource_readFailed(resourcePath))
    }

internal fun File.writeMineKotText(text: String) {
    ensureMineKotParentDirectory()
    runCatching {
        writeText(text)
    }.getOrElse { failure ->
        throw failure.asGradleException(ToolchainResourceMessages.resource_writeFailed(path))
    }
}

internal fun File.ensureMineKotParentDirectory() {
    val parent = parentFile ?: return
    if (!parent.isDirectory && !parent.mkdirs()) {
        throw GradleException(ToolchainResourceMessages.resource_createDirFailed(parent.path))
    }
}

internal fun Throwable.asGradleException(message: String): GradleException =
    this as? GradleException ?: GradleException(message, this)
