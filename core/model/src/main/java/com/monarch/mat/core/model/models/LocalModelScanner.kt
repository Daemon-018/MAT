package com.monarch.mat.core.model.models

import java.io.File

/** A GGUF model file found on the device. */
data class LocalModel(
    val path: String,
    val fileName: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val info: GgufInfo?,
) {
    /** Metadata name when present, otherwise the file name without `.gguf`. */
    val displayName: String
        get() = info?.modelName?.takeIf { it.isNotBlank() }
            ?: fileName.removeSuffix(".gguf").removeSuffix(".GGUF")

    val architecture: String?
        get() = info?.architecture

    val quantization: String?
        get() = info?.quantization
}

/**
 * Recursively finds `.gguf` files under a set of root directories.
 *
 * The scanner is intentionally side-effect free: it takes plain [File] roots,
 * so callers decide which storage location to expose (app-specific dir, SAF
 * mount, or a plain folder on desktop/Termux builds).
 */
object LocalModelScanner {

    const val DEFAULT_MAX_DEPTH: Int = 4
    const val DEFAULT_MAX_MODELS: Int = 500
    private const val EXTENSION = "gguf"

    fun scan(
        roots: List<File>,
        maxDepth: Int = DEFAULT_MAX_DEPTH,
        maxModels: Int = DEFAULT_MAX_MODELS,
    ): List<LocalModel> {
        if (maxModels <= 0) return emptyList()

        val found = mutableListOf<LocalModel>()
        val visited = HashSet<String>()
        val queue = ArrayDeque<Pair<File, Int>>()

        for (root in roots) {
            if (root.isDirectory && visited.add(key(root))) queue.addLast(root to 0)
        }

        while (queue.isNotEmpty() && found.size < maxModels) {
            val (dir, depth) = queue.removeFirst()
            val children = dir.listFiles() ?: continue // unreadable directory

            for (child in children) {
                if (found.size >= maxModels) break
                if (child.name.startsWith(".")) continue

                if (child.isDirectory) {
                    if (depth < maxDepth && visited.add(key(child))) {
                        queue.addLast(child to depth + 1)
                    }
                } else if (child.name.endsWith(".$EXTENSION", ignoreCase = true) && child.isFile) {
                    found += toModel(child)
                }
            }
        }

        return found.sortedWith(
            compareBy<LocalModel, String>(String.CASE_INSENSITIVE_ORDER) { it.displayName }
                .thenBy { it.path },
        )
    }

    private fun toModel(file: File): LocalModel = LocalModel(
        path = file.absolutePath,
        fileName = file.name,
        sizeBytes = file.length(),
        lastModified = file.lastModified(),
        info = GgufReader.read(file),
    )

    /** Canonical path when resolvable, to avoid following symlink loops. */
    private fun key(file: File): String = runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
}
