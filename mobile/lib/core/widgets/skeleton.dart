import 'package:material_ui/material_ui.dart';

import '../theme/app_tokens.dart';

/// Khung xám giữ chỗ của một khối đang tải.
class SkeletonBlock extends StatelessWidget {
  const SkeletonBlock({super.key, this.label = 'Đang tải'});

  /// Câu cho trình đọc màn hình.
  final String label;

  @override
  Widget build(BuildContext context) => Semantics(
    label: label,
    liveRegion: true,
    child: Container(
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 32),
      decoration: const BoxDecoration(
        color: AppColors.bgSurface,
        borderRadius: BorderRadius.all(AppRadius.lg),
        border: Border.fromBorderSide(
          BorderSide(color: AppColors.borderDefault),
        ),
      ),
      child: const Column(
        spacing: 12,
        children: [
          _Bar(widthFactor: 1),
          _Bar(widthFactor: 0.75),
          _Bar(widthFactor: 0.9),
          _Bar(widthFactor: 1, height: 72, radius: AppRadius.md),
        ],
      ),
    ),
  );
}

class _Bar extends StatelessWidget {
  const _Bar({
    required this.widthFactor,
    this.height = 16,
    this.radius = AppRadius.sm,
  });

  final double widthFactor;
  final double height;
  final Radius radius;

  @override
  Widget build(BuildContext context) => FractionallySizedBox(
    widthFactor: widthFactor,
    child: Container(
      height: height,
      decoration: BoxDecoration(
        color: AppColors.bgSurfaceMuted,
        borderRadius: BorderRadius.all(radius),
      ),
    ),
  );
}
