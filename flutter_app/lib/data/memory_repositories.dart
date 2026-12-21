import '../logic/password_hasher.dart';
import '../models/models.dart';
import 'repositories.dart';

String normalizeEmail(String email) => email.trim().toLowerCase();

class _Credentials {
  _Credentials(this.name, this.salt, this.hash);
  String name;
  final String salt;
  final String hash;
}

/// In-memory implementation, used by the tests (no database needed).
class MemoryAuthRepository implements AuthRepository {
  final Map<String, _Credentials> _users = {};
  String? _currentEmail;

  @override
  Future<AppUser?> currentUser() async {
    final email = _currentEmail;
    if (email == null) return null;
    return AppUser(name: _users[email]!.name, email: email);
  }

  @override
  Future<AuthResult> register(String name, String email, String password) async {
    final key = normalizeEmail(email);
    if (_users.containsKey(key)) return AuthResult.emailExists;
    final salt = PasswordHasher.generateSalt();
    _users[key] = _Credentials(name.trim(), salt, PasswordHasher.hash(password, salt));
    _currentEmail = key;
    return AuthResult.success;
  }

  @override
  Future<AuthResult> login(String email, String password) async {
    final key = normalizeEmail(email);
    final creds = _users[key];
    if (creds == null) return AuthResult.emailNotFound;
    if (!PasswordHasher.verify(password, creds.salt, creds.hash)) {
      return AuthResult.wrongPassword;
    }
    _currentEmail = key;
    return AuthResult.success;
  }

  @override
  Future<void> updateName(String name) async {
    final email = _currentEmail;
    if (email != null) _users[email]!.name = name.trim();
  }

  @override
  Future<void> logout() async => _currentEmail = null;
}

class MemoryStudyRepository implements StudyRepository {
  final List<Subject> _subjects = [];
  final List<Task> _tasks = [];
  final List<({String userId, int minutes, DateTime at})> _focus = [];
  int _nextSubjectId = 1;
  int _nextTaskId = 1;

  @override
  Future<List<SubjectWithTasks>> subjectsWithTasks(String userId) async => [
        for (final s in _subjects.where((s) => s.userId == userId))
          SubjectWithTasks(
            subject: s,
            tasks: _tasks.where((t) => t.subjectId == s.id).toList(),
          ),
      ];

  @override
  Future<int> addSubject(Subject subject, List<TaskDraft> tasks) async {
    final id = _nextSubjectId++;
    _subjects.add(subject.copyWith(id: id));
    for (final d in tasks) {
      _tasks.add(d.toTask(id, subject.createdAt).copyWith(id: _nextTaskId++));
    }
    return id;
  }

  @override
  Future<void> updateSubject(Subject subject) async {
    final i = _subjects.indexWhere((s) => s.id == subject.id);
    if (i != -1) _subjects[i] = subject;
  }

  @override
  Future<void> deleteSubject(int subjectId) async {
    _subjects.removeWhere((s) => s.id == subjectId);
    _tasks.removeWhere((t) => t.subjectId == subjectId); // cascade
  }

  @override
  Future<int> addTask(Task task) async {
    final id = _nextTaskId++;
    _tasks.add(task.copyWith(id: id));
    return id;
  }

  @override
  Future<void> updateTask(Task task) async {
    final i = _tasks.indexWhere((t) => t.id == task.id);
    if (i != -1) _tasks[i] = task;
  }

  @override
  Future<void> deleteTask(int taskId) async => _tasks.removeWhere((t) => t.id == taskId);

  @override
  Future<void> recordFocusSession(String userId, int minutes, DateTime at) async =>
      _focus.add((userId: userId, minutes: minutes, at: at));

  @override
  Future<int> focusSessionsSince(String userId, DateTime since) async =>
      _focus.where((f) => f.userId == userId && !f.at.isBefore(since)).length;
}
