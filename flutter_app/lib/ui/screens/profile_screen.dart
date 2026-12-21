import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../logic/validators.dart';
import '../../state/auth_controller.dart';
import '../dialogs.dart';
import '../widgets.dart';

class ProfileScreen extends StatelessWidget {
  const ProfileScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthController>();
    final user = auth.user;
    final name = user?.name ?? '';

    return SafeArea(
      child: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          const SizedBox(height: 12),
          Center(
            child: CircleAvatar(
              radius: 44,
              backgroundColor: kPurple,
              child: Text(
                name.isEmpty ? '?' : name.substring(0, 1).toUpperCase(),
                style: const TextStyle(fontSize: 36, color: Colors.white, fontWeight: FontWeight.w700),
              ),
            ),
          ),
          const SizedBox(height: 12),
          Center(
            child: Text(name,
                style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w800, color: kTextPrimary)),
          ),
          Center(child: Text(user?.email ?? '', style: const TextStyle(color: kTextSecondary))),
          const SizedBox(height: 24),
          AppCard(
            padding: EdgeInsets.zero,
            child: ListTile(
              key: const Key('my_information'),
              leading: const Icon(Icons.person_outline),
              title: const Text('My Information'),
              trailing: const Icon(Icons.chevron_right),
              onTap: () => Navigator.of(context).push(
                MaterialPageRoute<void>(
                  builder: (_) => ChangeNotifierProvider<AuthController>.value(
                    value: auth,
                    child: const MyInformationScreen(),
                  ),
                ),
              ),
            ),
          ),
          const SizedBox(height: 12),
          AppCard(
            padding: EdgeInsets.zero,
            child: ListTile(
              key: const Key('logout'),
              leading: const Icon(Icons.logout, color: Color(0xFFDC2626)),
              title: const Text('Logout', style: TextStyle(color: Color(0xFFDC2626))),
              onTap: () async {
                final ok = await confirmDialog(context, 'Logout', 'Do you want to log out?');
                if (ok) await auth.logout();
              },
            ),
          ),
        ],
      ),
    );
  }
}

class MyInformationScreen extends StatefulWidget {
  const MyInformationScreen({super.key});

  @override
  State<MyInformationScreen> createState() => _MyInformationScreenState();
}

class _MyInformationScreenState extends State<MyInformationScreen> {
  final _formKey = GlobalKey<FormState>();
  late final TextEditingController _name =
      TextEditingController(text: context.read<AuthController>().user?.name ?? '');

  @override
  void dispose() {
    _name.dispose();
    super.dispose();
  }

  Future<void> _save() async {
    if (!_formKey.currentState!.validate()) return;
    final auth = context.read<AuthController>();
    final messenger = ScaffoldMessenger.of(context);
    await auth.updateName(_name.text);
    messenger.showSnackBar(const SnackBar(content: Text('Name updated')));
  }

  @override
  Widget build(BuildContext context) {
    final email = context.watch<AuthController>().user?.email ?? '';
    return Scaffold(
      appBar: AppBar(title: const Text('My Information')),
      body: Padding(
        padding: const EdgeInsets.all(20),
        child: Form(
          key: _formKey,
          child: Column(
            children: [
              TextFormField(
                key: const Key('info_name'),
                controller: _name,
                decoration: const InputDecoration(labelText: 'Full name'),
                validator: Validators.name,
              ),
              const SizedBox(height: 12),
              TextFormField(
                initialValue: email,
                enabled: false,
                decoration: const InputDecoration(labelText: 'Email'),
              ),
              const SizedBox(height: 24),
              SizedBox(
                width: double.infinity,
                child: FilledButton(onPressed: _save, child: const Text('Save changes')),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
