import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'data/repositories.dart';
import 'session_scope.dart';
import 'state/auth_controller.dart';
import 'ui/screens/auth_screens.dart';

ThemeData buildTheme() => ThemeData(
      useMaterial3: true,
      colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF7C3AED)),
      scaffoldBackgroundColor: const Color(0xFFF0EEF9),
      appBarTheme: const AppBarTheme(
        backgroundColor: Color(0xFFF0EEF9),
        elevation: 0,
        scrolledUnderElevation: 0,
        foregroundColor: Color(0xFF1E1B4B),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: Colors.white,
        border: OutlineInputBorder(borderRadius: BorderRadius.circular(12)),
      ),
    );

class MindMateApp extends StatelessWidget {
  const MindMateApp({
    super.key,
    required this.authRepository,
    required this.studyRepository,
  });

  final AuthRepository authRepository;
  final StudyRepository studyRepository;

  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [
        Provider<StudyRepository>.value(value: studyRepository),
        ChangeNotifierProvider<AuthController>(
          create: (_) => AuthController(authRepository)..init(),
        ),
      ],
      child: MaterialApp(
        title: 'MindMate',
        debugShowCheckedModeBanner: false,
        theme: buildTheme(),
        home: const RootGate(),
      ),
    );
  }
}

class RootGate extends StatelessWidget {
  const RootGate({super.key});

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthController>();
    if (auth.loading) {
      return const Scaffold(body: Center(child: CircularProgressIndicator()));
    }
    final user = auth.user;
    if (user == null) return const AuthFlow();
    return SessionScope(key: ValueKey(user.email), user: user);
  }
}
