import 'package:material_ui/material_ui.dart';

import '../brand.dart';
import '../theme/app_tokens.dart';

class AppLogo extends StatelessWidget {
  const AppLogo({super.key});

  @override
  Widget build(BuildContext context) => Row(
    mainAxisSize: MainAxisSize.min,
    spacing: 8,
    children: [
      Container(
        width: 32,
        height: 32,
        decoration: const BoxDecoration(
          color: AppColors.brandPrimary,
          borderRadius: BorderRadius.all(AppRadius.sm),
        ),
        child: const Icon(
          Icons.fitness_center,
          size: 20,
          color: AppColors.textOnBrand,
        ),
      ),
      const Flexible(child: Text(brandName, style: AppText.bodyLStrong)),
    ],
  );
}
