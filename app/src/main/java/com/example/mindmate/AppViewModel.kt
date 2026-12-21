package com.example.mindmate

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mindmate.data.AppDatabase
import com.example.mindmate.data.FocusRepository
import com.example.mindmate.data.RoomStudySessionRepository
import com.example.mindmate.data.RoomSubjectRepository
import com.example.mindmate.data.RoomTaskRepository
import com.example.mindmate.data.StudySession
import com.example.mindmate.data.StudySessionRepository
import com.example.mindmate.data.Subject
import com.example.mindmate.data.SubjectRepository
import com.example.mindmate.data.SubjectWithTasks
import com.example.mindmate.data.Task
import com.example.mindmate.data.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(
    app: Application,
    private val subjectRepository: SubjectRepository,
    private val taskRepository: TaskRepository,
    private val focusRepository: FocusRepository,
    private val studySessionRepository: StudySessionRepository
) : AndroidViewModel(app) {

    private val session = UserSessionManager(app)

    val userId = session.getUserEmail().trim().lowercase()

    var userName: String = session.getUserName()
        private set
    val userEmail: String = session.getUserEmail()

    val subjectsWithTasks: StateFlow<List<SubjectWithTasks>> =
        subjectRepository.observeWithTasks(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val subjectModels: StateFlow<List<SubjectModel>> =
        subjectsWithTasks.map { list ->
            list.map { SubjectModel(it.subject.name, "${it.progressPercent}%", it.subject.id) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val progress: StateFlow<Pair<Int, Int>> =
        subjectsWithTasks.map { list ->
            list.sumOf { it.doneCount } to list.sumOf { it.tasks.size }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0 to 0)

    val focusToday: StateFlow<Int> =
        focusRepository.observeCompletedSince(userId, startOfDay())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val studySessions: StateFlow<List<StudySession>> =
        studySessionRepository.observeBetween(userId, 0L, Long.MAX_VALUE)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addSubject(name: String, tasks: List<TaskDraft> = emptyList()) {
        viewModelScope.launch {
            val subjectId = subjectRepository.add(userId = userId, name = name.trim(), goal = 100)
            for (task in tasks) {
                val taskId = taskRepository.add(
                    subjectId = subjectId,
                    title = task.title.trim(),
                    priority = task.priority,
                    dueDate = task.dueDate
                )
                if (task.status == "Done") {
                    taskRepository.update(
                        Task(
                            id = taskId,
                            subjectId = subjectId,
                            title = task.title.trim(),
                            priority = task.priority,
                            status = "Done",
                            isDone = true,
                            dueDate = task.dueDate
                        )
                    )
                }
            }
        }
    }

    fun addStudySession(subjectId: Long, startTime: Long, endTime: Long) {
        viewModelScope.launch {
            studySessionRepository.add(
                StudySession(
                    userId = userId,
                    subjectId = subjectId,
                    startTime = startTime,
                    endTime = endTime,
                    status = "Scheduled"
                )
            )
        }
    }

    fun updateStudySessionStatus(session: StudySession, status: String) {
        viewModelScope.launch {
            studySessionRepository.update(session.copy(status = status))
        }
    }

    fun deleteSubject(subject: Subject) {
        viewModelScope.launch { subjectRepository.delete(subject) }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch { taskRepository.update(task) }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch { taskRepository.delete(task) }
    }

    fun toggleTaskDone(task: Task, isDone: Boolean) {
        viewModelScope.launch {
            val newStatus = if (isDone) "Done" else if (task.status == "Done") "Pending" else task.status
            taskRepository.update(task.copy(isDone = isDone, status = newStatus))
        }
    }

    fun updateName(newName: String) {
        session.updateName(newName.trim())
        userName = newName.trim()
    }

    fun logout() {
        FocusTimerController.get(getApplication()).stopAndReset()
        session.logout()
    }

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
                val db = AppDatabase.get(app)
                val subjectRepo = RoomSubjectRepository(db.subjectDao())
                val taskRepo = RoomTaskRepository(db.taskDao())
                val focusRepo = FocusRepository(db.focusSessionDao())
                val studySessionRepo = RoomStudySessionRepository(db.studySessionDao())
                return AppViewModel(app, subjectRepo, taskRepo, focusRepo, studySessionRepo) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
