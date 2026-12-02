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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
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
import com.example.data.AutomationRun
import com.example.data.AutomationWorkflow
import com.example.data.MemoryItem
import com.example.localization.AppStrings
import com.example.ui.components.JarvisGlassCard
import com.example.ui.components.JarvisModuleTopBar
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CrimsonCritical
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepSpaceNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldTelemetry
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationCenterScreen(
    strings: AppStrings,
    automationsState: UiState<List<AutomationWorkflow>>,
    runsState: UiState<List<AutomationRun>>,
    busyAction: String?,
    onCreateWorkflow: (String, String, String, String, String) -> Unit,
    onToggleWorkflow: (AutomationWorkflow) -> Unit,
    onRunNow: (AutomationWorkflow) -> Unit,
    onDeleteWorkflow: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { micGranted = it }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifGranted = it }

    val workflows = (automationsState as? UiState.Success)?.data.orEmpty()
    val runs = (runsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = EmeraldTelemetry,
                contentColor = VoidBlack,
                modifier = Modifier.testTag("add_automation_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.workflowCreate)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            JarvisModuleTopBar(title = strings.automation, subtitle = strings.workflowCreate, onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Permission Management Section
                item {
                    JarvisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = QuantumViolet) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = CyanGlow)
                            Text(strings.permissionsLabel, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Spacer(Modifier.height(10.dp))
                        PermissionRow(
                            label = strings.micPermission,
                            granted = micGranted,
                            grantedText = strings.granted,
                            grantText = strings.grantPermission,
                            onRequest = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                        )
                        Spacer(Modifier.height(8.dp))
                        PermissionRow(
                            label = strings.notifPermission,
                            granted = notifGranted,
                            grantedText = strings.granted,
                            grantText = strings.grantPermission,
                            onRequest = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.noFakeIntegrationNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberAlert
                        )
                    }
                }

                // Workflows List
                if (workflows.isEmpty()) {
                    item {
                        JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.emptyStateTitle, color = TextMuted)
                        }
                    }
                }

                items(workflows, key = { it.id }) { wf ->
                    val isBusy = busyAction == "auto_${wf.id}"
                    val statusColor = when (wf.lastStatus) {
                        "SUCCESS" -> EmeraldTelemetry
                        "FAILED" -> CrimsonCritical
                        "RUNNING" -> AmberAlert
                        else -> CyanGlow
                    }
                    JarvisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = statusColor) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(wf.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${wf.triggerType} → ${wf.actionType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanGlow
                                )
                            }
                            Switch(
                                checked = wf.enabled,
                                onCheckedChange = { onToggleWorkflow(wf) },
                                colors = SwitchDefaults.colors(checkedThumbColor = VoidBlack, checkedTrackColor = EmeraldTelemetry)
                            )
                            IconButton(onClick = { onDeleteWorkflow(wf.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = TextMuted)
                            }
                        }

                        if (wf.description.isNotBlank()) {
                            Text(wf.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "${wf.lastStatus} • Runs: ${wf.runCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Button(
                                onClick = { onRunNow(wf) },
                                enabled = wf.enabled && !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = VoidBlack)
                            ) {
                                if (isBusy) CircularProgressIndicator(Modifier.size(16.dp), color = VoidBlack, strokeWidth = 2.dp)
                                else Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.runNow)
                            }
                        }

                        if (wf.lastOutput.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = wf.lastOutput,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyanGlow
                            )
                        }
                    }
                }

                // Automation Execution History
                item {
                    Text(
                        text = strings.executionHistory,
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanGlow
                    )
                }

                items(runs, key = { it.id }) { run ->
                    JarvisGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        glowColor = if (run.status == "SUCCESS") EmeraldTelemetry else CrimsonCritical
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(run.automationName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                run.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (run.status == "SUCCESS") EmeraldTelemetry else CrimsonCritical
                            )
                        }
                        Text("${run.triggerType} → ${run.actionType}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        if (run.output.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(run.output, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var trigger by remember { mutableStateOf("MANUAL") }
        var action by remember { mutableStateOf("AI_BRIEFING") }
        var promptTemplate by remember { mutableStateOf("") }

        val triggers = listOf("MANUAL", "MORNING_BRIEFING", "TASK_COMPLETED", "RESEARCH_SAVED", "VOICE_COMMAND")
        val actions = listOf("AI_BRIEFING", "TTS_TASK_SUMMARY", "CREATE_SMART_TASK", "RESEARCH_DIGEST")

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = DeepSpaceNavy,
            title = { Text(strings.workflowCreate, color = EmeraldTelemetry) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Workflow Name") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    Text(strings.triggerLabel, style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        triggers.forEach { t ->
                            FilterChip(selected = trigger == t, onClick = { trigger = t }, label = { Text(t) })
                        }
                    }
                    Text(strings.actionLabel, style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        actions.forEach { a ->
                            FilterChip(selected = action == a, onClick = { action = a }, label = { Text(a) })
                        }
                    }
                    OutlinedTextField(
                        value = promptTemplate,
                        onValueChange = { promptTemplate = it },
                        label = { Text("Custom AI Instruction (Optional)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateWorkflow(name, desc, trigger, action, promptTemplate)
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldTelemetry, contentColor = VoidBlack)
                ) { Text(strings.create) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    grantedText: String,
    grantText: String,
    onRequest: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
        if (granted) {
            Text(grantedText, style = MaterialTheme.typography.labelLarge, color = EmeraldTelemetry)
        } else {
            OutlinedButton(onClick = onRequest) {
                Text(grantText, color = AmberAlert)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryManagementScreen(
    strings: AppStrings,
    memoriesState: UiState<List<MemoryItem>>,
    busyAction: String?,
    onAddMemory: (String, String, Long) -> Unit,
    onToggleMemory: (MemoryItem) -> Unit,
    onExtractFromChat: () -> Unit,
    onDeleteMemory: (String) -> Unit,
    onBack: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val memories = (memoriesState as? UiState.Success)?.data.orEmpty()
    val isExtracting = busyAction == "extract_memory"

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = ElectricBlue,
                contentColor = VoidBlack,
                modifier = Modifier.testTag("add_memory_fab")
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
            JarvisModuleTopBar(title = strings.memory, onBack = onBack)

            Button(
                onClick = onExtractFromChat,
                enabled = !isExtracting,
                colors = ButtonDefaults.buttonColors(containerColor = QuantumViolet, contentColor = TextPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("extract_memories_button")
            ) {
                if (isExtracting) CircularProgressIndicator(Modifier.size(16.dp), color = TextPrimary, strokeWidth = 2.dp)
                else Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.autoExtractMemory)
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (memories.isEmpty()) {
                    item {
                        JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.emptyStateTitle, color = TextMuted)
                        }
                    }
                }
                items(memories, key = { it.id }) { mem ->
                    JarvisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = if (mem.active) CyanGlow else TextMuted) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mem.content, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text(
                                    "${mem.category} • Priority ${mem.importance}/5",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanGlow
                                )
                            }
                            Switch(
                                checked = mem.active,
                                onCheckedChange = { onToggleMemory(mem) },
                                colors = SwitchDefaults.colors(checkedThumbColor = VoidBlack, checkedTrackColor = ElectricBlue)
                            )
                            IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var content by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("PREFERENCE") }
        var importance by remember { mutableLongStateOf(4L) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = DeepSpaceNavy,
            title = { Text(strings.memory, color = ElectricBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Memory Content") })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PREFERENCE", "FACT", "GOAL", "CONTEXT").forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1L..5L).forEach { imp ->
                            FilterChip(selected = importance == imp, onClick = { importance = imp }, label = { Text("$imp★") })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (content.isNotBlank()) {
                            onAddMemory(content, category, importance)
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
