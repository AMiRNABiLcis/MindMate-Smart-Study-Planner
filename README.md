# MindMate — Smart Study Planner

MindMate is an offline-first Kotlin Android study companion with an optional Gemini-powered AI assistant that helps students organize academic subjects, manage prioritized tasks with deadlines, schedule study sessions with WorkManager reminders, focus with a Pomodoro timer, and track completion progress.

## Architecture & Tech Stack

- **Language:** Kotlin (`minSdk 26`)
- **UI Layer (Hybrid):**
  - **Jetpack Compose + Material 3:** `MainActivity` (`HomeContent`, `SubjectsContent`, `AddSubjectScreen`, `TasksHubScreen`, `ScheduleScreen`, `ChatScreen`, `SubjectDetailsScreen`, `ProfileScreen`, `MyInformationScreen`)
  - **XML Layouts + ViewBinding:** `SplashActivity`, `LoginActivity`, `RegisterActivity`, `TasksActivity`, `EditSubjectActivity`, `FocusActivity`
- **Navigation:** State-backed `ScreenDestination` back stack inside `MainActivity` combined with explicit `Intent` navigation across Activities (no AndroidX Navigation fragment graph) and implicit intents (`ACTION_SEND`, `CalendarContract` `ACTION_INSERT`)
- **Architecture & Persistence:** MVVM + Repository pattern (`SubjectRepository`, `TaskRepository`, `StudySessionRepository`, `FocusRepository`) backed by Room (`AppDatabase` v4 with `MIGRATION_3_4`, exported schema JSON, and entities `Subject`, `Task` with `dueDate`, `StudySession`, and `FocusSession`), injected into `AppViewModel` via `AppViewModel.Factory`
- **AI Agent Layer (`com.example.mindmate.agent`):** `LlmClient`, `GeminiClient` (OkHttp3 + Gson REST client targeting `gemini-2.5-flash` with function calling), `AgentTools`, `ToolExecutor`, and `AgentOrchestrator` (up to 5 reasoning steps with explicit user confirmation before destructive tool calls), consumed by `ChatViewModel`
- **Reminders & Notifications:** `ReminderWorker` (`CoroutineWorker`) and `ReminderScheduler` (`WorkManager`) with `POST_NOTIFICATIONS` support on Android 13+
- **Authentication:** Local multi-account session management via `UserSessionManager` (`SharedPreferences`) using salted **PBKDF2-HMAC-SHA256** password hashing (with backward-compatible verification for legacy SHA-256 accounts)
- **Validation:** Centralized pure-Kotlin `Validators` object shared across authentication, subject, task, and study-session time-range forms

## Current Features

- **Authentication & Profile:** Registration, login, persistent sessions, profile editing (`MyInformationScreen`), and logout
- **Subjects & Tasks:** Create, view, edit, search, and delete subjects with cascading tasks (`High` / `Medium` / `Low` priority, `Pending` / `In Progress` / `Done` status, optional `dueDate` picker, overdue highlighting, and WorkManager deadline reminders)
- **Progress Dashboard:** Overall task completion and per-subject progress percentages
- **Pomodoro Focus Timer:** 25-minute focus sessions, 5-minute short breaks, and 15-minute long breaks (after every 4 completed focus sessions), managed via `FocusTimerController` and persisted locally in Room
- **Study Schedule & Sharing:** Schedule study blocks with `DatePicker`/`TimePicker`, validate time ranges via `Validators.validateTimeRange`, trigger WorkManager reminders, export sessions to Calendar (`CalendarContract`), and share study plans (`Intent.ACTION_SEND`)
- **AI Study Assistant:** Interactive Compose chat (`ChatScreen`) backed by `ChatViewModel` and `AgentOrchestrator` to inspect subjects/progress, create tasks, schedule study sessions, start focus timers, and delete tasks with confirmation
- **Subject Notes & Flutter Companion:** Per-subject notes (`NotesDialog`) and an optional Flutter companion module under `flutter_app/` (`com.example.flutter_app`) launchable from the Home dashboard

## Setup

1. Clone the repository and open it in **Android Studio** (or build via the Gradle wrapper).
2. Ensure `local.properties` exists in the project root (ignored by Git) with your local Android SDK path and Gemini API key (never commit `local.properties` to Git):
   ```properties
   sdk.dir=C\:\\Users\\<your-user>\\AppData\\Local\\Android\\Sdk
   GEMINI_API_KEY=your_api_key_here
   ```
3. Sync Gradle and run the `app` configuration on an emulator or physical device (API 26+).

## Running Tests

### Local Unit Tests (`app/src/test`)
Unit tests use **JUnit 4**, **Mockito / Mockito-Kotlin**, **kotlinx-coroutines-test**, and in-memory/fake test doubles (`FakeLlmClient`, `InMemorySubjectRepository`, `InMemoryTaskRepository`, `InMemoryStudySessionRepository`) and run on the local JVM without an emulator:

- **Windows (PowerShell / CMD):**
  ```powershell
  .\gradlew.bat testDebugUnitTest
  ```
- **macOS / Linux:**
  ```bash
  ./gradlew testDebugUnitTest
  ```

Current unit test suites:
- `FocusLogicTest` — timer formatting, permille progress, Pomodoro mode transitions, and day boundaries
- `SubjectWithTasksTest` — `progressPercent` and `doneCount` edge cases
- `ValidatorsTest` — email, password, confirmation, name, subject name, study goal, task title, and time-range validation
- `ScheduleLogicTest` — date/time formatting, overdue task detection, and shareable study-plan summary generation
- `UserSessionManagerTest` — mocked `SharedPreferences` registration, salted PBKDF2 hashing, legacy SHA-256 login compatibility, wrong password, unknown email, and logout
- `AppViewModelTest` — `AppViewModel` with mocked repositories, `InstantTaskExecutorRule`, and `UnconfinedTestDispatcher`
- `ChatViewModelTest` — `ChatViewModel` conversation flow, tool execution, confirmation dialog flow, error handling, and reset
- `ToolExecutorTest`, `AgentOrchestratorTest`, `GeminiClientTest`, `AgentEdgeCasesTest` — agent tool calls, confirmation loop, max-steps safeguard, Gemini REST request/response parsing, and error handling

### Instrumented Tests (`app/src/androidTest`)
Includes `DatabaseTest` (in-memory Room CRUD, cascade delete, user isolation, date-range boundaries, Flow re-emissions, and `MIGRATION_3_4`):
```bash
./gradlew connectedAndroidTest
```
