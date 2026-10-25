package com.monarch.mat.core.model.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class LocalModelScannerTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun `finds gguf files recursively and ignores other files`() {
        writeModel("a-model.gguf")
        writeModel("nested/b-model.GGUF")
        File(temp.root, "nested/notes.txt").writeText("not a model")
        File(temp.root, "nested/weights.bin").writeBytes(ByteArray(16))

        val models = LocalModelScanner.scan(listOf(temp.root))

        assertEquals(listOf("a-model", "b-model"), models.map { it.displayName })
        assertTrue(models.all { it.sizeBytes > 0 })
    }

    @Test
    fun `reads metadata for sorting and display`() {
        writeModel("z-file.gguf", "general.name" to "Alpha Model")
        writeModel("b-file.gguf", "general.name" to "Zulu Model")

        val models = LocalModelScanner.scan(listOf(temp.root))

        assertEquals(listOf("Alpha Model", "Zulu Model"), models.map { it.displayName })
        assertEquals("llama", models.first().architecture)
        assertEquals("Q4_K_M", models.first().quantization)
    }

    @Test
    fun `keeps unreadable gguf files but reports no metadata`() {
        File(temp.root, "broken.gguf").writeBytes(ByteArray(8) { 1 })

        val models = LocalModelScanner.scan(listOf(temp.root))

        assertEquals(1, models.size)
        assertNull(models.single().info)
        assertEquals("broken", models.single().displayName)
    }

    @Test
    fun `ignores hidden directories and files`() {
        writeModel(".cache/hidden.gguf")
        writeModel(".hidden.gguf")
        writeModel("visible.gguf")

        val models = LocalModelScanner.scan(listOf(temp.root))

        assertEquals(listOf("visible"), models.map { it.displayName })
    }

    @Test
    fun `respects the depth limit`() {
        writeModel("d1/d2/d3/d4/deep.gguf")

        val shallow = LocalModelScanner.scan(listOf(temp.root), maxDepth = 2)
        val deep = LocalModelScanner.scan(listOf(temp.root), maxDepth = 8)

        assertTrue(shallow.isEmpty())
        assertEquals(1, deep.size)
    }

    @Test
    fun `respects the model cap`() {
        repeat(5) { writeModel("model-$it.gguf") }

        val models = LocalModelScanner.scan(listOf(temp.root), maxModels = 3)

        assertEquals(3, models.size)
    }

    @Test
    fun `missing roots yield an empty list`() {
        assertTrue(LocalModelScanner.scan(listOf(File(temp.root, "absent"))).isEmpty())
    }

    private fun writeModel(relativePath: String, vararg metadata: Pair<String, Any>): File {
        val file = File(temp.root, relativePath)
        file.parentFile?.mkdirs()
        val entries = if (metadata.isEmpty()) {
            arrayOf("general.architecture" to "llama", "general.file_type" to 15)
        } else {
            arrayOf(*metadata, "general.architecture" to "llama", "general.file_type" to 15)
        }
        file.writeBytes(ggufBytes(*entries))
        return file
    }

    private fun ggufBytes(vararg entries: Pair<String, Any>): ByteArray {
        val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        header.putInt(0x46554747)
        header.putInt(3)
        header.putLong(0)
        header.putLong(entries.size.toLong())

        val body = ArrayList<Byte>(header.capacity())
        body.addAll(header.array().toList())

        fun appendInt(value: Int) {
            body.addAll(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array().toList())
        }

        fun appendLong(value: Long) {
            body.addAll(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(value).array().toList())
        }

        fun appendString(value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            appendLong(bytes.size.toLong())
            body.addAll(bytes.toList())
        }

        for ((key, value) in entries) {
            appendString(key)
            when (value) {
                is String -> {
                    appendInt(8)
                    appendString(value)
                }
                is Int -> {
                    appendInt(4)
                    appendInt(value)
                }
                else -> error("unsupported test value: $value")
            }
        }

        return body.toByteArray()
    }
}
