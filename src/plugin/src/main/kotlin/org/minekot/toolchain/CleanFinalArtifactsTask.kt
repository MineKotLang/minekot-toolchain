package org.minekot.toolchain

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/** Backs up `final/` into `final_bak/` when non-empty, then deletes `final/`. */
@DisableCachingByDefault(because = "Backs up and cleans output directories in place.")
abstract class CleanFinalArtifactsTask : DefaultTask() {
    @get:Internal
    abstract val finalDirectory: DirectoryProperty

    @get:Internal
    abstract val backupDirectory: DirectoryProperty

    @TaskAction
    fun clean() {
        val finalDir = finalDirectory.get().asFile
        val backupDir = backupDirectory.get().asFile
        if (finalDir.listFiles()?.isEmpty() == false) {
            backupDir.deleteRecursively()
            finalDir.copyRecursively(target = backupDir, overwrite = true)
        }
        finalDir.deleteRecursively()
    }
}
