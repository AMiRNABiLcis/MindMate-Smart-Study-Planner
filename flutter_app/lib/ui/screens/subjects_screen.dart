import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../state/study_controller.dart';
import '../widgets.dart';
import 'add_subject_screen.dart';
import 'subject_details_screen.dart';

class SubjectsScreen extends StatelessWidget {
  const SubjectsScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final study = context.watch<StudyController>();
    return Scaffold(
      appBar: AppBar(title: const Text('All Subjects')),
      floatingActionButton: FloatingActionButton.extended(
        key: const Key('add_subject_fab'),
        onPressed: () => pushWithScope(context, const AddSubjectScreen()),
        icon: const Icon(Icons.add),
        label: const Text('Add Subject'),
      ),
      body: study.items.isEmpty
          ? const Center(child: EmptyState(message: 'No subjects yet.\nTap "Add Subject" to create one.', icon: Icons.school_outlined))
          : ListView.separated(
              padding: const EdgeInsets.fromLTRB(20, 8, 20, 96),
              itemCount: study.items.length,
              separatorBuilder: (_, __) => const SizedBox(height: 12),
              itemBuilder: (_, i) {
                final item = study.items[i];
                return SubjectCard(
                  data: item,
                  onTap: () => pushWithScope(context, SubjectDetailsScreen(subjectId: item.subject.id!)),
                );
              },
            ),
    );
  }
}
