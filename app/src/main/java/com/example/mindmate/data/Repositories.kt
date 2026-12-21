package com.example.mindmate.data

import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeAll(userId: String): Flow<List<TaskWithSubject>>
    suspend fun add(subjectId: Long, title: String, priority: String, dueDate: Long?): Long
    suspend fun update(task: Task)
    suspend fun delete(task: Task)
}

interface SubjectRepository {
    fun observeWithTasks(userId: String): Flow<List<SubjectWithTasks>>
    suspend fun add(userId: String, name: String, goal: Int): Long
    suspend fun update(subject: Subject)
    suspend fun delete(subject: Subject)
}

interface StudySessionRepository {
    fun observeBetween(userId: String, from: Long, to: Long): Flow<List<StudySession>>
    suspend fun add(session: StudySession): Long
    suspend fun update(session: StudySession)
}
