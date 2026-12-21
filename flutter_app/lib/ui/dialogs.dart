import 'package:flutter/material.dart';

import '../logic/format.dart';
import '../logic/validators.dart';
import '../models/models.dart';

Future<bool> confirmDialog(BuildContext context, String title, String message) async {
  final result = await showDialog<bool>(
    context: context,
    builder: (ctx) => AlertDialog(
      title: Text(title),
      content: Text(message),
      actions: [
        TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancel')),
        FilledButton(onPressed: () => Navigator.pop(ctx, true), child: const Text('Confirm')),
      ],
    ),
  );
  return result ?? false;
}

Future<TaskDraft?> showTaskEditor(BuildContext context, {TaskDraft? initial}) {
  return showDialog<TaskDraft>(
    context: context,
    builder: (_) => _TaskEditorDialog(initial: initial),
  );
}

class _TaskEditorDialog extends StatefulWidget {
  const _TaskEditorDialog({this.initial});
  final TaskDraft? initial;

  @override
  State<_TaskEditorDialog> createState() => _TaskEditorDialogState();
}

class _TaskEditorDialogState extends State<_TaskEditorDialog> {
  late final TextEditingController _title =
      TextEditingController(text: widget.initial?.title ?? '');
  late TaskPriority _priority = widget.initial?.priority ?? TaskPriority.medium;
  late TaskStatus _status = widget.initial?.status ?? TaskStatus.pending;
  late DateTime? _dueDate = widget.initial?.dueDate;
  String? _error;

  @override
  void dispose() {
    _title.dispose();
    super.dispose();
  }

  Future<void> _pickDate() async {
    final now = DateTime.now();
    final picked = await showDatePicker(
      context: context,
      initialDate: _dueDate ?? now,
      firstDate: DateTime(now.year - 1),
      lastDate: DateTime(now.year + 5),
    );
    if (picked != null) setState(() => _dueDate = picked);
  }

  void _save() {
    final error = Validators.taskTitle(_title.text);
    if (error != null) {
      setState(() => _error = error);
      return;
    }
    Navigator.pop(
      context,
      TaskDraft(
        title: _title.text.trim(),
        priority: _priority,
        status: _status,
        dueDate: _dueDate,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: Text(widget.initial == null ? 'New task' : 'Edit task'),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            TextField(
              key: const Key('task_title_field'),
              controller: _title,
              decoration: InputDecoration(labelText: 'Task title', errorText: _error),
            ),
            const SizedBox(height: 16),
            const Text('Priority', style: TextStyle(fontWeight: FontWeight.w600)),
            Wrap(
              spacing: 8,
              children: [
                for (final p in TaskPriority.values)
                  ChoiceChip(
                    label: Text(p.label),
                    selected: _priority == p,
                    onSelected: (_) => setState(() => _priority = p),
                  ),
              ],
            ),
            const SizedBox(height: 12),
            const Text('Status', style: TextStyle(fontWeight: FontWeight.w600)),
            Wrap(
              spacing: 8,
              children: [
                for (final s in TaskStatus.values)
                  ChoiceChip(
                    label: Text(s.label),
                    selected: _status == s,
                    onSelected: (_) => setState(() => _status = s),
                  ),
              ],
            ),
            const SizedBox(height: 12),
            Row(
              children: [
                Expanded(
                  child: OutlinedButton.icon(
                    onPressed: _pickDate,
                    icon: const Icon(Icons.event),
                    label: Text(_dueDate == null ? 'Set due date' : formatDate(_dueDate!)),
                  ),
                ),
                if (_dueDate != null)
                  IconButton(
                    tooltip: 'Clear due date',
                    icon: const Icon(Icons.clear),
                    onPressed: () => setState(() => _dueDate = null),
                  ),
              ],
            ),
          ],
        ),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: const Text('Cancel')),
        FilledButton(key: const Key('task_save'), onPressed: _save, child: const Text('Save')),
      ],
    );
  }
}

Future<({String name, int goal})?> showSubjectEditor(BuildContext context, Subject subject) {
  return showDialog<({String name, int goal})>(
    context: context,
    builder: (_) => _SubjectEditorDialog(subject: subject),
  );
}

class _SubjectEditorDialog extends StatefulWidget {
  const _SubjectEditorDialog({required this.subject});
  final Subject subject;

  @override
  State<_SubjectEditorDialog> createState() => _SubjectEditorDialogState();
}

class _SubjectEditorDialogState extends State<_SubjectEditorDialog> {
  final _formKey = GlobalKey<FormState>();
  late final TextEditingController _name = TextEditingController(text: widget.subject.name);
  late final TextEditingController _goal =
      TextEditingController(text: widget.subject.studyGoal.toString());

  @override
  void dispose() {
    _name.dispose();
    _goal.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: const Text('Edit subject'),
      content: Form(
        key: _formKey,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            TextFormField(
              controller: _name,
              decoration: const InputDecoration(labelText: 'Subject name'),
              validator: Validators.subjectName,
            ),
            const SizedBox(height: 12),
            TextFormField(
              controller: _goal,
              keyboardType: TextInputType.number,
              decoration: const InputDecoration(labelText: 'Study goal %'),
              validator: Validators.studyGoal,
            ),
          ],
        ),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: const Text('Cancel')),
        FilledButton(
          onPressed: () {
            if (_formKey.currentState!.validate()) {
              Navigator.pop(context, (name: _name.text.trim(), goal: int.parse(_goal.text.trim())));
            }
          },
          child: const Text('Save'),
        ),
      ],
    );
  }
}
