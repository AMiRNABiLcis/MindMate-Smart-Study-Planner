enum TaskPriority {
  high('High'),
  medium('Medium'),
  low('Low');

  const TaskPriority(this.label);
  final String label;

  static TaskPriority fromName(String? name) => TaskPriority.values.firstWhere(
        (p) => p.name == name,
        orElse: () => TaskPriority.medium,
      );
}

enum TaskStatus {
  pending('Pending'),
  inProgress('In Progress'),
  done('Done');

  const TaskStatus(this.label);
  final String label;

  static TaskStatus fromName(String? name) => TaskStatus.values.firstWhere(
        (s) => s.name == name,
        orElse: () => TaskStatus.pending,
      );
}

class AppUser {
  const AppUser({required this.name, required this.email});
  final String name;
  final String email;

  AppUser copyWith({String? name}) => AppUser(name: name ?? this.name, email: email);
}

class Subject {
  const Subject({
    this.id,
    required this.userId,
    required this.name,
    this.studyGoal = 100,
    required this.createdAt,
  });

  final int? id;
  final String userId;
  final String name;
  final int studyGoal; // 0..100
  final DateTime createdAt;

  Subject copyWith({int? id, String? name, int? studyGoal}) => Subject(
        id: id ?? this.id,
        userId: userId,
        name: name ?? this.name,
        studyGoal: studyGoal ?? this.studyGoal,
        createdAt: createdAt,
      );
}

class Task {
  const Task({
    this.id,
    required this.subjectId,
    required this.title,
    this.priority = TaskPriority.medium,
    this.status = TaskStatus.pending,
    this.dueDate,
    required this.createdAt,
  });

  final int? id;
  final int subjectId;
  final String title;
  final TaskPriority priority;
  final TaskStatus status;
  final DateTime? dueDate;
  final DateTime createdAt;

  bool get isDone => status == TaskStatus.done;

  bool isOverdue(DateTime now) => !isDone && dueDate != null && dueDate!.isBefore(now);

  Task copyWith({
    int? id,
    String? title,
    TaskPriority? priority,
    TaskStatus? status,
    DateTime? dueDate,
    bool clearDueDate = false,
  }) =>
      Task(
        id: id ?? this.id,
        subjectId: subjectId,
        title: title ?? this.title,
        priority: priority ?? this.priority,
        status: status ?? this.status,
        dueDate: clearDueDate ? null : (dueDate ?? this.dueDate),
        createdAt: createdAt,
      );
}

/// A task that has not been saved yet (used by the "add subject" and task dialogs).
class TaskDraft {
  const TaskDraft({
    required this.title,
    this.priority = TaskPriority.medium,
    this.status = TaskStatus.pending,
    this.dueDate,
  });

  final String title;
  final TaskPriority priority;
  final TaskStatus status;
  final DateTime? dueDate;

  factory TaskDraft.fromTask(Task t) => TaskDraft(
        title: t.title,
        priority: t.priority,
        status: t.status,
        dueDate: t.dueDate,
      );

  Task toTask(int subjectId, DateTime now) => Task(
        subjectId: subjectId,
        title: title.trim(),
        priority: priority,
        status: status,
        dueDate: dueDate,
        createdAt: now,
      );
}

class SubjectWithTasks {
  const SubjectWithTasks({required this.subject, required this.tasks});
  final Subject subject;
  final List<Task> tasks;

  int get doneCount => tasks.where((t) => t.isDone).length;
  int get progressPercent => tasks.isEmpty ? 0 : doneCount * 100 ~/ tasks.length;
}

class TaskWithSubject {
  const TaskWithSubject({required this.task, required this.subjectName});
  final Task task;
  final String subjectName;
}
