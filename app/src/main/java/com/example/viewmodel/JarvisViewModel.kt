package com.example.viewmodel

import android.speech.SpeechRecognizer
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.JarvisAiService
import com.example.ai.JarvisSystemPrompt
import com.example.core.UiState
import com.example.data.AutomationWorkflow
import com.example.data.JarvisRepository
import com.example.data.MemoryItem
import com.example.data.NoteItem
import com.example.data.PreferencesRepository
import com.example.data.ProjectItem
import com.example.data.ReminderItem
import com.example.data.StorageSyncStatus
import com.example.data.TaskItem
import com.example.data.UserProfile
import com.example.localization.AppLanguage
import com.example.reminders.ReminderScheduler
import com.example.voice.JarvisAudioPlayer
import com.example.voice.JarvisVoiceInputManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "JarvisViewModel"

enum class AssistantPhase {
    IDLE, LISTENING, THINKING, SPEAKING
}

class JarvisViewModel(
    private val repository: JarvisRepository,
    private val aiService: JarvisAiService,
    private val voiceManager: JarvisVoiceInputManager,
    private val audioPlayer: JarvisAudioPlayer,
    private val reminderScheduler: ReminderScheduler,
    private val prefsRepo: PreferencesRepository,
    val currentUserId: String = JarvisRepository.LOCAL_PROFILE_ID,
    private val initialDisplayName: String = "Commander"
) : ViewModel() {

    private fun <T> Flow<List<T>>.asUiStateFlow(): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Stream error", error)
                emit(UiState.Error(error.localizedMessage ?: "Failed to load local data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Profile error", error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val language: StateFlow<AppLanguage> = combine(
        prefsRepo.languageFlow,
        userProfile
    ) { prefLang, profile ->
        profile?.language?.let { AppLanguage.fromCode(it) } ?: prefLang
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.BN)

    val voiceName: StateFlow<String> = combine(
        prefsRepo.voiceNameFlow,
        userProfile
    ) { prefVoice, profile ->
        profile?.voiceName?.takeIf { it.isNotBlank() } ?: prefVoice
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "Kore")

    val autoSpeak: StateFlow<Boolean> = combine(
        prefsRepo.autoSpeakFlow,
        userProfile
    ) { prefAuto, profile ->
        profile?.autoSpeak ?: prefAuto
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val tasksState = repository.observeTasks(currentUserId).asUiStateFlow()
    val remindersState = repository.observeReminders(currentUserId).asUiStateFlow()
    val syncStatus: StateFlow<StorageSyncStatus> =
        repository.observeTasksAndRemindersSyncStatus(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StorageSyncStatus())
    val calendarEventsState = repository.observeCalendarEvents(currentUserId).asUiStateFlow()
    val notesState = repository.observeNotes(currentUserId).asUiStateFlow()
    val projectsState = repository.observeProjects(currentUserId).asUiStateFlow()
    val researchState = repository.observeResearchReports(currentUserId).asUiStateFlow()
    val automationsState = repository.observeAutomations(currentUserId).asUiStateFlow()
    val automationRunsState = repository.observeAutomationRuns(currentUserId).asUiStateFlow()
    val memoriesState = repository.observeMemories(currentUserId).asUiStateFlow()
    val activitiesState = repository.observeActivities(currentUserId).asUiStateFlow()
    val chatMessagesState = repository.observeChatMessages(currentUserId).asUiStateFlow()

    val isListening = voiceManager.isListening
    val partialVoiceText = voiceManager.partialText
    val micAmplitude = voiceManager.rmsAmplitude
    val voiceInputError = voiceManager.errorMessage

    val isSpeaking = audioPlayer.isSpeaking
    val playbackAmplitude = audioPlayer.amplitude

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _lastVoiceReply = MutableStateFlow("")
    val lastVoiceReply: StateFlow<String> = _lastVoiceReply.asStateFlow()

    private val _handsFree = MutableStateFlow(false)
    val handsFree: StateFlow<Boolean> = _handsFree.asStateFlow()

    private val _isSyncingCollections = MutableStateFlow(false)
    val isSyncingCollections: StateFlow<Boolean> = _isSyncingCollections.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _busyModuleAction = MutableStateFlow<String?>(null)
    val busyModuleAction: StateFlow<String?> = _busyModuleAction.asStateFlow()

    val assistantPhase: StateFlow<AssistantPhase> = combine(
        isListening,
        _isThinking,
        isSpeaking
    ) { listening, thinking, speaking ->
        when {
            listening -> AssistantPhase.LISTENING
            thinking -> AssistantPhase.THINKING
            speaking -> AssistantPhase.SPEAKING
            else -> AssistantPhase.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AssistantPhase.IDLE)

    val liveWaveAmplitude: StateFlow<Float> = combine(
        isListening,
        micAmplitude,
        isSpeaking,
        playbackAmplitude,
        _isThinking
    ) { listening, micAmp, speaking, playAmp, thinking ->
        when {
            listening -> micAmp.coerceAtLeast(0.18f)
            speaking -> playAmp.coerceAtLeast(0.22f)
            thinking -> 0.42f
            else -> 0.08f
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0.08f)

    private var ttsJob: Job? = null
    private var handsFreeRestartJob: Job? = null

    private val wakeWords = listOf("জার্ভিস", "জারভিস", "জার্ভিছ", "জারবিস", "jarvis")

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName, "bn")
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearVoiceError() {
        voiceManager.clearError()
    }

    fun initializeAndSyncCollections() {
        if (_isSyncingCollections.value) return
        viewModelScope.launch {
            _isSyncingCollections.value = true
            try {
                val res = repository.initializeTaskAndReminderCollections(language.value.code)
                res.onSuccess { initializedNew ->
                    _statusMessage.value = if (initializedNew) {
                        when (language.value) {
                            AppLanguage.BN -> "টাস্ক ও রিমাইন্ডার লোকাল ডাটাবেসে প্রস্তুত হয়েছে।"
                            AppLanguage.AR -> "تمت تهيئة المهام والتذكيرات في قاعدة البيانات المحلية."
                            AppLanguage.EN -> "Tasks & Reminders initialized in local database."
                        }
                    } else {
                        when (language.value) {
                            AppLanguage.BN -> "লোকাল Room ডাটাবেসে সব তথ্য সংরক্ষিত আছে।"
                            AppLanguage.AR -> "جميع البيانات محفوظة محلياً في قاعدة بيانات Room."
                            AppLanguage.EN -> "All tasks & reminders are saved in local Room storage."
                        }
                    }
                }.onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Local storage check failed"
                }
            } finally {
                _isSyncingCollections.value = false
            }
        }
    }

    // --- Settings ---
    fun setLanguage(newLang: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(newLang)
            repository.updateUserSettings(language = newLang.code)
        }
    }

    fun setVoiceProfile(voice: String) {
        viewModelScope.launch {
            prefsRepo.setVoiceName(voice)
            repository.updateUserSettings(voiceName = voice)
        }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoSpeak(enabled)
            repository.updateUserSettings(autoSpeak = enabled)
        }
    }

    // --- AI Chat & Voice + Gemini 3.8 Flash TTS ---
    fun sendChatPrompt(rawPrompt: String, speakOutput: Boolean = autoSpeak.value) {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank() || _isThinking.value) return

        viewModelScope.launch {
            val lang = language.value
            _isThinking.value = true
            _streamingReply.value = ""
            _statusMessage.value = null

            val userSave = repository.addChatMessage("user", prompt, lang.code)
            if (userSave.isFailure) {
                _statusMessage.value = userSave.exceptionOrNull()?.localizedMessage
            }

            val currentTasks = (tasksState.value as? UiState.Success)?.data.orEmpty()
            val currentReminders = (remindersState.value as? UiState.Success)?.data.orEmpty()
            val currentProjects = (projectsState.value as? UiState.Success)?.data.orEmpty()
            val currentMemories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
            val name = userProfile.value?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName

            val contextualPrompt = JarvisSystemPrompt.buildContextualPrompt(
                userPrompt = prompt,
                language = lang,
                userName = name,
                tasks = currentTasks,
                reminders = currentReminders,
                projects = currentProjects,
                memories = currentMemories
            )

            try {
                val sb = StringBuilder()
                aiService.streamAssistantReply(contextualPrompt).collect { partial ->
                    _streamingReply.value = partial
                    sb.clear()
                    sb.append(partial)
                }
                val finalReply = sb.toString().trim()
                _streamingReply.value = ""
                _lastVoiceReply.value = finalReply
                repository.addChatMessage("assistant", finalReply, lang.code)
                repository.logActivity(
                    module = "AI_CHAT",
                    title = prompt.take(80),
                    detail = finalReply.take(240),
                    status = "SUCCESS"
                )
                if (speakOutput && finalReply.isNotBlank()) {
                    speakTextWithGeminiTts(finalReply)
                } else if (_handsFree.value) {
                    scheduleHandsFreeRestart(500L)
                }
            } catch (e: TimeoutCancellationException) {
                _streamingReply.value = ""
                _statusMessage.value = "AI request timed out. Please try again."
                if (_handsFree.value) scheduleHandsFreeRestart(800L)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat stream failed", e)
                _streamingReply.value = ""
                _statusMessage.value = e.localizedMessage ?: "AI assistant error"
                if (_handsFree.value) scheduleHandsFreeRestart(800L)
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun setHandsFree(enabled: Boolean) {
        handsFreeRestartJob?.cancel()
        _handsFree.value = enabled
        if (enabled) {
            stopSpeaking()
            startHandsFreeListening()
        } else {
            voiceManager.stopListening()
            stopSpeaking()
        }
    }

    private fun startHandsFreeListening() {
        if (!_handsFree.value || _isThinking.value || isSpeaking.value) return
        voiceManager.startListening(
            localeTag = language.value.speechLocaleTag,
            suppressTransientErrors = true,
            onEmptyResult = {
                if (_handsFree.value) scheduleHandsFreeRestart(300L)
            },
            onErrorCode = { error ->
                if (_handsFree.value) {
                    val shouldRetry = error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                    if (shouldRetry) {
                        val backoff = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1500L else 400L
                        scheduleHandsFreeRestart(backoff)
                    } else {
                        _handsFree.value = false
                    }
                }
            }
        ) { transcript ->
            handleHandsFreeTranscript(transcript)
        }
    }

    private fun handleHandsFreeTranscript(transcript: String) {
        if (!_handsFree.value) {
            sendChatPrompt(transcript, speakOutput = true)
            return
        }
        val lower = transcript.lowercase()
        val hit = wakeWords.firstOrNull { lower.contains(it) }
        if (hit == null) {
            scheduleHandsFreeRestart(300L)
            return
        }
        val command = transcript.substring(lower.indexOf(hit) + hit.length)
            .trim(' ', ',', '।', '.', '-', '!', '?')
        if (command.isEmpty()) {
            val ack = when (language.value) {
                AppLanguage.BN -> "জি, বলুন।"
                AppLanguage.AR -> "نعم، أنا أستمع إليك."
                AppLanguage.EN -> "Yes, I am listening."
            }
            _lastVoiceReply.value = ack
            speakTextWithGeminiTts(ack)
        } else {
            sendChatPrompt(command, speakOutput = true)
        }
    }

    private fun scheduleHandsFreeRestart(delayMs: Long) {
        handsFreeRestartJob?.cancel()
        handsFreeRestartJob = viewModelScope.launch {
            delay(delayMs)
            if (_handsFree.value && !_isThinking.value && !isSpeaking.value) {
                startHandsFreeListening()
            }
        }
    }

    fun startVoiceRecognition() {
        handsFreeRestartJob?.cancel()
        _handsFree.value = false
        stopSpeaking()
        voiceManager.startListening(language.value.speechLocaleTag) { transcript ->
            sendChatPrompt(transcript, speakOutput = true)
        }
    }

    fun stopVoiceRecognition() {
        handsFreeRestartJob?.cancel()
        _handsFree.value = false
        voiceManager.stopListening()
    }

    fun speakTextWithGeminiTts(text: String) {
        if (text.isBlank()) return
        ttsJob?.cancel()
        ttsJob = viewModelScope.launch {
            try {
                val payload = aiService.synthesizeSpeech(text, voiceName.value)
                audioPlayer.playAudioBytes(payload.audioBytes, payload.mimeType)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini TTS failed", e)
                _statusMessage.value = "TTS (${JarvisAiService.TTS_MODEL}): ${e.localizedMessage ?: "Synthesis failed"}"
            } finally {
                if (_handsFree.value) {
                    scheduleHandsFreeRestart(500L)
                }
            }
        }
    }

    fun stopSpeaking() {
        ttsJob?.cancel()
        audioPlayer.stop()
    }

    fun clearChatHistory() {
        val msgs = (chatMessagesState.value as? UiState.Success)?.data.orEmpty()
        if (msgs.isEmpty()) return
        viewModelScope.launch {
            repository.clearChatHistory(msgs.map { it.id })
        }
    }

    // --- Tasks ---
    fun addTask(title: String, description: String, priority: String, category: String, dueDate: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val res = repository.addTask(title, description, priority, category, dueDate)
            if (res.isSuccess) {
                repository.logActivity("TASKS", "Task created: ${title.take(60)}", "Priority: $priority", "SUCCESS")
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun toggleTask(task: TaskItem) {
        viewModelScope.launch {
            val next = !task.completed
            val res = repository.toggleTaskCompleted(task.id, next)
            if (res.isSuccess && next) {
                repository.logActivity("TASKS", "Completed: ${task.title.take(60)}", "", "SUCCESS")
            } else if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun updateTask(
        task: TaskItem,
        title: String,
        description: String,
        priority: String,
        category: String,
        dueDate: String
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val res = repository.updateTask(task.id, title, description, priority, category, dueDate)
            if (res.isSuccess) {
                repository.logActivity("TASKS", "Updated: ${title.take(60)}", "Priority: $priority", "SUCCESS")
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val res = repository.deleteTask(taskId)
            if (res.isSuccess) {
                repository.logActivity("TASKS", "Task removed", taskId, "INFO")
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun clearCompletedTasks() {
        val completedIds = (tasksState.value as? UiState.Success)?.data
            ?.filter { it.completed }
            ?.map { it.id }
            .orEmpty()
        if (completedIds.isEmpty()) return
        viewModelScope.launch {
            val res = repository.clearCompletedTasks(completedIds)
            if (res.isSuccess) {
                repository.logActivity("TASKS", "Cleared ${completedIds.size} completed tasks", "", "INFO")
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    // --- Reminders ---
    fun addReminder(title: String, timeLabel: String, delayMinutes: Long, recurrence: String) {
        if (title.isBlank()) return
        val triggerAt = System.currentTimeMillis() + (delayMinutes.coerceAtLeast(1L) * 60_000L)
        viewModelScope.launch {
            val res = repository.addReminder(title, timeLabel, triggerAt, recurrence)
            res.onSuccess { newId ->
                reminderScheduler.scheduleReminder(newId, title, timeLabel, triggerAt)
                repository.logActivity("REMINDERS", "Reminder scheduled: ${title.take(60)}", timeLabel, "SUCCESS")
            }.onFailure {
                _statusMessage.value = it.localizedMessage
            }
        }
    }

    fun toggleReminder(reminder: ReminderItem) {
        viewModelScope.launch {
            val next = !reminder.enabled
            val res = repository.toggleReminder(reminder.id, next)
            if (res.isSuccess) {
                if (next) {
                    reminderScheduler.scheduleReminder(
                        reminder.id,
                        reminder.title,
                        reminder.timeLabel,
                        reminder.triggerAtMillis
                    )
                } else {
                    reminderScheduler.cancelReminder(reminder.id)
                }
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun deleteReminder(reminderId: String) {
        reminderScheduler.cancelReminder(reminderId)
        viewModelScope.launch { repository.deleteReminder(reminderId) }
    }

    // --- Calendar ---
    fun addCalendarEvent(title: String, notes: String, dateIso: String, timeLabel: String, category: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val res = repository.addCalendarEvent(title, notes, dateIso, timeLabel, category)
            if (res.isSuccess) {
                repository.logActivity("CALENDAR", "Event added: ${title.take(60)}", "$dateIso • $timeLabel", "SUCCESS")
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun deleteCalendarEvent(eventId: String) {
        viewModelScope.launch { repository.deleteCalendarEvent(eventId) }
    }

    // --- Notes ---
    fun addNote(title: String, content: String, tag: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val res = repository.addNote(title, content, tag)
            if (res.isSuccess) {
                repository.logActivity("NOTES", "Note saved: ${title.take(60)}", tag, "SUCCESS")
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun toggleNotePin(note: NoteItem) {
        viewModelScope.launch { repository.updateNotePin(note.id, !note.pinned) }
    }

    fun summarizeNoteWithAi(note: NoteItem) {
        viewModelScope.launch {
            _busyModuleAction.value = "note_${note.id}"
            try {
                val prompt = "Summarize and extract key action points from this note in ${language.value.nativeLabel}:\nTitle: ${note.title}\nContent: ${note.content}"
                val summary = aiService.generateText(prompt)
                repository.updateNoteSummary(note.id, summary)
                repository.logActivity("NOTES", "AI summary generated", note.title.take(80), "SUCCESS")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Note AI summary failed"
            } finally {
                _busyModuleAction.value = null
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch { repository.deleteNote(noteId) }
    }

    // --- Projects ---
    fun addProject(name: String, description: String, status: String, deadline: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val res = repository.addProject(name, description, status, deadline)
            if (res.isSuccess) {
                repository.logActivity("PROJECTS", "Project created: ${name.take(60)}", status, "SUCCESS")
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun updateProjectProgress(project: ProjectItem, progress: Long, status: String) {
        viewModelScope.launch {
            repository.updateProjectProgress(project.id, progress, status)
        }
    }

    fun generateMilestonesForProject(project: ProjectItem) {
        viewModelScope.launch {
            _busyModuleAction.value = "project_${project.id}"
            try {
                val milestones = aiService.generateProjectMilestones(
                    project.name,
                    project.description,
                    language.value
                )
                repository.updateProjectProgress(project.id, project.progress, project.status, milestones)
                repository.logActivity("PROJECTS", "AI milestones generated", project.name.take(80), "SUCCESS")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Milestone generation failed"
            } finally {
                _busyModuleAction.value = null
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch { repository.deleteProject(projectId) }
    }

    // --- Business Research ---
    fun runBusinessResearch(topic: String) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _busyModuleAction.value = "research"
            try {
                val result = aiService.generateBusinessResearch(topic.trim(), language.value)
                repository.addResearchReport(
                    topic = topic.trim(),
                    summary = result.summary,
                    opportunities = result.opportunities,
                    risks = result.risks,
                    nextSteps = result.nextSteps
                )
                repository.logActivity("RESEARCH", "Research completed: ${topic.take(60)}", result.summary.take(120), "SUCCESS")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Research failed"
            } finally {
                _busyModuleAction.value = null
            }
        }
    }

    fun deleteResearchReport(reportId: String) {
        viewModelScope.launch { repository.deleteResearchReport(reportId) }
    }

    // --- AI Automation Center ---
    fun createAutomation(
        name: String,
        description: String,
        triggerType: String,
        actionType: String,
        promptTemplate: String
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val res = repository.addAutomation(name, description, triggerType, actionType, promptTemplate)
            if (res.isSuccess) {
                repository.logActivity("AUTOMATION", "Workflow created: ${name.take(60)}", "$triggerType -> $actionType", "SUCCESS")
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun toggleAutomation(workflow: AutomationWorkflow) {
        viewModelScope.launch {
            repository.toggleAutomation(workflow.id, !workflow.enabled)
        }
    }

    fun runAutomationNow(workflow: AutomationWorkflow) {
        if (!workflow.enabled) {
            _statusMessage.value = "Enable workflow before running."
            return
        }
        viewModelScope.launch {
            _busyModuleAction.value = "auto_${workflow.id}"
            repository.updateAutomationRunState(workflow.id, "RUNNING", workflow.lastOutput)
            val lang = language.value
            val currentTasks = (tasksState.value as? UiState.Success)?.data.orEmpty()
            val currentReminders = (remindersState.value as? UiState.Success)?.data.orEmpty()
            val currentProjects = (projectsState.value as? UiState.Success)?.data.orEmpty()
            val currentMemories = (memoriesState.value as? UiState.Success)?.data.orEmpty()

            try {
                val baseInstruction = when (workflow.actionType) {
                    "AI_BRIEFING" -> "Generate a concise executive daily briefing based on my open tasks, reminders, and projects. ${workflow.promptTemplate}"
                    "TTS_TASK_SUMMARY" -> "Summarize my priority tasks in 3 crisp spoken sentences suitable for voice playback. ${workflow.promptTemplate}"
                    "CREATE_SMART_TASK" -> "Suggest and write ONE specific high-impact action task title (first line) and brief rationale (second line) based on my active projects. ${workflow.promptTemplate}"
                    "RESEARCH_DIGEST" -> "Provide a sharp strategic insight digest for my projects and market focus. ${workflow.promptTemplate}"
                    else -> workflow.promptTemplate.ifBlank { "Run workflow analysis." }
                }

                val contextual = JarvisSystemPrompt.buildContextualPrompt(
                    userPrompt = baseInstruction,
                    language = lang,
                    userName = userProfile.value?.displayName ?: initialDisplayName,
                    tasks = currentTasks,
                    reminders = currentReminders,
                    projects = currentProjects,
                    memories = currentMemories
                )

                val output = aiService.generateText(contextual)
                if (workflow.actionType == "CREATE_SMART_TASK") {
                    val firstLine = output.lines().firstOrNull { it.isNotBlank() }?.take(120) ?: workflow.name
                    repository.addTask(
                        title = firstLine,
                        description = output.take(500),
                        priority = "HIGH",
                        category = "Automation",
                        dueDate = ""
                    )
                } else if (workflow.actionType == "TTS_TASK_SUMMARY") {
                    speakTextWithGeminiTts(output)
                }

                val nextCount = workflow.runCount + 1L
                repository.updateAutomationRunState(workflow.id, "SUCCESS", output, nextCount)
                repository.logAutomationRun(
                    automationId = workflow.id,
                    automationName = workflow.name,
                    triggerType = workflow.triggerType,
                    actionType = workflow.actionType,
                    status = "SUCCESS",
                    output = output
                )
                repository.logActivity("AUTOMATION", "Executed: ${workflow.name}", output.take(160), "SUCCESS")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val err = e.localizedMessage ?: "Workflow execution failed"
                repository.updateAutomationRunState(workflow.id, "FAILED", err)
                repository.logAutomationRun(
                    automationId = workflow.id,
                    automationName = workflow.name,
                    triggerType = workflow.triggerType,
                    actionType = workflow.actionType,
                    status = "FAILED",
                    output = err
                )
                repository.logActivity("AUTOMATION", "Failed: ${workflow.name}", err, "WARNING")
                _statusMessage.value = err
            } finally {
                _busyModuleAction.value = null
            }
        }
    }

    fun deleteAutomation(automationId: String) {
        viewModelScope.launch { repository.deleteAutomation(automationId) }
    }

    // --- Memory Management ---
    fun addMemory(content: String, category: String, importance: Long) {
        if (content.isBlank()) return
        viewModelScope.launch {
            val res = repository.addMemory(content, category, importance)
            if (res.isSuccess) {
                repository.logActivity("MEMORY", "Memory stored", content.take(80), "SUCCESS")
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun toggleMemoryActive(memory: MemoryItem) {
        viewModelScope.launch { repository.toggleMemoryActive(memory.id, !memory.active) }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch { repository.deleteMemory(memoryId) }
    }

    fun extractMemoriesFromChat() {
        val messages = (chatMessagesState.value as? UiState.Success)?.data.orEmpty()
        if (messages.isEmpty()) {
            _statusMessage.value = "No chat history to extract memories from yet."
            return
        }
        viewModelScope.launch {
            _busyModuleAction.value = "extract_memory"
            try {
                val transcript = messages.takeLast(16).joinToString("\n") { "${it.role}: ${it.text}" }
                val extracted = aiService.extractMemoriesFromTranscript(transcript, language.value)
                extracted.forEach { (content, cat, imp) ->
                    repository.addMemory(content, cat, imp)
                }
                repository.logActivity("MEMORY", "Extracted ${extracted.size} memories from chat", "", "SUCCESS")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Memory extraction failed"
            } finally {
                _busyModuleAction.value = null
            }
        }
    }

    // --- Activity ---
    fun deleteActivity(activityId: String) {
        viewModelScope.launch { repository.deleteActivity(activityId) }
    }

    override fun onCleared() {
        super.onCleared()
        handsFreeRestartJob?.cancel()
        ttsJob?.cancel()
        voiceManager.stopListening()
        audioPlayer.stop()
    }
}
