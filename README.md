# MindMate — Smart Study Planner

MindMate is an offline-first Kotlin Android study companion that helps students organize academic subjects, manage prioritized tasks, focus with a Pomodoro timer, and track completion progress.

## Architecture & Tech Stack

- **Language:** Kotlin (`minSdk 26`)
- **UI Layer (Hybrid):**
  - **Jetpack Compose + Material 3:** `MainActivity` (`HomeContent`, `SubjectsContent`, `AddSubjectScreen`, `TasksHubScreen`, `SubjectDetailsScreen`, `ProfileScreen`, `MyInformationScreen`)
  - **XML Layouts + ViewBinding:** `SplashActivity`, `LoginActivity`, `RegisterActivity`, `TasksActivity`, `EditSubjectActivity`, `FocusActivity`
- **Navigation:** State-backed `ScreenDestination` back stack inside `MainActivity` combined with explicit `Intent` navigation across Activities (no AndroidX Navigation fragment graph)
- **Architecture & Persistence:** MVVM + Repository pattern (`SubjectRepository`, `TaskRepository`, `StudySessionRepository`, `FocusRepository`) backed by Room (`AppDatabase` v4 with `MIGRATION_3_4`, exported schema JSON, and entities `Subject`, `Task` with `dueDate`, `StudySession`, and `FocusSession`), injected into `AppViewModel` via `AppViewModel.Factory`
- **Authentication:** Local multi-account session management via `UserSessionManager` (`SharedPreferences`) using salted **PBKDF2-HMAC-SHA256** password hashing (with backward-compatible verification for legacy SHA-256 accounts)
- **Validation:** Centralized pure-Kotlin `Validators` object shared across authentication, subject, and task forms

## Current Features

- **Authentication & Profile:** Registration, login, persistent sessions, profile editing (`MyInformationScreen`), and logout
- **Subjects & Tasks:** Create, view, edit, search, and delete subjects with cascading tasks (`High` / `Medium` / `Low` priority, `Pending` / `In Progress` / `Done` status, `dueDate` column)
- **Progress Dashboard:** Overall task completion and per-subject progress percentages
- **Pomodoro Focus Timer:** 25-minute focus sessions, 5-minute short breaks, and 15-minute long breaks (after every 4 completed focus sessions), managed via `FocusTimerController` and persisted locally in Room
- **Subject Notes & Flutter Companion:** Per-subject notes (`NotesDialog`) and an optional Flutter companion module under `flutter_app/` (`com.example.flutter_app`) launchable from the Home dashboard

> **Upcoming / In-Progress Modules (Tasks 2, 4, 5):** `StudySession` Schedule screen UI, due-date pickers & WorkManager reminders, system share/calendar intents, and the Gemini AI Study Assistant (`ChatScreen` + `AgentOrchestrator`).

## Setup

1. Clone the repository and open it in **Android Studio** (or build via the Gradle wrapper).
2. Ensure `local.properties` exists in the project root (ignored by Git) with your local Android SDK path:
   ```properties
   sdk.dir=C\:\\Users\\<your-user>\\AppData\\Local\\Android\\Sdk
   ```
3. *(Upcoming — Task 2)* When the Gemini AI Assistant module is merged, add your Gemini API key to `local.properties` (never commit `local.properties` to Git):
   ```properties
   GEMINI_API_KEY=your_api_key_here
   ```
4. Sync Gradle and run the `app` configuration on an emulator or physical device (API 26+).

## Running Tests

### Local Unit Tests (`app/src/test`)
Unit tests use **JUnit 4**, **Mockito / Mockito-Kotlin**, and **kotlinx-coroutines-test** and run on the local JVM without an emulator:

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
- `ValidatorsTest` — email, password, confirmation, name, subject name, study goal, and task title validation
- `UserSessionManagerTest` — mocked `SharedPreferences` registration, salted PBKDF2 hashing, legacy SHA-256 login compatibility, wrong password, unknown email, and logout
- `AppViewModelTest` — `AppViewModel` with mocked repositories, `InstantTaskExecutorRule`, and `UnconfinedTestDispatcher`

### Instrumented Tests (`app/src/androidTest`)
Includes `DatabaseTest` (in-memory Room CRUD, cascade delete, user isolation, date-range boundaries, Flow re-emissions, and `MIGRATION_3_4`):
```bash
./gradlew connectedAndroidTest
```
