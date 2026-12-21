import 'package:flutter_test/flutter_test.dart';
import 'package:mindmate_flutter/logic/focus_logic.dart';
import 'package:mindmate_flutter/state/focus_controller.dart';

void main() {
  late List<int> recorded;
  late FocusController focus;

  FocusController build({int completedToday = 0}) {
    final c = FocusController(
      onFocusCompleted: (m) async => recorded.add(m),
      completedToday: completedToday,
    );
    addTearDown(c.dispose);
    return c;
  }

  void tickTimes(FocusController c, int n) {
    for (var i = 0; i < n; i++) {
      c.tick();
    }
  }

  setUp(() {
    recorded = [];
    focus = build();
  });

  test('starts in focus mode with 25:00', () {
    expect(focus.mode, TimerMode.focus);
    expect(focus.remainingSeconds, 1500);
    expect(focus.isRunning, isFalse);
  });

  test('tick does nothing while paused', () {
    focus.tick();
    expect(focus.remainingSeconds, 1500);
  });

  test('start, tick and pause', () {
    focus.start();
    expect(focus.isRunning, isTrue);
    tickTimes(focus, 10);
    expect(focus.remainingSeconds, 1490);

    focus.pause();
    focus.tick();
    expect(focus.remainingSeconds, 1490);
    expect(focus.hasStarted, isTrue);
  });

  test('reset restores the full duration', () {
    focus.start();
    tickTimes(focus, 30);
    focus.reset();
    expect(focus.remainingSeconds, 1500);
    expect(focus.isRunning, isFalse);
    expect(focus.hasStarted, isFalse);
  });

  test('selectMode switches duration and stops the timer', () {
    focus.start();
    focus.selectMode(TimerMode.shortBreak);
    expect(focus.mode, TimerMode.shortBreak);
    expect(focus.remainingSeconds, 300);
    expect(focus.isRunning, isFalse);
  });

  test('finishing a focus period records it and moves to a short break', () {
    focus.start();
    tickTimes(focus, 1500);
    expect(recorded, [25]);
    expect(focus.completedToday, 1);
    expect(focus.mode, TimerMode.shortBreak);
    expect(focus.remainingSeconds, 300);
    expect(focus.isRunning, isFalse);
    expect(focus.finishedCount, 1);
    expect(focus.lastFinished, TimerMode.focus);
  });

  test('the 4th focus period leads to a long break', () {
    final c = build(completedToday: 3);
    c.start();
    tickTimes(c, 1500);
    expect(c.completedToday, 4);
    expect(c.mode, TimerMode.longBreak);
  });

  test('finishing a break goes back to focus and records nothing', () {
    focus.selectMode(TimerMode.shortBreak);
    focus.start();
    tickTimes(focus, 300);
    expect(recorded, isEmpty);
    expect(focus.completedToday, 0);
    expect(focus.mode, TimerMode.focus);
    expect(focus.lastFinished, TimerMode.shortBreak);
  });
}
