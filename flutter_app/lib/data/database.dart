import 'package:path/path.dart' as p;
import 'package:sqflite/sqflite.dart';

Future<Database> openAppDatabase({String? path}) async {
  final dbPath = path ?? p.join(await getDatabasesPath(), 'mindmate_flutter.db');
  return openDatabase(
    dbPath,
    version: 1,
    onConfigure: (db) async => db.execute('PRAGMA foreign_keys = ON'),
    onCreate: (db, version) async {
      await db.execute('''
        CREATE TABLE users (
          email TEXT PRIMARY KEY,
          name TEXT NOT NULL,
          salt TEXT NOT NULL,
          hash TEXT NOT NULL
        )''');
      await db.execute('''
        CREATE TABLE subjects (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          user_id TEXT NOT NULL,
          name TEXT NOT NULL,
          study_goal INTEGER NOT NULL,
          created_at INTEGER NOT NULL
        )''');
      await db.execute('CREATE INDEX idx_subjects_user ON subjects(user_id)');
      await db.execute('''
        CREATE TABLE tasks (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          subject_id INTEGER NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
          title TEXT NOT NULL,
          priority TEXT NOT NULL,
          status TEXT NOT NULL,
          due_date INTEGER,
          created_at INTEGER NOT NULL
        )''');
      await db.execute('CREATE INDEX idx_tasks_subject ON tasks(subject_id)');
      await db.execute('''
        CREATE TABLE focus_sessions (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          user_id TEXT NOT NULL,
          duration_minutes INTEGER NOT NULL,
          completed_at INTEGER NOT NULL
        )''');
      await db.execute('CREATE INDEX idx_focus_user ON focus_sessions(user_id)');
    },
  );
}
