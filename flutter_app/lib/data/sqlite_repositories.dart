import 'package:shared_preferences/shared_preferences.dart';
import 'package:sqflite/sqflite.dart';

import '../logic/password_hasher.dart';
import '../models/models.dart';
import 'memory_repositories.dart' show normalizeEmail;
import 'repositories.dart';

class SqliteAuthRepository implements AuthRepository {
  SqliteAuthRepository(this._db, this._prefs);

  final Database _db;
  final SharedPreferences _prefs;
  static const _currentKey = 'current_email';

  @override
  Future<AppUser?> currentUser() async {
    final email = _prefs.getString(_currentKey);
    if (email == null) return null;
    final rows = await _db.query('users', where: 'email = ?', whereArgs: [email]);
    if (rows.isEmpty) return null;
    return AppUser(name: rows.first['name'] as String, email: email);
  }

  @override
  Future<AuthResult> register(String name, String email, String password) async {
    final key = normalizeEmail(email);
    final existing = await _db.query('users', where: 'email = ?', whereArgs: [key]);
    if (existing.isNotEmpty) return AuthResult.emailExists;
    final salt = PasswordHasher.generateSalt();
    await _db.insert('users', {
      'email': key,
      'name': name.trim(),
      'salt': salt,
      'hash': PasswordHasher.hash(password, salt),
    });
    await _prefs.setString(_currentKey, key);
    return AuthResult.success;
  }

  @override
  Future<AuthResult> login(String email, String password) async {
    final key = normalizeEmail(email);
    final rows = await _db.query('users', where: 'email = ?', whereArgs: [key]);
    if (rows.isEmpty) return AuthResult.emailNotFound;
    final row = rows.first;
    if (!PasswordHasher.verify(password, row['salt'] as String, row['hash'] as String)) {
      return AuthResult.wrongPassword;
    }
    await _prefs.setString(_currentKey, key);
    return AuthResult.success;
  }

  @override
  Future<void> updateName(String name) async {
    final email = _prefs.getString(_currentKey);
    if (email == null) return;
    await _db.update('users', {'name': name.trim()}, where: 'email = ?', whereArgs: [email]);
  }

  @override
  Future<void> logout() async {
    await _prefs.remove(_currentKey);
  }
}

class SqliteStudyRepository implements StudyRepository {
  SqliteStudyRepository(this._db);
  final Database _db;

  Subject _subjectFrom(Map<String, Object?> m) => Subject(
        id: m['id'] as int,
        userId: m['user_id'] as String,
        name: m['name'] as String,
        studyGoal: m['study_goal'] as int,
        createdAt: DateTime.fromMillisecondsSinceEpoch(m['created_at'] as int),
      );

  Task _taskFrom(Map<String, Object?> m) => Task(
        id: m['id'] as int,
        subjectId: m['subject_id'] as int,
        title: m['title'] as String,
        priority: TaskPriority.fromName(m['priority'] as String?),
        status: TaskStatus.fromName(m['status'] as String?),
        dueDate: m['due_date'] == null
            ? null
            : DateTime.fromMillisecondsSinceEpoch(m['due_date'] as int),
        createdAt: DateTime.fromMillisecondsSinceEpoch(m['created_at'] as int),
      );

  Map<String, Object?> _taskMap(Task t) => {
        'subject_id': t.subjectId,
        'title': t.title,
        'priority': t.priority.name,
        'status': t.status.name,
        'due_date': t.dueDate?.millisecondsSinceEpoch,
        'created_at': t.createdAt.millisecondsSinceEpoch,
      };

  @override
  Future<List<SubjectWithTasks>> subjectsWithTasks(String userId) async {
    final subjectRows = await _db.query(
      'subjects',
      where: 'user_id = ?',
      whereArgs: [userId],
      orderBy: 'created_at ASC, id ASC',
    );
    final taskRows = await _db.rawQuery(
      'SELECT t.* FROM tasks t JOIN subjects s ON s.id = t.subject_id '
      'WHERE s.user_id = ? ORDER BY t.created_at ASC, t.id ASC',
      [userId],
    );
    final tasks = taskRows.map(_taskFrom).toList();
    return [
      for (final row in subjectRows)
        SubjectWithTasks(
          subject: _subjectFrom(row),
          tasks: tasks.where((t) => t.subjectId == row['id']).toList(),
        ),
    ];
  }

  @override
  Future<int> addSubject(Subject subject, List<TaskDraft> tasks) {
    return _db.transaction<int>((txn) async {
      final id = await txn.insert('subjects', {
        'user_id': subject.userId,
        'name': subject.name.trim(),
        'study_goal': subject.studyGoal,
        'created_at': subject.createdAt.millisecondsSinceEpoch,
      });
      for (final draft in tasks) {
        await txn.insert('tasks', _taskMap(draft.toTask(id, subject.createdAt)));
      }
      return id;
    });
  }

  @override
  Future<void> updateSubject(Subject subject) async {
    await _db.update(
      'subjects',
      {'name': subject.name.trim(), 'study_goal': subject.studyGoal},
      where: 'id = ?',
      whereArgs: [subject.id],
    );
  }

  @override
  Future<void> deleteSubject(int subjectId) async {
    // tasks are removed by ON DELETE CASCADE
    await _db.delete('subjects', where: 'id = ?', whereArgs: [subjectId]);
  }

  @override
  Future<int> addTask(Task task) => _db.insert('tasks', _taskMap(task));

  @override
  Future<void> updateTask(Task task) async {
    await _db.update('tasks', _taskMap(task), where: 'id = ?', whereArgs: [task.id]);
  }

  @override
  Future<void> deleteTask(int taskId) async {
    await _db.delete('tasks', where: 'id = ?', whereArgs: [taskId]);
  }

  @override
  Future<void> recordFocusSession(String userId, int minutes, DateTime at) async {
    await _db.insert('focus_sessions', {
      'user_id': userId,
      'duration_minutes': minutes,
      'completed_at': at.millisecondsSinceEpoch,
    });
  }

  @override
  Future<int> focusSessionsSince(String userId, DateTime since) async {
    final rows = await _db.rawQuery(
      'SELECT COUNT(*) FROM focus_sessions WHERE user_id = ? AND completed_at >= ?',
      [userId, since.millisecondsSinceEpoch],
    );
    return Sqflite.firstIntValue(rows) ?? 0;
  }
}
