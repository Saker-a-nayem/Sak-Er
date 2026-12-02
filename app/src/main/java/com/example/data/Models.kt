package com.example.data

enum class TaskPriority {
    HIGH,
    MEDIUM,
    LOW;

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "Commander",
    val language: String = "bn",
    val voiceName: String = "Kore",
    val autoSpeak: Boolean = true,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class TaskItem(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val category: String = "General",
    val dueDate: String = "",
    val completed: Boolean = false,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val priorityEnum: TaskPriority
        get() = TaskPriority.fromRaw(priority)

    companion object {
        const val MAX_TITLE_LENGTH = 160
        const val MAX_DESCRIPTION_LENGTH = 1000
        const val MAX_CATEGORY_LENGTH = 50
        const val MAX_DUE_DATE_LENGTH = 32

        fun sanitizeCreateFields(
            title: String,
            description: String = "",
            priority: String = TaskPriority.MEDIUM.name,
            category: String = "General",
            dueDate: String = "",
            completed: Boolean = false
        ): Map<String, Any> {
            val safeTitle = title.trim().take(MAX_TITLE_LENGTH)
            require(safeTitle.isNotEmpty()) { "Task title cannot be blank." }
            return mapOf(
                "title" to safeTitle,
                "description" to description.trim().take(MAX_DESCRIPTION_LENGTH),
                "priority" to TaskPriority.fromRaw(priority).name,
                "category" to category.trim().ifBlank { "General" }.take(MAX_CATEGORY_LENGTH),
                "dueDate" to dueDate.trim().take(MAX_DUE_DATE_LENGTH),
                "completed" to completed
            )
        }

        fun sanitizeUpdateFields(
            title: String,
            description: String,
            priority: String,
            category: String,
            dueDate: String
        ): Map<String, Any> {
            val safeTitle = title.trim().take(MAX_TITLE_LENGTH)
            require(safeTitle.isNotEmpty()) { "Task title cannot be blank." }
            return mapOf(
                "title" to safeTitle,
                "description" to description.trim().take(MAX_DESCRIPTION_LENGTH),
                "priority" to TaskPriority.fromRaw(priority).name,
                "category" to category.trim().ifBlank { "General" }.take(MAX_CATEGORY_LENGTH),
                "dueDate" to dueDate.trim().take(MAX_DUE_DATE_LENGTH)
            )
        }
    }
}

data class ReminderItem(
    val id: String = "",
    val title: String = "",
    val timeLabel: String = "",
    val triggerAtMillis: Long = 0L,
    val recurrence: String = "ONCE",
    val enabled: Boolean = true,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class CalendarEvent(
    val id: String = "",
    val title: String = "",
    val notes: String = "",
    val dateIso: String = "",
    val timeLabel: String = "",
    val category: String = "General",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class NoteItem(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val tag: String = "IDEA",
    val pinned: Boolean = false,
    val aiSummary: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class ProjectItem(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val status: String = "ACTIVE",
    val progress: Long = 0L,
    val deadline: String = "",
    val milestones: List<String> = emptyList(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class ResearchReport(
    val id: String = "",
    val topic: String = "",
    val summary: String = "",
    val opportunities: List<String> = emptyList(),
    val risks: List<String> = emptyList(),
    val nextSteps: List<String> = emptyList(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class AutomationWorkflow(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val triggerType: String = "MANUAL",
    val actionType: String = "AI_BRIEFING",
    val promptTemplate: String = "",
    val enabled: Boolean = true,
    val lastStatus: String = "IDLE",
    val lastOutput: String = "",
    val runCount: Long = 0L,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class AutomationRun(
    val id: String = "",
    val automationId: String = "",
    val automationName: String = "",
    val triggerType: String = "MANUAL",
    val actionType: String = "AI_BRIEFING",
    val status: String = "SUCCESS",
    val output: String = "",
    val createdAtMillis: Long = 0L
)

data class MemoryItem(
    val id: String = "",
    val content: String = "",
    val category: String = "PREFERENCE",
    val importance: Long = 3L,
    val active: Boolean = true,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class ActivityLog(
    val id: String = "",
    val module: String = "SYSTEM",
    val title: String = "",
    val detail: String = "",
    val status: String = "INFO",
    val createdAtMillis: Long = 0L
)

data class ChatMessage(
    val id: String = "",
    val role: String = "user",
    val text: String = "",
    val language: String = "bn",
    val createdAtMillis: Long = 0L
)
