package com.example.ui.screens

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.JarvisAiService
import com.example.core.UiState
import com.example.data.ActivityLog
import com.example.data.StorageSyncStatus
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.JarvisGlassCard
import com.example.ui.components.JarvisModuleTopBar
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldTelemetry
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityHistoryScreen(
    strings: AppStrings,
    activitiesState: UiState<List<ActivityLog>>,
    onDeleteActivity: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()
    val modules = remember(activities) {
        listOf("ALL") + activities.map { it.module }.distinct()
    }
    val filtered = remember(activities, selectedFilter) {
        if (selectedFilter == "ALL") activities else activities.filter { it.module == selectedFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        JarvisModuleTopBar(title = strings.activity, onBack = onBack)

        FlowRow(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            modules.forEach { mod ->
                FilterChip(
                    selected = selectedFilter == mod,
                    onClick = { selectedFilter = mod },
                    label = { Text(mod) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(strings.emptyStateTitle, color = TextMuted)
                    }
                }
            }
            items(filtered, key = { it.id }) { act ->
                val timeStr = remember(act.createdAtMillis) {
                    if (act.createdAtMillis > 0L) {
                        SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date(act.createdAtMillis))
                    } else {
                        ""
                    }
                }
                JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(act.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${act.module} • $timeStr", style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                            if (act.detail.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(act.detail, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        IconButton(onClick = { onDeleteActivity(act.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndIntegrationsScreen(
    strings: AppStrings,
    userName: String,
    language: AppLanguage,
    voiceName: String,
    autoSpeak: Boolean,
    syncStatus: StorageSyncStatus,
    isSyncing: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectVoice: (String) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onSyncCollections: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        JarvisModuleTopBar(title = strings.settings, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Local Commander Workspace Card (No login required)
            item {
                JarvisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = ElectricBlue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(userName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(strings.localProfileSubtitle, style = MaterialTheme.typography.bodyMedium, color = CyanGlow)
                        }
                    }
                }
            }

            // Language & Voice Settings
            item {
                JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = CyanGlow)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = lang == language,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.nativeLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlue.copy(alpha = 0.22f),
                                    selectedLabelColor = ElectricBlue
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(strings.voiceProfileLabel, style = MaterialTheme.typography.titleMedium, color = CyanGlow)
                    Text(strings.ttsPoweredBy, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JarvisAiService.AVAILABLE_VOICES.forEach { voice ->
                            FilterChip(
                                selected = voice == voiceName,
                                onClick = { onSelectVoice(voice) },
                                label = { Text(voice) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = QuantumViolet.copy(alpha = 0.28f),
                                    selectedLabelColor = CyanGlow
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.autoSpeakLabel, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        Switch(
                            checked = autoSpeak,
                            onCheckedChange = onToggleAutoSpeak,
                            colors = SwitchDefaults.colors(checkedThumbColor = VoidBlack, checkedTrackColor = ElectricBlue)
                        )
                    }
                }
            }

            // Integrations Transparency Panel
            item {
                JarvisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = QuantumViolet) {
                    Text(strings.integrationsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(strings.noFakeIntegrationNote, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))

                    IntegrationStatusRow("Firebase AI Logic (gemini-3.8-flash)", true, strings.activeConnected)
                    IntegrationStatusRow("Gemini TTS Engine (gemini-3.8-flash-tts)", true, strings.activeConnected)
                    IntegrationStatusRow(
                        "Room SQLite Database (On-Device)",
                        true,
                        if (syncStatus.isPending) strings.localStorageSaving else strings.localStorageReady
                    )
                    IntegrationStatusRow("Android SpeechRecognizer & AlarmManager", true, strings.activeConnected)
                    IntegrationStatusRow("Google Calendar / Gmail External Sync", false, strings.requiresConfig)
                    IntegrationStatusRow("Slack / Notion / Smart Home Webhooks", false, strings.requiresConfig)

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSyncCollections,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_sync_collections_button")
                    ) {
                        Icon(
                            imageVector = if (syncStatus.isPending) Icons.Default.Storage else Icons.Default.Refresh,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(strings.initStarterData, color = ElectricBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun IntegrationStatusRow(name: String, connected: Boolean, badge: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = (if (connected) EmeraldTelemetry else AmberAlert).copy(alpha = 0.1f),
        border = BorderStroke(1.dp, (if (connected) EmeraldTelemetry else AmberAlert).copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (connected) Icons.Default.CheckCircle else Icons.Default.Key,
                contentDescription = null,
                tint = if (connected) EmeraldTelemetry else AmberAlert,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (connected) EmeraldTelemetry else AmberAlert
                )
            }
        }
    }
}
