# MindMate — Live Demo Script & Q&A Cheat Sheet

## 1. Pre-Demo Checklist
1. Open the project in Android Studio and verify `local.properties` contains both `sdk.dir` and `GEMINI_API_KEY`.
2. Run local unit tests beforehand so test results are ready to show:
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```
3. Launch the app on an Android Emulator (API 26+; API 33+ recommended to demonstrate `POST_NOTIFICATIONS` runtime permission).
4. Start with a fresh user account (or pre-seed 1 legacy account if demonstrating migration/compatibility).

---

## 2. Live Demo Flow (~5 Minutes)

### Step 1: Splash, Registration & Input Validation (~45s)
- Open app → `SplashActivity` → tap **Get Started** → navigate to `RegisterActivity`.
- Enter invalid email / short password (<6 chars) → show `Validators` error feedback.
- Register a valid student account (e.g., `Amir`, `amir@study.edu`, `pass1234`) → lands in `MainActivity` (`HomeContent`).
- Mention: Passwords are stored locally in `SharedPreferences` as salted **PBKDF2-HMAC-SHA256** hashes (with backward compatibility for legacy SHA-256 hashes).

### Step 2: Dashboard, Add Subject & Task Due Dates (~60s)
- Tap **Add New Subject** → enter `"Algorithms"`.
- Tap **Add Tasks** → create `"Dynamic Programming"` (`High` priority, pick a **Due Date** using `DatePickerDialog`), plus `"Graph Traversal"` (`Medium`, `"Done"`).
- Save subject → show overall progress bar (`50%`, `1/2`) and subject card (`Algorithms 50%`).
- Open **Subjects → Algorithms → View All Tasks** (`TasksActivity`, XML + ViewBinding) and toggle/edit a task or set a deadline; briefly open **Notes** (`NotesDialog`).

### Step 3: Pomodoro Focus Timer (~45s)
- On Home, tap **Focus Timer** → opens `FocusActivity`.
- Show **Focus (25:00)**, **Short Break (05:00)**, **Long Break (15:00)** modes.
- Tap **Start**, **Pause**, **Reset**; explain that every 4th completed focus session transitions to a 15-minute long break (`FocusLogic.nextMode`) and records completed sessions in Room.

### Step 4: Study Schedule, Reminders, Calendar & Share Intents (~60s)
- Navigate to the **Schedule** tab (`ScheduleScreen`).
- Tap **+ New** → select `"Algorithms"`, pick a date, try setting `End <= Start` to show `Validators.validateTimeRange` error, then pick a valid time window (e.g. `17:00`–`18:30`) → **Schedule** (persisted in Room `StudySession` + triggers `ReminderScheduler` via `WorkManager`).
- Tap the **Calendar** icon on the session card → opens device Calendar (`CalendarContract` `ACTION_INSERT`) pre-filled with the session.
- Tap **Share** → opens Android Share Sheet (`Intent.ACTION_SEND`) with the formatted study plan (`ScheduleLogic.buildSharePlanText`).

### Step 5: Gemini AI Study Assistant (~60s)
- Navigate to the **AI** tab (`ChatScreen`).
- Send `"Show my study progress"` → shows multi-step tool calling (`get_progress`) and formatted summary.
- Send `"Add a high priority task Merge Sort to Algorithms due tomorrow"` → `AgentOrchestrator` calls `add_task` and persists to Room; switch back to **Tasks** to prove real database persistence.
- Send `"Delete task ..."` → show the **Confirmation Dialog** (`AgentResult.NeedsConfirmation`) before any destructive action executes.

### Step 6: Unit Tests Walkthrough (~30s)
- Show `app/src/test/java/com/example/mindmate/` (`AppViewModelTest`, `ChatViewModelTest`, `ValidatorsTest`, `ScheduleLogicTest`, `FocusLogicTest`, `SubjectWithTasksTest`, `UserSessionManagerTest`, and `agent/` tests) and run `.\gradlew.bat testDebugUnitTest`.

---

## 3. Oral Defense / Q&A Cheat Sheet

**Q1: Why does the app use both Jetpack Compose and XML layouts?**
> It is a hybrid architecture: XML with ViewBinding powers standalone Activities (`SplashActivity`, `LoginActivity`, `RegisterActivity`, `TasksActivity`, `EditSubjectActivity`, `FocusActivity`), while Jetpack Compose + Material 3 powers the multi-screen shell in `MainActivity` using a state-backed `ScreenDestination` back stack (`rememberSaveable` + `BackHandler`).

**Q2: How is the database structured and tested?**
> `AppDatabase` (Room schema version 4) contains `Subject`, `Task` (with `dueDate`), `StudySession`, and `FocusSession`, all scoped by normalized `userId` (email). Deleting a `Subject` cascades to its tasks and study sessions. `DatabaseTest` verifies CRUD, cascade delete, user isolation, date-range queries, reactive `Flow` updates, and `MIGRATION_3_4`. Repositories (`SubjectRepository`, `TaskRepository`, `StudySessionRepository`, `FocusRepository`) decouple UI/ViewModels from Room DAOs for testability.

**Q3: Why inject repositories into `AppViewModel` instead of using `AppDatabase.get()` directly inside methods?**
> Constructor dependency injection (with `AppViewModel.Factory` for production) lets unit tests pass Mockito mocks and in-memory Flows (`InstantTaskExecutorRule` + `UnconfinedTestDispatcher`) so all ViewModel logic runs on the JVM in seconds without an Android device or real SQLite file.

**Q4: How are user passwords secured offline?**
> `UserSessionManager` hashes new passwords with per-user 16-byte random salts (`SecureRandom`) and **PBKDF2-HMAC-SHA256** (10,000 iterations, 256-bit key), compared in constant time via `MessageDigest.isEqual`. Existing accounts hashed with legacy SHA-256 remain verified cleanly.

**Q5: How does the Gemini AI assistant avoid hallucinating actions or deleting user data by mistake?**
> `AgentOrchestrator` enforces a bounded tool-calling loop (`maxSteps = 5`) using `AgentTools` JSON schemas and `ToolExecutor` against the real repositories. Current date, time, and timezone are injected into the system prompt so relative dates resolve accurately. Any destructive tool (`delete_task`, marked `requiresConfirmation = true`) pauses the loop and returns `AgentResult.NeedsConfirmation`, waiting for explicit UI approval before executing.

**Q6: How do you test the AI layer without burning API quota or hitting the network?**
> `GeminiClient` implements a narrow `LlmClient` interface. Unit tests (`AgentOrchestratorTest`, `ChatViewModelTest`, `AgentEdgeCasesTest`) inject `FakeLlmClient` and `InMemory*Repository` test doubles, while `GeminiClientTest` verifies REST request serialization and JSON parsing offline.

**Q7: How are background reminders and external integrations implemented?**
> Deadlines and study sessions enqueue unique `OneTimeWorkRequest`s in `WorkManager` targeting `ReminderWorker` (`CoroutineWorker`), which creates the notification channel and respects `POST_NOTIFICATIONS` on Android 13+. Calendar export uses `Intent(Intent.ACTION_INSERT)` with `CalendarContract.Events.CONTENT_URI`, and study-plan sharing uses `Intent(Intent.ACTION_SEND)` with `Intent.createChooser`.
