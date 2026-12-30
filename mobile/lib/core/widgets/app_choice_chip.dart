import 'package:material_ui/material_ui.dart';

import '../theme/app_tokens.dart';

/// Một lựa chọn trong nhóm lọc.
class AppChoiceChip extends StatelessWidget {
  const AppChoiceChip({
    super.key,
    required this.label,
    required this.selected,
    required this.onSelected,
  });

  final String label;
  final bool selected;
  final VoidCallback onSelected;

  @override
  Widget build(BuildContext context) => ChoiceChip(
    label: Text(label),
    selected: selected,
    showCheckmark: false,
    labelStyle: AppText.bodyMStrong.copyWith(
      color: selected ? AppColors.textBrand : AppColors.textPrimary,
    ),
    backgroundColor: AppColors.bgSurface,
    selectedColor: AppColors.brandSubtle,
    side: BorderSide(
      color: selected ? AppColors.brandIndicator : AppColors.borderStrong,
    ),
    shape: const StadiumBorder(),
    onSelected: (_) => onSelected(),
  );
}
