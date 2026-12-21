import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../state/auth_controller.dart';
import '../../state/study_controller.dart';
import '../widgets.dart';
import 'focus_screen.dart';
import 'subject_details_screen.dart';

class HomeScreen extends StatelessWidget {
  const HomeScreen({super.key, required this.onSeeAll});
  final VoidCallback onSeeAll;

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthController>();
    final study = context.watch<StudyController>();

    return SafeArea(
      child: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          Text('Hello, ${auth.user?.name ?? ''}',
              style: const TextStyle(fontSize: 24, fontWeight: FontWeight.w800, color: kTextPrimary)),
          const Text('Ready to study today?', style: TextStyle(color: kTextSecondary)),
          const SizedBox(height: 20),
          AppCard(
            color: kPurple,
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text('Your Progress', style: TextStyle(color: Color(0xFFEDE9FE))),
                const SizedBox(height: 6),
                Text('${study.overallPercent}%',
                    style: const TextStyle(fontSize: 36, fontWeight: FontWeight.w800, color: Colors.white)),
                Text('${study.doneTasks} of ${study.totalTasks} tasks completed',
                    style: const TextStyle(color: Color(0xFFEDE9FE))),
                const SizedBox(height: 12),
                ClipRRect(
                  borderRadius: BorderRadius.circular(8),
                  child: LinearProgressIndicator(
                    value: study.overallPercent / 100,
                    minHeight: 8,
                    backgroundColor: const Color(0xFF5B21B6),
                    color: Colors.white,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 16),
          AppCard(
            child: Row(
              children: [
                const Icon(Icons.timer_outlined, color: kPurple),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Text('Focus sessions today', style: TextStyle(fontWeight: FontWeight.w600)),
                      Text('${study.focusToday} completed', style: const TextStyle(color: kTextSecondary)),
                    ],
                  ),
                ),
                FilledButton(
                  key: const Key('start_focus'),
                  onPressed: () => pushWithScope(context, const FocusScreen()),
                  child: const Text('Start Focus'),
                ),
              ],
            ),
          ),
          const SizedBox(height: 24),
          Row(
            children: [
              const Text('My Subjects',
                  style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700, color: kTextPrimary)),
              const Spacer(),
              TextButton(onPressed: onSeeAll, child: const Text('See all')),
            ],
          ),
          if (study.items.isEmpty)
            const EmptyState(message: 'No subjects yet. Add your first subject!')
          else
            for (final item in study.items.take(3))
              Padding(
                padding: const EdgeInsets.only(bottom: 12),
                child: SubjectCard(
                  data: item,
                  onTap: () => pushWithScope(context, SubjectDetailsScreen(subjectId: item.subject.id!)),
                ),
              ),
        ],
      ),
    );
  }
}
