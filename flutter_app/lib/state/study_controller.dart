import 'package:flutter/foundation.dart';

import '../data/repositories.dart';
import '../logic/focus_logic.dart';
import '../models/models.dart';

class StudyController extends ChangeNotifier {
  StudyController(this._repo, this.userId);

  final StudyRepository _repo;
  final String userId;

  List<SubjectWithTasks> items = const [];
  int focusToday = 0;
  bool _disposed = false;

  Future<void> load() async {
    items = await _repo.subjectsWithTasks(userId);
    focusToday = await _repo.focusSessionsSince(userId, startOfDay(DateTime.now()));
    notifyListeners();
  }

  int get totalTasks => items.fold(0, (sum, i) => sum + i.tasks.length);
  int get doneTasks => items.fold(0, (sum, i) => sum + i.doneCount);
  int get overallPercent => totalTasks == 0 ? 0 : doneTasks * 100 ~/ totalTasks;

  List<TaskWithSubject> get allTasks => [
        for (final i in items)
          for (final t in i.tasks) TaskWithSubject(task: t, subjectName: i.subject.name),
      ];

  SubjectWithTasks? subjectById(int id) {
    for (final i in items) {
      if (i.subject.id == id) return i;
    }
    return null;
  }

  Future<void> addSubject(String name, int goal, [List<TaskDraft> drafts = const []]) async {
    await _repo.addSubject(
      Subject(userId: userId, name: name.trim(), studyGoal: goal, createdAt: DateTime.now()),
      drafts,
    );
    await load();
  }

  Future<void> updateSubject(Subject subject) async {
    await _repo.updateSubject(subject);
    await load();
  }

  Future<void> deleteSubject(Subject subject) async {
    await _repo.deleteSubject(subject.id!);
    await load();
  }

  Future<void> addTask(int subjectId, TaskDraft draft) async {
    await _repo.addTask(draft.toTask(subjectId, DateTime.now()));
    await load();
  }

  Future<void> updateTask(Task task) async {
    await _repo.updateTask(task);
    await load();
  }

  Future<void> deleteTask(Task task) async {
    await _repo.deleteTask(task.id!);
    await load();
  }

  Future<void> toggleTask(Task task, bool done) async {
    final status = done
        ? TaskStatus.done
        : (task.status == TaskStatus.done ? TaskStatus.pending : task.status);
    await updateTask(task.copyWith(status: status));
  }

  Future<void> recordFocus(int minutes) async {
    await _repo.recordFocusSession(userId, minutes, DateTime.now());
    await load();
  }

  @override
  void notifyListeners() {
    if (!_disposed) super.notifyListeners();
  }

  @override
  void dispose() {
    _disposed = true;
    super.dispose();
  }
}
