import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../logic/focus_logic.dart';
import '../../state/focus_controller.dart';
import '../widgets.dart';

class FocusScreen extends StatefulWidget {
  const FocusScreen({super.key});

  @override
  State<FocusScreen> createState() => _FocusScreenState();
}

class _FocusScreenState extends State<FocusScreen> {
  late final FocusController _focus;
  int _seenFinished = 0;

  @override
  void initState() {
    super.initState();
    _focus = context.read<FocusController>();
    _seenFinished = _focus.finishedCount;
    _focus.addListener(_onChange);
  }

  void _onChange() {
    if (_focus.finishedCount == _seenFinished) return;
    _seenFinished = _focus.finishedCount;
    final message = _focus.lastFinished == TimerMode.focus
        ? 'Focus session complete! Time for a break.'
        : 'Break is over. Ready to focus?';
    ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  void dispose() {
    _focus.removeListener(_onChange);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final focus = context.watch<FocusController>();
    final total = focus.mode.durationSeconds;

    return Scaffold(
      appBar: AppBar(title: const Text('Focus Timer')),
      body: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          children: [
            Wrap(
              spacing: 8,
              children: [
                for (final m in TimerMode.values)
                  ChoiceChip(
                    label: Text(m.label),
                    selected: focus.mode == m,
                    onSelected: (_) => focus.selectMode(m),
                  ),
              ],
            ),
            const Spacer(),
            SizedBox(
              width: 240,
              height: 240,
              child: Stack(
                alignment: Alignment.center,
                children: [
                  SizedBox(
                    width: 240,
                    height: 240,
                    child: CircularProgressIndicator(
                      value: progressFraction(focus.remainingSeconds, total),
                      strokeWidth: 12,
                      backgroundColor: const Color(0xFFEDE9FE),
                      color: kPurple,
                    ),
                  ),
                  Text(
                    formatTime(focus.remainingSeconds),
                    key: const Key('timer_text'),
                    style: const TextStyle(fontSize: 52, fontWeight: FontWeight.w800, color: kTextPrimary),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 16),
            Text(
              focus.mode == TimerMode.focus ? 'Time to focus' : 'Take a ${focus.mode.label.toLowerCase()}',
              style: const TextStyle(color: kTextSecondary, fontSize: 16),
            ),
            const Spacer(),
            Row(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                FilledButton(
                  key: const Key('focus_start_pause'),
                  onPressed: focus.isRunning ? focus.pause : focus.start,
                  child: Text(focus.isRunning ? 'Pause' : (focus.hasStarted ? 'Resume' : 'Start')),
                ),
                const SizedBox(width: 12),
                OutlinedButton(onPressed: focus.reset, child: const Text('Reset')),
              ],
            ),
            const SizedBox(height: 24),
            Text('Completed focus sessions today: ${focus.completedToday}',
                style: const TextStyle(color: kTextSecondary)),
          ],
        ),
      ),
    );
  }
}
