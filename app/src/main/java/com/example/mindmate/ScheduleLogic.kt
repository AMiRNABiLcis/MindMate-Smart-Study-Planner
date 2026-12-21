package com.example.mindmate

import com.example.mindmate.data.StudySession
import com.example.mindmate.data.SubjectWithTasks
import com.example.mindmate.data.Task
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object ScheduleLogic {

    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.US)

    fun formatDateMillis(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        dateFormatter.format(Instant.ofEpochMilli(millis).atZone(zoneId))

    fun formatTimeMillis(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        timeFormatter.format(Instant.ofEpochMilli(millis).atZone(zoneId))

    fun formatDateTimeMillis(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        dateTimeFormatter.format(Instant.ofEpochMilli(millis).atZone(zoneId))

    fun isTaskOverdue(task: Task, nowMillis: Long = System.currentTimeMillis()): Boolean =
        !task.isDone && task.status != "Done" && task.dueDate != null && task.dueDate < nowMillis

    fun buildSharePlanText(
        userName: String,
        subjectsWithTasks: List<SubjectWithTasks>,
        sessions: List<StudySession>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val subjectMap = subjectsWithTasks.associate { it.subject.id to it.subject.name }
        val header = if (userName.isBlank()) "MindMate Study Plan" else "$userName's MindMate Study Plan"
        return buildString {
            appendLine(header)
            appendLine("=".repeat(header.length))
            if (subjectsWithTasks.isEmpty()) {
                appendLine("No subjects yet.")
            } else {
                appendLine("Subjects & Tasks:")
                for (item in subjectsWithTasks) {
                    appendLine("- ${item.subject.name} (${item.doneCount}/${item.tasks.size}, ${item.progressPercent}%)")
                    for (task in item.tasks) {
                        val duePart = task.dueDate?.let { " | Due ${formatDateMillis(it, zoneId)}" }.orEmpty()
                        appendLine("  * [${task.status}] ${task.title} (${task.priority}$duePart)")
                    }
                }
            }
            if (sessions.isNotEmpty()) {
                appendLine()
                appendLine("Scheduled Study Sessions:")
                for (session in sessions) {
                    val subjectName = subjectMap[session.subjectId] ?: "Subject #${session.subjectId}"
                    val date = formatDateMillis(session.startTime, zoneId)
                    val start = formatTimeMillis(session.startTime, zoneId)
                    val end = formatTimeMillis(session.endTime, zoneId)
                    appendLine("- $subjectName: $date $start-$end [${session.status}]")
                }
            }
        }.trim()
    }
}
