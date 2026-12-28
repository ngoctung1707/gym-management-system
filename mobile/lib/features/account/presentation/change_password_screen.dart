import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/router/redirect.dart';
import '../../../core/session/session_providers.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_text_field.dart';
import '../../../core/widgets/app_toast.dart';
import '../../../core/widgets/form_error.dart';
import '../../../core/widgets/form_submit.dart';
import '../../auth/presentation/logout_button.dart';
import 'password_rules.dart';

/// Mở từ tab Tài khoản, hoặc bắt buộc mở khi tài khoản đang dùng mật khẩu tạm.
class ChangePasswordScreen extends ConsumerStatefulWidget {
  const ChangePasswordScreen({super.key});

  @override
  ConsumerState<ChangePasswordScreen> createState() =>
      _ChangePasswordScreenState();
}

class _ChangePasswordScreenState extends ConsumerState<ChangePasswordScreen>
    with FormSubmit {
  /// Giữ giá trị lúc mở màn: đổi xong thì cờ này tắt trước khi màn đóng.
  late final bool _required = ref.read(passwordChangeFlagProvider).value;

  final _current = TextEditingController();
  final _next = TextEditingController();
  final _confirm = TextEditingController();

  @override
  final fieldNodes = {
    'currentPassword': FocusNode(),
    'newPassword': FocusNode(),
    'confirmPassword': FocusNode(),
  };

  @override
  void dispose() {
    for (final controller in [_current, _next, _confirm]) {
      controller.dispose();
    }
    for (final node in fieldNodes.values) {
      node.dispose();
    }
    super.dispose();
  }

  Future<void> _save() => submit(() async {
    final current = _current.text;
    final next = _next.text;
    final invalid = {
      if (current.isEmpty) 'currentPassword': 'Hãy nhập mật khẩu hiện tại',
      'newPassword': ?newPasswordError(next, current),
      if (_confirm.text != next)
        'confirmPassword': 'Hai lần nhập chưa giống nhau',
    };
    if (invalid.isNotEmpty) {
      return invalid;
    }
    final messenger = ScaffoldMessenger.of(context);
    final router = GoRouter.of(context);
    try {
      await ref
          .read(apiClientProvider)
          .changePassword(currentPassword: current, newPassword: next);
    } on ApiException catch (error) {
      if (error.code == 'CURRENT_PASSWORD_WRONG') {
        return {'currentPassword': 'Mật khẩu hiện tại không đúng'};
      }
      rethrow;
    }
    // Không dùng `pop`: phiên vừa thay làm bộ điều hướng dựng lại danh sách màn, màn này sẽ hiện lại.
    router.go(_required ? Routes.memberHome : Routes.memberAccount);
    showToast(
      messenger,
      ToastKind.success,
      'Đã đổi mật khẩu. Các thiết bị khác cần đăng nhập lại.',
    );
    return const {};
  });

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Đổi mật khẩu')),
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 12, 20, 24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          spacing: 16,
          children: [
            Text(
              _required
                  ? 'Bạn đang dùng mật khẩu tạm, hãy đổi sang mật khẩu của riêng bạn để tiếp tục.'
                  : 'Sau khi đổi, các thiết bị khác sẽ phải đăng nhập lại.',
              style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
            ),
            if (errors.message case final message?) FormErrorBox(message),
            AppTextField(
              label: 'Mật khẩu hiện tại',
              controller: _current,
              focusNode: fieldNodes['currentPassword'],
              error: errors.fields['currentPassword'],
              obscure: true,
              autofillHints: const [AutofillHints.password],
            ),
            AppTextField(
              label: 'Mật khẩu mới',
              controller: _next,
              focusNode: fieldNodes['newPassword'],
              helper: passwordHint,
              error: errors.fields['newPassword'],
              obscure: true,
              autofillHints: const [AutofillHints.newPassword],
            ),
            AppTextField(
              label: 'Nhập lại mật khẩu mới',
              controller: _confirm,
              focusNode: fieldNodes['confirmPassword'],
              error: errors.fields['confirmPassword'],
              obscure: true,
              textInputAction: TextInputAction.done,
              autofillHints: const [AutofillHints.newPassword],
              onSubmitted: _save,
            ),
            const SizedBox(height: 8),
            AppButton(
              label: 'Lưu mật khẩu mới',
              loading: submitting,
              onPressed: _save,
            ),
            if (_required) const LogoutButton(style: AppButtonStyle.ghost),
          ],
        ),
      ),
    ),
  );
}
