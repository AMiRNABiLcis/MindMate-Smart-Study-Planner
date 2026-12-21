package com.example.mindmate.agent

import com.example.mindmate.data.FocusRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class AgentEdgeCasesTest {

    private lateinit var taskRepo: InMemoryTaskRepository
    private lateinit var subjectRepo: InMemorySubjectRepository
    private lateinit var sessionRepo: InMemoryStudySessionRepository
    private lateinit var focusRepo: FocusRepository
    private lateinit var executor: ToolExecutor
    private lateinit var fakeLlm: FakeLlmClient
    private lateinit var orchestrator: AgentOrchestrator

    private val zone = ZoneId.of("Africa/Cairo")
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-21T18:00:00Z"), zone)

    @Before
    fun setUp() {
        taskRepo = InMemoryTaskRepository()
        subjectRepo = InMemorySubjectRepository(taskRepo)
        taskRepo.subjectLookup = { subjectRepo.findById(it) }
        sessionRepo = InMemoryStudySessionRepository()
        focusRepo = Mockito.mock(FocusRepository::class.java)
        Mockito.`when`(focusRepo.observeCompletedSince(Mockito.anyString(), Mockito.anyLong()))
            .thenReturn(flowOf(2))

        executor = ToolExecutor(
            userId = "student@test.com",
            subjectRepository = subjectRepo,
            taskRepository = taskRepo,
            studySessionRepository = sessionRepo,
            focusRepository = focusRepo,
            zoneId = zone
        )
        fakeLlm = FakeLlmClient()
        orchestrator = AgentOrchestrator(
            llmClient = fakeLlm,
            toolExecutor = executor,
            clock = fixedClock
        )
    }

    @Test
    fun listSubjects_and_getProgress_returnEmptyAndPopulatedSummaries() = runTest {
        assertTrue(executor.execute(ToolCall(AgentTools.LIST_SUBJECTS)).contains("No subjects found"))

        val subjectId = subjectRepo.add("student@test.com", "Chemistry", 85)
        val t1 = taskRepo.add(subjectId, "Stoichiometry", "High", null)
        taskRepo.update(taskRepo.allTasks().first().copy(status = "Done", isDone = true))
        taskRepo.add(subjectId, "Lab", "Low", null)

        val listResult = executor.execute(ToolCall(AgentTools.LIST_SUBJECTS))
        assertTrue(listResult.contains("Chemistry"))
        assertTrue(listResult.contains("Stoichiometry"))
        assertTrue(listResult.contains("id=$t1"))

        val progressResult = executor.execute(ToolCall(AgentTools.GET_PROGRESS))
        assertTrue(progressResult.contains("1/2 tasks completed (50%)"))
        assertTrue(progressResult.contains("Focus sessions completed today: 2"))
    }

    @Test
    fun createSubject_addTask_deleteTask_andUnknownTool_validateErrors() = runTest {
        subjectRepo.add("student@test.com", "Math", 80)

        assertTrue(
            executor.execute(
                ToolCall(AgentTools.CREATE_SUBJECT, mapOf("name" to "math", "study_goal" to 90))
            ).contains("already exists")
        )
        assertTrue(
            executor.execute(
                ToolCall(AgentTools.CREATE_SUBJECT, mapOf("name" to "Art", "study_goal" to 150))
            ).startsWith("Error:")
        )
        assertTrue(
            executor.execute(
                ToolCall(AgentTools.ADD_TASK, mapOf("subject" to "Unknown", "title" to "T", "priority" to "High"))
            ).contains("Available subjects: Math")
        )
        assertTrue(
            executor.execute(
                ToolCall(AgentTools.DELETE_TASK, mapOf("task_id" to 999L))
            ).contains("not found")
        )
        assertTrue(
            executor.execute(ToolCall("non_existent_tool")).contains("Unknown tool")
        )
    }

    @Test
    fun orchestrator_handlesBlankMessage_llmError_andRemainingCallsAfterConfirm() = runTest {
        val blankResult = orchestrator.run("   ")
        assertTrue(blankResult is AgentResult.Error)

        fakeLlm.enqueue(LlmResponse.Error("Rate limit exceeded"))
        val errorResult = orchestrator.run("Hi")
        assertEquals(AgentResult.Error("Rate limit exceeded"), errorResult)

        val subjectId = subjectRepo.add("student@test.com", "History", 70)
        val taskId = taskRepo.add(subjectId, "Old Essay", "Low", null)
        fakeLlm.enqueue(
            LlmResponse.ToolCalls(
                listOf(
                    ToolCall(AgentTools.DELETE_TASK, mapOf("task_id" to taskId)),
                    ToolCall(AgentTools.GET_PROGRESS)
                )
            ),
            LlmResponse.Text("Removed essay and checked progress.")
        )

        val confirmPrompt = orchestrator.run("Delete task $taskId and tell me my progress")
        assertTrue(confirmPrompt is AgentResult.NeedsConfirmation)

        val resumed = orchestrator.confirm((confirmPrompt as AgentResult.NeedsConfirmation).action, approved = true)
        assertEquals(AgentResult.Text("Removed essay and checked progress."), resumed)
        assertTrue(taskRepo.allTasks().isEmpty())
    }

    @Test
    fun geminiClient_handlesBlankKey_blockedPrompt_andEmptyResponse() = runTest {
        val noKeyClient = GeminiClient(apiKey = "")
        val noKeyResult = noKeyClient.generate("sys", listOf(LlmMessage.User("hi")), emptyList())
        assertTrue(noKeyResult is LlmResponse.Error)
        assertTrue((noKeyResult as LlmResponse.Error).message.contains("Missing Gemini API key"))

        val client = GeminiClient(apiKey = "test-key")
        val blocked = client.parseSuccessResponse("""{"promptFeedback":{"blockReason":"SAFETY"}}""")
        assertTrue(blocked is LlmResponse.Error)
        assertTrue((blocked as LlmResponse.Error).message.contains("SAFETY"))

        val empty = client.parseSuccessResponse("""{"candidates":[{"content":{"parts":[]}}]}""")
        assertTrue(empty is LlmResponse.Error)
    }
}
