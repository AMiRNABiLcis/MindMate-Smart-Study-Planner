import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../data/repositories.dart';
import '../../logic/validators.dart';
import '../../state/auth_controller.dart';
import '../widgets.dart';

class AuthFlow extends StatefulWidget {
  const AuthFlow({super.key});

  @override
  State<AuthFlow> createState() => _AuthFlowState();
}

class _AuthFlowState extends State<AuthFlow> {
  bool _showRegister = false;

  @override
  Widget build(BuildContext context) {
    return _showRegister
        ? RegisterScreen(onGoToLogin: () => setState(() => _showRegister = false))
        : LoginScreen(onGoToRegister: () => setState(() => _showRegister = true));
  }
}

class _AuthScaffold extends StatelessWidget {
  const _AuthScaffold({required this.title, required this.subtitle, required this.children});
  final String title;
  final String subtitle;
  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  const Text('MindMate',
                      textAlign: TextAlign.center,
                      style: TextStyle(fontSize: 32, fontWeight: FontWeight.w800, color: kPurple)),
                  const SizedBox(height: 24),
                  Text(title,
                      style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w700, color: kTextPrimary)),
                  const SizedBox(height: 4),
                  Text(subtitle, style: const TextStyle(color: kTextSecondary)),
                  const SizedBox(height: 20),
                  ...children,
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key, required this.onGoToRegister});
  final VoidCallback onGoToRegister;

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _formKey = GlobalKey<FormState>();
  final _email = TextEditingController();
  final _password = TextEditingController();
  String? _error;
  bool _busy = false;

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (!_formKey.currentState!.validate()) return;
    setState(() {
      _busy = true;
      _error = null;
    });
    final result = await context.read<AuthController>().login(_email.text, _password.text);
    if (!mounted) return;
    setState(() {
      _busy = false;
      if (result == AuthResult.emailNotFound) _error = 'No account found for this email';
      if (result == AuthResult.wrongPassword) _error = 'Incorrect password';
    });
  }

  @override
  Widget build(BuildContext context) {
    return _AuthScaffold(
      title: 'Welcome back!',
      subtitle: 'Log in to continue your learning journey',
      children: [
        Form(
          key: _formKey,
          child: Column(
            children: [
              TextFormField(
                key: const Key('login_email'),
                controller: _email,
                keyboardType: TextInputType.emailAddress,
                decoration: const InputDecoration(labelText: 'Email'),
                validator: Validators.email,
              ),
              const SizedBox(height: 12),
              TextFormField(
                key: const Key('login_password'),
                controller: _password,
                obscureText: true,
                decoration: const InputDecoration(labelText: 'Password'),
                validator: (v) => Validators.required(v, 'Password is required'),
              ),
            ],
          ),
        ),
        if (_error != null)
          Padding(
            padding: const EdgeInsets.only(top: 12),
            child: Text(_error!, style: const TextStyle(color: Color(0xFFDC2626))),
          ),
        const SizedBox(height: 20),
        FilledButton(
          key: const Key('login_button'),
          onPressed: _busy ? null : _submit,
          child: const Text('Login'),
        ),
        TextButton(
          key: const Key('go_register'),
          onPressed: widget.onGoToRegister,
          child: const Text("Don't have an account? Sign up"),
        ),
      ],
    );
  }
}

class RegisterScreen extends StatefulWidget {
  const RegisterScreen({super.key, required this.onGoToLogin});
  final VoidCallback onGoToLogin;

  @override
  State<RegisterScreen> createState() => _RegisterScreenState();
}

class _RegisterScreenState extends State<RegisterScreen> {
  final _formKey = GlobalKey<FormState>();
  final _name = TextEditingController();
  final _email = TextEditingController();
  final _password = TextEditingController();
  final _confirm = TextEditingController();
  bool _agreed = false;
  String? _error;
  bool _busy = false;

  @override
  void dispose() {
    _name.dispose();
    _email.dispose();
    _password.dispose();
    _confirm.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final valid = _formKey.currentState!.validate();
    if (!_agreed) {
      setState(() => _error = 'Please accept the terms to continue');
      return;
    }
    if (!valid) return;
    setState(() {
      _busy = true;
      _error = null;
    });
    final result = await context
        .read<AuthController>()
        .register(_name.text, _email.text, _password.text);
    if (!mounted) return;
    setState(() {
      _busy = false;
      if (result == AuthResult.emailExists) _error = 'This email is already registered';
    });
  }

  @override
  Widget build(BuildContext context) {
    return _AuthScaffold(
      title: 'Create your account',
      subtitle: 'Start your study journey',
      children: [
        Form(
          key: _formKey,
          child: Column(
            children: [
              TextFormField(
                key: const Key('register_name'),
                controller: _name,
                decoration: const InputDecoration(labelText: 'Full name'),
                validator: Validators.name,
              ),
              const SizedBox(height: 12),
              TextFormField(
                key: const Key('register_email'),
                controller: _email,
                keyboardType: TextInputType.emailAddress,
                decoration: const InputDecoration(labelText: 'Email'),
                validator: Validators.email,
              ),
              const SizedBox(height: 12),
              TextFormField(
                key: const Key('register_password'),
                controller: _password,
                obscureText: true,
                decoration: const InputDecoration(labelText: 'Password'),
                validator: Validators.password,
              ),
              const SizedBox(height: 12),
              TextFormField(
                key: const Key('register_confirm'),
                controller: _confirm,
                obscureText: true,
                decoration: const InputDecoration(labelText: 'Confirm password'),
                validator: (v) => Validators.confirmPassword(v, _password.text),
              ),
            ],
          ),
        ),
        CheckboxListTile(
          key: const Key('register_terms'),
          contentPadding: EdgeInsets.zero,
          controlAffinity: ListTileControlAffinity.leading,
          value: _agreed,
          onChanged: (v) => setState(() => _agreed = v ?? false),
          title: const Text('I agree to the Terms of Service and privacy policy'),
        ),
        if (_error != null)
          Padding(
            padding: const EdgeInsets.only(bottom: 8),
            child: Text(_error!, style: const TextStyle(color: Color(0xFFDC2626))),
          ),
        FilledButton(
          key: const Key('register_button'),
          onPressed: _busy ? null : _submit,
          child: const Text('Create account'),
        ),
        TextButton(
          onPressed: widget.onGoToLogin,
          child: const Text('Already have an account? Sign in here'),
        ),
      ],
    );
  }
}
