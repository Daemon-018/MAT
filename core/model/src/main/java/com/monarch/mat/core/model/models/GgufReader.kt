package com.monarch.mat.core.model.models

import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal GGUF header reader.
 *
 * Reads at most [DEFAULT_SCAN_BYTES] from the start of the file and parses the
 * metadata key/value block for `general.architecture`, `general.name` and
 * `general.file_type`. Malformed or truncated files yield `null` instead of
 * throwing, so directory discovery never fails because of one bad download.
 */
object GgufReader {

    /** "GGUF" as a little-endian u32. */
    private const val MAGIC = 0x46554747

    const val DEFAULT_SCAN_BYTES: Int = 1 shl 20 // 1 MiB

    private const val KEY_ARCHITECTURE = "general.architecture"
    private const val KEY_NAME = "general.name"
    private const val KEY_FILE_TYPE = "general.file_type"

    // GGUF metadata value types.
    private const val TYPE_UINT8 = 0
    private const val TYPE_INT8 = 1
    private const val TYPE_UINT16 = 2
    private const val TYPE_INT16 = 3
    private const val TYPE_UINT32 = 4
    private const val TYPE_INT32 = 5
    private const val TYPE_FLOAT32 = 6
    private const val TYPE_BOOL = 7
    private const val TYPE_STRING = 8
    private const val TYPE_ARRAY = 9
    private const val TYPE_UINT64 = 10
    private const val TYPE_INT64 = 11
    private const val TYPE_FLOAT64 = 12

    /** Refuse absurd counts early instead of looping on a corrupt header. */
    private const val MAX_ELEMENTS = 1_000_000L

    /**
     * Parse the header of [file].
     *
     * @return header facts, or `null` when the file is missing, shorter than a
     *   minimum header, not a GGUF file, or unreadable.
     */
    fun read(file: File, maxBytes: Int = DEFAULT_SCAN_BYTES): GgufInfo? {
        if (!file.isFile || file.length() < 24L) return null

        return try {
            val wanted = maxOf(24, minOf(file.length(), maxBytes.toLong())).toInt()
            val buffer = ByteBuffer.wrap(readHead(file, wanted)).order(ByteOrder.LITTLE_ENDIAN)

            if (buffer.int != MAGIC) return null

            val version = buffer.int
            // Version 1 encoded both counters as u32; 2 and 3 use u64.
            val tensorCount: Long
            val metadataCount: Long
            if (version == 1) {
                tensorCount = buffer.int.toLong() and 0xFFFFFFFFL
                metadataCount = buffer.int.toLong() and 0xFFFFFFFFL
            } else {
                tensorCount = buffer.long
                metadataCount = buffer.long
            }

            if (version !in 1..3) return GgufInfo(version, tensorCount, metadataCount)
            // A v1 header carries no usable metadata block for our purposes.
            if (version == 1) return GgufInfo(version, tensorCount, metadataCount)

            var architecture: String? = null
            var name: String? = null
            var fileType: Int? = null

            var index = 0L
            while (index < metadataCount && buffer.remaining() > 0) {
                val key = readString(buffer) ?: break
                val type = buffer.int
                when (type) {
                    TYPE_STRING -> {
                        val value = readString(buffer) ?: break
                        when (key) {
                            KEY_ARCHITECTURE -> architecture = value
                            KEY_NAME -> name = value
                        }
                    }
                    TYPE_UINT32 -> {
                        val value = buffer.int.toLong() and 0xFFFFFFFFL
                        if (key == KEY_FILE_TYPE) fileType = value.toInt()
                    }
                    else -> if (!skipValue(buffer, type)) break
                }
                index++
            }

            GgufInfo(
                version = version,
                tensorCount = tensorCount,
                metadataCount = metadataCount,
                architecture = architecture,
                modelName = name,
                fileType = fileType,
            )
        } catch (_: IOException) {
            null
        } catch (_: RuntimeException) {
            // BufferUnderflowException and friends: treat as a truncated header.
            null
        }
    }

    private fun readHead(file: File, bytes: Int): ByteArray {
        val out = ByteArray(bytes)
        var read = 0
        FileInputStream(file).use { input ->
            while (read < bytes) {
                val n = input.read(out, read, bytes - read)
                if (n <= 0) break
                read += n
            }
        }
        return if (read == bytes) out else out.copyOf(read)
    }

    /** Length-prefixed UTF-8 string (u64 length for GGUF v2+). */
    private fun readString(buffer: ByteBuffer): String? {
        val length = buffer.long
        if (length < 0 || length > buffer.remaining().toLong()) return null
        val bytes = ByteArray(length.toInt())
        buffer.get(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    /** Consume one metadata value of [type]; `false` means "cannot continue". */
    private fun skipValue(buffer: ByteBuffer, type: Int): Boolean = when (type) {
        TYPE_UINT8, TYPE_INT8, TYPE_BOOL -> {
            buffer.get()
            true
        }
        TYPE_UINT16, TYPE_INT16 -> {
            buffer.short
            true
        }
        TYPE_UINT32, TYPE_INT32, TYPE_FLOAT32 -> {
            buffer.int
            true
        }
        TYPE_UINT64, TYPE_INT64, TYPE_FLOAT64 -> {
            buffer.long
            true
        }
        TYPE_STRING -> readString(buffer) != null
        TYPE_ARRAY -> {
            val elementType = buffer.int
            val count = buffer.long
            if (count < 0 || count > MAX_ELEMENTS) {
                false
            } else {
                var i = 0L
                var ok = true
                while (i < count && ok) {
                    ok = skipValue(buffer, elementType)
                    i++
                }
                ok
            }
        }
        else -> false
    }
}
