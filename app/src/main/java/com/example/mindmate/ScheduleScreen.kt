package com.example.mindmate

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CalendarContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.mindmate.data.StudySession
import com.example.mindmate.data.SubjectWithTasks
import java.util.Calendar

@Composable
fun ScheduleScreen(
    userName: String,
    subjectsWithTasks: List<SubjectWithTasks>,
    sessions: List<StudySession>,
    onScheduleSession: (subjectId: Long, startTime: Long, endTime: Long) -> Unit,
    onUpdateStatus: (StudySession, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val subjectNames = remember(subjectsWithTasks) {
        subjectsWithTasks.associate { it.subject.id to it.subject.name }
    }
    var showAddDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun shareStudyPlan() {
        val summary = ScheduleLogic.buildSharePlanText(
            userName = userName,
            subjectsWithTasks = subjectsWithTasks,
            sessions = sessions
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "MindMate Study Plan")
            putExtra(Intent.EXTRA_TEXT, summary)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Study Plan"))
    }

    fun exportToCalendar(session: StudySession) {
        val subjectName = subjectNames[session.subjectId] ?: "Study Session"
        val calendarIntent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "Study: $subjectName")
            putExtra(CalendarContract.Events.DESCRIPTION, "MindMate scheduled study session ($subjectName)")
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, session.startTime)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, session.endTime)
        }
        runCatching { context.startActivity(calendarIntent) }
            .onFailure {
                Toast.makeText(context, "No calendar app available", Toast.LENGTH_SHORT).show()
            }
    }

    if (showAddDialog) {
        AddStudySessionDialog(
            subjectsWithTasks = subjectsWithTasks,
            onDismiss = { showAddDialog = false },
            onConfirm = { subjectId, subjectName, startTime, endTime ->
                requestNotificationsIfNeeded()
                onScheduleSession(subjectId, startTime, endTime)
                val triggerAt = (startTime - 15 * 60_000L).coerceAtLeast(startTime)
                ReminderScheduler.scheduleReminder(
                    context = context,
                    uniqueWorkName = "session_${subjectId}_$startTime",
                    title = "Study Session: $subjectName",
                    message = "Scheduled from ${ScheduleLogic.formatTimeMillis(startTime)} to ${ScheduleLogic.formatTimeMillis(endTime)}",
                    triggerAtMillis = triggerAt
                )
                showAddDialog = false
                Toast.makeText(context, "Study session scheduled", Toast.LENGTH_SHORT).show()
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8F9FA))
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Study Schedule",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A)
                )
                Text(
                    text = "${sessions.size} session(s) planned",
                    fontSize = 13.sp,
                    color = Color(0xFF7A7A7A)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { shareStudyPlan() },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share plan", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", fontSize = 13.sp)
                }
                Button(
                    onClick = {
                        if (subjectsWithTasks.isEmpty()) {
                            Toast.makeText(context, "Add a subject first", Toast.LENGTH_SHORT).show()
                        } else {
                            showAddDialog = true
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF284B6E)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Schedule", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", fontSize = 13.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFEFEFEF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No study sessions scheduled yet. Tap + New to plan one!",
                    fontSize = 14.sp,
                    color = Color(0xFF7A7A7A)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sessions, key = { it.id }) { session ->
                    val subjectName = subjectNames[session.subjectId] ?: "Subject"
                    StudySessionCard(
                        subjectName = subjectName,
                        session = session,
                        onStatusChange = { newStatus ->
                            onUpdateStatus(session, newStatus)
                            if (newStatus != "Scheduled") {
                                ReminderScheduler.cancelReminder(
                                    context,
                                    "session_${session.subjectId}_${session.startTime}"
                                )
                            }
                        },
                        onAddToCalendar = { exportToCalendar(session) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudySessionCard(
    subjectName: String,
    session: StudySession,
    onStatusChange: (String) -> Unit,
    onAddToCalendar: () -> Unit
) {
    val statuses = listOf("Scheduled", "Completed", "Cancelled")
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subjectName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1A1A)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${ScheduleLogic.formatDateMillis(session.startTime)} · ${ScheduleLogic.formatTimeMillis(session.startTime)} - ${ScheduleLogic.formatTimeMillis(session.endTime)}",
                        fontSize = 13.sp,
                        color = Color(0xFF546E7A)
                    )
                }
                IconButton(onClick = onAddToCalendar) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = "Export to Calendar",
                        tint = Color(0xFF2196F3)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statuses.forEach { st ->
                    val selected = session.status == st
                    val bgColor = when {
                        selected && st == "Completed" -> Color(0xFF2E7D32)
                        selected && st == "Cancelled" -> Color(0xFFD32F2F)
                        selected -> Color(0xFF284B6E)
                        else -> Color(0xFFF5F5F5)
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onStatusChange(st) },
                        shape = RoundedCornerShape(8.dp),
                        color = bgColor
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = st,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else Color(0xFF424242)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddStudySessionDialog(
    subjectsWithTasks: List<SubjectWithTasks>,
    onDismiss: () -> Unit,
    onConfirm: (subjectId: Long, subjectName: String, startTime: Long, endTime: Long) -> Unit
) {
    val context = LocalContext.current
    var selectedSubjectId by remember {
        mutableStateOf(subjectsWithTasks.firstOrNull()?.subject?.id ?: -1L)
    }
    val initialDate = remember { Calendar.getInstance() }
    var year by remember { mutableIntStateOf(initialDate.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(initialDate.get(Calendar.MONTH)) }
    var day by remember { mutableIntStateOf(initialDate.get(Calendar.DAY_OF_MONTH)) }
    var startHour by remember { mutableIntStateOf((initialDate.get(Calendar.HOUR_OF_DAY) + 1) % 24) }
    var startMinute by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf((initialDate.get(Calendar.HOUR_OF_DAY) + 2) % 24) }
    var endMinute by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun toMillis(hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Schedule Study Session",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1A1A1A)
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Subject", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjectsWithTasks.forEach { item ->
                        val selected = item.subject.id == selectedSubjectId
                        Surface(
                            modifier = Modifier.clickable {
                                selectedSubjectId = item.subject.id
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) Color(0xFF284B6E) else Color(0xFFF0F4F8),
                            border = BorderStroke(1.dp, if (selected) Color(0xFF284B6E) else Color(0xFFCCCCCC))
                        ) {
                            Text(
                                text = item.subject.name,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) Color.White else Color(0xFF333333)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text("Date", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                year = y
                                month = m
                                day = d
                                errorMessage = null
                            },
                            year,
                            month,
                            day
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(ScheduleLogic.formatDateMillis(toMillis(startHour, startMinute)))
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Start", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        startHour = h
                                        startMinute = m
                                        errorMessage = null
                                    },
                                    startHour,
                                    startMinute,
                                    true
                                ).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(String.format("%02d:%02d", startHour, startMinute))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("End", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        endHour = h
                                        endMinute = m
                                        errorMessage = null
                                    },
                                    endHour,
                                    endMinute,
                                    true
                                ).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(String.format("%02d:%02d", endHour, endMinute))
                        }
                    }
                }

                errorMessage?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val startMs = toMillis(startHour, startMinute)
                    val endMs = toMillis(endHour, endMinute)
                    val rangeError = Validators.validateTimeRange(startMs, endMs)
                    val subject = subjectsWithTasks.firstOrNull { it.subject.id == selectedSubjectId }?.subject
                    when {
                        subject == null -> errorMessage = "Select a subject"
                        rangeError != null -> errorMessage = rangeError
                        else -> onConfirm(subject.id, subject.name, startMs, endMs)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF284B6E))
            ) {
                Text("Schedule", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF7A7A7A))
            }
        }
    )
}
