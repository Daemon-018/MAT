package com.monarch.mat.terminal

import android.content.Context
import java.io.File

/**
 * Extracts and validates MAT's bundled `assets/bin/*.sh` helper scripts,
 * inspired by AntiGem's `assets/bin/` pattern.
 */
object ScriptAssets {

    private val BUNDLED_SCRIPTS = listOf(
        "git_clone.sh",
        "backup_chats.sh",
        "restore_chats.sh"
    )

    private val SAFE_FOLDER_REGEX = Regex("^[A-Za-z0-9._-]+$")

    fun extractAll(context: Context): File {
        val binDir = File(context.filesDir, "bin").apply { mkdirs() }
        BUNDLED_SCRIPTS.forEach { name ->
            val target = File(binDir, name)
            context.assets.open("bin/$name").use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            target.setExecutable(true, false)
        }
        return binDir
    }

    fun isValidHttpsRepoUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://")) return false
        if (trimmed.any { it.isWhitespace() || it in setOf(';', '&', '|', '`', '$', '\'', '"') }) {
            return false
        }
        return trimmed.length > "https://x.y/z".length
    }

    fun deriveSafeFolderName(repoUrl: String, requested: String = ""): String {
        val candidate = requested.trim().ifBlank {
            repoUrl.trim().trimEnd('/').substringAfterLast('/').removeSuffix(".git")
        }
        if (candidate == "." || candidate == ".." || !SAFE_FOLDER_REGEX.matches(candidate)) {
            return ""
        }
        return candidate
    }

    /**
     * Builds a validated shell command invoking `git_clone.sh`.
     * Returns null when the URL or folder name fails validation.
     */
    fun buildGitCloneCommand(binDir: File, repoUrl: String, folderName: String = ""): String? {
        val cleanUrl = repoUrl.trim()
        if (!isValidHttpsRepoUrl(cleanUrl)) return null
        val safeFolder = deriveSafeFolderName(cleanUrl, folderName)
        if (safeFolder.isEmpty()) return null
        val scriptPath = File(binDir, "git_clone.sh").absolutePath
        return "sh '$scriptPath' '$cleanUrl' '$safeFolder'"
    }

    fun buildBackupChatsCommand(binDir: File, chatsDir: File, backupDir: File): String {
        val scriptPath = File(binDir, "backup_chats.sh").absolutePath
        return "sh '$scriptPath' '${chatsDir.absolutePath}' '${backupDir.absolutePath}'"
    }

    fun buildRestoreLatestChatsCommand(binDir: File, chatsDir: File, backupDir: File): String {
        val scriptPath = File(binDir, "restore_chats.sh").absolutePath
        return "LATEST=\$(ls -t '${backupDir.absolutePath}'/mat_chats_*.tar.gz 2>/dev/null | head -n 1); " +
            "if [ -n \"\$LATEST\" ]; then sh '$scriptPath' \"\$LATEST\" '${chatsDir.absolutePath}'; " +
            "else echo 'No chat backup found.'; fi"
    }
}
