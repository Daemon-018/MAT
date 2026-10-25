package com.monarch.mat.feature.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelFormattingTest {

    @Test
    fun `bytes below 1k stay whole`() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("999 B", formatBytes(999))
    }

    @Test
    fun `sizes scale to one decimal`() {
        assertEquals("1.0 KB", formatBytes(1024))
        assertEquals("1.5 KB", formatBytes(1536))
        assertEquals("1.0 MB", formatBytes(1024L * 1024L))
        assertEquals("4.3 GB", formatBytes(4_600_000_000L))
        assertEquals("1.0 TB", formatBytes(1024L * 1024L * 1024L * 1024L))
    }

    @Test
    fun `unknown modification date renders empty`() {
        assertEquals("", formatModified(0))
        assertEquals("", formatModified(-1))
    }

    @Test
    fun `known modification date renders a date`() {
        // 2026-10-25T00:00:00Z — assert only that a date string comes back,
        // since DateFormat follows the default locale.
        val text = formatModified(1_792_886_400_000L)
        assertTrue(text.isNotBlank())
        assertTrue(text.contains("2026"))
    }
}