package com.monarch.mat.editor

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CheckpointInfo(
    val id: String,
    val label: String,
    val fileCount: Int,
    val directory: File
)

/**
 * Lightweight project checkpoint/undo manager inspired by AntiGem's project checkpoints.
 * Snapshots text/source files in `terminal-home` before edits or agent runs so users
 * can restore cleanly with one tap.
 */
class CheckpointManager(
    private val workspaceDir: File,
    private val checkpointRoot: File = File(workspaceDir.parentFile, ".mat_checkpoints")
) {
    private val stampFmt = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
    private val maxFileBytes = 512_000L

    fun createCheckpoint(label: String = "manual"): CheckpointInfo {
        checkpointRoot.mkdirs()
        val safeLabel = label.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "snap" }
        val id = "${stampFmt.format(Date())}_$safeLabel"
        val targetDir = File(checkpointRoot, id).apply { mkdirs() }

        var count = 0
        workspaceDir.walkTopDown()
            .filter { it.isFile && it.length() <= maxFileBytes && !it.path.contains(".mat_checkpoints") }
            .forEach { file ->
                val rel = file.relativeTo(workspaceDir)
                val dst = File(targetDir, rel.path)
                dst.parentFile?.mkdirs()
                file.copyTo(dst, overwrite = true)
                count++
            }
        return CheckpointInfo(id = id, label = safeLabel, fileCount = count, directory = targetDir)
    }

    fun listCheckpoints(): List<CheckpointInfo> {
        if (!checkpointRoot.exists()) return emptyList()
        return checkpointRoot.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedByDescending { it.name }
            ?.map { dir ->
                val files = dir.walkTopDown().count { it.isFile }
                val label = dir.name.substringAfter("_", missingDelimiterValue = dir.name)
                CheckpointInfo(id = dir.name, label = label, fileCount = files, directory = dir)
            }
            ?: emptyList()
    }

    fun restoreCheckpoint(info: CheckpointInfo): Int {
        if (!info.directory.exists()) return 0
        var restored = 0
        info.directory.walkTopDown()
            .filter { it.isFile }
            .forEach { src ->
                val rel = src.relativeTo(info.directory)
                val dst = File(workspaceDir, rel.path)
                dst.parentFile?.mkdirs()
                src.copyTo(dst, overwrite = true)
                restored++
            }
        return restored
    }
}
