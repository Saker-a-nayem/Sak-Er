package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.StorageSyncStatus
import com.example.data.TaskItem
import com.example.data.TaskPriority
import com.example.localization.AppStrings
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CrimsonCritical
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepSpaceNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldTelemetry
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksPanel(
    strings: AppStrings,
    tasksState: UiState<List<TaskItem>>,
    syncStatus: StorageSyncStatus,
    isSyncing: Boolean,
    onSyncNow: () -> Unit,
    onAddTask: (title: String, description: String, priority: String, category: String, dueDate: String) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit,
    onOpenFullCreateDialog: (prefillTitle: String, prefillPriority: TaskPriority) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var priorityFilter by remember { mutableStateOf<TaskPriority?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val completedCount by remember(tasks) { derivedStateOf { tasks.count { it.completed } } }
    val openCount by remember(tasks) { derivedStateOf { tasks.size - completedCount } }
    val progressRatio by animateFloatAsState(
        targetValue = if (tasks.isEmpty()) 0f else completedCount.toFloat() / tasks.size.toFloat(),
        animationSpec = spring(),
        label = "tasks_progress"
    )

    val filteredTasks by remember(tasks, statusFilter, priorityFilter, searchQuery) {
        derivedStateOf {
            val byStatus = when (statusFilter) {
                "OPEN" -> tasks.filter { !it.completed }
                "DONE" -> tasks.filter { it.completed }
                else -> tasks
            }
            val byPriority = if (priorityFilter == null) {
                byStatus
            } else {
                byStatus.filter { it.priorityEnum == priorityFilter }
            }
            val query = searchQuery.trim()
            if (query.isEmpty()) {
                byPriority
            } else {
                byPriority.filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.description.contains(query, ignoreCase = true) ||
                        it.category.contains(query, ignoreCase = true)
                }
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            StorageStatusBanner(
                strings = strings,
                isPending = syncStatus.isPending || isSyncing,
                isBusy = isSyncing,
                onRefresh = onSyncNow,
                accent = CyanGlow,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            QuickAddTaskCard(
                strings = strings,
                onQuickAdd = { title, priority ->
                    val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    onAddTask(title, "", priority.name, "General", todayIso)
                },
                onOpenFullEditor = onOpenFullCreateDialog,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            AnimatedVisibility(visible = tasks.isNotEmpty()) {
                JarvisGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    glowColor = ElectricBlue,
                    cornerRadius = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.openTasks}: $openCount",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanGlow
                        )
                        Text(
                            text = "${strings.completedLabel}: $completedCount/${tasks.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldTelemetry
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        color = EmeraldTelemetry,
                        trackColor = DeepSpaceNavy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchTasksHint, color = TextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CyanGlow) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = strings.cancel, tint = TextMuted)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = ElectricBlue.copy(alpha = 0.28f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = ElectricBlue
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("task_search_input")
            )

            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "${strings.filterAll} (${tasks.size})",
                    "OPEN" to "${strings.filterOpen} ($openCount)",
                    "DONE" to "${strings.filterDone} ($completedCount)"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue.copy(alpha = 0.2f),
                            selectedLabelColor = ElectricBlue,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("task_filter_$key")
                    )
                }
            }

            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = priorityFilter == null,
                    onClick = { priorityFilter = null },
                    label = { Text(strings.priorityFilterAll, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanGlow.copy(alpha = 0.2f),
                        selectedLabelColor = CyanGlow,
                        labelColor = TextMuted
                    ),
                    modifier = Modifier.testTag("task_priority_filter_ALL")
                )
                TaskPriority.entries.forEach { prio ->
                    val label = priorityLabel(prio, strings)
                    val accent = priorityColor(prio)
                    FilterChip(
                        selected = priorityFilter == prio,
                        onClick = { priorityFilter = if (priorityFilter == prio) null else prio },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.2f),
                            selectedLabelColor = accent,
                            labelColor = TextMuted
                        ),
                        modifier = Modifier.testTag("task_priority_filter_${prio.name}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tasks_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tasksState) {
                    is UiState.Loading -> {
                        item {
                            JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = ElectricBlue,
                                        strokeWidth = 2.5.dp
                                    )
                                    Text(strings.localStorageSaving, color = CyanGlow)
                                }
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            JarvisGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                glowColor = CrimsonCritical
                            ) {
                                Text(tasksState.message, color = CrimsonCritical)
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = onSyncNow,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.initStarterData)
                                }
                            }
                        }
                    }

                    is UiState.Success -> {
                        if (filteredTasks.isEmpty()) {
                            item {
                                JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TaskAlt,
                                            contentDescription = null,
                                            tint = ElectricBlue
                                        )
                                        Text(strings.emptyStateTitle, color = TextMuted)
                                    }
                                }
                            }
                        }

                        items(filteredTasks, key = { it.id }) { task ->
                            TaskRowCard(
                                strings = strings,
                                task = task,
                                onToggle = { onToggleTask(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddTaskCard(
    strings: AppStrings,
    onQuickAdd: (title: String, priority: TaskPriority) -> Unit,
    onOpenFullEditor: (prefillTitle: String, prefillPriority: TaskPriority) -> Unit,
    modifier: Modifier = Modifier
) {
    var quickTitle by remember { mutableStateOf("") }
    var quickPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }

    fun submitQuickTask() {
        val cleaned = quickTitle.trim().take(TaskItem.MAX_TITLE_LENGTH)
        if (cleaned.isNotEmpty()) {
            onQuickAdd(cleaned, quickPriority)
            quickTitle = ""
        }
    }

    JarvisGlassCard(
        modifier = modifier,
        glowColor = CyanGlow,
        cornerRadius = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = quickTitle,
                onValueChange = { quickTitle = it.take(TaskItem.MAX_TITLE_LENGTH) },
                placeholder = { Text(strings.quickAddTaskHint, color = TextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submitQuickTask() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = ElectricBlue.copy(alpha = 0.3f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = ElectricBlue
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_add_task_input")
            )
            IconButton(
                onClick = { onOpenFullEditor(quickTitle.trim(), quickPriority) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("quick_add_task_expand")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = strings.editTask,
                    tint = CyanGlow
                )
            }
            FilledIconButton(
                onClick = { submitQuickTask() },
                enabled = quickTitle.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ElectricBlue,
                    contentColor = VoidBlack,
                    disabledContainerColor = ElectricBlue.copy(alpha = 0.25f),
                    disabledContentColor = TextMuted
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("quick_add_task_submit")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.add)
            }
        }

        Spacer(Modifier.height(6.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.Center
        ) {
            TaskPriority.entries.forEach { prio ->
                val accent = priorityColor(prio)
                FilterChip(
                    selected = quickPriority == prio,
                    onClick = { quickPriority = prio },
                    label = { Text(priorityLabel(prio, strings), style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.22f),
                        selectedLabelColor = accent,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("quick_add_priority_${prio.name}")
                )
            }
        }
    }
}

@Composable
fun TaskRowCard(
    strings: AppStrings,
    task: TaskItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prioColor = priorityColor(task.priorityEnum)
    val prioLabel = priorityLabel(task.priorityEnum, strings)

    JarvisGlassCard(
        modifier = modifier,
        glowColor = if (task.completed) EmeraldTelemetry else prioColor,
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.completed,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = EmeraldTelemetry,
                    uncheckedColor = ElectricBlue
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("task_toggle_${task.id}")
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (task.completed) TextMuted else TextPrimary,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = prioColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, prioColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = prioLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = prioColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(task.category, style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                    if (task.dueDate.isNotBlank()) {
                        Text(task.dueDate, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("task_edit_${task.id}")
            ) {
                Icon(Icons.Default.Edit, contentDescription = strings.editTask, tint = CyanGlow)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("task_delete_${task.id}")
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = strings.delete,
                    tint = CrimsonCritical.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    strings: AppStrings,
    initialTask: TaskItem?,
    prefillTitle: String = "",
    prefillPriority: TaskPriority = TaskPriority.MEDIUM,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, priority: String, category: String, dueDate: String) -> Unit
) {
    var title by remember(initialTask, prefillTitle) {
        mutableStateOf(initialTask?.title ?: prefillTitle)
    }
    var desc by remember(initialTask) { mutableStateOf(initialTask?.description.orEmpty()) }
    var priority by remember(initialTask, prefillPriority) {
        mutableStateOf(initialTask?.priorityEnum?.name ?: prefillPriority.name)
    }
    var category by remember(initialTask) {
        mutableStateOf(initialTask?.category?.ifBlank { "Work" } ?: "Work")
    }
    var dueDate by remember(initialTask) {
        mutableStateOf(
            initialTask?.dueDate?.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
                ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceNavy,
        title = {
            Text(
                text = if (initialTask == null) strings.tasks else strings.editTask,
                color = ElectricBlue
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(TaskItem.MAX_TITLE_LENGTH) },
                    label = { Text(strings.taskTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.testTag("task_dialog_title")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it.take(TaskItem.MAX_DESCRIPTION_LENGTH) },
                    label = { Text(strings.taskDescLabel) },
                    maxLines = 3,
                    modifier = Modifier.testTag("task_dialog_desc")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.take(TaskItem.MAX_CATEGORY_LENGTH) },
                    label = { Text(strings.taskCategoryLabel) },
                    singleLine = true,
                    modifier = Modifier.testTag("task_dialog_category")
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it.take(TaskItem.MAX_DUE_DATE_LENGTH) },
                    label = { Text(strings.taskDueDateLabel) },
                    singleLine = true,
                    modifier = Modifier.testTag("task_dialog_due")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { prio ->
                        FilterChip(
                            selected = priority == prio.name,
                            onClick = { priority = prio.name },
                            label = { Text(priorityLabel(prio, strings)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = priorityColor(prio).copy(alpha = 0.22f),
                                selectedLabelColor = priorityColor(prio)
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, desc, priority, category, dueDate)
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = VoidBlack),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("task_dialog_save")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) { Text(strings.cancel) }
        }
    )
}

private fun priorityColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.HIGH -> AmberAlert
    TaskPriority.LOW -> EmeraldTelemetry
    TaskPriority.MEDIUM -> ElectricBlue
}

private fun priorityLabel(priority: TaskPriority, strings: AppStrings): String = when (priority) {
    TaskPriority.HIGH -> strings.priorityHigh
    TaskPriority.LOW -> strings.priorityLow
    TaskPriority.MEDIUM -> strings.priorityMedium
}
