package com.example.data

import android.content.Context
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AutomationRunEntity
import com.example.data.local.AutomationWorkflowEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.JarvisDao
import com.example.data.local.JarvisDatabase
import com.example.data.local.MemoryEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.ResearchReportEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserProfileEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class StorageSyncStatus(
    val tasksReady: Boolean = true,
    val remindersReady: Boolean = true,
    val isPending: Boolean = false
)

class JarvisRepository(
    private val dao: JarvisDao
) {
    constructor(context: Context) : this(
        JarvisDatabase.getInstance(context.applicationContext).jarvisDao()
    )

    companion object {
        const val LOCAL_PROFILE_ID = "local_commander"
    }

    private fun newId(): String = UUID.randomUUID().toString()

    fun observeTasksAndRemindersSyncStatus(userId: String = LOCAL_PROFILE_ID): Flow<StorageSyncStatus> =
        combine(dao.observeTasks(), dao.observeReminders()) { _, _ ->
            StorageSyncStatus(
                tasksReady = true,
                remindersReady = true,
                isPending = false
            )
        }

    fun observeUserProfile(userId: String = LOCAL_PROFILE_ID): Flow<UserProfile?> =
        dao.observeUserProfile(LOCAL_PROFILE_ID).map { it?.toDomain() }

    suspend fun ensureUserProfile(
        displayName: String = "Commander",
        defaultLanguage: String = "bn"
    ): Result<Unit> {
        return try {
            val existing = dao.getUserProfile(LOCAL_PROFILE_ID)
            if (existing == null) {
                val now = System.currentTimeMillis()
                val safeName = displayName.trim().ifBlank { "Commander" }.take(80)
                dao.upsertUserProfile(
                    UserProfileEntity(
                        id = LOCAL_PROFILE_ID,
                        userId = LOCAL_PROFILE_ID,
                        displayName = safeName,
                        language = defaultLanguage.take(10),
                        voiceName = "Kore",
                        autoSpeak = true,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                initializeTaskAndReminderCollections(defaultLanguage)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Initializes local Room `tasks` and `reminders` tables with starter records when empty
     * so the assistant workspace is ready immediately on launch with zero sign-in required.
     */
    suspend fun initializeTaskAndReminderCollections(languageCode: String = "bn"): Result<Boolean> {
        return try {
            val tasksEmpty = dao.countTasks() == 0
            val remindersEmpty = dao.countReminders() == 0
            if (!tasksEmpty && !remindersEmpty) {
                return Result.success(false)
            }

            val now = System.currentTimeMillis()
            val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            var writes = 0

            if (tasksEmpty) {
                val (t1Title, t1Desc, t1Cat) = when (languageCode) {
                    "en" -> Triple(
                        "Review J.A.R.V.I.S Daily Briefing",
                        "Saved locally on your device with instant Room database persistence.",
                        "System"
                    )
                    "ar" -> Triple(
                        "مراجعة الملخص اليومي من جارفيس",
                        "يتم الحفظ محلياً على جهازك فوراً عبر قاعدة بيانات Room.",
                        "System"
                    )
                    else -> Triple(
                        "J.A.R.V.I.S প্রতিদিনের ব্রিফিং দেখুন",
                        "লগইন ছাড়াই আপনার ডিভাইসে Room ডাটাবেসে তাৎক্ষণিকভাবে সংরক্ষিত হচ্ছে।",
                        "সিস্টেম"
                    )
                }
                dao.upsertTask(
                    TaskEntity(
                        id = "starter_task_briefing",
                        title = t1Title,
                        description = t1Desc,
                        priority = TaskPriority.HIGH.name,
                        category = t1Cat,
                        dueDate = todayIso,
                        completed = false,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                writes++
            }

            if (remindersEmpty) {
                val remTitle = when (languageCode) {
                    "en" -> "Evening Task & Project Check-in"
                    "ar" -> "مراجعة المهام والمشاريع المسائية"
                    else -> "সন্ধ্যার কাজ ও প্রজেক্ট চেক-ইন"
                }
                dao.upsertReminder(
                    ReminderEntity(
                        id = "starter_reminder_daily_sync",
                        title = remTitle,
                        timeLabel = "08:00 PM",
                        triggerAtMillis = now + 3_600_000L,
                        recurrence = "DAILY",
                        enabled = true,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                writes++
            }

            if (writes > 0) {
                logActivity(
                    module = "STORAGE",
                    title = "Local tasks & reminders initialized",
                    detail = "On-device Room database ready",
                    status = "SUCCESS"
                )
            }
            Result.success(writes > 0)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(
        language: String? = null,
        voiceName: String? = null,
        autoSpeak: Boolean? = null
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            if (dao.getUserProfile(LOCAL_PROFILE_ID) == null) {
                ensureUserProfile(defaultLanguage = language ?: "bn")
            }
            language?.let { dao.updateUserLanguage(LOCAL_PROFILE_ID, it.take(10), now) }
            voiceName?.let { dao.updateUserVoice(LOCAL_PROFILE_ID, it.take(40), now) }
            autoSpeak?.let { dao.updateUserAutoSpeak(LOCAL_PROFILE_ID, it, now) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Observers ---
    fun observeTasks(uid: String = LOCAL_PROFILE_ID): Flow<List<TaskItem>> =
        dao.observeTasks().map { list -> list.map { it.toDomain() } }

    fun observeTasksByCompletion(
        userId: String = LOCAL_PROFILE_ID,
        completed: Boolean
    ): Flow<List<TaskItem>> =
        dao.observeTasksByCompletion(completed).map { list -> list.map { it.toDomain() } }

    fun observeReminders(uid: String = LOCAL_PROFILE_ID): Flow<List<ReminderItem>> =
        dao.observeReminders().map { list -> list.map { it.toDomain() } }

    fun observeCalendarEvents(uid: String = LOCAL_PROFILE_ID): Flow<List<CalendarEvent>> =
        dao.observeCalendarEvents().map { list -> list.map { it.toDomain() } }

    fun observeNotes(uid: String = LOCAL_PROFILE_ID): Flow<List<NoteItem>> =
        dao.observeNotes().map { list -> list.map { it.toDomain() } }

    fun observeProjects(uid: String = LOCAL_PROFILE_ID): Flow<List<ProjectItem>> =
        dao.observeProjects().map { list -> list.map { it.toDomain() } }

    fun observeResearchReports(uid: String = LOCAL_PROFILE_ID): Flow<List<ResearchReport>> =
        dao.observeResearchReports().map { list -> list.map { it.toDomain() } }

    fun observeAutomations(uid: String = LOCAL_PROFILE_ID): Flow<List<AutomationWorkflow>> =
        dao.observeAutomations().map { list -> list.map { it.toDomain() } }

    fun observeAutomationRuns(uid: String = LOCAL_PROFILE_ID): Flow<List<AutomationRun>> =
        dao.observeAutomationRuns().map { list -> list.map { it.toDomain() } }

    fun observeMemories(uid: String = LOCAL_PROFILE_ID): Flow<List<MemoryItem>> =
        dao.observeMemories().map { list -> list.map { it.toDomain() } }

    fun observeActivities(uid: String = LOCAL_PROFILE_ID): Flow<List<ActivityLog>> =
        dao.observeActivities().map { list -> list.map { it.toDomain() } }

    fun observeChatMessages(uid: String = LOCAL_PROFILE_ID): Flow<List<ChatMessage>> =
        dao.observeChatMessages().map { list -> list.map { it.toDomain() } }

    // --- Tasks ---
    suspend fun getTasks(userId: String = LOCAL_PROFILE_ID): Result<List<TaskItem>> {
        return try {
            Result.success(dao.getTasks().map { it.toDomain() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getTaskById(userId: String = LOCAL_PROFILE_ID, taskId: String): Result<TaskItem?> {
        return try {
            require(taskId.isNotBlank()) { "Task ID cannot be blank" }
            Result.success(dao.getTaskById(taskId)?.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addTask(task: TaskItem): Result<String> =
        addTask(
            title = task.title,
            description = task.description,
            priority = task.priorityEnum.name,
            category = task.category,
            dueDate = task.dueDate,
            completed = task.completed
        )

    suspend fun addTask(
        title: String,
        description: String,
        priority: String,
        category: String,
        dueDate: String,
        completed: Boolean = false
    ): Result<String> {
        return try {
            val fields = TaskItem.sanitizeCreateFields(
                title = title,
                description = description,
                priority = priority,
                category = category,
                dueDate = dueDate,
                completed = completed
            )
            val id = newId()
            val now = System.currentTimeMillis()
            dao.upsertTask(
                TaskEntity(
                    id = id,
                    title = fields["title"] as String,
                    description = fields["description"] as String,
                    priority = fields["priority"] as String,
                    category = fields["category"] as String,
                    dueDate = fields["dueDate"] as String,
                    completed = fields["completed"] as Boolean,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        return try {
            require(taskId.isNotBlank()) { "Task ID cannot be blank" }
            dao.toggleTaskCompleted(taskId, completed, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        taskId: String,
        title: String,
        description: String,
        priority: String,
        category: String,
        dueDate: String
    ): Result<Unit> {
        return try {
            require(taskId.isNotBlank()) { "Task ID cannot be blank" }
            val fields = TaskItem.sanitizeUpdateFields(
                title = title,
                description = description,
                priority = priority,
                category = category,
                dueDate = dueDate
            )
            dao.updateTaskFields(
                taskId = taskId,
                title = fields["title"] as String,
                description = fields["description"] as String,
                priority = fields["priority"] as String,
                category = fields["category"] as String,
                dueDate = fields["dueDate"] as String,
                updatedAtMillis = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        return try {
            require(taskId.isNotBlank()) { "Task ID cannot be blank" }
            dao.deleteTask(taskId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearCompletedTasks(taskIds: List<String>): Result<Unit> {
        val validIds = taskIds.filter { it.isNotBlank() }
        if (validIds.isEmpty()) return Result.success(Unit)
        return try {
            validIds.chunked(400).forEach { chunk ->
                dao.deleteTasksByIds(chunk)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Reminders ---
    suspend fun addReminder(
        title: String,
        timeLabel: String,
        triggerAtMillis: Long,
        recurrence: String
    ): Result<String> {
        return try {
            val id = newId()
            val now = System.currentTimeMillis()
            dao.upsertReminder(
                ReminderEntity(
                    id = id,
                    title = title.trim().take(160),
                    timeLabel = timeLabel.trim().ifBlank { "09:00" }.take(40),
                    triggerAtMillis = triggerAtMillis.coerceAtLeast(0L),
                    recurrence = recurrence.ifBlank { "ONCE" },
                    enabled = true,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleReminder(reminderId: String, enabled: Boolean): Result<Unit> {
        return try {
            require(reminderId.isNotBlank()) { "Reminder ID cannot be blank" }
            dao.toggleReminder(reminderId, enabled, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        return try {
            require(reminderId.isNotBlank()) { "Reminder ID cannot be blank" }
            dao.deleteReminder(reminderId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Calendar Events ---
    suspend fun addCalendarEvent(
        title: String,
        notes: String,
        dateIso: String,
        timeLabel: String,
        category: String
    ): Result<String> {
        return try {
            val id = newId()
            val now = System.currentTimeMillis()
            dao.upsertCalendarEvent(
                CalendarEventEntity(
                    id = id,
                    title = title.trim().take(160),
                    notes = notes.trim().take(1000),
                    dateIso = dateIso.trim().take(16),
                    timeLabel = timeLabel.trim().ifBlank { "10:00" }.take(40),
                    category = category.trim().ifBlank { "Schedule" }.take(50),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCalendarEvent(eventId: String): Result<Unit> {
        return try {
            require(eventId.isNotBlank()) { "Event ID cannot be blank" }
            dao.deleteCalendarEvent(eventId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Notes & Ideas ---
    suspend fun addNote(title: String, content: String, tag: String): Result<String> {
        return try {
            val id = newId()
            val now = System.currentTimeMillis()
            dao.upsertNote(
                NoteEntity(
                    id = id,
                    title = title.trim().take(160),
                    content = content.trim().take(5000),
                    tag = tag.ifBlank { "IDEA" },
                    pinned = false,
                    aiSummary = "",
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateNotePin(noteId: String, pinned: Boolean): Result<Unit> {
        return try {
            require(noteId.isNotBlank()) { "Note ID cannot be blank" }
            dao.updateNotePin(noteId, pinned, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateNoteSummary(noteId: String, summary: String): Result<Unit> {
        return try {
            require(noteId.isNotBlank()) { "Note ID cannot be blank" }
            dao.updateNoteSummary(noteId, summary.trim().take(2000), System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        return try {
            require(noteId.isNotBlank()) { "Note ID cannot be blank" }
            dao.deleteNote(noteId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Projects ---
    suspend fun addProject(
        name: String,
        description: String,
        status: String,
        deadline: String,
        milestones: List<String> = emptyList()
    ): Result<String> {
        return try {
            val id = newId()
            val now = System.currentTimeMillis()
            dao.upsertProject(
                ProjectEntity(
                    id = id,
                    name = name.trim().take(140),
                    description = description.trim().take(1500),
                    status = status.ifBlank { "ACTIVE" },
                    progress = 0L,
                    deadline = deadline.trim().take(32),
                    milestones = milestones.take(20).map { it.take(160) },
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProjectProgress(
        projectId: String,
        progress: Long,
        status: String,
        milestones: List<String>? = null
    ): Result<Unit> {
        return try {
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val now = System.currentTimeMillis()
            val safeProgress = progress.coerceIn(0L, 100L)
            if (milestones != null) {
                dao.updateProjectProgressAndMilestones(
                    projectId = projectId,
                    progress = safeProgress,
                    status = status,
                    milestones = milestones.take(20).map { it.take(160) },
                    updatedAtMillis = now
                )
            } else {
                dao.updateProjectProgress(projectId, safeProgress, status, now)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        return try {
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            dao.deleteProject(projectId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Business Research ---
    suspend fun addResearchReport(
        topic: String,
        summary: String,
        opportunities: List<String>,
        risks: List<String>,
        nextSteps: List<String>
    ): Result<String> {
        return try {
            val id = newId()
            val now = System.currentTimeMillis()
            dao.upsertResearchReport(
                ResearchReportEntity(
                    id = id,
                    topic = topic.trim().take(200),
                    summary = summary.trim().take(4000),
                    opportunities = opportunities.take(15).map { it.take(300) },
                    risks = risks.take(15).map { it.take(300) },
                    nextSteps = nextSteps.take(15).map { it.take(300) },
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteResearchReport(reportId: String): Result<Unit> {
        return try {
            require(reportId.isNotBlank()) { "Report ID cannot be blank" }
            dao.deleteResearchReport(reportId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Automation Workflows & Runs ---
    suspend fun addAutomation(
        name: String,
        description: String,
        triggerType: String,
        actionType: String,
        promptTemplate: String
    ): Result<String> {
        return try {
            val id = newId()
            val now = System.currentTimeMillis()
            dao.upsertAutomation(
                AutomationWorkflowEntity(
                    id = id,
                    name = name.trim().take(140),
                    description = description.trim().take(500),
                    triggerType = triggerType,
                    actionType = actionType,
                    promptTemplate = promptTemplate.trim().take(1000),
                    enabled = true,
                    lastStatus = "IDLE",
                    lastOutput = "",
                    runCount = 0L,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleAutomation(automationId: String, enabled: Boolean): Result<Unit> {
        return try {
            require(automationId.isNotBlank()) { "Automation ID cannot be blank" }
            dao.toggleAutomation(automationId, enabled, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAutomationRunState(
        automationId: String,
        status: String,
        output: String,
        runCount: Long? = null
    ): Result<Unit> {
        return try {
            require(automationId.isNotBlank()) { "Automation ID cannot be blank" }
            val now = System.currentTimeMillis()
            val safeOutput = output.take(3000)
            if (runCount != null) {
                dao.updateAutomationRunStateWithCount(
                    automationId = automationId,
                    status = status,
                    output = safeOutput,
                    runCount = runCount.coerceAtLeast(0L),
                    updatedAtMillis = now
                )
            } else {
                dao.updateAutomationRunState(
                    automationId = automationId,
                    status = status,
                    output = safeOutput,
                    updatedAtMillis = now
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logAutomationRun(
        automationId: String,
        automationName: String,
        triggerType: String,
        actionType: String,
        status: String,
        output: String
    ): Result<String> {
        return try {
            val id = newId()
            dao.upsertAutomationRun(
                AutomationRunEntity(
                    id = id,
                    automationId = automationId.take(128),
                    automationName = automationName.take(140),
                    triggerType = triggerType.take(40),
                    actionType = actionType.take(40),
                    status = status,
                    output = output.take(3000),
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAutomation(automationId: String): Result<Unit> {
        return try {
            require(automationId.isNotBlank()) { "Automation ID cannot be blank" }
            dao.deleteAutomation(automationId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Memories ---
    suspend fun addMemory(content: String, category: String, importance: Long): Result<String> {
        return try {
            val id = newId()
            val now = System.currentTimeMillis()
            dao.upsertMemory(
                MemoryEntity(
                    id = id,
                    content = content.trim().take(1000),
                    category = category.ifBlank { "PREFERENCE" },
                    importance = importance.coerceIn(1L, 5L),
                    active = true,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryActive(memoryId: String, active: Boolean): Result<Unit> {
        return try {
            require(memoryId.isNotBlank()) { "Memory ID cannot be blank" }
            dao.toggleMemoryActive(memoryId, active, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        return try {
            require(memoryId.isNotBlank()) { "Memory ID cannot be blank" }
            dao.deleteMemory(memoryId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Activity Log ---
    suspend fun logActivity(
        module: String,
        title: String,
        detail: String,
        status: String = "INFO"
    ): Result<String> {
        return try {
            val id = newId()
            dao.upsertActivity(
                ActivityLogEntity(
                    id = id,
                    module = module.trim().ifBlank { "SYSTEM" }.take(40),
                    title = title.trim().take(160),
                    detail = detail.trim().take(1000),
                    status = status,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteActivity(activityId: String): Result<Unit> {
        return try {
            require(activityId.isNotBlank()) { "Activity ID cannot be blank" }
            dao.deleteActivity(activityId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Chat Messages ---
    suspend fun addChatMessage(role: String, text: String, language: String): Result<String> {
        return try {
            val id = newId()
            dao.upsertChatMessage(
                ChatMessageEntity(
                    id = id,
                    role = if (role == "assistant") "assistant" else "user",
                    text = text.trim().take(8000),
                    language = language.take(10),
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(messageIds: List<String>): Result<Unit> {
        val validIds = messageIds.filter { it.isNotBlank() }
        if (validIds.isEmpty()) return Result.success(Unit)
        return try {
            validIds.chunked(400).forEach { chunk ->
                dao.deleteChatMessagesByIds(chunk)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
