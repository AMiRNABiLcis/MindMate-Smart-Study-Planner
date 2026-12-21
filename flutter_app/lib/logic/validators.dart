class Validators {
  static final RegExp _email = RegExp(r'^[^@\s]+@[^@\s]+\.[^@\s]+$');

  static String? required(String? v, String message) =>
      (v == null || v.trim().isEmpty) ? message : null;

  static String? name(String? v) {
    if (v == null || v.trim().isEmpty) return 'Name is required';
    if (v.trim().length < 2) return 'Name is too short';
    return null;
  }

  static String? email(String? v) {
    if (v == null || v.trim().isEmpty) return 'Email is required';
    if (!_email.hasMatch(v.trim())) return 'Enter a valid email';
    return null;
  }

  static String? password(String? v) {
    if (v == null || v.isEmpty) return 'Password is required';
    if (v.length < 6) return 'Password must be at least 6 characters';
    return null;
  }

  static String? confirmPassword(String? v, String password) {
    if (v == null || v.isEmpty) return 'Please confirm your password';
    if (v != password) return 'Passwords do not match';
    return null;
  }

  static String? subjectName(String? v) =>
      (v == null || v.trim().isEmpty) ? 'Subject name is required' : null;

  static String? studyGoal(String? v) {
    final n = int.tryParse((v ?? '').trim());
    if (n == null || n < 0 || n > 100) return 'Enter a number from 0 to 100';
    return null;
  }

  static String? taskTitle(String? v) =>
      (v == null || v.trim().isEmpty) ? 'Task title is required' : null;
}
