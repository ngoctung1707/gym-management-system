import 'package:material_ui/material_ui.dart';

import '../theme/app_tokens.dart';

/// Nhãn phía trên và lỗi phía dưới cho thành phần không phải ô chữ.
class LabeledField extends StatelessWidget {
  const LabeledField({super.key, this.label, this.error, required this.child});

  final String? label;
  final String? error;
  final Widget child;

  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.stretch,
    spacing: 6,
    children: [
      if (label case final label?) Text(label, style: AppText.bodyMStrong),
      child,
      if (error case final error?)
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Text(
            error,
            style: AppText.caption.copyWith(color: AppColors.statusExpiredFg),
          ),
        ),
    ],
  );
}
