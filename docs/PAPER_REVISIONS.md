# Paper Revisions (`MindMate_ACM_Revised.pdf` / `MindMate_ACM.pdf`)

This note documents the factual corrections applied so the project paper matches the actual codebase (the compiled PDFs `MindMate_ACM_Revised.pdf`, `MindMate_ACM.pdf`, and `MindMate___Smart_Study_Planner.pdf` do not include their original `.tex`/`.docx` source, so a corrected LaTeX source is provided in [`MindMate_ACM_Revised.tex`](MindMate_ACM_Revised.tex)). Note: `MindMate_ACM.pdf` updated the Abstract to mention *"XML layouts and Jetpack Compose"*, while Sections 2, 6, and 7 retained the outdated Fragment / Firebase Auth / AndroidX Navigation claims listed below.

## Key Corrections Applied

1. **Authentication (Local Auth instead of Firebase Auth)**
   - **Previous claim:** *"Firebase Authentication for user authentication"* / *"User identity is handled by Firebase Authentication; passwords are never stored in the app database."*
   - **Actual implementation:** Authentication is handled locally by `UserSessionManager` using Android `SharedPreferences`, keyed by normalized email. Passwords are stored as salted **PBKDF2-HMAC-SHA256** hashes (with backward-compatible verification for legacy SHA-256 accounts), not via Firebase Authentication. (The `firebase-*` dependencies in `libs.versions.toml` / `app/build.gradle.kts` are unused and the `google-services` plugin is commented out.)

2. **UI Toolkit (Compose + XML Hybrid instead of XML + Fragments)**
   - **Previous claim:** *"XML layouts with ViewBinding and Material Components"* / *"UI fragments render state exposed by ViewModels."*
   - **Actual implementation:** MindMate uses a **hybrid UI**: Jetpack Compose with Material 3 (`MainActivity` hosting `HomeContent`, `SubjectsContent`, `AddSubjectScreen`, `TasksHubScreen`, `ScheduleScreen`, `ChatScreen`, `SubjectDetailsScreen`, `ProfileScreen`, `MyInformationScreen`) alongside XML layouts with ViewBinding (`SplashActivity`, `LoginActivity`, `RegisterActivity`, `TasksActivity`, `EditSubjectActivity`, `FocusActivity`). There are no UI `Fragment`s.

3. **Navigation (State Back Stack + Explicit/Implicit Intents instead of AndroidX Navigation)**
   - **Previous claim:** *"single-activity design and AndroidX Navigation between feature fragments"* / *"uses AndroidX Navigation."*
   - **Actual implementation:** Intra-shell navigation in `MainActivity` uses a Compose `SnapshotStateList<ScreenDestination>` back stack (`BackHandler`), cross-screen transitions (`Splash` → `Login`/`Register` → `MainActivity`, `TasksActivity`, `EditSubjectActivity`, `FocusActivity`) use explicit Android `Intent`s, and plan sharing / calendar export use implicit Android `Intent`s (`ACTION_SEND`, `CalendarContract` `ACTION_INSERT`). The AndroidX Navigation component is not used at runtime.

4. **Implemented Architecture, AI Agent, Scheduling & Reminders**
   - **Data Layer:** Repository interfaces (`SubjectRepository`, `TaskRepository`, `StudySessionRepository`, `FocusRepository`), `StudySession` entity, `Task.dueDate`, and `AppDatabase` v4 (`MIGRATION_3_4` + exported schema `4.json`).
   - **Scheduling, Reminders & Intents:** `ScheduleScreen`, `ScheduleLogic`, `Validators.validateTimeRange`, `DatePicker`/`TimePicker` dialogs, `ReminderWorker` + `ReminderScheduler` (WorkManager notifications), and implicit Share/Calendar intents.
   - **Gemini AI Study Assistant:** `com.example.mindmate.agent` (`LlmClient`, `GeminiClient`, `AgentTools`, `ToolExecutor`, `AgentOrchestrator`) + `ChatViewModel` + `ChatScreen`.
