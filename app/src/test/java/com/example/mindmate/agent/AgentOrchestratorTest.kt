package com.example.mindmate.agent

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class AgentOrchestratorTest {

    private lateinit var taskRepo: InMemoryTaskRepository
    private lateinit var subjectRepo: InMemorySubjectRepository
    private lateinit var sessionRepo: InMemoryStudySessionRepository
    private lateinit var fakeLlm: FakeLlmClient
    private lateinit var executor: ToolExecutor
    private lateinit var orchestrator: AgentOrchestrator

    private val zone = ZoneId.of("Africa/Cairo")
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-21T18:00:00Z"), zone)

    @Before
    fun setup() {
        taskRepo = InMemoryTaskRepository()
        subjectRepo = InMemorySubjectRepository(taskRepo)
        taskRepo.subjectLookup = { subjectRepo.findById(it) }
        sessionRepo = InMemoryStudySessionRepository()
        fakeLlm = FakeLlmClient()
        executor = ToolExecutor(
            userId = "student@example.com",
            subjectRepository = subjectRepo,
            taskRepository = taskRepo,
            studySessionRepository = sessionRepo,
            zoneId = zone
        )
        orchestrator = AgentOrchestrator(
            llmClient = fakeLlm,
            toolExecutor = executor,
            clock = fixedClock
        )
    }

    @Test
    fun run_addTaskCommand_createsTaskAndReturnsFinalText() = runTest {
        subjectRepo.add("student@example.com", "Math", 90)
        val tomorrow5pm = "2026-12-22T17:00:00+02:00"

        fakeLlm.enqueue(
            LlmResponse.ToolCalls(
                listOf(
                    ToolCall(
                        AgentTools.ADD_TASK,
                        mapOf(
                            "subject" to "Math",
                            "title" to "Chapter 3",
                            "priority" to "High",
                            "due_date" to tomorrow5pm
                        )
                    )
                )
            ),
            LlmResponse.Text("Added high priority task 'Chapter 3' to Math due tomorrow at 5:00 PM.")
        )

        val result = orchestrator.run("add a high priority task Chapter 3 to Math due tomorrow 5pm")
        assertTrue(result is AgentResult.Text)
        assertTrue((result as AgentResult.Text).message.contains("Chapter 3"))

        val tasks = taskRepo.allTasks()
        assertEquals(1, tasks.size)
        assertEquals("Chapter 3", tasks[0].title)
        assertEquals("High", tasks[0].priority)
        assertEquals(ZonedDateTime.parse(tomorrow5pm).toInstant().toEpochMilli(), tasks[0].dueDate)

        // Verify system prompt includes current date/time and timezone
        val firstPrompt = fakeLlm.recordedCalls.first().systemPrompt
        assertTrue(firstPrompt.contains("2026-12-21T20:00:00+02:00"))
        assertTrue(firstPrompt.contains("Africa/Cairo"))
    }

    @Test
    fun run_deleteTask_requiresConfirmationBeforeExecuting() = runTest {
        val subjectId = subjectRepo.add("student@example.com", "Math", 90)
        val taskId = taskRepo.add(subjectId, "Old Homework", "Low", null)

        fakeLlm.enqueue(
            LlmResponse.ToolCalls(listOf(ToolCall(AgentTools.DELETE_TASK, mapOf("task_id" to taskId)))),
            LlmResponse.Text("Task has been deleted.")
        )

        val firstResult = orchestrator.run("delete task $taskId")
        assertTrue(firstResult is AgentResult.NeedsConfirmation)
        // Must NOT be deleted before confirmation
        assertEquals(1, taskRepo.allTasks().size)

        val confirmedResult = orchestrator.confirm(
            (firstResult as AgentResult.NeedsConfirmation).action,
            approved = true
        )
        assertTrue(confirmedResult is AgentResult.Text)
        assertTrue(taskRepo.allTasks().isEmpty())
    }

    @Test
    fun run_deleteTaskDeclined_keepsTask() = runTest {
        val subjectId = subjectRepo.add("student@example.com", "Math", 90)
        val taskId = taskRepo.add(subjectId, "Keep Me", "Medium", null)

        fakeLlm.enqueue(
            LlmResponse.ToolCalls(listOf(ToolCall(AgentTools.DELETE_TASK, mapOf("task_id" to taskId)))),
            LlmResponse.Text("Cancelled deletion.")
        )

        val firstResult = orchestrator.run("delete task $taskId")
        assertTrue(firstResult is AgentResult.NeedsConfirmation)

        val declinedResult = orchestrator.confirm(
            (firstResult as AgentResult.NeedsConfirmation).action,
            approved = false
        )
        assertTrue(declinedResult is AgentResult.Text)
        assertEquals(1, taskRepo.allTasks().size)
    }

    @Test
    fun run_exceedingMaxSteps_returnsError() = runTest {
        repeat(5) {
            fakeLlm.enqueue(LlmResponse.ToolCalls(listOf(ToolCall(AgentTools.LIST_SUBJECTS))))
        }

        val result = orchestrator.run("keep looping")
        assertTrue(result is AgentResult.Error)
        assertTrue((result as AgentResult.Error).message.contains("maximum steps"))
    }
}
