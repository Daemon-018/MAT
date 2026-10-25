package com.monarch.mat.core.model.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GgufReaderTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun `reads architecture, name and file type from a v3 header`() {
        val file = writeGguf(
            "model.gguf",
            "general.architecture" to "llama",
            "general.name" to "TinyLlama 1.1B",
            "llama.context_length" to 2048,
            "general.file_type" to 15,
        )

        val info = GgufReader.read(file)

        assertEquals(3, info?.version)
        assertEquals("llama", info?.architecture)
        assertEquals("TinyLlama 1.1B", info?.modelName)
        assertEquals("Q4_K_M", info?.quantization)
    }

    @Test
    fun `skips array metadata without losing later keys`() {
        val file = writeGguf(
            "array.gguf",
            "tokenizer.ggml.tokens" to listOf("<unk>", "<s>", "</s>"),
            "general.architecture" to "qwen2",
        )

        val info = GgufReader.read(file)

        assertEquals("qwen2", info?.architecture)
        assertNull(info?.fileType)
    }

    @Test
    fun `unknown file type has no quantization label`() {
        val file = writeGguf("unknown.gguf", "general.file_type" to 999)

        val info = GgufReader.read(file)

        assertEquals(999, info?.fileType)
        assertNull(info?.quantization)
    }

    @Test
    fun `rejects files that are not gguf`() {
        val file = File(temp.root, "not-a-model.bin").apply { writeBytes(ByteArray(64) { 7 }) }

        assertNull(GgufReader.read(file))
    }

    @Test
    fun `rejects truncated headers instead of throwing`() {
        val full = ggufBytes("general.architecture" to "llama")
        val file = File(temp.root, "truncated.gguf").apply { writeBytes(full.copyOf(12)) }

        assertNull(GgufReader.read(file))
    }

    @Test
    fun `rejects missing files`() {
        assertNull(GgufReader.read(File(temp.root, "does-not-exist.gguf")))
    }

    @Test
    fun `v1 headers report counts without metadata`() {
        val file = File(temp.root, "v1.gguf").apply { writeBytes(ggufBytes("general.name" to "old", version = 1)) }

        val info = GgufReader.read(file)

        assertEquals(1, info?.version)
        assertNull(info?.modelName)
    }

    private fun writeGguf(name: String, vararg entries: Pair<String, Any>): File {
        val file = File(temp.root, name)
        file.writeBytes(ggufBytes(*entries))
        return file
    }

    private fun ggufBytes(vararg entries: Pair<String, Any>, version: Int = 3): ByteArray {
        val out = ByteArrayOutputStream()
        val scratch = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)

        fun writeInt(value: Int) {
            scratch.clear()
            scratch.putInt(value)
            out.write(scratch.array(), 0, 4)
        }

        fun writeLong(value: Long) {
            scratch.clear()
            scratch.putLong(value)
            out.write(scratch.array(), 0, 8)
        }

        fun writeString(value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            writeLong(bytes.size.toLong())
            out.write(bytes)
        }

        writeInt(0x46554747) // "GGUF"
        writeInt(version)
        writeLong(0) // tensor count
        writeLong(entries.size.toLong())

        for ((key, value) in entries) {
            writeString(key)
            when (value) {
                is String -> {
                    writeInt(8) // string
                    writeString(value)
                }
                is Int -> {
                    writeInt(4) // uint32
                    writeInt(value)
                }
                is List<*> -> {
                    writeInt(9) // array
                    writeInt(8) // of strings
                    writeLong(value.size.toLong())
                    value.forEach { writeString(it as String) }
                }
                else -> error("unsupported test value: $value")
            }
        }

        return out.toByteArray()
    }
}
