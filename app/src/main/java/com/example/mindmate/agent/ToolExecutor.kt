package com.example.mindmate.agent

import com.example.mindmate.data.FocusRepository
import com.example.mindmate.data.StudySession
import com.example.mindmate.data.StudySessionRepository
import com.example.mindmate.data.SubjectRepository
import com.example.mindmate.data.TaskRepository
import com.example.mindmate.startOfDay
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Executes [ToolCall] requests from the LLM against MindMate's data repositories.
 * Returns a clear human-readable result or error string for the LLM.
 */
class ToolExecutor(
    private val userId: String,
    private val subjectRepository: SubjectRepository,
    private val taskRepository: TaskRepository,
    private val studySessionRepository: StudySessionRepository,
    private val focusRepository: FocusRepository? = null,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val onStartFocus: suspend (Int) -> Unit = {}
) {

    suspend fun execute(call: ToolCall): String = when (call.name) {
        AgentTools.LIST_SUBJECTS -> listSubjects()
        AgentTools.CREATE_SUBJECT -> createSubject(call.arguments)
        AgentTools.ADD_TASK -> addTask(call.arguments)
        AgentTools.UPDATE_TASK_STATUS -> updateTaskStatus(call.arguments)
        AgentTools.DELETE_TASK -> deleteTask(call.arguments)
        AgentTools.SCHEDULE_STUDY_SESSION -> scheduleStudySession(call.arguments)
        AgentTools.GET_PROGRESS -> getProgress()
        AgentTools.START_FOCUS -> startFocus(call.arguments)
        else -> "Error: Unknown tool '${call.name}'."
    }

    private suspend fun listSubjects(): String {
        val subjects = subjectRepository.observeWithTasks(userId).first()
        if (subjects.isEmpty()) {
            return "No subjects found. Use create_subject to add one."
        }
        return buildString {
            appendLine("Subjects (${subjects.size}):")
            for (item in subjects) {
                val s = item.subject
                appendLine("- ${s.name} (id=${s.id}, goal=${s.studyGoal}%, progress=${item.progressPercent}%, tasks=${item.doneCount}/${item.tasks.size})")
                for (t in item.tasks) {
                    val due = t.dueDate?.let { ", due=${formatEpoch(it)}" }.orEmpty()
                    appendLine("  * Task id=${t.id}: '${t.title}' [${t.priority}, ${t.status}$due]")
                }
            }
        }.trim()
    }

    private suspend fun createSubject(args: Map<String, Any?>): String {
        val name = args.stringArg("name")?.trim()
        if (name.isNullOrBlank()) {
            return "Error: 'name' is required to create a subject."
        }
        val goal = args.intArg("study_goal")
            ?: return "Error: 'study_goal' (integer 1-100) is required."
        if (goal !in 1..100) {
            return "Error: 'study_goal' must be between 1 and 100 (got $goal)."
        }

        val existing = subjectRepository.observeWithTasks(userId).first()
            .firstOrNull { it.subject.name.equals(name, ignoreCase = true) }
        if (existing != null) {
            return "Error: Subject '${existing.subject.name}' already exists (id=${existing.subject.id})."
        }

        val id = subjectRepository.add(userId = userId, name = name, goal = goal)
        return "Created subject '$name' (id=$id) with study goal $goal%."
    }

    private suspend fun addTask(args: Map<String, Any?>): String {
        val subjectName = args.stringArg("subject")?.trim()
        if (subjectName.isNullOrBlank()) {
            return "Error: 'subject' is required."
        }
        val title = args.stringArg("title")?.trim()
        if (title.isNullOrBlank()) {
            return "Error: 'title' is required."
        }
        val rawPriority = args.stringArg("priority")?.trim() ?: "Medium"
        val priority = normalizePriority(rawPriority)
            ?: return "Error: Invalid priority '$rawPriority'. Must be High, Medium, or Low."

        val rawDueDate = args.stringArg("due_date")?.trim()
        val dueDateMillis = if (!rawDueDate.isNullOrEmpty()) {
            parseTimestamp(rawDueDate)
                ?: return "Error: Could not parse due_date '$rawDueDate'. Use ISO-8601 format."
        } else {
            null
        }

        val subjects = subjectRepository.observeWithTasks(userId).first()
        val match = subjects.firstOrNull { it.subject.name.equals(subjectName, ignoreCase = true) }
            ?: return if (subjects.isEmpty()) {
                "Error: Subject '$subjectName' not found and no subjects exist yet. Create a subject first."
            } else {
                val available = subjects.joinToString(", ") { it.subject.name }
                "Error: Subject '$subjectName' not found. Available subjects: $available."
            }

        val taskId = taskRepository.add(
            subjectId = match.subject.id,
            title = title,
            priority = priority,
            dueDate = dueDateMillis
        )
        val dueSuffix = dueDateMillis?.let { ", due ${formatEpoch(it)}" }.orEmpty()
        return "Added task '$title' (id=$taskId) to '${match.subject.name}' with priority $priority$dueSuffix."
    }

    private suspend fun updateTaskStatus(args: Map<String, Any?>): String {
        val taskId = args.longArg("task_id")
            ?: return "Error: 'task_id' (integer) is required."
        val rawStatus = args.stringArg("status")?.trim()
            ?: return "Error: 'status' is required."
        val status = normalizeStatus(rawStatus)
            ?: return "Error: Invalid status '$rawStatus'. Must be Pending, In Progress, or Done."

        val tasks = taskRepository.observeAll(userId).first()
        val match = tasks.firstOrNull { it.task.id == taskId }
            ?: return "Error: Task with id $taskId not found."

        val updated = match.task.copy(status = status, isDone = status == "Done")
        taskRepository.update(updated)
        return "Updated task '${updated.title}' (id=$taskId) status to $status."
    }

    private suspend fun deleteTask(args: Map<String, Any?>): String {
        val taskId = args.longArg("task_id")
            ?: return "Error: 'task_id' (integer) is required."

        val tasks = taskRepository.observeAll(userId).first()
        val match = tasks.firstOrNull { it.task.id == taskId }
            ?: return "Error: Task with id $taskId not found."

        taskRepository.delete(match.task)
        return "Deleted task '${match.task.title}' (id=$taskId)."
    }

    private suspend fun scheduleStudySession(args: Map<String, Any?>): String {
        val subjectName = args.stringArg("subject")?.trim()
        if (subjectName.isNullOrBlank()) {
            return "Error: 'subject' is required."
        }
        val rawStart = args.stringArg("start")?.trim()
            ?: return "Error: 'start' timestamp is required."
        val rawEnd = args.stringArg("end")?.trim()
            ?: return "Error: 'end' timestamp is required."

        val startMs = parseTimestamp(rawStart)
            ?: return "Error: Could not parse start time '$rawStart'. Use ISO-8601 format."
        val endMs = parseTimestamp(rawEnd)
            ?: return "Error: Could not parse end time '$rawEnd'. Use ISO-8601 format."

        if (endMs <= startMs) {
            return "Error: Study session end time must be after start time."
        }

        val subjects = subjectRepository.observeWithTasks(userId).first()
        val match = subjects.firstOrNull { it.subject.name.equals(subjectName, ignoreCase = true) }
            ?: return if (subjects.isEmpty()) {
                "Error: Subject '$subjectName' not found and no subjects exist yet."
            } else {
                val available = subjects.joinToString(", ") { it.subject.name }
                "Error: Subject '$subjectName' not found. Available subjects: $available."
            }

        val sessionId = studySessionRepository.add(
            StudySession(
                userId = userId,
                subjectId = match.subject.id,
                startTime = startMs,
                endTime = endMs,
                status = "Scheduled"
            )
        )
        return "Scheduled study session (id=$sessionId) for '${match.subject.name}' from ${formatEpoch(startMs)} to ${formatEpoch(endMs)}."
    }

    private suspend fun getProgress(): String {
        val subjects = subjectRepository.observeWithTasks(userId).first()
        val totalTasks = subjects.sumOf { it.tasks.size }
        val doneTasks = subjects.sumOf { it.doneCount }
        val overallPercent = if (totalTasks == 0) 0 else doneTasks * 100 / totalTasks
        val focusToday = focusRepository?.observeCompletedSince(userId, startOfDay())?.first() ?: 0

        return buildString {
            appendLine("Overall progress: $doneTasks/$totalTasks tasks completed ($overallPercent%).")
            appendLine("Focus sessions completed today: $focusToday.")
            if (subjects.isEmpty()) {
                append("No subjects created yet.")
            } else {
                appendLine("Per-subject breakdown:")
                for (item in subjects) {
                    appendLine("- ${item.subject.name}: ${item.doneCount}/${item.tasks.size} (${item.progressPercent}%, goal=${item.subject.studyGoal}%)")
                }
            }
        }.trim()
    }

    private suspend fun startFocus(args: Map<String, Any?>): String {
        val minutes = args.intArg("minutes")
            ?: return "Error: 'minutes' (integer) is required."
        if (minutes !in 1..180) {
            return "Error: Focus duration must be between 1 and 180 minutes (got $minutes)."
        }
        onStartFocus(minutes)
        return "Started a $minutes-minute focus session."
    }

    internal fun parseTimestamp(raw: String): Long? {
        raw.toLongOrNull()?.let { return it }
        return runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { ZonedDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(raw).atZone(zoneId).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { LocalDate.parse(raw).atStartOfDay(zoneId).toInstant().toEpochMilli() }.getOrNull()
    }

    private fun formatEpoch(millis: Long): String =
        DISPLAY_FORMATTER.format(Instant.ofEpochMilli(millis).atZone(zoneId))

    private fun normalizePriority(raw: String): String? = when (raw.lowercase()) {
        "high" -> "High"
        "medium" -> "Medium"
        "low" -> "Low"
        else -> null
    }

    private fun normalizeStatus(raw: String): String? = when (raw.lowercase()) {
        "pending" -> "Pending"
        "in progress", "in_progress", "inprogress" -> "In Progress"
        "done", "completed" -> "Done"
        else -> null
    }

    private fun Map<String, Any?>.stringArg(key: String): String? =
        this[key]?.toString()

    private fun Map<String, Any?>.intArg(key: String): Int? = when (val v = this[key]) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull()
        else -> null
    }

    private fun Map<String, Any?>.longArg(key: String): Long? = when (val v = this[key]) {
        is Number -> v.toLong()
        is String -> v.toLongOrNull()
        else -> null
    }

    companion object {
        private val DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    }
}
