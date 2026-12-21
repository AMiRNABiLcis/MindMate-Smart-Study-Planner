import 'package:flutter/foundation.dart';

import '../data/repositories.dart';
import '../models/models.dart';

class AuthController extends ChangeNotifier {
  AuthController(this._repo);
  final AuthRepository _repo;

  AppUser? user;
  bool loading = true;

  Future<void> init() async {
    user = await _repo.currentUser();
    loading = false;
    notifyListeners();
  }

  Future<AuthResult> register(String name, String email, String password) async {
    final result = await _repo.register(name, email, password);
    if (result == AuthResult.success) user = await _repo.currentUser();
    notifyListeners();
    return result;
  }

  Future<AuthResult> login(String email, String password) async {
    final result = await _repo.login(email, password);
    if (result == AuthResult.success) user = await _repo.currentUser();
    notifyListeners();
    return result;
  }

  Future<void> updateName(String name) async {
    await _repo.updateName(name);
    user = user?.copyWith(name: name.trim());
    notifyListeners();
  }

  Future<void> logout() async {
    await _repo.logout();
    user = null;
    notifyListeners();
  }
}
