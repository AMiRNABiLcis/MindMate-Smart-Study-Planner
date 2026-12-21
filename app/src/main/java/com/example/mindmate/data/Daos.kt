package com.example.mindmate.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Insert
    suspend fun insert(subject: Subject): Long

    @Update
    suspend fun update(subject: Subject)

    @Delete
    suspend fun delete(subject: Subject)

    @Query("SELECT * FROM subjects WHERE id = :id")
    suspend fun getById(id: Long): Subject?

    @Query("SELECT * FROM subjects WHERE id = :id")
    fun observeById(id: Long): Flow<Subject?>

    @Transaction
    @Query("SELECT * FROM subjects WHERE userId = :userId ORDER BY createdAt ASC")
    fun observeSubjectsWithTasks(userId: String): Flow<List<SubjectWithTasks>>
}

@Dao
interface TaskDao {
    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)

    @Query("SELECT * FROM tasks WHERE subjectId = :subjectId ORDER BY createdAt DESC")
    fun observeBySubject(subjectId: Long): Flow<List<Task>>

    @Transaction
    @Query("SELECT tasks.* FROM tasks INNER JOIN subjects ON tasks.subjectId = subjects.id WHERE subjects.userId = :userId ORDER BY tasks.createdAt DESC")
    fun observeAllWithSubject(userId: String): Flow<List<TaskWithSubject>>
}

@Dao
interface StudySessionDao {
    @Insert
    suspend fun insert(session: StudySession): Long

    @Update
    suspend fun update(session: StudySession)

    @Delete
    suspend fun delete(session: StudySession)

    @Query("SELECT * FROM study_sessions WHERE userId = :userId AND startTime >= :from AND endTime <= :to ORDER BY startTime ASC")
    fun observeBetween(userId: String, from: Long, to: Long): Flow<List<StudySession>>
}
