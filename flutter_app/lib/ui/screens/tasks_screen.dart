import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../logic/task_filters.dart';
import '../../models/models.dart';
import '../../state/study_controller.dart';
import '../widgets.dart';
import 'subject_details_screen.dart' show editTask, deleteTaskWithConfirm;

class TasksScreen extends StatefulWidget {
  const TasksScreen({super.key});

  @override
  State<TasksScreen> createState() => _TasksScreenState();
}

class _TasksScreenState extends State<TasksScreen> {
  TaskFilter _status = TaskFilter.all;
  TaskPriority? _priority;
  int? _subjectId;

  @override
  Widget build(BuildContext context) {
    final study = context.watch<StudyController>();
    final all = study.allTasks;
    final tasks = filterTasks(all, status: _status, priority: _priority, subjectId: _subjectId);

    // If the selected subject was deleted, fall back to "all subjects".
    final subjectIds = study.items.map((i) => i.subject.id).toSet();
    final subjectValue = subjectIds.contains(_subjectId) ? _subjectId : null;

    return Scaffold(
      appBar: AppBar(title: const Text('My Tasks')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(20, 0, 20, 24),
        children: [
          Text('${study.doneTasks} of ${study.totalTasks} tasks completed',
              style: const TextStyle(color: kTextSecondary)),
          const SizedBox(height: 12),
          SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            child: Row(
              children: [
                for (final f in TaskFilter.values)
                  Padding(
                    padding: const EdgeInsets.only(right: 8),
                    child: ChoiceChip(
                      label: Text('${f.label} (${all.where((t) => f.matches(t.task)).length})'),
                      selected: _status == f,
                      onSelected: (_) => setState(() => _status = f),
                    ),
                  ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Expanded(
                child: DropdownButton<TaskPriority?>(
                  isExpanded: true,
                  value: _priority,
                  hint: const Text('Priority'),
                  items: [
                    const DropdownMenuItem<TaskPriority?>(value: null, child: Text('All priorities')),
                    for (final p in TaskPriority.values)
                      DropdownMenuItem<TaskPriority?>(value: p, child: Text(p.label)),
                  ],
                  onChanged: (v) => setState(() => _priority = v),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: DropdownButton<int?>(
                  isExpanded: true,
                  value: subjectValue,
                  hint: const Text('Subject'),
                  items: [
                    const DropdownMenuItem<int?>(value: null, child: Text('All subjects')),
                    for (final i in study.items)
                      DropdownMenuItem<int?>(value: i.subject.id, child: Text(i.subject.name)),
                  ],
                  onChanged: (v) => setState(() => _subjectId = v),
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),
          if (tasks.isEmpty)
            EmptyState(
              message: all.isEmpty
                  ? 'No tasks yet. Create a subject with tasks!'
                  : 'No tasks match these filters.',
              icon: Icons.checklist,
            )
          else
            for (final item in tasks)
              Padding(
                padding: const EdgeInsets.only(bottom: 10),
                child: TaskTile(
                  task: item.task,
                  subjectName: item.subjectName,
                  onToggle: (done) => study.toggleTask(item.task, done),
                  onEdit: () => editTask(context, study, item.task),
                  onDelete: () => deleteTaskWithConfirm(context, study, item.task),
                ),
              ),
        ],
      ),
    );
  }
}
