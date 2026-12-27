import 'package:material_ui/material_ui.dart';

import '../theme/app_tokens.dart';

enum BadgeStatus {
  active(AppColors.statusActiveFg, AppColors.statusActiveBg),
  upcoming(AppColors.statusUpcomingFg, AppColors.statusUpcomingBg),
  pending(AppColors.statusPendingFg, AppColors.statusPendingBg),

  /// Sắp hết hạn: cùng màu với [pending], thay chấm bằng đồng hồ.
  expiring(AppColors.statusPendingFg, AppColors.statusPendingBg),
  expired(AppColors.statusExpiredFg, AppColors.statusExpiredBg),
  paused(AppColors.statusPausedFg, AppColors.statusPausedBg),
  neutral(AppColors.statusNeutralFg, AppColors.statusNeutralBg);

  const BadgeStatus(this.foreground, this.background);

  final Color foreground;
  final Color background;
}

/// Trạng thái luôn có chữ, không chỉ phân biệt bằng màu.
class StatusBadge extends StatelessWidget {
  const StatusBadge({super.key, required this.status, required this.label});

  final BadgeStatus status;
  final String label;

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
    decoration: BoxDecoration(
      color: status.background,
      borderRadius: const BorderRadius.all(AppRadius.full),
    ),
    child: Row(
      mainAxisSize: MainAxisSize.min,
      spacing: 6,
      children: [
        if (status == BadgeStatus.expiring)
          Icon(Icons.schedule, size: 12, color: status.foreground)
        else
          Container(
            width: 6,
            height: 6,
            decoration: BoxDecoration(
              color: status.foreground,
              shape: BoxShape.circle,
            ),
          ),
        Flexible(
          child: Text(
            label,
            style: AppText.labelBadge.copyWith(color: status.foreground),
          ),
        ),
      ],
    ),
  );
}
