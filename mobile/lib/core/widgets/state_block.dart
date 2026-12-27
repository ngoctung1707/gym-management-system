import 'package:material_ui/material_ui.dart';

import '../api/api.dart';
import '../theme/app_tokens.dart';
import 'app_button.dart';

/// Không có dữ liệu: một câu giải thích và nhiều nhất một nút hành động.
class EmptyState extends StatelessWidget {
  const EmptyState({
    super.key,
    required this.title,
    required this.description,
    this.icon = Icons.auto_awesome_outlined,
    this.action,
  });

  final String title;
  final String description;
  final IconData icon;
  final Widget? action;

  @override
  Widget build(BuildContext context) => _StateBlock(
    icon: icon,
    foreground: AppColors.iconBrand,
    background: AppColors.brandSubtle,
    title: title,
    description: description,
    action: action,
  );
}

/// Không tải được. Ứng dụng không hiện `traceId` (06 mục 2).
class ErrorState extends StatelessWidget {
  const ErrorState({
    super.key,
    required this.error,
    required this.onRetry,
    this.title = 'Chưa tải được dữ liệu',
    this.retrying = false,
  });

  final Object error;
  final VoidCallback onRetry;
  final String title;
  final bool retrying;

  @override
  Widget build(BuildContext context) => Semantics(
    liveRegion: true,
    child: _StateBlock(
      icon: Icons.warning_amber_rounded,
      foreground: AppColors.statusExpiredFg,
      background: AppColors.statusExpiredBg,
      title: title,
      description: describeError(error),
      action: AppButton(
        label: 'Thử lại',
        style: AppButtonStyle.secondary,
        loading: retrying,
        onPressed: onRetry,
      ),
    ),
  );
}

class _StateBlock extends StatelessWidget {
  const _StateBlock({
    required this.icon,
    required this.foreground,
    required this.background,
    required this.title,
    required this.description,
    this.action,
  });

  final IconData icon;
  final Color foreground;
  final Color background;
  final String title;
  final String description;
  final Widget? action;

  @override
  Widget build(BuildContext context) => Container(
    width: double.infinity,
    padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 32),
    decoration: const BoxDecoration(
      color: AppColors.bgSurface,
      borderRadius: BorderRadius.all(AppRadius.lg),
      border: Border.fromBorderSide(BorderSide(color: AppColors.borderDefault)),
    ),
    child: Column(
      spacing: 12,
      children: [
        CircleAvatar(
          radius: 28,
          backgroundColor: background,
          child: Icon(icon, color: foreground),
        ),
        Text(title, style: AppText.mobileH3, textAlign: TextAlign.center),
        Text(
          description,
          style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
          textAlign: TextAlign.center,
        ),
        ?action,
      ],
    ),
  );
}
