import 'package:flutter_test/flutter_test.dart';
import 'package:mindmate_flutter/logic/password_hasher.dart';

void main() {
  test('same password and salt give the same hash', () {
    final salt = PasswordHasher.generateSalt();
    expect(PasswordHasher.hash('secret1', salt), PasswordHasher.hash('secret1', salt));
  });

  test('different salts give different hashes', () {
    final a = PasswordHasher.generateSalt();
    final b = PasswordHasher.generateSalt();
    expect(a, isNot(b));
    expect(PasswordHasher.hash('secret1', a), isNot(PasswordHasher.hash('secret1', b)));
  });

  test('verify accepts the right password and rejects the wrong one', () {
    final salt = PasswordHasher.generateSalt();
    final hash = PasswordHasher.hash('secret1', salt);
    expect(PasswordHasher.verify('secret1', salt, hash), isTrue);
    expect(PasswordHasher.verify('secret2', salt, hash), isFalse);
  });

  test('the hash never contains the plain password', () {
    final salt = PasswordHasher.generateSalt();
    expect(PasswordHasher.hash('secret1', salt), isNot(contains('secret1')));
  });
}
