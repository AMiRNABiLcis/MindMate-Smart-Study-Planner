import 'package:flutter_test/flutter_test.dart';
import 'package:mindmate_flutter/logic/task_filters.dart';
import 'package:mindmate_flutter/models/models.dart';

TaskWithSubject item(
  String title,
  TaskStatus status,
  TaskPriority priority,
  int subjectId,
  int day,
) =>
    TaskWithSubject(
      subjectName: 'S$subjectId',
      task: Task(
        subjectId: subjectId,
        title: title,
        status: status,
        priority: priority,
        createdAt: DateTime(2026, 1, day),
      ),
    );

void main() {
  final all = [
    item('a', TaskStatus.pending, TaskPriority.high, 1, 1),
    item('b', TaskStatus.inProgress, TaskPriority.low, 1, 2),
    item('c', TaskStatus.done, TaskPriority.high, 2, 3),
    item('d', TaskStatus.pending, TaskPriority.medium, 2, 4),
  ];

  List<String> titles(List<TaskWithSubject> l) => l.map((e) => e.task.title).toList();

  test('all returns everything, newest first', () {
    expect(titles(filterTasks(all)), ['d', 'c', 'b', 'a']);
  });

  test('filters by status', () {
    expect(titles(filterTasks(all, status: TaskFilter.pending)), ['d', 'a']);
    expect(titles(filterTasks(all, status: TaskFilter.inProgress)), ['b']);
    expect(titles(filterTasks(all, status: TaskFilter.completed)), ['c']);
  });

  test('filters by priority and subject together', () {
    expect(titles(filterTasks(all, priority: TaskPriority.high)), ['c', 'a']);
    expect(titles(filterTasks(all, subjectId: 2)), ['d', 'c']);
    expect(
      titles(filterTasks(all, priority: TaskPriority.high, subjectId: 2, status: TaskFilter.completed)),
      ['c'],
    );
  });

  test('returns an empty list when nothing matches', () {
    expect(filterTasks(all, status: TaskFilter.completed, priority: TaskPriority.low), isEmpty);
  });
}
