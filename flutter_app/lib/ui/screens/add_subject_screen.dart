import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../logic/validators.dart';
import '../../models/models.dart';
import '../../state/study_controller.dart';
import '../dialogs.dart';
import '../widgets.dart';

class AddSubjectScreen extends StatefulWidget {
  const AddSubjectScreen({super.key});

  @override
  State<AddSubjectScreen> createState() => _AddSubjectScreenState();
}

class _AddSubjectScreenState extends State<AddSubjectScreen> {
  final _formKey = GlobalKey<FormState>();
  final _name = TextEditingController();
  final _goal = TextEditingController(text: '100');
  final List<TaskDraft> _drafts = [];

  @override
  void dispose() {
    _name.dispose();
    _goal.dispose();
    super.dispose();
  }

  Future<void> _addTask() async {
    final draft = await showTaskEditor(context);
    if (draft != null) setState(() => _drafts.add(draft));
  }

  Future<void> _save() async {
    if (!_formKey.currentState!.validate()) return;
    final study = context.read<StudyController>();
    final navigator = Navigator.of(context);
    await study.addSubject(_name.text, int.parse(_goal.text.trim()), _drafts);
    navigator.pop();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Add Subject')),
      body: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          Form(
            key: _formKey,
            child: Column(
              children: [
                TextFormField(
                  key: const Key('subject_name'),
                  controller: _name,
                  decoration: const InputDecoration(labelText: 'Subject name'),
                  validator: Validators.subjectName,
                ),
                const SizedBox(height: 12),
                TextFormField(
                  key: const Key('subject_goal'),
                  controller: _goal,
                  keyboardType: TextInputType.number,
                  decoration: const InputDecoration(labelText: 'Study goal %'),
                  validator: Validators.studyGoal,
                ),
              ],
            ),
          ),
          const SizedBox(height: 20),
          Row(
            children: [
              const Text('Tasks',
                  style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700, color: kTextPrimary)),
              const Spacer(),
              TextButton.icon(
                onPressed: _addTask,
                icon: const Icon(Icons.add),
                label: const Text('Add task'),
              ),
            ],
          ),
          if (_drafts.isEmpty)
            const EmptyState(message: 'No tasks yet (optional).')
          else
            for (var i = 0; i < _drafts.length; i++)
              Card(
                elevation: 0,
                child: ListTile(
                  title: Text(_drafts[i].title),
                  subtitle: Text('${_drafts[i].priority.label} • ${_drafts[i].status.label}'),
                  trailing: IconButton(
                    icon: const Icon(Icons.delete_outline),
                    onPressed: () => setState(() => _drafts.removeAt(i)),
                  ),
                ),
              ),
          const SizedBox(height: 24),
          FilledButton(
            key: const Key('save_subject'),
            onPressed: _save,
            child: const Text('Save Subject'),
          ),
        ],
      ),
    );
  }
}
