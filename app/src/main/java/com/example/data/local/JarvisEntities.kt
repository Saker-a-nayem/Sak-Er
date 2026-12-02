package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.data.ActivityLog
import com.example.data.AutomationRun
import com.example.data.AutomationWorkflow
import com.example.data.CalendarEvent
import com.example.data.ChatMessage
import com.example.data.MemoryItem
import com.example.data.NoteItem
import com.example.data.ProjectItem
import com.example.data.ReminderItem
import com.example.data.ResearchReport
import com.example.data.TaskItem
import com.example.data.UserProfile
import org.json.JSONArray

class JarvisTypeConverters {
    @TypeConverter
    fun fromStringList(list: List<String>?): String {
        val array = JSONArray()
        list.orEmpty().forEach { array.put(it) }
        return array.toString()
    }

    @TypeConverter
    fun toStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    add(array.optString(i))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val displayName: String,
    val language: String,
    val voiceName: String,
    val autoSpeak: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): UserProfile = UserProfile(
        id = id,
        userId = userId,
        displayName = displayName,
        language = language,
        voiceName = voiceName,
        autoSpeak = autoSpeak,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val priority: String,
    val category: String,
    val dueDate: String,
    val completed: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): TaskItem = TaskItem(
        id = id,
        title = title,
        description = description,
        priority = priority,
        category = category,
        dueDate = dueDate,
        completed = completed,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val timeLabel: String,
    val triggerAtMillis: Long,
    val recurrence: String,
    val enabled: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): ReminderItem = ReminderItem(
        id = id,
        title = title,
        timeLabel = timeLabel,
        triggerAtMillis = triggerAtMillis,
        recurrence = recurrence,
        enabled = enabled,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val dateIso: String,
    val timeLabel: String,
    val category: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): CalendarEvent = CalendarEvent(
        id = id,
        title = title,
        notes = notes,
        dateIso = dateIso,
        timeLabel = timeLabel,
        category = category,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val tag: String,
    val pinned: Boolean,
    val aiSummary: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): NoteItem = NoteItem(
        id = id,
        title = title,
        content = content,
        tag = tag,
        pinned = pinned,
        aiSummary = aiSummary,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val status: String,
    val progress: Long,
    val deadline: String,
    val milestones: List<String>,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): ProjectItem = ProjectItem(
        id = id,
        name = name,
        description = description,
        status = status,
        progress = progress,
        deadline = deadline,
        milestones = milestones,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "research_reports")
data class ResearchReportEntity(
    @PrimaryKey val id: String,
    val topic: String,
    val summary: String,
    val opportunities: List<String>,
    val risks: List<String>,
    val nextSteps: List<String>,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): ResearchReport = ResearchReport(
        id = id,
        topic = topic,
        summary = summary,
        opportunities = opportunities,
        risks = risks,
        nextSteps = nextSteps,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "automations")
data class AutomationWorkflowEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val triggerType: String,
    val actionType: String,
    val promptTemplate: String,
    val enabled: Boolean,
    val lastStatus: String,
    val lastOutput: String,
    val runCount: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): AutomationWorkflow = AutomationWorkflow(
        id = id,
        name = name,
        description = description,
        triggerType = triggerType,
        actionType = actionType,
        promptTemplate = promptTemplate,
        enabled = enabled,
        lastStatus = lastStatus,
        lastOutput = lastOutput,
        runCount = runCount,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "automation_runs")
data class AutomationRunEntity(
    @PrimaryKey val id: String,
    val automationId: String,
    val automationName: String,
    val triggerType: String,
    val actionType: String,
    val status: String,
    val output: String,
    val createdAtMillis: Long
) {
    fun toDomain(): AutomationRun = AutomationRun(
        id = id,
        automationId = automationId,
        automationName = automationName,
        triggerType = triggerType,
        actionType = actionType,
        status = status,
        output = output,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val content: String,
    val category: String,
    val importance: Long,
    val active: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): MemoryItem = MemoryItem(
        id = id,
        content = content,
        category = category,
        importance = importance,
        active = active,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "activities")
data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val module: String,
    val title: String,
    val detail: String,
    val status: String,
    val createdAtMillis: Long
) {
    fun toDomain(): ActivityLog = ActivityLog(
        id = id,
        module = module,
        title = title,
        detail = detail,
        status = status,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val text: String,
    val language: String,
    val createdAtMillis: Long
) {
    fun toDomain(): ChatMessage = ChatMessage(
        id = id,
        role = role,
        text = text,
        language = language,
        createdAtMillis = createdAtMillis
    )
}
