package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.TaskEntity
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.i18n.LocalStrings
import com.example.i18n.formatShortDate
import com.example.i18n.priorityLabel
import com.example.i18n.taskStatusLabel
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AzureInfo
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.EmeraldProfit

@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    onSaveTask: (
        id: String?,
        title: String,
        description: String,
        priority: TaskPriority,
        status: TaskStatus,
        dueAtMillis: Long,
        reminderEnabled: Boolean,
        relatedCustomerName: String
    ) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TaskEntity?>(null) }
    var filterPriority by remember { mutableStateOf<TaskPriority?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission handled gracefully; WorkManager checks permission before notifying */ }

    val filtered = remember(tasks, filterPriority) {
        if (filterPriority == null) tasks
        else tasks.filter { it.priority == filterPriority!!.name }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = null
                    showForm = true
                },
                containerColor = ChampagneGold,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.newTask)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterPriority == null,
                        onClick = { filterPriority = null },
                        label = { Text(strings.all) }
                    )
                }
                items(TaskPriority.entries) { prio ->
                    FilterChip(
                        selected = filterPriority == prio,
                        onClick = { filterPriority = prio },
                        label = { Text(strings.priorityLabel(prio)) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyModuleState(
                    icon = Icons.Rounded.TaskAlt,
                    title = strings.noTasksTitle,
                    subtitle = strings.noTasksHint
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { task ->
                        val priority = TaskPriority.fromRaw(task.priority)
                        val prioColor = when (priority) {
                            TaskPriority.HIGH -> CrimsonExpense
                            TaskPriority.MEDIUM -> AmberWarning
                            TaskPriority.LOW -> AzureInfo
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = task.completed,
                                    onCheckedChange = { onToggleCompleted(task.id) },
                                    modifier = Modifier.testTag("task_check_${task.id}")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (task.description.isNotBlank()) {
                                        Text(
                                            text = task.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(strings.priorityLabel(priority), prioColor)
                                        StatusPill(
                                            label = formatShortDate(task.dueAtMillis),
                                            color = if (task.completed) EmeraldProfit else ChampagneGold
                                        )
                                        if (task.reminderEnabled) {
                                            Icon(
                                                Icons.Rounded.NotificationsActive,
                                                contentDescription = strings.reminderLabel,
                                                tint = ChampagneGold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = {
                                    editing = task
                                    showForm = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { onDeleteTask(task.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = CrimsonExpense)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        var title by remember { mutableStateOf(editing?.title ?: "") }
        var description by remember { mutableStateOf(editing?.description ?: "") }
        var priority by remember { mutableStateOf(TaskPriority.fromRaw(editing?.priority)) }
        var status by remember { mutableStateOf(TaskStatus.fromRaw(editing?.status)) }
        var dueAtMillis by remember {
            mutableLongStateOf(editing?.dueAtMillis ?: (System.currentTimeMillis() + 3_600_000L))
        }
        var reminderEnabled by remember { mutableStateOf(editing?.reminderEnabled ?: true) }
        var customerName by remember { mutableStateOf(editing?.relatedCustomerName ?: "") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editing == null) strings.newTask else strings.edit) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; error = null },
                        label = { Text("${strings.titleLabel} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.notesLabel) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text(strings.customerName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TaskPriority.entries) { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(strings.priorityLabel(p)) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TaskStatus.entries) { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(strings.taskStatusLabel(st)) }
                            )
                        }
                    }
                    Text("${strings.dueDateLabel}: ${formatShortDate(dueAtMillis)}", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = false,
                            onClick = { dueAtMillis = System.currentTimeMillis() + 3_600_000L },
                            label = { Text(strings.dueToday) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { dueAtMillis = System.currentTimeMillis() + 86_400_000L },
                            label = { Text(strings.dueTomorrow) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { dueAtMillis = System.currentTimeMillis() + 7 * 86_400_000L },
                            label = { Text(strings.dueNextWeek) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.reminderLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enabled ->
                                reminderEnabled = enabled
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            }
                        )
                    }
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            error = strings.validationRequired
                        } else {
                            onSaveTask(editing?.id, title, description, priority, status, dueAtMillis, reminderEnabled, customerName)
                            showForm = false
                        }
                    },
                    modifier = Modifier.testTag("save_task_button")
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) { Text(strings.cancel) }
            }
        )
    }
}
