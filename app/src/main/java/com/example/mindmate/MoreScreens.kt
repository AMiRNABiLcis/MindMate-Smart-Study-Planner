package com.example.mindmate

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindmate.data.SubjectWithTasks
import com.example.mindmate.data.Task
import java.util.Calendar

private val Navy = Color(0xFF261D51)
private val Blue = Color(0xFF2196F3)
private val PageBg = Color(0xFFF8F9FA)
private val Pink = Color(0xFFD81B9A)

@Composable
private fun BackArrow(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clickable { onClick() },
        contentAlignment = Alignment.CenterStart
    ) {
        Icon(
            painter = painterResource(id = R.drawable.arrow_back),
            contentDescription = "Back",
            tint = Navy,
            modifier = Modifier.size(22.dp)
        )
    }
}

data class TaskWithSubject(
    val task: Task,
    val subjectName: String
)

@Composable
fun TasksHubScreen(
    subjectsWithTasks: List<SubjectWithTasks>,
    onToggleTask: (Task, Boolean) -> Unit = { _, _ -> },
    onUpdateTask: (Task) -> Unit = {},
    onDeleteTask: (Task) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val allTaskItems = remember(subjectsWithTasks) {
        subjectsWithTasks.flatMap { swt ->
            swt.tasks.map { task -> TaskWithSubject(task, swt.subject.name) }
        }.sortedByDescending { it.task.createdAt }
    }

    var selectedFilter by remember { mutableStateOf("All") }
    var editingTask by remember { mutableStateOf<Task?>(null) }

    val filteredTasks = remember(selectedFilter, allTaskItems) {
        when (selectedFilter) {
            "Pending" -> allTaskItems.filter { it.task.status == "Pending" || (!it.task.isDone && it.task.status != "In Progress") }
            "In Progress" -> allTaskItems.filter { it.task.status == "In Progress" }
            "Completed" -> allTaskItems.filter { it.task.isDone || it.task.status == "Done" }
            else -> allTaskItems
        }
    }

    if (editingTask != null) {
        EditTaskDialog(
            task = editingTask!!,
            onDismiss = { editingTask = null },
            onSave = { updatedTask ->
                onUpdateTask(updatedTask)
                editingTask = null
            },
            onDelete = { taskToDelete ->
                onDeleteTask(taskToDelete)
                editingTask = null
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBg)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text("All Tasks", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A))
        Spacer(Modifier.height(4.dp))
        val doneCount = allTaskItems.count { it.task.isDone || it.task.status == "Done" }
        Text(
            text = if (allTaskItems.isEmpty()) "No tasks added yet" else "$doneCount of ${allTaskItems.size} tasks completed",
            fontSize = 14.sp,
            color = Color(0xFF7A7A7A)
        )
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                "All" to allTaskItems.size,
                "Pending" to allTaskItems.count { it.task.status == "Pending" || (!it.task.isDone && it.task.status != "In Progress") },
                "In Progress" to allTaskItems.count { it.task.status == "In Progress" },
                "Completed" to allTaskItems.count { it.task.isDone || it.task.status == "Done" }
            )
            filters.forEach { (label, count) ->
                val selected = selectedFilter == label
                Surface(
                    modifier = Modifier
                        .clickable { selectedFilter = label },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) Color(0xFF284B6E) else Color.White,
                    border = BorderStroke(1.dp, if (selected) Color(0xFF284B6E) else Color(0xFFE0E0E0))
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$label ($count)",
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else Color(0xFF555555)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (filteredTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFEFEFEF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (allTaskItems.isEmpty()) "No tasks yet. Create a subject with tasks!" else "No tasks matching $selectedFilter",
                    fontSize = 14.sp,
                    color = Color(0xFF7A7A7A)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredTasks, key = { it.task.id }) { item ->
                    TaskCardItem(
                        item = item,
                        onToggle = { done -> onToggleTask(item.task, done) },
                        onClick = { editingTask = item.task }
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskCardItem(
    item: TaskWithSubject,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val task = item.task
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isDone,
                onCheckedChange = onToggle,
                colors = CheckboxDefaults.colors(
                    checkedColor = Color(0xFF2196F3),
                    uncheckedColor = Color(0xFF888888)
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (task.isDone) Color(0xFF888888) else Color(0xFF1A1A1A),
                    style = TextStyle(
                        textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFE8EAF6)
                    ) {
                        Text(
                            text = item.subjectName,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF3F51B5)
                        )
                    }

                    val (pBg, pFg) = when (task.priority) {
                        "High" -> Color(0xFFFFEBEE) to Color(0xFFD32F2F)
                        "Low" -> Color(0xFFE8F5E9) to Color(0xFF388E3C)
                        else -> Color(0xFFE3F2FD) to Color(0xFF1976D2)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = pBg
                    ) {
                        Text(
                            text = task.priority,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = pFg
                        )
                    }

                    val (sBg, sFg) = when (task.status) {
                        "Done" -> Color(0xFFE8F5E9) to Color(0xFF2E7D32)
                        "In Progress" -> Color(0xFFFFF3E0) to Color(0xFFE65100)
                        else -> Color(0xFFF5F5F5) to Color(0xFF616161)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = sBg
                    ) {
                        Text(
                            text = task.status,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = sFg
                        )
                    }
                }
                task.dueDate?.let { dueMillis ->
                    val overdue = ScheduleLogic.isTaskOverdue(task)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (overdue) "Overdue · ${ScheduleLogic.formatDateMillis(dueMillis)}"
                        else "Due ${ScheduleLogic.formatDateMillis(dueMillis)}",
                        fontSize = 11.sp,
                        fontWeight = if (overdue) FontWeight.Bold else FontWeight.Medium,
                        color = if (overdue) Color(0xFFD32F2F) else Color(0xFF546E7A)
                    )
                }
            }

            IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit task",
                    tint = Color(0xFF6BA4E7),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EditTaskDialog(
    task: Task,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit,
    onDelete: (Task) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(task.title) }
    var priority by remember { mutableStateOf(task.priority) }
    var status by remember { mutableStateOf(task.status) }
    var dueDate by remember { mutableStateOf(task.dueDate) }
    var titleError by remember { mutableStateOf(false) }

    val priorities = listOf("High", "Medium", "Low")
    val statuses = listOf("Pending", "In Progress", "Done")

    fun openDueDatePicker() {
        val cal = Calendar.getInstance().apply {
            dueDate?.let { timeInMillis = it }
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, day, 23, 59, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                dueDate = picked.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Task",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1A1A1A)
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError && it.isNotBlank()) titleError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Task Title") },
                    isError = titleError,
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                if (titleError) {
                    Text(
                        text = "Title cannot be empty",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("Priority", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A))
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    priorities.forEach { p ->
                        val selected = p == priority
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { priority = p },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) Color(0xFF2196F3) else Color(0xFFF0F4F8),
                            border = BorderStroke(1.dp, if (selected) Color(0xFF2196F3) else Color(0xFFCCCCCC))
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = p,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) Color.White else Color(0xFF333333)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("Status", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A))
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    statuses.forEach { s ->
                        val selected = s == status
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { status = s },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) Color(0xFF284B6E) else Color(0xFFF0F4F8),
                            border = BorderStroke(1.dp, if (selected) Color(0xFF284B6E) else Color(0xFFCCCCCC))
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) Color.White else Color(0xFF333333)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("Due Date", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A))
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { openDueDatePicker() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = dueDate?.let { ScheduleLogic.formatDateMillis(it) } ?: "Set due date",
                            fontSize = 13.sp
                        )
                    }
                    if (dueDate != null) {
                        TextButton(onClick = { dueDate = null }) {
                            Text("Clear", color = Color(0xFFD32F2F))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (Validators.validateTaskTitle(trimmed, "Title cannot be empty") != null) {
                        titleError = true
                    } else {
                        onSave(
                            task.copy(
                                title = trimmed,
                                priority = priority,
                                status = status,
                                isDone = status == "Done",
                                dueDate = dueDate
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6BA4E7))
            ) {
                Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onDelete(task) }) {
                    Text("Delete", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color(0xFF7A7A7A))
                }
            }
        }
    )
}

