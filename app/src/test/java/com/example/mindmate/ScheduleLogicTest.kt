package com.example.mindmate

import com.example.mindmate.data.StudySession
import com.example.mindmate.data.Subject
import com.example.mindmate.data.SubjectWithTasks
import com.example.mindmate.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleLogicTest {

    private val zone = ZoneId.of("Africa/Cairo")

    @Test
    fun formatDateAndTimeMillis_formatsUsingProvidedZone() {
        val millis = ZonedDateTime.of(2026, 12, 22, 17, 30, 0, 0, zone)
            .toInstant()
            .toEpochMilli()

        assertEquals("Dec 22, 2026", ScheduleLogic.formatDateMillis(millis, zone))
        assertEquals("17:30", ScheduleLogic.formatTimeMillis(millis, zone))
        assertEquals("Dec 22, 17:30", ScheduleLogic.formatDateTimeMillis(millis, zone))
    }

    @Test
    fun isTaskOverdue_checksDueDateAndCompletionState() {
        val now = 1_000_000L
        val pastTask = Task(id = 1L, subjectId = 1L, title = "Past", dueDate = 900_000L, isDone = false, status = "Pending")
        val doneTask = pastTask.copy(isDone = true, status = "Done")
        val futureTask = pastTask.copy(dueDate = 1_100_000L)
        val noDueTask = pastTask.copy(dueDate = null)

        assertTrue(ScheduleLogic.isTaskOverdue(pastTask, now))
        assertFalse(ScheduleLogic.isTaskOverdue(doneTask, now))
        assertFalse(ScheduleLogic.isTaskOverdue(futureTask, now))
        assertFalse(ScheduleLogic.isTaskOverdue(noDueTask, now))
    }

    @Test
    fun buildSharePlanText_includesSubjectsTasksAndSessions() {
        val startMs = ZonedDateTime.of(2026, 12, 22, 17, 0, 0, 0, zone).toInstant().toEpochMilli()
        val endMs = ZonedDateTime.of(2026, 12, 22, 18, 30, 0, 0, zone).toInstant().toEpochMilli()
        val subject = Subject(id = 1L, name = "Math", studyGoal = 90, userId = "u@test.com")
        val task = Task(id = 10L, subjectId = 1L, title = "Problem Set", priority = "High", status = "Pending", dueDate = endMs)
        val session = StudySession(id = 5L, userId = "u@test.com", subjectId = 1L, startTime = startMs, endTime = endMs, status = "Scheduled")

        val text = ScheduleLogic.buildSharePlanText(
            userName = "Amir",
            subjectsWithTasks = listOf(SubjectWithTasks(subject, listOf(task))),
            sessions = listOf(session),
            zoneId = zone
        )

        assertTrue(text.contains("Amir's MindMate Study Plan"))
        assertTrue(text.contains("Math (0/1, 0%)"))
        assertTrue(text.contains("Problem Set"))
        assertTrue(text.contains("Dec 22, 2026"))
        assertTrue(text.contains("17:00-18:30"))
    }
}
