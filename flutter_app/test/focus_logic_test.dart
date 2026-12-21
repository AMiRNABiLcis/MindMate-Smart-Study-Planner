import 'package:flutter_test/flutter_test.dart';
import 'package:mindmate_flutter/logic/focus_logic.dart';

void main() {
  group('formatTime', () {
    test('formats minutes and seconds', () {
      expect(formatTime(1500), '25:00');
      expect(formatTime(65), '01:05');
      expect(formatTime(9), '00:09');
    });

    test('never goes below zero', () {
      expect(formatTime(0), '00:00');
      expect(formatTime(-10), '00:00');
    });
  });

  group('progressFraction', () {
    test('half way', () => expect(progressFraction(750, 1500), 0.5));
    test('full and empty', () {
      expect(progressFraction(1500, 1500), 1.0);
      expect(progressFraction(0, 1500), 0.0);
    });
    test('clamps out-of-range values', () {
      expect(progressFraction(2000, 1500), 1.0);
      expect(progressFraction(-5, 1500), 0.0);
    });
    test('zero total returns 0', () => expect(progressFraction(10, 0), 0.0));
  });

  group('nextMode', () {
    test('focus -> short break normally', () {
      expect(nextMode(TimerMode.focus, 1), TimerMode.shortBreak);
      expect(nextMode(TimerMode.focus, 3), TimerMode.shortBreak);
    });
    test('every 4th focus -> long break', () {
      expect(nextMode(TimerMode.focus, 4), TimerMode.longBreak);
      expect(nextMode(TimerMode.focus, 8), TimerMode.longBreak);
    });
    test('zero completed does not trigger a long break', () {
      expect(nextMode(TimerMode.focus, 0), TimerMode.shortBreak);
    });
    test('any break -> focus', () {
      expect(nextMode(TimerMode.shortBreak, 4), TimerMode.focus);
      expect(nextMode(TimerMode.longBreak, 4), TimerMode.focus);
    });
  });

  test('timer durations match the spec (25 / 5 / 15)', () {
    expect(TimerMode.focus.durationSeconds, 25 * 60);
    expect(TimerMode.shortBreak.durationSeconds, 5 * 60);
    expect(TimerMode.longBreak.durationSeconds, 15 * 60);
  });

  test('startOfDay clears the time part', () {
    final d = startOfDay(DateTime(2026, 3, 14, 18, 45, 12));
    expect(d, DateTime(2026, 3, 14));
  });
}
