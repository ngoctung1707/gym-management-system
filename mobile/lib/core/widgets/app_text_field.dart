import 'package:material_ui/material_ui.dart';

import '../theme/app_tokens.dart';

/// Ô nhập có nhãn luôn hiện phía trên. Lỗi thay cho câu gợi ý.
class AppTextField extends StatelessWidget {
  const AppTextField({
    super.key,
    required this.label,
    required this.controller,
    this.focusNode,
    this.helper,
    this.error,
    this.obscure = false,
    this.keyboardType,
    this.textInputAction = TextInputAction.next,
    this.autofillHints,
    this.onSubmitted,
  });

  final String label;
  final TextEditingController controller;
  final FocusNode? focusNode;
  final String? helper;
  final String? error;
  final bool obscure;
  final TextInputType? keyboardType;
  final TextInputAction textInputAction;
  final Iterable<String>? autofillHints;
  final VoidCallback? onSubmitted;

  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.stretch,
    spacing: 6,
    children: [
      // Ô nhập đã mang nhãn này cho trình đọc màn hình.
      ExcludeSemantics(child: Text(label, style: AppText.bodyMStrong)),
      Semantics(
        label: label,
        child: TextField(
          controller: controller,
          focusNode: focusNode,
          obscureText: obscure,
          // Bàn phím không được học mật khẩu, không sửa hay viết hoa email.
          autocorrect: false,
          enableSuggestions: false,
          keyboardType: keyboardType,
          textInputAction: textInputAction,
          autofillHints: autofillHints,
          style: AppText.bodyL,
          decoration: InputDecoration(helperText: helper, errorText: error),
          onSubmitted: onSubmitted == null ? null : (_) => onSubmitted!(),
        ),
      ),
    ],
  );
}
