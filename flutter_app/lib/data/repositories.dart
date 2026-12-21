import '../models/models.dart';

enum AuthResult { success, emailExists, emailNotFound, wrongPassword }

abstract class AuthRepository {
  Future<AppUser?> currentUser();
  Future<AuthResult> register(String name, String email, String password);
  Future<AuthResult> login(String email, String password);
  Future<void> updateName(String name);
  Future<void> logout();
}

abstract class StudyRepository {
  Future<List<SubjectWithTasks>> subjectsWithTasks(String userId);
  Future<int> addSubject(Subject subject, List<TaskDraft> tasks);
  Future<void> updateSubject(Subject subject);
  Future<void> deleteSubject(int subjectId);
  Future<int> addTask(Task task);
  Future<void> updateTask(Task task);
  Future<void> deleteTask(int taskId);
  Future<void> recordFocusSession(String userId, int minutes, DateTime at);
  Future<int> focusSessionsSince(String userId, DateTime since);
}
