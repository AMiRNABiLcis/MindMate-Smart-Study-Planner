import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mindmate_flutter/app.dart';
import 'package:mindmate_flutter/data/memory_repositories.dart';

Future<void> pumpApp(WidgetTester tester) async {
  await tester.binding.setSurfaceSize(const Size(800, 1600));
  addTearDown(() => tester.binding.setSurfaceSize(null));
  await tester.pumpWidget(
    MindMateApp(
      authRepository: MemoryAuthRepository(),
      studyRepository: MemoryStudyRepository(),
    ),
  );
  await tester.pumpAndSettle();
}

Future<void> registerUser(WidgetTester tester) async {
  await tester.tap(find.byKey(const Key('go_register')));
  await tester.pumpAndSettle();
  await tester.enterText(find.byKey(const Key('register_name')), 'Test User');
  await tester.enterText(find.byKey(const Key('register_email')), 'test@mail.com');
  await tester.enterText(find.byKey(const Key('register_password')), 'secret1');
  await tester.enterText(find.byKey(const Key('register_confirm')), 'secret1');
  await tester.tap(find.byKey(const Key('register_terms')));
  await tester.pump();
  await tester.tap(find.byKey(const Key('register_button')));
  await tester.pumpAndSettle();
}

void main() {
  testWidgets('login shows validation errors for empty fields', (tester) async {
    await pumpApp(tester);

    await tester.tap(find.byKey(const Key('login_button')));
    await tester.pump();

    expect(find.text('Email is required'), findsOneWidget);
    expect(find.text('Password is required'), findsOneWidget);
  });

  testWidgets('login with an unknown email shows an error', (tester) async {
    await pumpApp(tester);

    await tester.enterText(find.byKey(const Key('login_email')), 'ghost@mail.com');
    await tester.enterText(find.byKey(const Key('login_password')), 'secret1');
    await tester.tap(find.byKey(const Key('login_button')));
    await tester.pumpAndSettle();

    expect(find.text('No account found for this email'), findsOneWidget);
  });

  testWidgets('register shows validation errors when passwords differ', (tester) async {
    await pumpApp(tester);

    await tester.tap(find.byKey(const Key('go_register')));
    await tester.pumpAndSettle();
    await tester.enterText(find.byKey(const Key('register_name')), 'Test User');
    await tester.enterText(find.byKey(const Key('register_email')), 'test@mail.com');
    await tester.enterText(find.byKey(const Key('register_password')), 'secret1');
    await tester.enterText(find.byKey(const Key('register_confirm')), 'different');
    await tester.tap(find.byKey(const Key('register_terms')));
    await tester.pump();
    await tester.tap(find.byKey(const Key('register_button')));
    await tester.pump();

    expect(find.text('Passwords do not match'), findsOneWidget);
  });

  testWidgets('registering opens the home screen', (tester) async {
    await pumpApp(tester);
    await registerUser(tester);

    expect(find.textContaining('Hello, Test User'), findsOneWidget);
    expect(find.text('No subjects yet. Add your first subject!'), findsOneWidget);
  });

  testWidgets('a new subject appears in the subjects list', (tester) async {
    await pumpApp(tester);
    await registerUser(tester);

    await tester.tap(find.byIcon(Icons.menu_book_outlined));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('add_subject_fab')));
    await tester.pumpAndSettle();

    await tester.enterText(find.byKey(const Key('subject_name')), 'Math');
    await tester.tap(find.byKey(const Key('save_subject')));
    await tester.pumpAndSettle();

    expect(find.text('Math'), findsWidgets);
    expect(find.text('0%'), findsWidgets);
  });

  testWidgets('saving a subject without a name shows an error', (tester) async {
    await pumpApp(tester);
    await registerUser(tester);

    await tester.tap(find.byIcon(Icons.menu_book_outlined));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('add_subject_fab')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('save_subject')));
    await tester.pump();

    expect(find.text('Subject name is required'), findsOneWidget);
  });

  testWidgets('the focus timer starts counting down', (tester) async {
    await pumpApp(tester);
    await registerUser(tester);

    await tester.tap(find.byKey(const Key('start_focus')));
    await tester.pumpAndSettle();
    expect(find.text('25:00'), findsOneWidget);

    await tester.tap(find.byKey(const Key('focus_start_pause')));
    await tester.pump(const Duration(seconds: 3));
    expect(find.text('24:57'), findsOneWidget);

    // pause so no timer is left running when the test ends
    await tester.tap(find.byKey(const Key('focus_start_pause')));
    await tester.pump();
  });
}
