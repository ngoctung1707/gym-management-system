import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/router/redirect.dart';
import '../../../core/session/session_providers.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_logo.dart';
import '../../../core/widgets/app_text_field.dart';
import '../../../core/widgets/form_error.dart';
import '../../../core/widgets/form_submit.dart';
import 'verify_email_screen.dart';

class LoginScreen extends ConsumerStatefulWidget {
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends ConsumerState<LoginScreen> with FormSubmit {
  final _identifier = TextEditingController();
  final _password = TextEditingController();
  bool _unverified = false;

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
    _unverified = false;
    final identifier = _identifier.text.trim();
    final password = _password.text;
    if (identifier.isEmpty || password.isEmpty) {
      return {
        if (identifier.isEmpty)
          'identifier': 'Hãy nhập email hoặc số điện thoại',
        if (password.isEmpty) 'password': 'Hãy nhập mật khẩu',
      };
    }
    try {
      await ref
          .read(apiClientProvider)
          .login(identifier: identifier, password: password);
    } on ApiException catch (error) {
      _unverified = error.code == 'ACCOUNT_NOT_VERIFIED';
      rethrow;
    }
    return const {};
  });

  /// Đăng nhập bằng SĐT thì màn xác thực hỏi thêm email.
  void _verifyEmail() {
    final identifier = _identifier.text.trim();
    context.push(
      Routes.verifyEmail,
      extra: VerifyEmailArgs(email: identifier.contains('@') ? identifier : ''),
    );
  }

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
              if (_unverified)
                AppButton(
                  label: 'Xác thực email',
                  style: AppButtonStyle.secondary,
                  onPressed: _verifyEmail,
                ),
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
              AppButton(
                label: 'Chưa có tài khoản? Đăng ký',
                style: AppButtonStyle.ghost,
                onPressed: () => context.pushReplacement(Routes.register),
              ),
            ],
          ),
        ),
      ),
    ),
  );
}
