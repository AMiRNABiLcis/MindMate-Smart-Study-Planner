import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'app.dart';
import 'data/database.dart';
import 'data/sqlite_repositories.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final db = await openAppDatabase();
  final prefs = await SharedPreferences.getInstance();
  runApp(
    MindMateApp(
      authRepository: SqliteAuthRepository(db, prefs),
      studyRepository: SqliteStudyRepository(db),
    ),
  );
}
