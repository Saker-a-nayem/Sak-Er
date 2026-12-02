package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.data.ActivityLog
import com.example.data.ProjectItem
import com.example.data.ReminderItem
import com.example.data.StorageSyncStatus
import com.example.data.TaskItem
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.JarvisAiCoreOrb
import com.example.ui.components.JarvisGlassCard
import com.example.ui.components.JarvisStatusPill
import com.example.ui.components.JarvisVoiceWaveform
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldTelemetry
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.AssistantPhase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ModuleTileItem(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val badge: String? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    strings: AppStrings,
    language: AppLanguage,
    userName: String,
    phase: AssistantPhase,
    waveAmplitude: Float,
    syncStatus: StorageSyncStatus,
    tasksState: UiState<List<TaskItem>>,
    remindersState: UiState<List<ReminderItem>>,
    projectsState: UiState<List<ProjectItem>>,
    activitiesState: UiState<List<ActivityLog>>,
    onNavigate: (String) -> Unit,
    onQuickVoiceClick: () -> Unit,
    onQuickChatSend: (String) -> Unit,
    onSyncCollections: () -> Unit
) {
    var quickInput by remember { mutableStateOf("") }

    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()

    val openTasks = remember(tasks) { tasks.filter { !it.completed } }
    val activeReminders = remember(reminders) { reminders.filter { it.enabled } }
    val activeProjects = remember(projects) { projects.filter { it.status != "COMPLETED" } }

    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) {
        in 5..11 -> strings.greetingMorning
        in 12..16 -> strings.greetingAfternoon
        in 17..20 -> strings.greetingEvening
        else -> strings.greetingNight
    }
    val dateFormatted = remember(language) {
        SimpleDateFormat("EEEE, d MMMM yyyy", language.toLocale()).format(Date())
    }
    val statusText = when (phase) {
        AssistantPhase.IDLE -> strings.statusOnline
        AssistantPhase.LISTENING -> strings.statusListening
        AssistantPhase.THINKING -> strings.statusThinking
        AssistantPhase.SPEAKING -> strings.statusSpeaking
    }

    val moduleTiles = listOf(
        ModuleTileItem("chat", strings.chat, Icons.AutoMirrored.Filled.Chat, ElectricBlue),
        ModuleTileItem("voice", strings.voice, Icons.Default.Mic, EmeraldTelemetry),
        ModuleTileItem("tasks", strings.tasks, Icons.Default.TaskAlt, CyanGlow, "${openTasks.size}"),
        ModuleTileItem("reminders", strings.reminders, Icons.Default.NotificationsActive, AmberAlert, "${activeReminders.size}"),
        ModuleTileItem("calendar", strings.calendar, Icons.Default.CalendarMonth, VioletGlow),
        ModuleTileItem("notes", strings.notes, Icons.Default.Lightbulb, AmberAlert),
        ModuleTileItem("projects", strings.projects, Icons.Default.FolderSpecial, ElectricBlue, "${activeProjects.size}"),
        ModuleTileItem("research", strings.research, Icons.Default.QueryStats, QuantumViolet),
        ModuleTileItem("automation", strings.automation, Icons.Default.Bolt, EmeraldTelemetry),
        ModuleTileItem("memory", strings.memory, Icons.Default.Memory, CyanGlow),
        ModuleTileItem("activity", strings.activity, Icons.Default.History, TextSecondary),
        ModuleTileItem("settings", strings.settings, Icons.Default.Settings, VioletGlow)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero HUD Card: Greeting, Date, Status, AI Core Orb, Voice Button & Waveform
        item {
            JarvisGlassCard(
                modifier = Modifier.fillMaxWidth(),
                glowColor = ElectricBlue,
                cornerRadius = 22.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_jarvis_hud_banner_1796136785280),
                        contentDescription = "J.A.R.V.I.S Core HUD",
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .alpha(0.22f),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$greeting, $userName",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = dateFormatted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CyanGlow
                                )
                            }
                            JarvisStatusPill(phase = phase, label = statusText)
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            JarvisAiCoreOrb(
                                phase = phase,
                                amplitude = waveAmplitude,
                                size = 92.dp,
                                onClick = onQuickVoiceClick
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                JarvisVoiceWaveform(
                                    amplitude = waveAmplitude,
                                    active = phase != AssistantPhase.IDLE,
                                    accentColor = if (phase == AssistantPhase.LISTENING) EmeraldTelemetry else ElectricBlue
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = onQuickVoiceClick,
                                        shape = RoundedCornerShape(12.dp),
                                        color = ElectricBlue.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("dashboard_voice_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Mic,
                                                contentDescription = strings.tapToSpeak,
                                                tint = ElectricBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = strings.tapToSpeak,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ElectricBlue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = onSyncCollections,
                                        shape = RoundedCornerShape(12.dp),
                                        color = (if (syncStatus.isPending) AmberAlert else EmeraldTelemetry).copy(alpha = 0.14f),
                                        border = BorderStroke(
                                            1.dp,
                                            (if (syncStatus.isPending) AmberAlert else EmeraldTelemetry).copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("dashboard_sync_chip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (syncStatus.isPending) Icons.Default.Storage else Icons.Default.CheckCircle,
                                                contentDescription = strings.localStorageReady,
                                                tint = if (syncStatus.isPending) AmberAlert else EmeraldTelemetry,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (syncStatus.isPending) strings.localStorageSaving else strings.localStorageReady,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (syncStatus.isPending) AmberAlert else EmeraldTelemetry,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Quick Chat Input Bar on Dashboard
        item {
            JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quickInput,
                        onValueChange = { quickInput = it },
                        placeholder = {
                            Text(strings.askJarvisHint, color = TextMuted)
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricBlue,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = ElectricBlue
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_chat_input")
                    )
                    FilledIconButton(
                        onClick = {
                            if (quickInput.isNotBlank()) {
                                onQuickChatSend(quickInput.trim())
                                quickInput = ""
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ElectricBlue,
                            contentColor = VoidBlack
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("dashboard_chat_send")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = strings.send
                        )
                    }
                }
            }
        }

        // 3. Telemetry Summary Row (Tasks, Reminders, Projects)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardStatCard(
                    title = strings.openTasks,
                    count = "${openTasks.size}",
                    accent = CyanGlow,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("tasks") }
                )
                DashboardStatCard(
                    title = strings.activeReminders,
                    count = "${activeReminders.size}",
                    accent = AmberAlert,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("reminders") }
                )
                DashboardStatCard(
                    title = strings.activeProjects,
                    count = "${activeProjects.size}",
                    accent = VioletGlow,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("projects") }
                )
            }
        }

        // 4. All 12 Modules Launcher Grid
        item {
            Text(
                text = strings.allModules,
                style = MaterialTheme.typography.labelLarge,
                color = CyanGlow,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 3,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                moduleTiles.forEach { tile ->
                    Surface(
                        onClick = { onNavigate(tile.route) },
                        shape = RoundedCornerShape(16.dp),
                        color = GlassSurface.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, tile.accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f, fill = true)
                            .minimumInteractiveComponentSize()
                            .testTag("module_tile_${tile.route}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = tile.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (!tile.badge.isNullOrBlank()) {
                                    Text(
                                        text = tile.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tile.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 5. Tasks, Reminders & Projects Live Previews
        item {
            JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(strings.tasks, "${openTasks.size}", { onNavigate("tasks") }, strings.viewAll)
                if (openTasks.isEmpty()) {
                    Text(strings.emptyStateTitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                } else {
                    openTasks.take(3).forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = CyanGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = task.priority,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (task.priority == "HIGH") AmberAlert else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(strings.reminders, "${activeReminders.size}", { onNavigate("reminders") }, strings.viewAll)
                if (activeReminders.isEmpty()) {
                    Text(strings.emptyStateTitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                } else {
                    activeReminders.take(3).forEach { rem ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = AmberAlert,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = rem.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = rem.timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlow
                            )
                        }
                    }
                }
            }
        }

        item {
            JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(strings.projects, "${activeProjects.size}", { onNavigate("projects") }, strings.viewAll)
                if (activeProjects.isEmpty()) {
                    Text(strings.emptyStateTitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                } else {
                    activeProjects.take(2).forEach { project ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = project.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${project.progress}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlue
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (project.progress.toFloat() / 100f).coerceIn(0f, 1f) },
                                color = ElectricBlue,
                                trackColor = GlassBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // 6. Recent Activity
        item {
            JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(strings.recentActivity, "${activities.size}", { onNavigate("activity") }, strings.viewAll)
                if (activities.isEmpty()) {
                    Text(strings.emptyStateTitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                } else {
                    activities.take(4).forEach { act ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(EmeraldTelemetry, CircleShape)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = act.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = act.module,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatCard(
    title: String,
    count: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    JarvisGlassCard(
        modifier = modifier,
        glowColor = accent,
        cornerRadius = 16.dp,
        onClick = onClick
    ) {
        Text(
            text = count,
            style = MaterialTheme.typography.headlineLarge,
            color = accent
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    countLabel: String,
    onViewAll: () -> Unit,
    viewAllText: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "($countLabel)",
                style = MaterialTheme.typography.labelSmall,
                color = CyanGlow
            )
        }
        TextButton(onClick = onViewAll) {
            Text(viewAllText, color = ElectricBlue)
        }
    }
}
