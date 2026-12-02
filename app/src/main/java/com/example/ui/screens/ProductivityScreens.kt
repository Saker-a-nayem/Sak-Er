package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.UiState
import com.example.data.CalendarEvent
import com.example.data.NoteItem
import com.example.data.ReminderItem
import com.example.data.StorageSyncStatus
import com.example.data.TaskItem
import com.example.localization.AppStrings
import com.example.ui.components.JarvisGlassCard
import com.example.ui.components.JarvisModuleTopBar
import com.example.ui.components.StorageStatusBanner
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepSpaceNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(
    strings: AppStrings,
    remindersState: UiState<List<ReminderItem>>,
    syncStatus: StorageSyncStatus,
    isSyncing: Boolean,
    onSyncNow: () -> Unit,
    onAddReminder: (String, String, Long, String) -> Unit,
    onToggleReminder: (ReminderItem) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notifGranted = it }

    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = AmberAlert,
                contentColor = VoidBlack,
                modifier = Modifier.testTag("add_reminder_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.add)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            JarvisModuleTopBar(title = strings.reminders, onBack = onBack)

            StorageStatusBanner(
                strings = strings,
                isPending = syncStatus.isPending || isSyncing,
                isBusy = isSyncing,
                onRefresh = onSyncNow,
                accent = AmberAlert,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                JarvisGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    glowColor = AmberAlert
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.notifPermission, color = AmberAlert, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text(strings.grantPermission)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (reminders.isEmpty()) {
                    item {
                        JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.emptyStateTitle, color = TextMuted)
                        }
                    }
                }
                items(reminders, key = { it.id }) { rem ->
                    JarvisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = AmberAlert) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = if (rem.enabled) AmberAlert else TextMuted
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${rem.timeLabel} • ${rem.recurrence}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanGlow
                                )
                            }
                            Switch(
                                checked = rem.enabled,
                                onCheckedChange = { onToggleReminder(rem) },
                                colors = SwitchDefaults.colors(checkedThumbColor = VoidBlack, checkedTrackColor = AmberAlert)
                            )
                            IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var title by remember { mutableStateOf("") }
        var delayMinutes by remember { mutableLongStateOf(15L) }
        var recurrence by remember { mutableStateOf("ONCE") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = DeepSpaceNavy,
            title = { Text(strings.reminders, color = AmberAlert) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Reminder Title") })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1L to "1m", 15L to "15m", 60L to "1h", 180L to "3h").forEach { (mins, lbl) ->
                            FilterChip(
                                selected = delayMinutes == mins,
                                onClick = { delayMinutes = mins },
                                label = { Text("+$lbl") }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ONCE", "DAILY", "WEEKLY").forEach { rec ->
                            FilterChip(
                                selected = recurrence == rec,
                                onClick = { recurrence = rec },
                                label = { Text(rec) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, delayMinutes.toInt()) }
                            val label = SimpleDateFormat("hh:mm a", Locale.US).format(cal.time)
                            onAddReminder(title, label, delayMinutes, recurrence)
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberAlert, contentColor = VoidBlack)
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    strings: AppStrings,
    eventsState: UiState<List<CalendarEvent>>,
    tasksState: UiState<List<TaskItem>>,
    onAddEvent: (String, String, String, String, String) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onBack: () -> Unit
) {
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var selectedDateIso by remember { mutableStateOf(todayIso) }
    var showDialog by remember { mutableStateOf(false) }

    val weekDays = remember {
        val cal = Calendar.getInstance()
        val fmtIso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fmtDay = SimpleDateFormat("EEE\ndd", Locale.US)
        (0 until 7).map {
            val iso = fmtIso.format(cal.time)
            val label = fmtDay.format(cal.time)
            cal.add(Calendar.DAY_OF_MONTH, 1)
            iso to label
        }
    }

    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val dayEvents = remember(events, selectedDateIso) { events.filter { it.dateIso == selectedDateIso } }
    val dayTasks = remember(tasks, selectedDateIso) { tasks.filter { it.dueDate == selectedDateIso } }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = VioletGlow,
                contentColor = VoidBlack,
                modifier = Modifier.testTag("add_event_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.add)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            JarvisModuleTopBar(title = strings.calendar, subtitle = selectedDateIso, onBack = onBack)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekDays.forEach { (iso, label) ->
                    val selected = iso == selectedDateIso
                    Surface(
                        onClick = { selectedDateIso = iso },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ElectricBlue.copy(alpha = 0.25f) else DeepSpaceNavy.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (selected) ElectricBlue else Color.Transparent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ElectricBlue else TextSecondary,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (dayEvents.isEmpty() && dayTasks.isEmpty()) {
                    item {
                        JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.emptyStateTitle, color = TextMuted)
                        }
                    }
                }
                items(dayEvents, key = { it.id }) { ev ->
                    JarvisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = VioletGlow) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Event, contentDescription = null, tint = VioletGlow)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${ev.timeLabel} • ${ev.category}", style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                                if (ev.notes.isNotBlank()) {
                                    Text(ev.notes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                            IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = TextMuted)
                            }
                        }
                    }
                }
                items(dayTasks, key = { "task_${it.id}" }) { task ->
                    JarvisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = CyanGlow) {
                        Text("${strings.tasks}: ${task.title}", color = CyanGlow, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    if (showDialog) {
        var title by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var timeLabel by remember { mutableStateOf("10:00 AM") }
        var category by remember { mutableStateOf("Meeting") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = DeepSpaceNavy,
            title = { Text(strings.calendar, color = VioletGlow) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title") })
                    OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it }, label = { Text("Time") })
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") })
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddEvent(title, notes, selectedDateIso, timeLabel, category)
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = VoidBlack)
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotesScreen(
    strings: AppStrings,
    notesState: UiState<List<NoteItem>>,
    busyAction: String?,
    onAddNote: (String, String, String) -> Unit,
    onTogglePin: (NoteItem) -> Unit,
    onAiSummarize: (NoteItem) -> Unit,
    onDeleteNote: (String) -> Unit,
    onBack: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val notes = (notesState as? UiState.Success)?.data.orEmpty()
        .sortedByDescending { it.pinned }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = ElectricBlue,
                contentColor = VoidBlack,
                modifier = Modifier.testTag("add_note_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.add)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            JarvisModuleTopBar(title = strings.notes, onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (notes.isEmpty()) {
                    item {
                        JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.emptyStateTitle, color = TextMuted)
                        }
                    }
                }
                items(notes, key = { it.id }) { note ->
                    val isBusy = busyAction == "note_${note.id}"
                    JarvisGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        glowColor = if (note.pinned) AmberAlert else ElectricBlue
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(note.tag, style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                            }
                            IconButton(onClick = { onTogglePin(note) }) {
                                Icon(
                                    Icons.Default.PushPin,
                                    contentDescription = strings.pinned,
                                    tint = if (note.pinned) AmberAlert else TextMuted
                                )
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = TextMuted)
                            }
                        }
                        if (note.content.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(note.content, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        if (note.aiSummary.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = QuantumViolet.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, QuantumViolet.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = note.aiSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CyanGlow,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onAiSummarize(note) },
                            enabled = !isBusy
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(strings.aiSummarize)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var tag by remember { mutableStateOf("IDEA") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = DeepSpaceNavy,
            title = { Text(strings.notes, color = ElectricBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Content") },
                        minLines = 3
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("IDEA", "MEETING", "PERSONAL", "STRATEGY").forEach { t ->
                            FilterChip(selected = tag == t, onClick = { tag = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddNote(title, content, tag)
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = VoidBlack)
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
