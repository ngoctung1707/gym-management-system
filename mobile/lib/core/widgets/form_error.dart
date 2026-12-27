import 'package:material_ui/material_ui.dart';

import '../theme/app_tokens.dart';

/// Lỗi của cả biểu mẫu. Lỗi của từng ô nằm dưới ô đó.
class FormErrorBox extends StatelessWidget {
  const FormErrorBox(this.message, {super.key});

  final String message;

  @override
  Widget build(BuildContext context) => Semantics(
    liveRegion: true,
    child: Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
      decoration: const BoxDecoration(
        color: AppColors.statusExpiredBg,
        borderRadius: BorderRadius.all(AppRadius.md),
      ),
      child: Row(
        spacing: 12,
        children: [
          const Icon(
            Icons.warning_amber_rounded,
            size: 20,
            color: AppColors.statusExpiredFg,
          ),
          Expanded(child: Text(message, style: AppText.bodyM)),
        ],
      ),
    ),
  );
}
