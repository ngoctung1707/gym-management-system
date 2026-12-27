import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/session/session_providers.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_logo.dart';
import '../../../core/widgets/app_text_field.dart';
import '../../../core/widgets/form_error.dart';
import '../../../core/widgets/form_submit.dart';

class LoginScreen extends ConsumerStatefulWidget {
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends ConsumerState<LoginScreen> with FormSubmit {
  final _identifier = TextEditingController();
  final _password = TextEditingController();

  @override
  final fieldNodes = {'identifier': FocusNode(), 'password': FocusNode()};

  @override
  void dispose() {
    _identifier.dispose();
    _password.dispose();
    for (final node in fieldNodes.values) {
      node.dispose();
    }
    super.dispose();
  }

  Future<void> _login() => submit(() async {
    final identifier = _identifier.text.trim();
    final password = _password.text;
    if (identifier.isEmpty || password.isEmpty) {
      return {
        if (identifier.isEmpty)
          'identifier': 'Hãy nhập email hoặc số điện thoại',
        if (password.isEmpty) 'password': 'Hãy nhập mật khẩu',
      };
    }
    await ref
        .read(apiClientProvider)
        .login(identifier: identifier, password: password);
    return const {};
  });

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Đăng nhập')),
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 12, 20, 24),
        child: AutofillGroup(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            spacing: 16,
            children: [
              const Align(alignment: Alignment.centerLeft, child: AppLogo()),
              if (errors.message case final message?) FormErrorBox(message),
              AppTextField(
                label: 'Email hoặc số điện thoại',
                controller: _identifier,
                focusNode: fieldNodes['identifier'],
                error: errors.fields['identifier'],
                keyboardType: TextInputType.emailAddress,
                autofillHints: const [AutofillHints.username],
              ),
              AppTextField(
                label: 'Mật khẩu',
                controller: _password,
                focusNode: fieldNodes['password'],
                error: errors.fields['password'],
                obscure: true,
                textInputAction: TextInputAction.done,
                autofillHints: const [AutofillHints.password],
                onSubmitted: _login,
              ),
              const SizedBox(height: 8),
              AppButton(
                label: 'Đăng nhập',
                loading: submitting,
                onPressed: _login,
              ),
            ],
          ),
        ),
      ),
    ),
  );
}
