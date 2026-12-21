enum TimerMode {
  focus(25, 'Focus'),
  shortBreak(5, 'Short Break'),
  longBreak(15, 'Long Break');

  const TimerMode(this.minutes, this.label);
  final int minutes;
  final String label;

  int get durationSeconds => minutes * 60;
}

const int focusSessionsBeforeLongBreak = 4;

String formatTime(int totalSeconds) {
  final s = totalSeconds < 0 ? 0 : totalSeconds;
  final mm = (s ~/ 60).toString().padLeft(2, '0');
  final ss = (s % 60).toString().padLeft(2, '0');
  return '$mm:$ss';
}

/// Fraction of time remaining, between 0.0 and 1.0.
double progressFraction(int remainingSeconds, int totalSeconds) {
  if (totalSeconds <= 0) return 0;
  return remainingSeconds.clamp(0, totalSeconds) / totalSeconds;
}

TimerMode nextMode(TimerMode finished, int completedFocusCount) {
  if (finished == TimerMode.focus) {
    final longBreakDue =
        completedFocusCount > 0 && completedFocusCount % focusSessionsBeforeLongBreak == 0;
    return longBreakDue ? TimerMode.longBreak : TimerMode.shortBreak;
  }
  return TimerMode.focus;
}

DateTime startOfDay(DateTime now) => DateTime(now.year, now.month, now.day);
