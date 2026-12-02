package com.example

import com.example.data.TaskItem
import com.example.data.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskModelTest {

    @Test
    fun `task priority safely parses case-insensitive values and defaults to MEDIUM`() {
        assertEquals(TaskPriority.HIGH, TaskPriority.fromRaw("high"))
        assertEquals(TaskPriority.LOW, TaskPriority.fromRaw(" LOW "))
        assertEquals(TaskPriority.MEDIUM, TaskPriority.fromRaw("unknown"))
        assertEquals(TaskPriority.MEDIUM, TaskPriority.fromRaw(null))
    }

    @Test
    fun `task item defaults provide valid initial values`() {
        val task = TaskItem()
        assertEquals("", task.id)
        assertEquals("", task.title)
        assertEquals("MEDIUM", task.priority)
        assertEquals(TaskPriority.MEDIUM, task.priorityEnum)
        assertEquals("General", task.category)
        assertFalse(task.completed)
    }

    @Test
    fun `sanitizeCreateFields normalizes fields, enforces bounds, and omits DocumentId`() {
        val longTitle = "A".repeat(200)
        val longDesc = "B".repeat(1200)
        val payload = TaskItem.sanitizeCreateFields(
            title = "  $longTitle  ",
            description = "  $longDesc  ",
            priority = "high",
            category = "   ",
            dueDate = " 2026-12-10 ",
            completed = false
        )

        assertFalse(payload.containsKey("id"))
        assertEquals(TaskItem.MAX_TITLE_LENGTH, (payload["title"] as String).length)
        assertEquals(TaskItem.MAX_DESCRIPTION_LENGTH, (payload["description"] as String).length)
        assertEquals("HIGH", payload["priority"])
        assertEquals("General", payload["category"])
        assertEquals("2026-12-10", payload["dueDate"])
        assertEquals(false, payload["completed"])
    }

    @Test
    fun `sanitizeCreateFields and sanitizeUpdateFields reject blank title`() {
        assertThrows(IllegalArgumentException::class.java) {
            TaskItem.sanitizeCreateFields(title = "   ")
        }
        assertThrows(IllegalArgumentException::class.java) {
            TaskItem.sanitizeUpdateFields(
                title = "",
                description = "Desc",
                priority = "LOW",
                category = "Work",
                dueDate = "2026-12-10"
            )
        }
    }

    @Test
    fun `sanitizeUpdateFields includes only mutable task fields`() {
        val payload = TaskItem.sanitizeUpdateFields(
            title = "Updated Task",
            description = "Details",
            priority = "low",
            category = "Engineering",
            dueDate = "2026-12-15"
        )

        assertEquals(setOf("title", "description", "priority", "category", "dueDate"), payload.keys)
        assertEquals("Updated Task", payload["title"])
        assertEquals("LOW", payload["priority"])
        assertTrue((payload["category"] as String).isNotEmpty())
    }
}
