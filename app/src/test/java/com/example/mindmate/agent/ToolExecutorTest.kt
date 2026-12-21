package com.example.mindmate.agent

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ToolExecutorTest {

    private lateinit var taskRepo: InMemoryTaskRepository
    private lateinit var subjectRepo: InMemorySubjectRepository
    private lateinit var sessionRepo: InMemoryStudySessionRepository
    private var startedFocusMinutes: Int? = null
    private lateinit var executor: ToolExecutor

    private val zone = ZoneId.of("Africa/Cairo")

    @Before
    fun setup() {
        taskRepo = InMemoryTaskRepository()
        subjectRepo = InMemorySubjectRepository(taskRepo)
        taskRepo.subjectLookup = { subjectRepo.findById(it) }
        sessionRepo = InMemoryStudySessionRepository()
        startedFocusMinutes = null
        executor = ToolExecutor(
            userId = "student@example.com",
            subjectRepository = subjectRepo,
            taskRepository = taskRepo,
            studySessionRepository = sessionRepo,
            zoneId = zone,
            onStartFocus = { startedFocusMinutes = it }
        )
    }

    @Test
    fun createSubject_and_addTask_persistsTaskWithDueDate() = runTest {
        val subjectRes = executor.execute(
            ToolCall(AgentTools.CREATE_SUBJECT, mapOf("name" to "Math", "study_goal" to 85))
        )
        assertTrue(subjectRes.contains("Created subject 'Math'"))

        val dueIso = "2026-12-22T17:00:00+02:00"
        val taskRes = executor.execute(
            ToolCall(
                AgentTools.ADD_TASK,
                mapOf(
                    "subject" to "math",
                    "title" to "Chapter 3",
                    "priority" to "high",
                    "due_date" to dueIso
                )
            )
        )
        assertTrue(taskRes.contains("Added task 'Chapter 3'"))

        val tasks = taskRepo.allTasks()
        assertEquals(1, tasks.size)
        assertEquals("Chapter 3", tasks[0].title)
        assertEquals("High", tasks[0].priority)
        assertEquals(
            ZonedDateTime.parse(dueIso).toInstant().toEpochMilli(),
            tasks[0].dueDate
        )
    }

    @Test
    fun updateTaskStatus_marksTaskDone() = runTest {
        val subjectId = subjectRepo.add("student@example.com", "Physics", 80)
        val taskId = taskRepo.add(subjectId, "Lab Report", "Medium", null)

        val res = executor.execute(
            ToolCall(AgentTools.UPDATE_TASK_STATUS, mapOf("task_id" to taskId, "status" to "Done"))
        )
        assertTrue(res.contains("status to Done"))
        val updated = taskRepo.allTasks().first()
        assertEquals("Done", updated.status)
        assertTrue(updated.isDone)
    }

    @Test
    fun scheduleStudySession_validatesEndAfterStart() = runTest {
        subjectRepo.add("student@example.com", "Biology", 75)

        val badRes = executor.execute(
            ToolCall(
                AgentTools.SCHEDULE_STUDY_SESSION,
                mapOf(
                    "subject" to "Biology",
                    "start" to "2026-12-22T18:00:00+02:00",
                    "end" to "2026-12-22T17:00:00+02:00"
                )
            )
        )
        assertTrue(badRes.startsWith("Error:"))
        assertTrue(sessionRepo.allSessions().isEmpty())

        val okRes = executor.execute(
            ToolCall(
                AgentTools.SCHEDULE_STUDY_SESSION,
                mapOf(
                    "subject" to "Biology",
                    "start" to "2026-12-22T17:00:00+02:00",
                    "end" to "2026-12-22T18:30:00+02:00"
                )
            )
        )
        assertTrue(okRes.contains("Scheduled study session"))
        assertEquals(1, sessionRepo.allSessions().size)
    }

    @Test
    fun startFocus_invokesCallbackAndValidatesRange() = runTest {
        val badRes = executor.execute(ToolCall(AgentTools.START_FOCUS, mapOf("minutes" to 0)))
        assertTrue(badRes.startsWith("Error:"))

        val okRes = executor.execute(ToolCall(AgentTools.START_FOCUS, mapOf("minutes" to 25)))
        assertTrue(okRes.contains("25-minute"))
        assertEquals(25, startedFocusMinutes)
    }
}
