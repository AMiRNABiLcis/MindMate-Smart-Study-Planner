package com.example.mindmate

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.mindmate.data.FocusRepository
import com.example.mindmate.data.StudySession
import com.example.mindmate.data.StudySessionRepository
import com.example.mindmate.data.Subject
import com.example.mindmate.data.SubjectRepository
import com.example.mindmate.data.SubjectWithTasks
import com.example.mindmate.data.Task
import com.example.mindmate.data.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Mock
    lateinit var mockApp: Application

    @Mock
    lateinit var mockPrefs: SharedPreferences

    @Mock
    lateinit var mockEditor: SharedPreferences.Editor

    @Mock
    lateinit var subjectRepository: SubjectRepository

    @Mock
    lateinit var taskRepository: TaskRepository

    @Mock
    lateinit var focusRepository: FocusRepository

    @Mock
    lateinit var studySessionRepository: StudySessionRepository

    private val prefStore = mutableMapOf<String, Any?>(
        "current_user_email" to "  Student@Test.com ",
        "current_user_name" to "Amir"
    )
    private lateinit var subjectsFlow: MutableStateFlow<List<SubjectWithTasks>>
    private lateinit var focusFlow: MutableStateFlow<Int>
    private lateinit var sessionsFlow: MutableStateFlow<List<StudySession>>
    private lateinit var viewModel: AppViewModel

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        Dispatchers.setMain(testDispatcher)

        whenever(mockApp.getSharedPreferences("mindmate_user_prefs", Context.MODE_PRIVATE))
            .thenReturn(mockPrefs)
        whenever(mockPrefs.edit()).thenReturn(mockEditor)
        whenever(mockPrefs.getString(any(), anyOrNull())).thenAnswer { inv ->
            val key = inv.getArgument<String>(0)
            if (prefStore.containsKey(key)) prefStore[key] as? String else inv.getArgument<String?>(1)
        }
        whenever(mockEditor.putString(any(), anyOrNull())).thenAnswer { inv ->
            prefStore[inv.getArgument<String>(0)] = inv.getArgument<String?>(1)
            mockEditor
        }

        subjectsFlow = MutableStateFlow(emptyList())
        focusFlow = MutableStateFlow(0)
        sessionsFlow = MutableStateFlow(emptyList())

        whenever(subjectRepository.observeWithTasks("student@test.com")).thenReturn(subjectsFlow)
        whenever(focusRepository.observeCompletedSince(eq("student@test.com"), any())).thenReturn(focusFlow)
        whenever(studySessionRepository.observeBetween("student@test.com", 0L, Long.MAX_VALUE))
            .thenReturn(sessionsFlow)

        viewModel = AppViewModel(
            app = mockApp,
            subjectRepository = subjectRepository,
            taskRepository = taskRepository,
            focusRepository = focusRepository,
            studySessionRepository = studySessionRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialSessionFields_readFromUserSessionManager() {
        assertEquals("student@test.com", viewModel.userId)
        assertEquals("Amir", viewModel.userName)
        assertEquals("  Student@Test.com ", viewModel.userEmail)
    }

    @Test
    fun subjectsWithTasks_mapsToSubjectModelsAndOverallProgress() = runTest {
        val math = Subject(id = 1L, name = "Math", studyGoal = 80, userId = "student@test.com")
        val physics = Subject(id = 2L, name = "Physics", studyGoal = 90, userId = "student@test.com")
        subjectsFlow.value = listOf(
            SubjectWithTasks(
                subject = math,
                tasks = listOf(
                    Task(id = 10L, subjectId = 1L, title = "Ch 1", status = "Done", isDone = true),
                    Task(id = 11L, subjectId = 1L, title = "Ch 2", status = "Pending", isDone = false)
                )
            ),
            SubjectWithTasks(
                subject = physics,
                tasks = listOf(
                    Task(id = 12L, subjectId = 2L, title = "Lab", status = "Done", isDone = true)
                )
            )
        )

        val modelsJob = backgroundScope.launch(testDispatcher) { viewModel.subjectModels.collect {} }
        val progressJob = backgroundScope.launch(testDispatcher) { viewModel.progress.collect {} }

        assertEquals(
            listOf(
                SubjectModel("Math", "50%", 1L),
                SubjectModel("Physics", "100%", 2L)
            ),
            viewModel.subjectModels.value
        )
        assertEquals(2 to 3, viewModel.progress.value)

        modelsJob.cancel()
        progressJob.cancel()
    }

    @Test
    fun focusToday_reflectsFocusRepositoryCount() = runTest {
        focusFlow.value = 3
        val job = backgroundScope.launch(testDispatcher) { viewModel.focusToday.collect {} }

        assertEquals(3, viewModel.focusToday.value)

        focusFlow.value = 4
        assertEquals(4, viewModel.focusToday.value)
        job.cancel()
    }

    @Test
    fun addSubject_createsSubjectAndTasks_andMarksDoneTasks() = runTest {
        whenever(subjectRepository.add("student@test.com", "Algorithms", 100)).thenReturn(7L)
        whenever(taskRepository.add(7L, "Read Ch 1", "High", 1234L)).thenReturn(101L)
        whenever(taskRepository.add(7L, "Quiz 1", "Low", null)).thenReturn(102L)

        viewModel.addSubject(
            "  Algorithms  ",
            listOf(
                TaskDraft("  Read Ch 1 ", priority = "High", status = "Pending", dueDate = 1234L),
                TaskDraft("Quiz 1", priority = "Low", status = "Done", dueDate = null)
            )
        )

        verify(subjectRepository).add("student@test.com", "Algorithms", 100)
        verify(taskRepository).add(7L, "Read Ch 1", "High", 1234L)
        verify(taskRepository).add(7L, "Quiz 1", "Low", null)
        verify(taskRepository, times(1)).update(
            argThat {
                id == 102L &&
                    subjectId == 7L &&
                    title == "Quiz 1" &&
                    priority == "Low" &&
                    status == "Done" &&
                    isDone &&
                    dueDate == null
            }
        )
    }

    @Test
    fun studySessions_addAndUpdateStatus_delegateToStudySessionRepository() = runTest {
        val session = StudySession(
            id = 5L,
            userId = "student@test.com",
            subjectId = 2L,
            startTime = 1_000L,
            endTime = 2_000L,
            status = "Scheduled"
        )
        sessionsFlow.value = listOf(session)
        val job = backgroundScope.launch(testDispatcher) { viewModel.studySessions.collect {} }

        assertEquals(listOf(session), viewModel.studySessions.value)

        viewModel.addStudySession(2L, 3_000L, 4_000L)
        verify(studySessionRepository).add(
            StudySession(
                userId = "student@test.com",
                subjectId = 2L,
                startTime = 3_000L,
                endTime = 4_000L,
                status = "Scheduled"
            )
        )

        viewModel.updateStudySessionStatus(session, "Completed")
        verify(studySessionRepository).update(session.copy(status = "Completed"))
        job.cancel()
    }

    @Test
    fun deleteSubject_updateTask_andDeleteTask_delegateToRepositories() = runTest {
        val subject = Subject(id = 3L, name = "OS", studyGoal = 75, userId = "student@test.com")
        val task = Task(id = 20L, subjectId = 3L, title = "Threads")

        viewModel.deleteSubject(subject)
        viewModel.updateTask(task.copy(title = "Processes"))
        viewModel.deleteTask(task)

        verify(subjectRepository).delete(subject)
        verify(taskRepository).update(task.copy(title = "Processes"))
        verify(taskRepository).delete(task)
    }

    @Test
    fun toggleTaskDone_updatesCompletionAndStatus() = runTest {
        val pendingTask = Task(id = 1L, subjectId = 1L, title = "T1", status = "Pending", isDone = false)
        viewModel.toggleTaskDone(pendingTask, true)
        verify(taskRepository).update(pendingTask.copy(isDone = true, status = "Done"))

        val doneTask = Task(id = 2L, subjectId = 1L, title = "T2", status = "Done", isDone = true)
        viewModel.toggleTaskDone(doneTask, false)
        verify(taskRepository).update(doneTask.copy(isDone = false, status = "Pending"))

        val inProgressTask = Task(id = 3L, subjectId = 1L, title = "T3", status = "In Progress", isDone = false)
        viewModel.toggleTaskDone(inProgressTask, false)
        verify(taskRepository).update(inProgressTask.copy(isDone = false, status = "In Progress"))
    }

    @Test
    fun updateName_trimsAndPersistsName() {
        viewModel.updateName("  Amir Nabil  ")
        assertEquals("Amir Nabil", viewModel.userName)
        assertEquals("Amir Nabil", prefStore["current_user_name"])
    }
}
