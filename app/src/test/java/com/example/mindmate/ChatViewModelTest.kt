package com.example.mindmate

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.mindmate.agent.AgentOrchestrator
import com.example.mindmate.agent.AgentTools
import com.example.mindmate.agent.FakeLlmClient
import com.example.mindmate.agent.InMemoryStudySessionRepository
import com.example.mindmate.agent.InMemorySubjectRepository
import com.example.mindmate.agent.InMemoryTaskRepository
import com.example.mindmate.agent.LlmResponse
import com.example.mindmate.agent.ToolCall
import com.example.mindmate.agent.ToolExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()
    private val zone = ZoneId.of("Africa/Cairo")
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-21T18:00:00Z"), zone)

    private lateinit var taskRepo: InMemoryTaskRepository
    private lateinit var subjectRepo: InMemorySubjectRepository
    private lateinit var sessionRepo: InMemoryStudySessionRepository
    private lateinit var fakeLlm: FakeLlmClient
    private lateinit var viewModel: ChatViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        taskRepo = InMemoryTaskRepository()
        subjectRepo = InMemorySubjectRepository(taskRepo)
        taskRepo.subjectLookup = { subjectRepo.findById(it) }
        sessionRepo = InMemoryStudySessionRepository()
        fakeLlm = FakeLlmClient()

        val executor = ToolExecutor(
            userId = "student@test.com",
            subjectRepository = subjectRepo,
            taskRepository = taskRepo,
            studySessionRepository = sessionRepo,
            zoneId = zone
        )
        val orchestrator = AgentOrchestrator(
            llmClient = fakeLlm,
            toolExecutor = executor,
            clock = fixedClock
        )
        viewModel = ChatViewModel(orchestrator)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun sendMessage_blankInput_doesNothing() {
        viewModel.sendMessage("   ")
        assertTrue(viewModel.state.value.messages.isEmpty())
        assertTrue(fakeLlm.recordedCalls.isEmpty())
    }

    @Test
    fun sendMessage_textResponse_appendsUserAndAssistantMessages() = runTest {
        fakeLlm.enqueue(LlmResponse.Text("You have 0 subjects right now."))

        viewModel.sendMessage("List my subjects")

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals(2, state.messages.size)
        assertEquals(ChatSender.USER, state.messages[0].sender)
        assertEquals("List my subjects", state.messages[0].text)
        assertEquals(ChatSender.ASSISTANT, state.messages[1].sender)
        assertEquals("You have 0 subjects right now.", state.messages[1].text)
    }

    @Test
    fun sendMessage_toolCallResponse_executesToolAndPersistsData() = runTest {
        subjectRepo.add("student@test.com", "Math", 80)
        fakeLlm.enqueue(
            LlmResponse.ToolCalls(
                listOf(
                    ToolCall(
                        AgentTools.ADD_TASK,
                        mapOf("subject" to "Math", "title" to "Review Ch 2", "priority" to "High")
                    )
                )
            ),
            LlmResponse.Text("Added 'Review Ch 2' to Math.")
        )

        viewModel.sendMessage("Add Review Ch 2 to Math")

        assertEquals(1, taskRepo.allTasks().size)
        assertEquals("Review Ch 2", taskRepo.allTasks().first().title)
        assertEquals("Added 'Review Ch 2' to Math.", viewModel.state.value.messages.last().text)
    }

    @Test
    fun sendMessage_deleteTask_promptsConfirmationAndHandlesApproveOrDecline() = runTest {
        val subjectId = subjectRepo.add("student@test.com", "Physics", 90)
        val taskId = taskRepo.add(subjectId, "Old Lab", "Low", null)
        fakeLlm.enqueue(
            LlmResponse.ToolCalls(listOf(ToolCall(AgentTools.DELETE_TASK, mapOf("task_id" to taskId)))),
            LlmResponse.Text("Deleted Old Lab.")
        )

        viewModel.sendMessage("Delete task $taskId")

        val waitingState = viewModel.state.value
        assertNotNull(waitingState.pendingConfirmation)
        assertEquals(1, taskRepo.allTasks().size)

        viewModel.confirmPendingAction(approved = true)

        val doneState = viewModel.state.value
        assertNull(doneState.pendingConfirmation)
        assertTrue(taskRepo.allTasks().isEmpty())
        assertEquals("Deleted Old Lab.", doneState.messages.last().text)
    }

    @Test
    fun sendMessage_deleteTaskDeclined_keepsTask() = runTest {
        val subjectId = subjectRepo.add("student@test.com", "Physics", 90)
        val taskId = taskRepo.add(subjectId, "Keep Task", "Medium", null)
        fakeLlm.enqueue(
            LlmResponse.ToolCalls(listOf(ToolCall(AgentTools.DELETE_TASK, mapOf("task_id" to taskId)))),
            LlmResponse.Text("Cancelled.")
        )

        viewModel.sendMessage("Delete task $taskId")
        viewModel.confirmPendingAction(approved = false)

        assertEquals(1, taskRepo.allTasks().size)
        assertEquals("Cancelled.", viewModel.state.value.messages.last().text)
    }

    @Test
    fun sendMessage_errorResponse_recordsErrorStateAndClearChatResets() = runTest {
        fakeLlm.enqueue(LlmResponse.Error("Missing Gemini API key."))

        viewModel.sendMessage("Hello")

        val errorState = viewModel.state.value
        assertEquals("Missing Gemini API key.", errorState.errorMessage)
        assertEquals(ChatSender.ERROR, errorState.messages.last().sender)

        viewModel.clearChat()
        assertEquals(ChatUiState(), viewModel.state.value)
    }
}
