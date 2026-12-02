package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.StorageSyncStatus
import com.example.data.TaskItem
import com.example.data.TaskPriority
import com.example.localization.AppStrings
import com.example.ui.components.JarvisModuleTopBar
import com.example.ui.components.TaskEditorDialog
import com.example.ui.components.TasksPanel
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.VoidBlack

@Composable
fun TasksScreen(
    strings: AppStrings,
    tasksState: UiState<List<TaskItem>>,
    syncStatus: StorageSyncStatus,
    isSyncing: Boolean,
    onSyncNow: () -> Unit,
    onAddTask: (String, String, String, String, String) -> Unit,
    onUpdateTask: (TaskItem, String, String, String, String, String) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit,
    onClearCompleted: () -> Unit,
    onBack: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var prefillTitle by remember { mutableStateOf("") }
    var prefillPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }

    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val completedCount = remember(tasks) { tasks.count { it.completed } }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    prefillTitle = ""
                    prefillPriority = TaskPriority.MEDIUM
                    showCreateDialog = true
                },
                containerColor = ElectricBlue,
                contentColor = VoidBlack,
                modifier = Modifier.testTag("add_task_fab")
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
            JarvisModuleTopBar(
                title = strings.tasks,
                onBack = onBack,
                trailing = {
                    if (completedCount > 0) {
                        TextButton(
                            onClick = onClearCompleted,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_completed_tasks_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = strings.clearCompleted,
                                tint = AmberAlert,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                strings.clearCompleted,
                                color = AmberAlert,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            )

            TasksPanel(
                strings = strings,
                tasksState = tasksState,
                syncStatus = syncStatus,
                isSyncing = isSyncing,
                onSyncNow = onSyncNow,
                onAddTask = onAddTask,
                onToggleTask = onToggleTask,
                onEditTask = { editingTask = it },
                onDeleteTask = onDeleteTask,
                onOpenFullCreateDialog = { title, priority ->
                    prefillTitle = title
                    prefillPriority = priority
                    showCreateDialog = true
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showCreateDialog || editingTask != null) {
        val current = editingTask
        TaskEditorDialog(
            strings = strings,
            initialTask = current,
            prefillTitle = prefillTitle,
            prefillPriority = prefillPriority,
            onDismiss = {
                showCreateDialog = false
                editingTask = null
            },
            onSave = { title, desc, priority, category, dueDate ->
                if (current == null) {
                    onAddTask(title, desc, priority, category, dueDate)
                } else {
                    onUpdateTask(current, title, desc, priority, category, dueDate)
                }
                showCreateDialog = false
                editingTask = null
            }
        )
    }
}
