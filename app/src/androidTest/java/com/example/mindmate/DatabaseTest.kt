package com.example.mindmate

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mindmate.data.AppDatabase
import com.example.mindmate.data.RoomStudySessionRepository
import com.example.mindmate.data.RoomSubjectRepository
import com.example.mindmate.data.RoomTaskRepository
import com.example.mindmate.data.StudySession
import com.example.mindmate.data.StudySessionRepository
import com.example.mindmate.data.SubjectRepository
import com.example.mindmate.data.SubjectWithTasks
import com.example.mindmate.data.TaskRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

    private lateinit var db: AppDatabase
    private lateinit var subjectRepo: SubjectRepository
    private lateinit var taskRepo: TaskRepository
    private lateinit var studySessionRepo: StudySessionRepository

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        subjectRepo = RoomSubjectRepository(db.subjectDao())
        taskRepo = RoomTaskRepository(db.taskDao())
        studySessionRepo = RoomStudySessionRepository(db.studySessionDao())
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun testInsertUpdateDelete() = runBlocking {
        val userId = "user1@example.com"
        val subjectId = subjectRepo.add(userId, "Math", 80)
        assertTrue(subjectId > 0)

        var subjects = subjectRepo.observeWithTasks(userId).first()
        assertEquals(1, subjects.size)
        assertEquals("Math", subjects[0].subject.name)

        subjectRepo.update(subjects[0].subject.copy(name = "Advanced Math"))
        subjects = subjectRepo.observeWithTasks(userId).first()
        assertEquals("Advanced Math", subjects[0].subject.name)

        val taskId = taskRepo.add(subjectId, "Homework 1", "High", 123456L)
        assertTrue(taskId > 0)

        var tasks = taskRepo.observeAll(userId).first()
        assertEquals(1, tasks.size)
        assertEquals("Homework 1", tasks[0].task.title)

        taskRepo.update(tasks[0].task.copy(title = "Homework 1 Updated"))
        tasks = taskRepo.observeAll(userId).first()
        assertEquals("Homework 1 Updated", tasks[0].task.title)

        taskRepo.delete(tasks[0].task)
        tasks = taskRepo.observeAll(userId).first()
        assertTrue(tasks.isEmpty())

        val sessionId = studySessionRepo.add(
            StudySession(userId = userId, subjectId = subjectId, startTime = 1000L, endTime = 2000L)
        )
        assertTrue(sessionId > 0)

        var sessions = studySessionRepo.observeBetween(userId, 1000L, 2000L).first()
        assertEquals(1, sessions.size)

        studySessionRepo.update(sessions[0].copy(status = "Completed"))
        sessions = studySessionRepo.observeBetween(userId, 1000L, 2000L).first()
        assertEquals("Completed", sessions[0].status)

        subjectRepo.delete(subjects[0].subject)
        subjects = subjectRepo.observeWithTasks(userId).first()
        assertTrue(subjects.isEmpty())
    }

    @Test
    fun testCascadingDelete() = runBlocking {
        val userId = "user2@example.com"
        val subjectId1 = subjectRepo.add(userId, "Physics", 90)
        val subjectId2 = subjectRepo.add(userId, "Chemistry", 85)

        taskRepo.add(subjectId1, "Lab Report 1", "High", null)
        taskRepo.add(subjectId2, "Lab Report 2", "Low", null)

        studySessionRepo.add(
            StudySession(userId = userId, subjectId = subjectId1, startTime = 1000L, endTime = 2000L)
        )
        studySessionRepo.add(
            StudySession(userId = userId, subjectId = subjectId2, startTime = 3000L, endTime = 4000L)
        )

        var subjects = subjectRepo.observeWithTasks(userId).first()
        var tasks = taskRepo.observeAll(userId).first()
        var sessions = studySessionRepo.observeBetween(userId, 0L, 5000L).first()

        assertEquals(2, subjects.size)
        assertEquals(2, tasks.size)
        assertEquals(2, sessions.size)

        // Delete subject 1 - should cascade to subject 1 tasks and study sessions only
        subjectRepo.delete(subjects.first { it.subject.id == subjectId1 }.subject)

        subjects = subjectRepo.observeWithTasks(userId).first()
        tasks = taskRepo.observeAll(userId).first()
        sessions = studySessionRepo.observeBetween(userId, 0L, 5000L).first()

        assertEquals(1, subjects.size)
        assertEquals("Chemistry", subjects[0].subject.name)
        assertEquals(1, tasks.size)
        assertEquals("Lab Report 2", tasks[0].task.title)
        assertEquals(1, sessions.size)
        assertEquals(subjectId2, sessions[0].subjectId)
    }

    @Test
    fun testUserIsolation() = runBlocking {
        val user1 = "alice@example.com"
        val user2 = "bob@example.com"

        val s1 = subjectRepo.add(user1, "Alice Math", 100)
        taskRepo.add(s1, "Alice Task", "High", null)
        studySessionRepo.add(StudySession(userId = user1, subjectId = s1, startTime = 100L, endTime = 200L))

        val s2 = subjectRepo.add(user2, "Bob Science", 80)
        taskRepo.add(s2, "Bob Task", "Low", null)
        studySessionRepo.add(StudySession(userId = user2, subjectId = s2, startTime = 100L, endTime = 200L))

        // User 1 check
        val u1Subjects = subjectRepo.observeWithTasks(user1).first()
        val u1Tasks = taskRepo.observeAll(user1).first()
        val u1Sessions = studySessionRepo.observeBetween(user1, 0L, 500L).first()

        assertEquals(1, u1Subjects.size)
        assertEquals("Alice Math", u1Subjects[0].subject.name)
        assertEquals(1, u1Tasks.size)
        assertEquals("Alice Task", u1Tasks[0].task.title)
        assertEquals(1, u1Sessions.size)
        assertEquals(user1, u1Sessions[0].userId)

        // User 2 check
        val u2Subjects = subjectRepo.observeWithTasks(user2).first()
        val u2Tasks = taskRepo.observeAll(user2).first()
        val u2Sessions = studySessionRepo.observeBetween(user2, 0L, 500L).first()

        assertEquals(1, u2Subjects.size)
        assertEquals("Bob Science", u2Subjects[0].subject.name)
        assertEquals(1, u2Tasks.size)
        assertEquals("Bob Task", u2Tasks[0].task.title)
        assertEquals(1, u2Sessions.size)
        assertEquals(user2, u2Sessions[0].userId)
    }

    @Test
    fun testDateRangeQueriesBoundaryValues() = runBlocking {
        val userId = "user3@example.com"
        val subjectId = subjectRepo.add(userId, "History", 70)

        // Session 1: 100..200
        studySessionRepo.add(StudySession(userId = userId, subjectId = subjectId, startTime = 100L, endTime = 200L))
        // Session 2: 200..300 (starts exactly at from=200)
        studySessionRepo.add(StudySession(userId = userId, subjectId = subjectId, startTime = 200L, endTime = 300L))
        // Session 3: 300..400 (ends exactly at to=400)
        studySessionRepo.add(StudySession(userId = userId, subjectId = subjectId, startTime = 300L, endTime = 400L))
        // Session 4: 500..600 (outside range)
        studySessionRepo.add(StudySession(userId = userId, subjectId = subjectId, startTime = 500L, endTime = 600L))

        // Observe range [200, 400]
        val results = studySessionRepo.observeBetween(userId, 200L, 400L).first()

        // Expect Session 2 (200..300) and Session 3 (300..400)
        assertEquals(2, results.size)
        assertEquals(200L, results[0].startTime)
        assertEquals(300L, results[1].startTime)

        // Empty result check: range [700, 800]
        val emptyResults = studySessionRepo.observeBetween(userId, 700L, 800L).first()
        assertTrue(emptyResults.isEmpty())
    }

    @Test
    fun testFlowEmitsAfterChanges() = runBlocking {
        val userId = "flow_user@example.com"
        val emissions = mutableListOf<List<SubjectWithTasks>>()

        val job = launch {
            subjectRepo.observeWithTasks(userId).collect {
                emissions.add(it)
            }
        }

        // Initial emission is empty
        delay(50)
        assertEquals(1, emissions.size)
        assertTrue(emissions[0].isEmpty())

        // Add subject -> triggers Flow re-emission
        val id = subjectRepo.add(userId, "Flow Subject", 50)
        delay(50)
        assertEquals(2, emissions.size)
        assertEquals(1, emissions[1].size)
        assertEquals("Flow Subject", emissions[1][0].subject.name)

        job.cancel()
    }

    @Test
    fun testMigration3To4() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("test_migration_3_4.db")
        dbFile.delete()

        val helperFactory = FrameworkSQLiteOpenHelperFactory()
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("test_migration_3_4.db")
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE `subjects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `studyGoal` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `userId` TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `subjectId` INTEGER NOT NULL, `title` TEXT NOT NULL, `priority` TEXT NOT NULL, `status` TEXT NOT NULL, `isDone` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
                    db.execSQL("CREATE INDEX `index_tasks_subjectId` ON `tasks` (`subjectId`)")
                    db.execSQL("CREATE TABLE `focus_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, `completedAt` INTEGER NOT NULL)")
                    db.execSQL("CREATE INDEX `index_focus_sessions_userId` ON `focus_sessions` (`userId`)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val openHelper = helperFactory.create(configuration)
        val v3Db = openHelper.writableDatabase

        // Insert v3 data
        v3Db.execSQL("INSERT INTO subjects (id, name, studyGoal, createdAt, userId) VALUES (1, 'Old Subject', 100, 10000, 'user1')")
        v3Db.execSQL("INSERT INTO tasks (id, subjectId, title, priority, status, isDone, createdAt) VALUES (10, 1, 'Old Task', 'High', 'Pending', 0, 10000)")
        v3Db.close()

        // Now open with Room at v4 using MIGRATION_3_4 via reflection
        val migrationField = AppDatabase.Companion::class.java.getDeclaredField("MIGRATION_3_4")
        migrationField.isAccessible = true
        val migration3_4 = migrationField.get(AppDatabase.Companion) as androidx.room.migration.Migration

        val v4Db = Room.databaseBuilder(context, AppDatabase::class.java, "test_migration_3_4.db")
            .addMigrations(migration3_4)
            .build()

        val subject = v4Db.subjectDao().getById(1)
        assertNotNull(subject)
        assertEquals("Old Subject", subject?.name)

        val tasks = v4Db.taskDao().observeBySubject(1).first()
        assertEquals(1, tasks.size)
        assertEquals("Old Task", tasks[0].title)
        assertNull(tasks[0].dueDate)

        v4Db.close()
        dbFile.delete()
    }
}
