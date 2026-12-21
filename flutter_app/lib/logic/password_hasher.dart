import 'dart:convert';
import 'dart:math';

import 'package:crypto/crypto.dart';

/// Salted, iterated SHA-256. (Plain unsalted SHA-256 is too weak for passwords.)
class PasswordHasher {
  static const int _iterations = 10000;

  static String generateSalt([Random? random]) {
    final rng = random ?? Random.secure();
    return base64Url.encode(List<int>.generate(16, (_) => rng.nextInt(256)));
  }

  static String hash(String password, String salt) {
    final saltBytes = utf8.encode(salt);
    var digest = sha256.convert([...saltBytes, ...utf8.encode(password)]).bytes;
    for (var i = 0; i < _iterations; i++) {
      digest = sha256.convert([...digest, ...saltBytes]).bytes;
    }
    return base64Url.encode(digest);
  }

  static bool verify(String password, String salt, String expectedHash) =>
      hash(password, salt) == expectedHash;
}
