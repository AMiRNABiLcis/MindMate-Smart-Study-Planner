import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../logic/format.dart';
import '../models/models.dart';
import '../state/focus_controller.dart';
import '../state/study_controller.dart';

const Color kPurple = Color(0xFF7C3AED);
const Color kTextPrimary = Color(0xFF1E1B4B);
const Color kTextSecondary = Color(0xFF64748B);

/// Pushed routes live above the session providers, so we hand the controllers over explicitly.
Future<T?> pushWithScope<T>(BuildContext context, Widget screen) {
  final study = context.read<StudyController>();
  final focus = context.read<FocusController>();
  return Navigator.of(context).push<T>(
    MaterialPageRoute<T>(
      builder: (_) => MultiProvider(
        providers: [
          ChangeNotifierProvider<StudyController>.value(value: study),
          ChangeNotifierProvider<FocusController>.value(value: focus),
        ],
        child: screen,
      ),
    ),
  );
}

class AppCard extends StatelessWidget {
  const AppCard({
    super.key,
    required this.child,
    this.onTap,
    this.color = Colors.white,
    this.padding = const EdgeInsets.all(16),
  });

  final Widget child;
  final VoidCallback? onTap;
  final Color color;
  final EdgeInsetsGeometry padding;

  @override
  Widget build(BuildContext context) {
    return Card(
      color: color,
      elevation: 0,
      margin: EdgeInsets.zero,
      clipBehavior: Clip.antiAlias,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      child: InkWell(onTap: onTap, child: Padding(padding: padding, child: child)),
    );
  }
}

class EmptyState extends StatelessWidget {
  const EmptyState({super.key, required this.message, this.icon = Icons.inbox_outlined});
  final String message;
  final IconData icon;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 32),
      child: Column(
        children: [
          Icon(icon, size: 48, color: kTextSecondary),
          const SizedBox(height: 12),
          Text(message, textAlign: TextAlign.center, style: const TextStyle(color: kTextSecondary)),
        ],
      ),
    );
  }
}

class Pill extends StatelessWidget {
  const Pill(this.text, {super.key, required this.background, required this.foreground});
  final String text;
  final Color background;
  final Color foreground;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(color: background, borderRadius: BorderRadius.circular(20)),
      child: Text(text, style: TextStyle(fontSize: 12, color: foreground, fontWeight: FontWeight.w600)),
    );
  }
}

class PriorityPill extends StatelessWidget {
  const PriorityPill(this.priority, {super.key});
  final TaskPriority priority;

  @override
  Widget build(BuildContext context) {
    switch (priority) {
      case TaskPriority.high:
        return Pill(priority.label, background: const Color(0xFFFFEBEE), foreground: const Color(0xFFD32F2F));
      case TaskPriority.medium:
        return Pill(priority.label, background: const Color(0xFFFFF3E0), foreground: const Color(0xFFEF6C00));
      case TaskPriority.low:
        return Pill(priority.label, background: const Color(0xFFE8F5E9), foreground: const Color(0xFF2E7D32));
    }
  }
}

class StatusPill extends StatelessWidget {
  const StatusPill(this.status, {super.key});
  final TaskStatus status;

  @override
  Widget build(BuildContext context) {
    switch (status) {
      case TaskStatus.pending:
        return Pill(status.label, background: const Color(0xFFECEBF5), foreground: kTextSecondary);
      case TaskStatus.inProgress:
        return Pill(status.label, background: const Color(0xFFE3F2FD), foreground: const Color(0xFF1565C0));
      case TaskStatus.done:
        return Pill(status.label, background: const Color(0xFFE8F5E9), foreground: const Color(0xFF2E7D32));
    }
  }
}

class SubjectCard extends StatelessWidget {
  const SubjectCard({super.key, required this.data, required this.onTap});
  final SubjectWithTasks data;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final percent = data.progressPercent;
    return AppCard(
      onTap: onTap,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(data.subject.name,
                    style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700, color: kTextPrimary)),
              ),
              Text('$percent%', style: const TextStyle(fontWeight: FontWeight.w700, color: kPurple)),
            ],
          ),
          const SizedBox(height: 4),
          Text('${data.doneCount}/${data.tasks.length} tasks done',
              style: const TextStyle(color: kTextSecondary, fontSize: 12)),
          const SizedBox(height: 10),
          ClipRRect(
            borderRadius: BorderRadius.circular(8),
            child: LinearProgressIndicator(
              value: percent / 100,
              minHeight: 8,
              backgroundColor: const Color(0xFFEDE9FE),
              color: kPurple,
            ),
          ),
        ],
      ),
    );
  }
}

class TaskTile extends StatelessWidget {
  const TaskTile({
    super.key,
    required this.task,
    this.subjectName,
    required this.onToggle,
    required this.onEdit,
    required this.onDelete,
  });

  final Task task;
  final String? subjectName;
  final ValueChanged<bool> onToggle;
  final VoidCallback onEdit;
  final VoidCallback onDelete;

  @override
  Widget build(BuildContext context) {
    final overdue = task.isOverdue(DateTime.now());
    return AppCard(
      padding: const EdgeInsets.fromLTRB(4, 10, 4, 10),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Checkbox(value: task.isDone, onChanged: (v) => onToggle(v ?? false)),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SizedBox(height: 8),
                Text(
                  task.title,
                  style: TextStyle(
                    fontWeight: FontWeight.w600,
                    color: kTextPrimary,
                    decoration: task.isDone ? TextDecoration.lineThrough : null,
                  ),
                ),
                if (subjectName != null)
                  Text(subjectName!, style: const TextStyle(fontSize: 12, color: kTextSecondary)),
                const SizedBox(height: 6),
                Wrap(
                  spacing: 6,
                  runSpacing: 4,
                  children: [
                    PriorityPill(task.priority),
                    StatusPill(task.status),
                    if (task.dueDate != null)
                      Pill(
                        'Due ${formatDate(task.dueDate!)}',
                        background: overdue ? const Color(0xFFFFEBEE) : const Color(0xFFECEBF5),
                        foreground: overdue ? const Color(0xFFD32F2F) : kTextSecondary,
                      ),
                  ],
                ),
              ],
            ),
          ),
          PopupMenuButton<String>(
            onSelected: (v) => v == 'edit' ? onEdit() : onDelete(),
            itemBuilder: (_) => const [
              PopupMenuItem(value: 'edit', child: Text('Edit')),
              PopupMenuItem(value: 'delete', child: Text('Delete')),
            ],
          ),
        ],
      ),
    );
  }
}
