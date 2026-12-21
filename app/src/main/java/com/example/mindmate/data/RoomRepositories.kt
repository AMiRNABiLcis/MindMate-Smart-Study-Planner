package com.example.mindmate.data

import kotlinx.coroutines.flow.Flow

class RoomTaskRepository(private val taskDao: TaskDao) : TaskRepository {
    override fun observeAll(userId: String): Flow<List<TaskWithSubject>> =
        taskDao.observeAllWithSubject(userId)

    override suspend fun add(subjectId: Long, title: String, priority: String, dueDate: Long?): Long =
        taskDao.insert(
            Task(
                subjectId = subjectId,
                title = title,
                priority = priority,
                dueDate = dueDate
            )
        )

    override suspend fun update(task: Task) {
        taskDao.update(task)
    }

    override suspend fun delete(task: Task) {
        taskDao.delete(task)
    }
}

class RoomSubjectRepository(private val subjectDao: SubjectDao) : SubjectRepository {
    override fun observeWithTasks(userId: String): Flow<List<SubjectWithTasks>> =
        subjectDao.observeSubjectsWithTasks(userId)

    override suspend fun add(userId: String, name: String, goal: Int): Long =
        subjectDao.insert(
            Subject(
                userId = userId,
                name = name,
                studyGoal = goal
            )
        )

    override suspend fun update(subject: Subject) {
        subjectDao.update(subject)
    }

    override suspend fun delete(subject: Subject) {
        subjectDao.delete(subject)
    }
}

class RoomStudySessionRepository(private val studySessionDao: StudySessionDao) : StudySessionRepository {
    override fun observeBetween(userId: String, from: Long, to: Long): Flow<List<StudySession>> =
        studySessionDao.observeBetween(userId, from, to)

    override suspend fun add(session: StudySession): Long =
        studySessionDao.insert(session)

    override suspend fun update(session: StudySession) {
        studySessionDao.update(session)
    }
}
