package com.focusmate.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.focusmate.app.data.local.entity.StudyTaskEntity
import com.focusmate.app.service.PermissionHelper
import com.focusmate.app.ui.viewmodel.FocusMateViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardScreen(viewModel: FocusMateViewModel, onQuickFocus: () -> Unit) {
    val summary by viewModel.dashboardSummary.collectAsState()
    val maxDayMinutes = (summary.weeklyMinutesByDay.maxOfOrNull { it.second } ?: 60).coerceAtLeast(30)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Today's Study Overview",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Study Time", "${summary.todayMinutes} min", Modifier.weight(1f))
                StatCard("Tasks Done", "${summary.todayCompletedTasks}", Modifier.weight(1f))
                StatCard("Streak", "${summary.currentStreakDays}d", Modifier.weight(1f))
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Weekly Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        summary.weeklyMinutesByDay.forEach { (dayLabel, minutes) ->
                            val fraction = (minutes.toFloat() / maxDayMinutes.toFloat()).coerceIn(0.06f, 1f)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 24.dp, height = (100 * fraction).dp)
                                        .background(
                                            color = if (minutes > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(dayLabel, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        item {
            Button(onClick = onQuickFocus, modifier = Modifier.fillMaxWidth()) {
                Text("Start Focus Session")
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TasksScreen(viewModel: FocusMateViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    var showCompleted by remember { mutableStateOf(false) }
    var dialogOpen by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<StudyTaskEntity?>(null) }

    val filtered = remember(tasks, showCompleted) {
        tasks.filter { it.isCompleted == showCompleted }
    }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Task Manager", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Button(
                onClick = {
                    editingTask = null
                    dialogOpen = true
                }
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("Add Task")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showCompleted,
                onClick = { showCompleted = false },
                label = { Text("Pending (${tasks.count { !it.isCompleted }})") }
            )
            FilterChip(
                selected = showCompleted,
                onClick = { showCompleted = true },
                label = { Text("Completed (${tasks.count { it.isCompleted }})") }
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { task ->
                val deadlineText = task.deadlineEpochMillis?.let { millis ->
                    val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                    "Due ${date.format(dateFormatter)}"
                } ?: "No deadline"

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.isCompleted,
                            onCheckedChange = { viewModel.toggleTaskCompletion(task) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${task.subject} · $deadlineText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                editingTask = task
                                dialogOpen = true
                            }
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit task")
                        }
                        IconButton(onClick = { viewModel.deleteTask(task) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete task")
                        }
                    }
                }
            }
        }
    }

    if (dialogOpen) {
        TaskEditorDialog(
            initialTask = editingTask,
            onDismiss = { dialogOpen = false },
            onSave = { title, subject, deadlineMillis ->
                viewModel.saveTask(title, subject, deadlineMillis, editingTask)
                dialogOpen = false
            }
        )
    }
}

@Composable
private fun TaskEditorDialog(
    initialTask: StudyTaskEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, deadlineMillis: Long?) -> Unit
) {
    var title by remember(initialTask) { mutableStateOf(initialTask?.title.orEmpty()) }
    var subject by remember(initialTask) { mutableStateOf(initialTask?.subject ?: "General") }
    var deadlineDaysOffset by remember(initialTask) { mutableStateOf<Int?>(null) }
    var selectedDeadlineMillis by remember(initialTask) { mutableStateOf(initialTask?.deadlineEpochMillis) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTask == null) "New Study Task" else "Edit Study Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Deadline", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Today", 1 to "Tomorrow", 3 to "+3 Days").forEach { (days, label) ->
                        FilterChip(
                            selected = deadlineDaysOffset == days,
                            onClick = {
                                deadlineDaysOffset = days
                                val millis = LocalDate.now()
                                    .plusDays(days.toLong())
                                    .atTime(20, 0)
                                    .atZone(ZoneId.systemDefault())
                                    .toInstant()
                                    .toEpochMilli()
                                selectedDeadlineMillis = millis
                            },
                            label = { Text(label) }
                        )
                    }
                }
                if (selectedDeadlineMillis != null) {
                    TextButton(
                        onClick = {
                            deadlineDaysOffset = null
                            selectedDeadlineMillis = null
                        }
                    ) {
                        Text("Clear deadline")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = { onSave(title, subject, selectedDeadlineMillis) }
            ) {
                Text(if (initialTask == null) "Create" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun FocusTimerScreen(viewModel: FocusMateViewModel) {
    val focusState by viewModel.focusState.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val pendingTasks = remember(tasks) { tasks.filter { !it.isCompleted } }

    var selectedMinutes by remember { mutableIntStateOf(25) }
    var customInput by remember { mutableStateOf("") }
    var enableBlocker by remember { mutableStateOf(true) }
    var selectedTaskTitle by remember { mutableStateOf<String?>(null) }

    val displaySeconds = if (focusState.isRunning) focusState.remainingSeconds else selectedMinutes * 60
    val totalSeconds = (if (focusState.isRunning) focusState.plannedMinutes else selectedMinutes) * 60
    val progress = if (totalSeconds > 0) displaySeconds.toFloat() / totalSeconds.toFloat() else 1f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Focus Timer", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(25, 45, 60).forEach { mins ->
                FilterChip(
                    selected = selectedMinutes == mins && customInput.isEmpty(),
                    enabled = !focusState.isRunning,
                    onClick = {
                        customInput = ""
                        selectedMinutes = mins
                    },
                    label = { Text("${mins}m") }
                )
            }
        }

        if (!focusState.isRunning) {
            OutlinedTextField(
                value = customInput,
                onValueChange = { input ->
                    val digits = input.filter { it.isDigit() }.take(3)
                    customInput = digits
                    digits.toIntOrNull()?.takeIf { it in 1..180 }?.let { selectedMinutes = it }
                },
                label = { Text("Custom minutes (1-180)") },
                singleLine = true
            )
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(210.dp)) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 10.dp
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format(Locale.US, "%02d:%02d", displaySeconds / 60, displaySeconds % 60),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                if (focusState.isRunning) {
                    Text(
                        text = if (focusState.isPaused) "Paused" else "Focusing",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!focusState.isRunning && pendingTasks.isNotEmpty()) {
            val nextTask = pendingTasks.first()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTaskTitle == nextTask.title,
                    onClick = {
                        selectedTaskTitle = if (selectedTaskTitle == nextTask.title) null else nextTask.title
                    },
                    label = { Text("Link: ${nextTask.title.take(26)}") }
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Block selected apps during session")
            Switch(
                checked = enableBlocker,
                enabled = !focusState.isRunning,
                onCheckedChange = { enableBlocker = it }
            )
        }

        if (!focusState.isRunning) {
            Button(
                onClick = { viewModel.startFocusSession(selectedMinutes, enableBlocker, selectedTaskTitle) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Start ${selectedMinutes}-Minute Session")
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { if (focusState.isPaused) viewModel.resumeFocusSession() else viewModel.pauseFocusSession() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (focusState.isPaused) "Resume" else "Pause")
                }
                OutlinedButton(
                    onClick = { viewModel.completeSessionEarly() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Finish & Save")
                }
                OutlinedButton(onClick = { viewModel.stopFocusSession() }) {
                    Text("Reset")
                }
            }
        }
    }
}

@Composable
fun AppBlockerScreen(viewModel: FocusMateViewModel, onStartSession: () -> Unit) {
    val context = LocalContext.current
    val apps by viewModel.installedApps.collectAsState()
    val blocked by viewModel.blockedPackages.collectAsState()
    val permissions by viewModel.permissions.collectAsState()

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("App Blocker", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Button(onClick = onStartSession) {
                Text("Start Focus")
            }
        }

        if (!permissions.accessibilityEnabled || !permissions.usageAccessGranted || !permissions.notificationsGranted) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Permissions & Privacy", fontWeight = FontWeight.SemiBold)
                    Text(
                        "FocusMate checks only the active app package name during a study session (canRetrieveWindowContent=false). " +
                            "Private data is never collected. If you decline permissions, the timer and task manager continue working normally.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!permissions.accessibilityEnabled) {
                            Button(onClick = { PermissionHelper.openAccessibilitySettings(context) }) {
                                Text("Enable Blocker")
                            }
                        }
                        if (!permissions.usageAccessGranted) {
                            OutlinedButton(onClick = { PermissionHelper.openUsageAccessSettings(context) }) {
                                Text("Usage Access")
                            }
                        }
                        if (!permissions.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                            ) {
                                Text("Notifications")
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "${blocked.size} distracting apps selected. All other apps remain unaffected.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(apps, key = { it.packageName }) { app ->
                val isSelected = blocked.contains(app.packageName)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.appName, fontWeight = FontWeight.Medium)
                            Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = isSelected,
                            onCheckedChange = { checked -> viewModel.toggleAppBlocked(app, checked) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressScreen(viewModel: FocusMateViewModel) {
    val sessions by viewModel.sessions.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val summary by viewModel.dashboardSummary.collectAsState()
    var range by remember { mutableStateOf("Weekly") }

    val cutoff = remember(range) {
        val today = LocalDate.now()
        when (range) {
            "Daily" -> today
            "Weekly" -> today.minusDays(6)
            else -> today.minusDays(29)
        }
    }

    val filteredSessions = remember(sessions, cutoff) {
        sessions.filter { session ->
            val parsed = runCatching { LocalDate.parse(session.dateKey) }.getOrNull()
            parsed != null && !parsed.isBefore(cutoff)
        }
    }
    val completedTasksInRange = remember(tasks, cutoff) {
        tasks.count { task ->
            task.isCompleted && task.completedAtMillis != null &&
                !Instant.ofEpochMilli(task.completedAtMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                    .isBefore(cutoff)
        }
    }
    val totalHours = filteredSessions.sumOf { it.actualMinutes } / 60.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Progress Reports", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Daily", "Weekly", "Monthly").forEach { option ->
                FilterChip(selected = range == option, onClick = { range = option }, label = { Text(option) })
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard("Focused Hours", String.format(Locale.US, "%.1fh", totalHours), Modifier.weight(1f))
            StatCard("Tasks Done", "$completedTasksInRange", Modifier.weight(1f))
            StatCard("Study Streak", "${summary.currentStreakDays}d", Modifier.weight(1f))
        }

        Text("Completed Sessions (${filteredSessions.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredSessions, key = { it.id }) { session ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(session.linkedTaskTitle ?: "Focus Session", fontWeight = FontWeight.Medium)
                            Text(session.dateKey, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${session.actualMinutes} min", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
