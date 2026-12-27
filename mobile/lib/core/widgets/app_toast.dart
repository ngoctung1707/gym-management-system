import 'package:material_ui/material_ui.dart';

import '../theme/app_tokens.dart';

enum ToastKind {
  success(AppColors.statusActiveFg, AppColors.statusActiveBg, Icons.check),
  warning(
    AppColors.statusPendingFg,
    AppColors.statusPendingBg,
    Icons.warning_amber_rounded,
  ),
  error(
    AppColors.statusExpiredFg,
    AppColors.statusExpiredBg,
    Icons.info_outline,
  ),
  info(
    AppColors.statusUpcomingFg,
    AppColors.statusUpcomingBg,
    Icons.info_outline,
  );

  const ToastKind(this.foreground, this.background, this.icon);

  final Color foreground;
  final Color background;
  final IconData icon;
}

/// Thông báo nhanh phía trên thanh điều hướng, tự ẩn sau 4 giây.
void showToast(
  ScaffoldMessengerState messenger,
  ToastKind kind,
  String message,
) {
  messenger
    ..hideCurrentSnackBar()
    ..showSnackBar(
      SnackBar(
        duration: const Duration(seconds: 4),
        behavior: SnackBarBehavior.floating,
        backgroundColor: kind.background,
        shape: const RoundedRectangleBorder(
          borderRadius: BorderRadius.all(AppRadius.md),
        ),
        content: Row(
          spacing: 12,
          children: [
            Icon(kind.icon, size: 20, color: kind.foreground),
            Expanded(child: Text(message, style: AppText.bodyM)),
          ],
        ),
      ),
    );
}
