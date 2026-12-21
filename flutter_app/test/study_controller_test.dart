import 'package:flutter_test/flutter_test.dart';
import 'package:mindmate_flutter/data/memory_repositories.dart';
import 'package:mindmate_flutter/models/models.dart';
import 'package:mindmate_flutter/state/study_controller.dart';

void main() {
  late MemoryStudyRepository repo;
  late StudyController study;

  setUp(() async {
    repo = MemoryStudyRepository();
    study = StudyController(repo, 'sara@mail.com');
    await study.load();
  });

  tearDown(() => study.dispose());

  test('addSubject stores the subject and its tasks', () async {
    await study.addSubject('Math', 80, const [
      TaskDraft(title: 'Limits', priority: TaskPriority.high),
      TaskDraft(title: 'Derivatives'),
    ]);
    expect(study.items, hasLength(1));
    expect(study.items.first.subject.name, 'Math');
    expect(study.items.first.subject.studyGoal, 80);
    expect(study.totalTasks, 2);
    expect(study.allTasks.map((t) => t.subjectName).toSet(), {'Math'});
  });

  test('toggling tasks updates progress', () async {
    await study.addSubject('Math', 100, const [TaskDraft(title: 'A'), TaskDraft(title: 'B')]);
    final first = study.items.first.tasks.first;

    await study.toggleTask(first, true);
    expect(study.doneTasks, 1);
    expect(study.overallPercent, 50);
    expect(study.items.first.progressPercent, 50);

    await study.toggleTask(study.items.first.tasks.first, false);
    expect(study.doneTasks, 0);
    expect(study.items.first.tasks.first.status, TaskStatus.pending);
  });

  test('unchecking keeps an in-progress status', () async {
    await study.addSubject('Math', 100, const [TaskDraft(title: 'A', status: TaskStatus.inProgress)]);
    final t = study.items.first.tasks.first;
    await study.toggleTask(t, false);
    expect(study.items.first.tasks.first.status, TaskStatus.inProgress);
  });

  test('addTask, updateTask and deleteTask', () async {
    await study.addSubject('Physics', 100);
    final id = study.items.first.subject.id!;

    await study.addTask(id, TaskDraft(title: 'Lab report', dueDate: DateTime(2026, 6, 1)));
    var task = study.items.first.tasks.single;
    expect(task.title, 'Lab report');
    expect(task.dueDate, DateTime(2026, 6, 1));

    await study.updateTask(task.copyWith(title: 'Lab report 2', priority: TaskPriority.high));
    task = study.items.first.tasks.single;
    expect(task.title, 'Lab report 2');
    expect(task.priority, TaskPriority.high);

    await study.deleteTask(task);
    expect(study.items.first.tasks, isEmpty);
  });

  test('updateSubject changes name and goal', () async {
    await study.addSubject('Math', 100);
    await study.updateSubject(study.items.first.subject.copyWith(name: 'Algebra', studyGoal: 70));
    expect(study.items.first.subject.name, 'Algebra');
    expect(study.items.first.subject.studyGoal, 70);
  });

  test('deleting a subject also deletes its tasks', () async {
    await study.addSubject('Math', 100, const [TaskDraft(title: 'A')]);
    await study.addSubject('Art', 100, const [TaskDraft(title: 'B')]);
    await study.deleteSubject(study.items.first.subject);
    expect(study.items.map((i) => i.subject.name), ['Art']);
    expect(study.totalTasks, 1);
  });

  test('each user only sees their own data', () async {
    await study.addSubject('Math', 100);
    final other = StudyController(repo, 'other@mail.com');
    await other.load();
    expect(other.items, isEmpty);
    other.dispose();
  });

  test('recordFocus increases the focus count for today', () async {
    expect(study.focusToday, 0);
    await study.recordFocus(25);
    await study.recordFocus(25);
    expect(study.focusToday, 2);
  });

  test('subjectById returns null for unknown ids', () {
    expect(study.subjectById(999), isNull);
  });
}
