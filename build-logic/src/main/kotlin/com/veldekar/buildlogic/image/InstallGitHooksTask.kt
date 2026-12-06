package com.veldekar.buildlogic.image

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import java.io.File
import javax.inject.Inject

abstract class InstallGitHooksTask @Inject constructor(
    private val execOperations: ExecOperations
) : DefaultTask() {

    @get:Internal
    abstract val repoRootDir: DirectoryProperty

    init {
        group = "veldekar"
        description = "Configures git core.hooksPath to .githooks and ensures hooks are executable."
        outputs.upToDateWhen { false }
    }

    @TaskAction
    fun install() {
        val repoRoot = repoRootDir.get().asFile
        val hooksDir = File(repoRoot, ".githooks")
        check(hooksDir.isDirectory) {
            ".githooks directory does not exist at ${hooksDir.absolutePath}"
        }

        hooksDir.listFiles()
            ?.filter { it.isFile && !it.name.startsWith(".") }
            ?.forEach { it.setExecutable(true) }

        execOperations.exec {
            workingDir = repoRoot
            executable = "git"
            args = listOf("config", "core.hooksPath", ".githooks")
        }

        logger.lifecycle("Configured git core.hooksPath=.githooks")
    }
}
