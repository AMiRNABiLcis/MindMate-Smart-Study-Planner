import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../models/models.dart';
import '../../state/study_controller.dart';
import '../dialogs.dart';
import '../widgets.dart';

class SubjectDetailsScreen extends StatelessWidget {
  const SubjectDetailsScreen({super.key, required this.subjectId});
  final int subjectId;

  @override
  Widget build(BuildContext context) {
    final study = context.watch<StudyController>();
    final data = study.subjectById(subjectId);

    if (data == null) {
      return Scaffold(
        appBar: AppBar(title: const Text('Subject')),
        body: const Center(child: Text('Subject not found')),
      );
    }

    return Scaffold(
      appBar: AppBar(
        title: Text(data.subject.name),
        actions: [
          IconButton(
            tooltip: 'Edit subject',
            icon: const Icon(Icons.edit_outlined),
            onPressed: () async {
              final result = await showSubjectEditor(context, data.subject);
              if (result != null) {
                await study.updateSubject(
                  data.subject.copyWith(name: result.name, studyGoal: result.goal),
                );
              }
            },
          ),
          IconButton(
            tooltip: 'Delete subject',
            icon: const Icon(Icons.delete_outline),
            onPressed: () async {
              final navigator = Navigator.of(context);
              final ok = await confirmDialog(
                context,
                'Delete subject?',
                'This also deletes all of its tasks.',
              );
              if (ok) {
                await study.deleteSubject(data.subject);
                navigator.pop();
              }
            },
          ),
        ],
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () async {
          final draft = await showTaskEditor(context);
          if (draft != null) await study.addTask(subjectId, draft);
        },
        icon: const Icon(Icons.add),
        label: const Text('Add Task'),
      ),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 96),
        children: [
          AppCard(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    const Text('Progress', style: TextStyle(fontWeight: FontWeight.w600)),
                    const Spacer(),
                    Text('${data.progressPercent}%',
                        style: const TextStyle(fontWeight: FontWeight.w800, color: kPurple)),
                  ],
                ),
                const SizedBox(height: 8),
                ClipRRect(
                  borderRadius: BorderRadius.circular(8),
                  child: LinearProgressIndicator(
                    value: data.progressPercent / 100,
                    minHeight: 8,
                    backgroundColor: const Color(0xFFEDE9FE),
                    color: kPurple,
                  ),
                ),
                const SizedBox(height: 8),
                Text(
                  '${data.doneCount}/${data.tasks.length} tasks done • Study goal ${data.subject.studyGoal}%',
                  style: const TextStyle(color: kTextSecondary, fontSize: 12),
                ),
              ],
            ),
          ),
          const SizedBox(height: 20),
          const Text('Tasks',
              style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700, color: kTextPrimary)),
          const SizedBox(height: 8),
          if (data.tasks.isEmpty)
            const EmptyState(message: 'No tasks yet. Tap "Add Task".')
          else
            for (final task in data.tasks)
              Padding(
                padding: const EdgeInsets.only(bottom: 10),
                child: TaskTile(
                  task: task,
                  onToggle: (done) => study.toggleTask(task, done),
                  onEdit: () => editTask(context, study, task),
                  onDelete: () => deleteTaskWithConfirm(context, study, task),
                ),
              ),
        ],
      ),
    );
  }
}

Future<void> editTask(BuildContext context, StudyController study, Task task) async {
  final draft = await showTaskEditor(context, initial: TaskDraft.fromTask(task));
  if (draft == null) return;
  await study.updateTask(
    task.copyWith(
      title: draft.title,
      priority: draft.priority,
      status: draft.status,
      dueDate: draft.dueDate,
      clearDueDate: draft.dueDate == null,
    ),
  );
}

Future<void> deleteTaskWithConfirm(BuildContext context, StudyController study, Task task) async {
  final ok = await confirmDialog(context, 'Delete task?', '"${task.title}" will be removed.');
  if (ok) await study.deleteTask(task);
}
