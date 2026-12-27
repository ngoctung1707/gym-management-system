import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/session/session_providers.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_toast.dart';

/// Đăng xuất, báo lỗi khi backend chưa nhận được yêu cầu vì lúc đó phiên vẫn còn.
class LogoutButton extends ConsumerStatefulWidget {
  const LogoutButton({super.key, this.style = AppButtonStyle.secondary});

  final AppButtonStyle style;

  @override
  ConsumerState<LogoutButton> createState() => _LogoutButtonState();
}

class _LogoutButtonState extends ConsumerState<LogoutButton> {
  bool _running = false;

  Future<void> _logout() async {
    setState(() => _running = true);
    try {
      await ref.read(apiClientProvider).logout();
    } on Object catch (error) {
      if (mounted) {
        showToast(
          ScaffoldMessenger.of(context),
          ToastKind.error,
          'Chưa đăng xuất được. ${describeError(error)}',
        );
      }
    }
    if (mounted) {
      setState(() => _running = false);
    }
  }

  @override
  Widget build(BuildContext context) => AppButton(
    label: 'Đăng xuất',
    style: widget.style,
    loading: _running,
    onPressed: _logout,
  );
}