@Composable
fun SubjectDetailsScreen(
    data: SubjectWithTasks?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onViewTasks: () -> Unit,
    onNotes: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (data == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Subject not found", color = Color(0xFF7A7A7A))
        }
        return
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val pct = data.progressPercent
    val recent = data.tasks.filter { it.isDone }.sortedByDescending { it.createdAt }.take(3)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBg)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackArrow(onBack)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Edit subject", tint = Navy) }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, "Delete subject", tint = Color(0xFFD32F2F))
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF284B6E),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    data.subject.name, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    color = Color.White, maxLines = 1, modifier = Modifier.weight(1f)
                )
                Text("$pct%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            Text("Overview", fontWeight = FontWeight.Bold, color = Navy, fontSize = 16.sp)
            Text(
                "Tasks", fontWeight = FontWeight.Bold, color = Color(0xFF7B68C8), fontSize = 16.sp,
                modifier = Modifier.clickable { onViewTasks() }
            )
            Text(
                "Notes", fontWeight = FontWeight.Bold, color = Color(0xFF7B68C8), fontSize = 16.sp,
                modifier = Modifier.clickable { onNotes() }
            )
        }
        HorizontalDivider(Modifier.padding(top = 6.dp), color = Color(0xFFE0E0E0))

        Spacer(Modifier.height(16.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = Color.White
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
                        CircularProgressIndicator(
                            progress = { pct / 100f },
                            modifier = Modifier.fillMaxSize(),
                            color = Pink,
                            trackColor = Color(0xFFB9B9C9),
                            strokeWidth = 12.dp
                        )
                        Text("$pct%", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Pink)
                    }
                    Spacer(Modifier.width(20.dp))
                    Column {
                        Text("Completed", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Pink)
                        Text(
                            "${data.doneCount}/${data.tasks.size} Task",
                            fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Blue
                        )
                        val goal = data.subject.studyGoal
                        Text(
                            if (data.tasks.isNotEmpty() && pct >= goal) "Goal $goal% reached" else "Goal: $goal%",
                            fontSize = 14.sp, color = Color(0xFF7A7A7A)
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("Recent Activity", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
                Spacer(Modifier.height(10.dp))
                if (recent.isEmpty()) {
                    Text("No completed tasks yet.", fontSize = 14.sp, color = Color(0xFF7A7A7A))
                } else {
                    recent.forEach { t ->
                        Row(
                            modifier = Modifier.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp).clip(CircleShape).background(Pink),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(t.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Pink, maxLines = 1)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clickable { onViewTasks() },
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFF8AA8C7)),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("View All Tasks", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete subject?") },
            text = { Text("\"${data.subject.name}\" and its ${data.tasks.size} task(s) will be deleted.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete", color = Color(0xFFD32F2F))
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Avatar(name: String, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Color(0xFF284B6E)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().firstOrNull()?.uppercase() ?: "?",
            color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size / 2.4f).sp
        )
    }
}

@Composable
fun ProfileScreen(
    name: String,
    email: String,
    onMyInformation: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmLogout by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("My Profile", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Navy)
        Spacer(Modifier.height(16.dp))
        Avatar(name, 96)
        Spacer(Modifier.height(10.dp))
        Text(name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
        Text(email, fontSize = 14.sp, color = Color(0xFF7A7A7A))
        Spacer(Modifier.height(28.dp))

        ProfileRow("My Information", Navy, onMyInformation)
        Spacer(Modifier.height(12.dp))
        ProfileRow("Logout", Color(0xFFE53935)) { confirmLogout = true }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Log out?") },
            confirmButton = {
                TextButton(onClick = { confirmLogout = false; onLogout() }) { Text("Logout", color = Color(0xFFE53935)) }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileRow(label: String, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFD0D0D0))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = color)
            Text(">", fontSize = 18.sp, color = Color(0xFF9E9E9E))
        }
    }
}

@Composable
fun MyInformationScreen(
    name: String,
    email: String,
    onSaveName: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fullName by remember { mutableStateOf(name) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        BackArrow(onBack)
        Text("My Information", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Navy)
        Spacer(Modifier.height(24.dp))

        Text("Full name", fontWeight = FontWeight.Bold, color = Navy)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it; error = null; saved = false },
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))

        Text("Email", fontWeight = FontWeight.Bold, color = Navy)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = email,
            onValueChange = {},
            enabled = false,
            singleLine = true,
            trailingIcon = { Icon(Icons.Default.Lock, null) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(28.dp))

        Button(
            onClick = {
                val nameError = Validators.validateFullName(
                    fullName,
                    required = false,
                    tooShortMessage = "Name must be at least 3 characters"
                )
                if (nameError != null) error = nameError
                else { onSaveName(fullName); saved = true }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF558DE6))
        ) { Text("Save Changes", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        if (saved) {
            Spacer(Modifier.height(8.dp))
            Text("Saved", color = Color(0xFF2E7D32), fontSize = 14.sp)
        }
    }
}
