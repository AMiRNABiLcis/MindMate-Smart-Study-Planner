# MindMate – Flutter app

Flutter companion of the MindMate study planner: local Auth, Subjects, Tasks (priority / status / due date),
progress tracking and a Pomodoro focus timer. Data is stored locally (SQLite via `sqflite`).

## Run
```bash
# 1) inside this folder, generate the android/ios/web folders (keeps lib/, test/, pubspec.yaml)
flutter create --project-name mindmate_flutter --org com.example .
# 2) install packages
flutter pub get
# 3) run the tests
flutter test
# 4) run the app
flutter run
```

## Structure
```
lib/models      Subject, Task, TaskDraft, SubjectWithTasks ...
lib/logic       validators, focus (Pomodoro) logic, task filters, password hashing  (pure Dart, unit-tested)
lib/data        repository interfaces + SQLite implementation + in-memory implementation (used by tests)
lib/state       AuthController, StudyController, FocusController (ChangeNotifier + provider)
lib/ui          screens and widgets
test/           unit tests + widget tests
```

## Notes
* Same rules as the Android app: study goal 0..100, priorities High/Medium/Low, status Pending/In Progress/Done,
  Pomodoro 25 min focus, 5 min short break, 15 min long break after every 4th focus session.
* Passwords are stored as a salted, iterated SHA-256 hash (never in plain text).
* Deleting a subject deletes its tasks (SQLite `ON DELETE CASCADE`).
