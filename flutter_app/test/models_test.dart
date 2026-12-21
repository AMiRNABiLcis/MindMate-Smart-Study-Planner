import 'package:flutter_test/flutter_test.dart';
import 'package:mindmate_flutter/models/models.dart';

Task task(TaskStatus status, {DateTime? due}) => Task(
      subjectId: 1,
      title: 't',
      status: status,
      dueDate: due,
      createdAt: DateTime(2026, 1, 1),
    );

SubjectWithTasks subjectWith(List<Task> tasks) => SubjectWithTasks(
      subject: Subject(userId: 'u', name: 'Math', createdAt: DateTime(2026, 1, 1)),
      tasks: tasks,
    );

void main() {
  group('SubjectWithTasks.progressPercent', () {
    test('0 when there are no tasks', () {
      expect(subjectWith([]).progressPercent, 0);
    });
    test('100 when all are done', () {
      final s = subjectWith([task(TaskStatus.done), task(TaskStatus.done)]);
      expect(s.progressPercent, 100);
      expect(s.doneCount, 2);
    });
    test('rounds down for partial progress', () {
      expect(subjectWith([task(TaskStatus.done), task(TaskStatus.pending), task(TaskStatus.pending)]).progressPercent, 33);
      expect(subjectWith([task(TaskStatus.done), task(TaskStatus.done), task(TaskStatus.inProgress)]).progressPercent, 66);
    });
  });

  group('Task', () {
    test('isDone follows the status', () {
      expect(task(TaskStatus.done).isDone, isTrue);
      expect(task(TaskStatus.inProgress).isDone, isFalse);
    });
    test('isOverdue only for unfinished tasks past their due date', () {
      final now = DateTime(2026, 5, 10);
      expect(task(TaskStatus.pending, due: DateTime(2026, 5, 9)).isOverdue(now), isTrue);
      expect(task(TaskStatus.pending, due: DateTime(2026, 5, 11)).isOverdue(now), isFalse);
      expect(task(TaskStatus.done, due: DateTime(2026, 5, 9)).isOverdue(now), isFalse);
      expect(task(TaskStatus.pending).isOverdue(now), isFalse);
    });
    test('copyWith can clear the due date', () {
      final t = task(TaskStatus.pending, due: DateTime(2026, 5, 9));
      expect(t.copyWith(clearDueDate: true).dueDate, isNull);
      expect(t.copyWith(title: 'x').dueDate, DateTime(2026, 5, 9));
    });
  });

  test('enum parsing falls back to defaults', () {
    expect(TaskPriority.fromName('high'), TaskPriority.high);
    expect(TaskPriority.fromName('???'), TaskPriority.medium);
    expect(TaskStatus.fromName('inProgress'), TaskStatus.inProgress);
    expect(TaskStatus.fromName(null), TaskStatus.pending);
  });
}
