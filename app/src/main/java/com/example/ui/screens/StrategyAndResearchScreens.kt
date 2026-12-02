package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QueryStats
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.ProjectItem
import com.example.data.ResearchReport
import com.example.localization.AppStrings
import com.example.ui.components.JarvisGlassCard
import com.example.ui.components.JarvisModuleTopBar
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepSpaceNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldTelemetry
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectsScreen(
    strings: AppStrings,
    projectsState: UiState<List<ProjectItem>>,
    busyAction: String?,
    onAddProject: (String, String, String, String) -> Unit,
    onUpdateProgress: (ProjectItem, Long, String) -> Unit,
    onGenerateMilestones: (ProjectItem) -> Unit,
    onDeleteProject: (String) -> Unit,
    onBack: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = ElectricBlue,
                contentColor = VoidBlack,
                modifier = Modifier.testTag("add_project_fab")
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
            JarvisModuleTopBar(title = strings.projects, onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (projects.isEmpty()) {
                    item {
                        JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.emptyStateTitle, color = TextMuted)
                        }
                    }
                }
                items(projects, key = { it.id }) { project ->
                    var sliderProgress by remember(project.id, project.progress) {
                        mutableFloatStateOf(project.progress.toFloat())
                    }
                    val isBusy = busyAction == "project_${project.id}"

                    JarvisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = ElectricBlue) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(project.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${project.status} • ${project.deadline.ifBlank { "No deadline" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanGlow
                                )
                            }
                            IconButton(onClick = { onDeleteProject(project.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = TextMuted)
                            }
                        }
                        if (project.description.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(project.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Progress", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("${sliderProgress.toInt()}%", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        }
                        Slider(
                            value = sliderProgress,
                            onValueChange = { sliderProgress = it },
                            onValueChangeFinished = {
                                val pct = sliderProgress.toLong().coerceIn(0L, 100L)
                                val nextStatus = if (pct >= 100L) "COMPLETED" else if (project.status == "COMPLETED") "ACTIVE" else project.status
                                onUpdateProgress(project, pct, nextStatus)
                            },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricBlue,
                                activeTrackColor = ElectricBlue
                            )
                        )
                        if (project.milestones.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            project.milestones.forEachIndexed { idx, m ->
                                Text(
                                    text = "${idx + 1}. $m",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CyanGlow,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onGenerateMilestones(project) },
                            enabled = !isBusy
                        ) {
                            if (isBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.aiMilestones)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var deadline by remember { mutableStateOf("2026-12-31") }
        var status by remember { mutableStateOf("ACTIVE") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = DeepSpaceNavy,
            title = { Text(strings.projects, color = ElectricBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project Name") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Deadline") })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PLANNING", "ACTIVE", "ON_HOLD").forEach { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAddProject(name, desc, status, deadline)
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

@Composable
fun BusinessResearchScreen(
    strings: AppStrings,
    researchState: UiState<List<ResearchReport>>,
    busyAction: String?,
    onRunResearch: (String) -> Unit,
    onSpeakReport: (String) -> Unit,
    onDeleteReport: (String) -> Unit,
    onBack: () -> Unit
) {
    var topicInput by remember { mutableStateOf("") }
    val reports = (researchState as? UiState.Success)?.data.orEmpty()
    val isAnalyzing = busyAction == "research"

    Column(modifier = Modifier.fillMaxSize()) {
        JarvisModuleTopBar(title = strings.research, subtitle = "gemini-3.8-flash", onBack = onBack)

        JarvisGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            glowColor = QuantumViolet
        ) {
            OutlinedTextField(
                value = topicInput,
                onValueChange = { topicInput = it },
                placeholder = { Text(strings.researchTopicHint, color = TextMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("research_topic_input")
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (topicInput.isNotBlank()) {
                        onRunResearch(topicInput.trim())
                        topicInput = ""
                    }
                },
                enabled = !isAnalyzing && topicInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = VoidBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("run_research_button")
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = VoidBlack, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.QueryStats, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(strings.runResearch, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (reports.isEmpty()) {
                item {
                    JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(strings.emptyStateTitle, color = TextMuted)
                    }
                }
            }
            items(reports, key = { it.id }) { report ->
                JarvisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = QuantumViolet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = report.topic,
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricBlue,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onSpeakReport("${report.topic}. ${report.summary}") }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = strings.speakResponse, tint = CyanGlow)
                        }
                        IconButton(onClick = { onDeleteReport(report.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = TextMuted)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(report.summary, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)

                    if (report.opportunities.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(strings.opportunities, style = MaterialTheme.typography.labelLarge, color = EmeraldTelemetry)
                        report.opportunities.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = TextSecondary) }
                    }
                    if (report.risks.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(strings.risks, style = MaterialTheme.typography.labelLarge, color = AmberAlert)
                        report.risks.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = TextSecondary) }
                    }
                    if (report.nextSteps.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(strings.nextSteps, style = MaterialTheme.typography.labelLarge, color = CyanGlow)
                        report.nextSteps.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = TextSecondary) }
                    }
                }
            }
        }
    }
}
