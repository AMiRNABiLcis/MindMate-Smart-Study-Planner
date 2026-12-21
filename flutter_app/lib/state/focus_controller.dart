import 'dart:async';

import 'package:flutter/foundation.dart';

import '../logic/focus_logic.dart';

/// Pomodoro timer. The UI calls start/pause/reset; the periodic timer calls [tick].
/// [tick] is public so tests can drive the clock without waiting.
class FocusController extends ChangeNotifier {
  FocusController({required this.onFocusCompleted, this.completedToday = 0}) {
    remainingSeconds = mode.durationSeconds;
  }

  final Future<void> Function(int minutes) onFocusCompleted;

  TimerMode mode = TimerMode.focus;
  late int remainingSeconds;
  bool isRunning = false;
  bool hasStarted = false;
  int completedToday;

  /// Increments every time a timer period ends; the UI uses it to show a message.
  int finishedCount = 0;
  TimerMode? lastFinished;

  Timer? _timer;
  bool _disposed = false;

  void start() {
    if (isRunning) return;
    isRunning = true;
    hasStarted = true;
    _timer?.cancel();
    _timer = Timer.periodic(const Duration(seconds: 1), (_) => tick());
    notifyListeners();
  }

  void pause() {
    _timer?.cancel();
    isRunning = false;
    notifyListeners();
  }

  void reset() {
    _timer?.cancel();
    isRunning = false;
    hasStarted = false;
    remainingSeconds = mode.durationSeconds;
    notifyListeners();
  }

  void selectMode(TimerMode newMode) {
    _timer?.cancel();
    mode = newMode;
    isRunning = false;
    hasStarted = false;
    remainingSeconds = mode.durationSeconds;
    notifyListeners();
  }

  void tick() {
    if (!isRunning) return;
    remainingSeconds--;
    if (remainingSeconds <= 0) {
      _complete();
    } else {
      notifyListeners();
    }
  }

  void _complete() {
    _timer?.cancel();
    final finished = mode;
    isRunning = false;
    hasStarted = false;
    if (finished == TimerMode.focus) {
      completedToday++;
      onFocusCompleted(finished.minutes);
    }
    lastFinished = finished;
    finishedCount++;
    mode = nextMode(finished, completedToday);
    remainingSeconds = mode.durationSeconds;
    notifyListeners();
  }

  @override
  void notifyListeners() {
    if (!_disposed) super.notifyListeners();
  }

  @override
  void dispose() {
    _disposed = true;
    _timer?.cancel();
    super.dispose();
  }
}
