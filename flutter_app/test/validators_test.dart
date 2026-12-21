import 'package:flutter_test/flutter_test.dart';
import 'package:mindmate_flutter/logic/validators.dart';

void main() {
  group('email', () {
    test('rejects empty and invalid', () {
      expect(Validators.email(''), isNotNull);
      expect(Validators.email(null), isNotNull);
      expect(Validators.email('abc'), isNotNull);
      expect(Validators.email('a@b'), isNotNull);
    });
    test('accepts valid', () {
      expect(Validators.email('student@uni.edu.eg'), isNull);
      expect(Validators.email('  a@b.co  '), isNull);
    });
  });

  group('password', () {
    test('needs at least 6 characters', () {
      expect(Validators.password(''), isNotNull);
      expect(Validators.password('12345'), isNotNull);
      expect(Validators.password('123456'), isNull);
    });
    test('confirmation must match', () {
      expect(Validators.confirmPassword('', 'abc123'), isNotNull);
      expect(Validators.confirmPassword('abc124', 'abc123'), 'Passwords do not match');
      expect(Validators.confirmPassword('abc123', 'abc123'), isNull);
    });
  });

  group('name', () {
    test('required and at least 2 characters', () {
      expect(Validators.name(' '), isNotNull);
      expect(Validators.name('A'), isNotNull);
      expect(Validators.name('Al'), isNull);
    });
  });

  group('studyGoal', () {
    test('accepts 0..100', () {
      expect(Validators.studyGoal('0'), isNull);
      expect(Validators.studyGoal('100'), isNull);
      expect(Validators.studyGoal(' 55 '), isNull);
    });
    test('rejects out of range or non numbers', () {
      expect(Validators.studyGoal('-1'), isNotNull);
      expect(Validators.studyGoal('101'), isNotNull);
      expect(Validators.studyGoal('abc'), isNotNull);
      expect(Validators.studyGoal(''), isNotNull);
      expect(Validators.studyGoal('5.5'), isNotNull);
    });
  });

  test('subject name and task title are required', () {
    expect(Validators.subjectName('  '), isNotNull);
    expect(Validators.subjectName('Math'), isNull);
    expect(Validators.taskTitle(''), isNotNull);
    expect(Validators.taskTitle('Read chapter 1'), isNull);
  });
}
