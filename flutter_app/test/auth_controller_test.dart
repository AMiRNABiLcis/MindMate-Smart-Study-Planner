import 'package:flutter_test/flutter_test.dart';
import 'package:mindmate_flutter/data/memory_repositories.dart';
import 'package:mindmate_flutter/data/repositories.dart';
import 'package:mindmate_flutter/state/auth_controller.dart';

void main() {
  late AuthController auth;

  setUp(() async {
    auth = AuthController(MemoryAuthRepository());
    await auth.init();
  });

  test('starts logged out', () {
    expect(auth.loading, isFalse);
    expect(auth.user, isNull);
  });

  test('register logs the user in', () async {
    final result = await auth.register('Sara', 'sara@mail.com', 'secret1');
    expect(result, AuthResult.success);
    expect(auth.user?.name, 'Sara');
    expect(auth.user?.email, 'sara@mail.com');
  });

  test('registering the same email twice fails (case-insensitive)', () async {
    await auth.register('Sara', 'sara@mail.com', 'secret1');
    final again = await auth.register('Other', 'SARA@mail.com', 'secret2');
    expect(again, AuthResult.emailExists);
  });

  test('login works after logout, with any email casing', () async {
    await auth.register('Sara', 'sara@mail.com', 'secret1');
    await auth.logout();
    expect(auth.user, isNull);
    final result = await auth.login('  Sara@Mail.com ', 'secret1');
    expect(result, AuthResult.success);
    expect(auth.user?.name, 'Sara');
  });

  test('wrong password and unknown email are rejected', () async {
    await auth.register('Sara', 'sara@mail.com', 'secret1');
    await auth.logout();
    expect(await auth.login('sara@mail.com', 'nope123'), AuthResult.wrongPassword);
    expect(await auth.login('ghost@mail.com', 'secret1'), AuthResult.emailNotFound);
    expect(auth.user, isNull);
  });

  test('updateName changes the current user', () async {
    await auth.register('Sara', 'sara@mail.com', 'secret1');
    await auth.updateName('  Sara Ahmed ');
    expect(auth.user?.name, 'Sara Ahmed');
  });
}
