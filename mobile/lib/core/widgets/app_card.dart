import 'package:material_ui/material_ui.dart';

import '../theme/app_tokens.dart';

class AppCard extends StatelessWidget {
  const AppCard({
    super.key,
    required this.child,
    this.padding = const EdgeInsets.all(16),
  });

  final Widget child;
  final EdgeInsetsGeometry padding;

  @override
  Widget build(BuildContext context) => Container(
    decoration: const BoxDecoration(
      color: AppColors.bgSurface,
      borderRadius: BorderRadius.all(AppRadius.lg),
      border: Border.fromBorderSide(BorderSide(color: AppColors.borderDefault)),
      boxShadow: AppShadows.card,
    ),
    clipBehavior: Clip.antiAlias,
    padding: padding,
    child: child,
  );
}
