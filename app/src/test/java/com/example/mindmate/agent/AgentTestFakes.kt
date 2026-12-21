package com.example.mindmate.agent

import com.example.mindmate.data.StudySession
import com.example.mindmate.data.StudySessionRepository
import com.example.mindmate.data.Subject
import com.example.mindmate.data.SubjectRepository
import com.example.mindmate.data.SubjectWithTasks
import com.example.mindmate.data.Task
import com.example.mindmate.data.TaskRepository
import com.example.mindmate.data.TaskWithSubject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeLlmClient(
    private val responses: ArrayDeque<LlmResponse> = ArrayDeque()
) : LlmClient {

    data class RecordedCall(
        val systemPrompt: String,
        val messages: List<LlmMessage>,
        val tools: List<ToolDefinition>
    )

    val recordedCalls = mutableListOf<RecordedCall>()

    fun enqueue(vararg items: LlmResponse) {
        items.forEach { responses.addLast(it) }
    }

    override suspend fun generate(
        systemPrompt: String,
        messages: List<LlmMessage>,
        tools: List<ToolDefinition>
    ): LlmResponse {
        recordedCalls.add(RecordedCall(systemPrompt, messages.toList(), tools))
        return if (responses.isEmpty()) {
            LlmResponse.Error("No scripted response left in FakeLlmClient.")
        } else {
            responses.removeFirst()
        }
    }
}

class InMemorySubjectRepository(
    private val taskRepo: InMemoryTaskRepository
) : SubjectRepository {
    private var nextId = 1L
    private val subjects = MutableStateFlow<List<Subject>>(emptyList())

    override fun observeWithTasks(userId: String): Flow<List<SubjectWithTasks>> =
        subjects.map { list ->
            list.filter { it.userId == userId }.map { subject ->
                SubjectWithTasks(
                    subject = subject,
                    tasks = taskRepo.tasksForSubject(subject.id)
                )
            }
        }

    override suspend fun add(userId: String, name: String, goal: Int): Long {
        val id = nextId++
        subjects.value = subjects.value + Subject(id = id, name = name, studyGoal = goal, userId = userId)
        return id
    }

    override suspend fun update(subject: Subject) {
        subjects.value = subjects.value.map { if (it.id == subject.id) subject else it }
    }

    override suspend fun delete(subject: Subject) {
        subjects.value = subjects.value.filterNot { it.id == subject.id }
    }

    fun findById(id: Long): Subject? = subjects.value.firstOrNull { it.id == id }
}

class InMemoryTaskRepository : TaskRepository {
    private var nextId = 1L
    private val tasks = MutableStateFlow<List<Task>>(emptyList())
    lateinit var subjectLookup: (Long) -> Subject?

    fun allTasks(): List<Task> = tasks.value

    fun tasksForSubject(subjectId: Long): List<Task> =
        tasks.value.filter { it.subjectId == subjectId }

    override fun observeAll(userId: String): Flow<List<TaskWithSubject>> =
        tasks.map { list ->
            list.mapNotNull { task ->
                val subject = subjectLookup(task.subjectId) ?: return@mapNotNull null
                if (subject.userId == userId) TaskWithSubject(task, subject) else null
            }
        }

    override suspend fun add(subjectId: Long, title: String, priority: String, dueDate: Long?): Long {
        val id = nextId++
        tasks.value = tasks.value + Task(
            id = id,
            subjectId = subjectId,
            title = title,
            priority = priority,
            dueDate = dueDate
        )
        return id
    }

    override suspend fun update(task: Task) {
        tasks.value = tasks.value.map { if (it.id == task.id) task else it }
    }

    override suspend fun delete(task: Task) {
        tasks.value = tasks.value.filterNot { it.id == task.id }
    }
}

class InMemoryStudySessionRepository : StudySessionRepository {
    private var nextId = 1L
    private val sessions = MutableStateFlow<List<StudySession>>(emptyList())

    fun allSessions(): List<StudySession> = sessions.value

    override fun observeBetween(userId: String, from: Long, to: Long): Flow<List<StudySession>> =
        sessions.map { list ->
            list.filter { it.userId == userId && it.startTime in from..to }
        }

    override suspend fun add(session: StudySession): Long {
        val id = nextId++
        sessions.value = sessions.value + session.copy(id = id)
        return id
    }

    override suspend fun update(session: StudySession) {
        sessions.value = sessions.value.map { if (it.id == session.id) session else it }
    }
}
