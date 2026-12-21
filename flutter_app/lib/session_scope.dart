import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'data/memory_repositories.dart' show normalizeEmail;
import 'data/repositories.dart';
import 'models/models.dart';
import 'state/focus_controller.dart';
import 'state/study_controller.dart';
import 'ui/screens/main_shell.dart';

/// Lives as long as a user is logged in. Owns the study data and the Pomodoro timer,
/// so the timer keeps running while the user moves between tabs.
class SessionScope extends StatefulWidget {
  const SessionScope({super.key, required this.user});
  final AppUser user;

  @override
  State<SessionScope> createState() => _SessionScopeState();
}

class _SessionScopeState extends State<SessionScope> {
  late final StudyController _study;
  late final FocusController _focus;
  bool _ready = false;

  @override
  void initState() {
    super.initState();
    _study = StudyController(
      context.read<StudyRepository>(),
      normalizeEmail(widget.user.email),
    );
    _focus = FocusController(onFocusCompleted: _study.recordFocus);
    _init();
  }

  Future<void> _init() async {
    await _study.load();
    _focus.completedToday = _study.focusToday;
    if (mounted) setState(() => _ready = true);
  }

  @override
  void dispose() {
    _focus.dispose();
    _study.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    if (!_ready) {
      return const Scaffold(body: Center(child: CircularProgressIndicator()));
    }
    return MultiProvider(
      providers: [
        ChangeNotifierProvider<StudyController>.value(value: _study),
        ChangeNotifierProvider<FocusController>.value(value: _focus),
      ],
      child: const MainShell(),
    );
  }
}
