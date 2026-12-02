package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface JarvisDao {

    // --- User Profile ---
    @Query("SELECT * FROM user_profiles WHERE id = :profileId LIMIT 1")
    fun observeUserProfile(profileId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getUserProfile(profileId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)

    @Query("UPDATE user_profiles SET language = :language, updatedAtMillis = :updatedAtMillis WHERE id = :profileId")
    suspend fun updateUserLanguage(profileId: String, language: String, updatedAtMillis: Long)

    @Query("UPDATE user_profiles SET voiceName = :voiceName, updatedAtMillis = :updatedAtMillis WHERE id = :profileId")
    suspend fun updateUserVoice(profileId: String, voiceName: String, updatedAtMillis: Long)

    @Query("UPDATE user_profiles SET autoSpeak = :autoSpeak, updatedAtMillis = :updatedAtMillis WHERE id = :profileId")
    suspend fun updateUserAutoSpeak(profileId: String, autoSpeak: Boolean, updatedAtMillis: Long)

    // --- Tasks ---
    @Query("SELECT * FROM tasks ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE completed = :completed ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeTasksByCompletion(completed: Boolean): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY createdAtMillis DESC LIMIT 100")
    suspend fun getTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): TaskEntity?

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun countTasks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Query("UPDATE tasks SET completed = :completed, updatedAtMillis = :updatedAtMillis WHERE id = :taskId")
    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean, updatedAtMillis: Long)

    @Query(
        "UPDATE tasks SET title = :title, description = :description, priority = :priority, " +
            "category = :category, dueDate = :dueDate, updatedAtMillis = :updatedAtMillis WHERE id = :taskId"
    )
    suspend fun updateTaskFields(
        taskId: String,
        title: String,
        description: String,
        priority: String,
        category: String,
        dueDate: String,
        updatedAtMillis: Long
    )

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: String)

    @Query("DELETE FROM tasks WHERE id IN (:taskIds)")
    suspend fun deleteTasksByIds(taskIds: List<String>)

    // --- Reminders ---
    @Query("SELECT * FROM reminders ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT COUNT(*) FROM reminders")
    suspend fun countReminders(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity)

    @Query("UPDATE reminders SET enabled = :enabled, updatedAtMillis = :updatedAtMillis WHERE id = :reminderId")
    suspend fun toggleReminder(reminderId: String, enabled: Boolean, updatedAtMillis: Long)

    @Query("DELETE FROM reminders WHERE id = :reminderId")
    suspend fun deleteReminder(reminderId: String)

    // --- Calendar Events ---
    @Query("SELECT * FROM calendar_events ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeCalendarEvents(): Flow<List<CalendarEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarEvent(event: CalendarEventEntity)

    @Query("DELETE FROM calendar_events WHERE id = :eventId")
    suspend fun deleteCalendarEvent(eventId: String)

    // --- Notes ---
    @Query("SELECT * FROM notes ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("UPDATE notes SET pinned = :pinned, updatedAtMillis = :updatedAtMillis WHERE id = :noteId")
    suspend fun updateNotePin(noteId: String, pinned: Boolean, updatedAtMillis: Long)

    @Query("UPDATE notes SET aiSummary = :summary, updatedAtMillis = :updatedAtMillis WHERE id = :noteId")
    suspend fun updateNoteSummary(noteId: String, summary: String, updatedAtMillis: Long)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: String)

    // --- Projects ---
    @Query("SELECT * FROM projects ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("UPDATE projects SET progress = :progress, status = :status, updatedAtMillis = :updatedAtMillis WHERE id = :projectId")
    suspend fun updateProjectProgress(projectId: String, progress: Long, status: String, updatedAtMillis: Long)

    @Query(
        "UPDATE projects SET progress = :progress, status = :status, milestones = :milestones, " +
            "updatedAtMillis = :updatedAtMillis WHERE id = :projectId"
    )
    suspend fun updateProjectProgressAndMilestones(
        projectId: String,
        progress: Long,
        status: String,
        milestones: List<String>,
        updatedAtMillis: Long
    )

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProject(projectId: String)

    // --- Research Reports ---
    @Query("SELECT * FROM research_reports ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeResearchReports(): Flow<List<ResearchReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResearchReport(report: ResearchReportEntity)

    @Query("DELETE FROM research_reports WHERE id = :reportId")
    suspend fun deleteResearchReport(reportId: String)

    // --- Automations ---
    @Query("SELECT * FROM automations ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeAutomations(): Flow<List<AutomationWorkflowEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAutomation(workflow: AutomationWorkflowEntity)

    @Query("UPDATE automations SET enabled = :enabled, updatedAtMillis = :updatedAtMillis WHERE id = :automationId")
    suspend fun toggleAutomation(automationId: String, enabled: Boolean, updatedAtMillis: Long)

    @Query(
        "UPDATE automations SET lastStatus = :status, lastOutput = :output, " +
            "updatedAtMillis = :updatedAtMillis WHERE id = :automationId"
    )
    suspend fun updateAutomationRunState(
        automationId: String,
        status: String,
        output: String,
        updatedAtMillis: Long
    )

    @Query(
        "UPDATE automations SET lastStatus = :status, lastOutput = :output, runCount = :runCount, " +
            "updatedAtMillis = :updatedAtMillis WHERE id = :automationId"
    )
    suspend fun updateAutomationRunStateWithCount(
        automationId: String,
        status: String,
        output: String,
        runCount: Long,
        updatedAtMillis: Long
    )

    @Query("DELETE FROM automations WHERE id = :automationId")
    suspend fun deleteAutomation(automationId: String)

    // --- Automation Runs ---
    @Query("SELECT * FROM automation_runs ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeAutomationRuns(): Flow<List<AutomationRunEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAutomationRun(run: AutomationRunEntity)

    // --- Memories ---
    @Query("SELECT * FROM memories ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: MemoryEntity)

    @Query("UPDATE memories SET active = :active, updatedAtMillis = :updatedAtMillis WHERE id = :memoryId")
    suspend fun toggleMemoryActive(memoryId: String, active: Boolean, updatedAtMillis: Long)

    @Query("DELETE FROM memories WHERE id = :memoryId")
    suspend fun deleteMemory(memoryId: String)

    // --- Activities ---
    @Query("SELECT * FROM activities ORDER BY createdAtMillis DESC LIMIT 80")
    fun observeActivities(): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(activity: ActivityLogEntity)

    @Query("DELETE FROM activities WHERE id = :activityId")
    suspend fun deleteActivity(activityId: String)

    // --- Chat Messages ---
    @Query("SELECT * FROM chat_messages ORDER BY createdAtMillis ASC LIMIT 120")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChatMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE id IN (:messageIds)")
    suspend fun deleteChatMessagesByIds(messageIds: List<String>)
}
