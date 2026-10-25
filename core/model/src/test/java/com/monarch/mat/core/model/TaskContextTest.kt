package com.monarch.mat.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskContextTest {

    @Test
    fun `all five contexts are present`() {
        assertEquals(5, TaskContext.entries.size)
    }

    @Test
    fun `labels are unique and non-blank`() {
        val labels = TaskContext.entries.map { it.label }
        assertEquals(labels.size, labels.toSet().size)
        assertTrue(labels.all { it.isNotBlank() })
    }
}
