package com.example.mindmate

import com.example.mindmate.data.Subject
import com.example.mindmate.data.SubjectWithTasks
import com.example.mindmate.data.Task
import org.junit.Assert.assertEquals
import org.junit.Test

class SubjectWithTasksTest {

    private val subject = Subject(id = 1L, name = "Math", studyGoal = 80, userId = "a@b.com")

    private fun task(id: Long, done: Boolean) = Task(
        id = id,
        subjectId = 1L,
        title = "Task $id",
        status = if (done) "Done" else "Pending",
        isDone = done
    )

    @Test
    fun progressPercent_withNoTasks_returnsZero() {
        val item = SubjectWithTasks(subject = subject, tasks = emptyList())
        assertEquals(0, item.doneCount)
        assertEquals(0, item.progressPercent)
    }

    @Test
    fun progressPercent_withAllTasksDone_returns100() {
        val item = SubjectWithTasks(
            subject = subject,
            tasks = listOf(task(1L, true), task(2L, true), task(3L, true))
        )
        assertEquals(3, item.doneCount)
        assertEquals(100, item.progressPercent)
    }

    @Test
    fun progressPercent_withNoTasksDone_returnsZero() {
        val item = SubjectWithTasks(
            subject = subject,
            tasks = listOf(task(1L, false), task(2L, false))
        )
        assertEquals(0, item.doneCount)
        assertEquals(0, item.progressPercent)
    }

    @Test
    fun progressPercent_withPartialCompletion_truncatesIntegerPercent() {
        val oneOfTwo = SubjectWithTasks(
            subject = subject,
            tasks = listOf(task(1L, true), task(2L, false))
        )
        assertEquals(1, oneOfTwo.doneCount)
        assertEquals(50, oneOfTwo.progressPercent)

        val oneOfThree = SubjectWithTasks(
            subject = subject,
            tasks = listOf(task(1L, true), task(2L, false), task(3L, false))
        )
        assertEquals(1, oneOfThree.doneCount)
        assertEquals(33, oneOfThree.progressPercent)

        val twoOfThree = SubjectWithTasks(
            subject = subject,
            tasks = listOf(task(1L, true), task(2L, true), task(3L, false))
        )
        assertEquals(2, twoOfThree.doneCount)
        assertEquals(66, twoOfThree.progressPercent)
    }
}
