package com.monarch.mat.editor

import java.io.File

data class WorkspaceFileBuffer(
    val path: String,
    val name: String,
    val content: String,
    val isDirty: Boolean = false
)

/**
 * Lightweight multi-file workspace editor manager for budget Android phones.
 */
class WorkspaceEditor(val rootDir: File) {

    init {
        rootDir.mkdirs()
        val notes = File(rootDir, "audit_notes.md")
        if (!notes.exists()) {
            notes.writeText("# Monarch AI Audit Notes\n- Scope: ${rootDir.absolutePath}\n")
        }
    }

    fun listFiles(): List<File> =
        rootDir.walkTopDown()
            .filter { it.isFile && it.length() < 512_000 }
            .sortedBy { it.name.lowercase() }
            .toList()

    fun open(file: File): WorkspaceFileBuffer = WorkspaceFileBuffer(
        path = file.absolutePath,
        name = file.name,
        content = if (file.exists()) file.readText() else "",
        isDirty = false
    )

    fun createFile(fileName: String, initialContent: String = ""): WorkspaceFileBuffer {
        val safeName = fileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(rootDir, safeName.ifBlank { "note.md" })
        if (!file.exists()) file.writeText(initialContent)
        return open(file)
    }

    fun save(buffer: WorkspaceFileBuffer): WorkspaceFileBuffer {
        val file = File(buffer.path)
        file.parentFile?.mkdirs()
        file.writeText(buffer.content)
        return buffer.copy(isDirty = false)
    }
}
