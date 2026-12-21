import '../models/models.dart';

enum TaskFilter {
  all('All'),
  pending('Pending'),
  inProgress('In Progress'),
  completed('Completed');

  const TaskFilter(this.label);
  final String label;

  bool matches(Task t) {
    switch (this) {
      case TaskFilter.all:
        return true;
      case TaskFilter.pending:
        return t.status == TaskStatus.pending;
      case TaskFilter.inProgress:
        return t.status == TaskStatus.inProgress;
      case TaskFilter.completed:
        return t.isDone;
    }
  }
}

List<TaskWithSubject> filterTasks(
  List<TaskWithSubject> all, {
  TaskFilter status = TaskFilter.all,
  TaskPriority? priority,
  int? subjectId,
}) {
  final result = all.where((i) {
    if (!status.matches(i.task)) return false;
    if (priority != null && i.task.priority != priority) return false;
    if (subjectId != null && i.task.subjectId != subjectId) return false;
    return true;
  }).toList();
  result.sort((a, b) => b.task.createdAt.compareTo(a.task.createdAt));
  return result;
}
