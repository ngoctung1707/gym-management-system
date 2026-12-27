import 'package:material_ui/material_ui.dart';

enum AppButtonStyle { primary, secondary, ghost }

/// Nút bấm. [loading] giữ nguyên bề rộng và khóa bấm lặp.
class AppButton extends StatelessWidget {
  const AppButton({
    super.key,
    required this.label,
    required this.onPressed,
    this.style = AppButtonStyle.primary,
    this.loading = false,
  });

  final String label;
  final VoidCallback? onPressed;
  final AppButtonStyle style;
  final bool loading;

  @override
  Widget build(BuildContext context) {
    // Vẫn để nút bật khi đang xử lý, chỉ bỏ qua lần bấm: nút tắt sẽ thành màu xám như không dùng được.
    final onPressed = loading ? () {} : this.onPressed;
    final child = Stack(
      alignment: Alignment.center,
      children: [
        Visibility(
          visible: !loading,
          maintainSize: true,
          maintainAnimation: true,
          maintainState: true,
          child: Text(label, textAlign: TextAlign.center),
        ),
        if (loading) const Text('Đang xử lý…'),
      ],
    );
    return switch (style) {
      AppButtonStyle.primary => FilledButton(
        onPressed: onPressed,
        child: child,
      ),
      AppButtonStyle.secondary => OutlinedButton(
        onPressed: onPressed,
        child: child,
      ),
      AppButtonStyle.ghost => TextButton(onPressed: onPressed, child: child),
    };
  }
}
