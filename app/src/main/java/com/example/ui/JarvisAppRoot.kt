package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.JarvisAiService
import com.example.data.JarvisRepository
import com.example.data.PreferencesRepository
import com.example.localization.stringsFor
import com.example.reminders.ReminderScheduler
import com.example.ui.components.JarvisHudBackdrop
import com.example.ui.screens.ActivityHistoryScreen
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.AutomationCenterScreen
import com.example.ui.screens.BusinessResearchScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MemoryManagementScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsAndIntegrationsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.DeepSpaceNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.TextMuted
import com.example.viewmodel.JarvisViewModel
import com.example.voice.JarvisAudioPlayer
import com.example.voice.JarvisVoiceInputManager

@Composable
fun JarvisAppRoot() {
    val viewModel: JarvisViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                JarvisViewModel(
                    repository = JarvisRepository(app),
                    aiService = JarvisAiService(),
                    voiceManager = JarvisVoiceInputManager(app),
                    audioPlayer = JarvisAudioPlayer(app),
                    reminderScheduler = ReminderScheduler(app),
                    prefsRepo = PreferencesRepository(app)
                )
            }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val displayName = userProfile?.displayName?.ifBlank { "Commander" } ?: "Commander"
    val voiceName by viewModel.voiceName.collectAsStateWithLifecycle()
    val autoSpeak by viewModel.autoSpeak.collectAsStateWithLifecycle()
    val phase by viewModel.assistantPhase.collectAsStateWithLifecycle()
    val waveAmp by viewModel.liveWaveAmplitude.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val isSyncingCollections by viewModel.isSyncingCollections.collectAsStateWithLifecycle()

    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val eventsState by viewModel.calendarEventsState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val researchState by viewModel.researchState.collectAsStateWithLifecycle()
    val automationsState by viewModel.automationsState.collectAsStateWithLifecycle()
    val runsState by viewModel.automationRunsState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val activitiesState by viewModel.activitiesState.collectAsStateWithLifecycle()
    val chatState by viewModel.chatMessagesState.collectAsStateWithLifecycle()

    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val handsFree by viewModel.handsFree.collectAsStateWithLifecycle()
    val partialVoice by viewModel.partialVoiceText.collectAsStateWithLifecycle()
    val lastVoiceReply by viewModel.lastVoiceReply.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceInputError.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val busyAction by viewModel.busyModuleAction.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (handsFree) {
            viewModel.setHandsFree(false)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "dashboard"

    val navItems = listOf(
        Triple("dashboard", strings.dashboard, Icons.Default.Dashboard),
        Triple("chat", strings.chat, Icons.AutoMirrored.Filled.Chat),
        Triple("voice", strings.voice, Icons.Default.Mic),
        Triple("tasks", strings.tasks, Icons.Default.TaskAlt),
        Triple("automation", strings.automation, Icons.Default.Bolt)
    )

    fun navigateTo(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides language.layoutDirection) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Box(modifier = Modifier.fillMaxSize()) {
                JarvisHudBackdrop()

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = DeepSpaceNavy.copy(alpha = 0.94f),
                                contentColor = ElectricBlue
                            ) {
                                navItems.forEach { (route, label, icon) ->
                                    NavigationBarItem(
                                        selected = currentRoute == route,
                                        onClick = { navigateTo(route) },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ElectricBlue,
                                            selectedTextColor = ElectricBlue,
                                            indicatorColor = ElectricBlue.copy(alpha = 0.18f),
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = GlassNavy.copy(alpha = 0.88f),
                                contentColor = ElectricBlue,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                navItems.forEach { (route, label, icon) ->
                                    NavigationRailItem(
                                        selected = currentRoute == route,
                                        onClick = { navigateTo(route) },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label, maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = ElectricBlue,
                                            selectedTextColor = ElectricBlue,
                                            indicatorColor = ElectricBlue.copy(alpha = 0.18f),
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted
                                        )
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = "dashboard",
                            modifier = Modifier.weight(1f)
                        ) {
                            composable("dashboard") {
                                DashboardScreen(
                                    strings = strings,
                                    language = language,
                                    userName = displayName,
                                    phase = phase,
                                    waveAmplitude = waveAmp,
                                    syncStatus = syncStatus,
                                    tasksState = tasksState,
                                    remindersState = remindersState,
                                    projectsState = projectsState,
                                    activitiesState = activitiesState,
                                    onNavigate = { navigateTo(it) },
                                    onQuickVoiceClick = { navigateTo("voice") },
                                    onQuickChatSend = { prompt ->
                                        viewModel.sendChatPrompt(prompt)
                                        navigateTo("chat")
                                    },
                                    onSyncCollections = { viewModel.initializeAndSyncCollections() }
                                )
                            }
                            composable("chat") {
                                AiChatScreen(
                                    strings = strings,
                                    chatState = chatState,
                                    streamingReply = streamingReply,
                                    isThinking = isThinking,
                                    isSpeaking = isSpeaking,
                                    onSendPrompt = { viewModel.sendChatPrompt(it) },
                                    onSpeakText = { viewModel.speakTextWithGeminiTts(it) },
                                    onStopSpeaking = { viewModel.stopSpeaking() },
                                    onClearHistory = { viewModel.clearChatHistory() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("voice") {
                                VoiceAssistantScreen(
                                    strings = strings,
                                    language = language,
                                    phase = phase,
                                    waveAmplitude = waveAmp,
                                    isListening = isListening,
                                    isSpeaking = isSpeaking,
                                    handsFree = handsFree,
                                    partialTranscript = partialVoice,
                                    lastReply = lastVoiceReply,
                                    voiceError = voiceError,
                                    selectedVoice = voiceName,
                                    onSelectVoice = { viewModel.setVoiceProfile(it) },
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onStartListening = { viewModel.startVoiceRecognition() },
                                    onStopListening = { viewModel.stopVoiceRecognition() },
                                    onToggleHandsFree = { viewModel.setHandsFree(!handsFree) },
                                    onSpeakAgain = { viewModel.speakTextWithGeminiTts(it) },
                                    onStopSpeaking = { viewModel.stopSpeaking() },
                                    onClearError = { viewModel.clearVoiceError() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("tasks") {
                                TasksScreen(
                                    strings = strings,
                                    tasksState = tasksState,
                                    syncStatus = syncStatus,
                                    isSyncing = isSyncingCollections,
                                    onSyncNow = { viewModel.initializeAndSyncCollections() },
                                    onAddTask = { t, d, p, c, due -> viewModel.addTask(t, d, p, c, due) },
                                    onUpdateTask = { task, t, d, p, c, due -> viewModel.updateTask(task, t, d, p, c, due) },
                                    onToggleTask = { viewModel.toggleTask(it) },
                                    onDeleteTask = { viewModel.deleteTask(it) },
                                    onClearCompleted = { viewModel.clearCompletedTasks() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("reminders") {
                                RemindersScreen(
                                    strings = strings,
                                    remindersState = remindersState,
                                    syncStatus = syncStatus,
                                    isSyncing = isSyncingCollections,
                                    onSyncNow = { viewModel.initializeAndSyncCollections() },
                                    onAddReminder = { t, lbl, delay, rec -> viewModel.addReminder(t, lbl, delay, rec) },
                                    onToggleReminder = { viewModel.toggleReminder(it) },
                                    onDeleteReminder = { viewModel.deleteReminder(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("calendar") {
                                CalendarScreen(
                                    strings = strings,
                                    eventsState = eventsState,
                                    tasksState = tasksState,
                                    onAddEvent = { t, n, d, tm, c -> viewModel.addCalendarEvent(t, n, d, tm, c) },
                                    onDeleteEvent = { viewModel.deleteCalendarEvent(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("notes") {
                                NotesScreen(
                                    strings = strings,
                                    notesState = notesState,
                                    busyAction = busyAction,
                                    onAddNote = { t, c, tag -> viewModel.addNote(t, c, tag) },
                                    onTogglePin = { viewModel.toggleNotePin(it) },
                                    onAiSummarize = { viewModel.summarizeNoteWithAi(it) },
                                    onDeleteNote = { viewModel.deleteNote(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("projects") {
                                ProjectsScreen(
                                    strings = strings,
                                    projectsState = projectsState,
                                    busyAction = busyAction,
                                    onAddProject = { n, d, s, dl -> viewModel.addProject(n, d, s, dl) },
                                    onUpdateProgress = { p, prog, s -> viewModel.updateProjectProgress(p, prog, s) },
                                    onGenerateMilestones = { viewModel.generateMilestonesForProject(it) },
                                    onDeleteProject = { viewModel.deleteProject(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("research") {
                                BusinessResearchScreen(
                                    strings = strings,
                                    researchState = researchState,
                                    busyAction = busyAction,
                                    onRunResearch = { viewModel.runBusinessResearch(it) },
                                    onSpeakReport = { viewModel.speakTextWithGeminiTts(it) },
                                    onDeleteReport = { viewModel.deleteResearchReport(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("automation") {
                                AutomationCenterScreen(
                                    strings = strings,
                                    automationsState = automationsState,
                                    runsState = runsState,
                                    busyAction = busyAction,
                                    onCreateWorkflow = { n, d, trig, act, pt ->
                                        viewModel.createAutomation(n, d, trig, act, pt)
                                    },
                                    onToggleWorkflow = { viewModel.toggleAutomation(it) },
                                    onRunNow = { viewModel.runAutomationNow(it) },
                                    onDeleteWorkflow = { viewModel.deleteAutomation(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("memory") {
                                MemoryManagementScreen(
                                    strings = strings,
                                    memoriesState = memoriesState,
                                    busyAction = busyAction,
                                    onAddMemory = { c, cat, imp -> viewModel.addMemory(c, cat, imp) },
                                    onToggleMemory = { viewModel.toggleMemoryActive(it) },
                                    onExtractFromChat = { viewModel.extractMemoriesFromChat() },
                                    onDeleteMemory = { viewModel.deleteMemory(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("activity") {
                                ActivityHistoryScreen(
                                    strings = strings,
                                    activitiesState = activitiesState,
                                    onDeleteActivity = { viewModel.deleteActivity(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("settings") {
                                SettingsAndIntegrationsScreen(
                                    strings = strings,
                                    userName = displayName,
                                    language = language,
                                    voiceName = voiceName,
                                    autoSpeak = autoSpeak,
                                    syncStatus = syncStatus,
                                    isSyncing = isSyncingCollections,
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onSelectVoice = { viewModel.setVoiceProfile(it) },
                                    onToggleAutoSpeak = { viewModel.setAutoSpeak(it) },
                                    onSyncCollections = { viewModel.initializeAndSyncCollections() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
