import 'package:material_ui/material_ui.dart';

import '../theme/app_tokens.dart';

/// Ô chọn ngày, hiện dạng `21/12/2026` (06 mục 3).
class DateField extends StatelessWidget {
  const DateField({
    super.key,
    required this.label,
    required this.value,
    required this.firstDate,
    required this.lastDate,
    required this.onChanged,
    this.focusNode,
    this.error,
  });

  final String label;
  final DateTime? value;
  final DateTime firstDate;
  final DateTime lastDate;
  final ValueChanged<DateTime> onChanged;
  final FocusNode? focusNode;
  final String? error;

  static String format(DateTime date) =>
      '${'${date.day}'.padLeft(2, '0')}/${'${date.month}'.padLeft(2, '0')}/${date.year}';

  Future<void> _pick(BuildContext context) async {
    final picked = await showDatePicker(
      context: context,
      initialDate: value,
      firstDate: firstDate,
      lastDate: lastDate,
      // Gõ ngày sinh nhanh hơn lật lịch về hàng chục năm trước; vẫn đổi sang lịch được.
      initialEntryMode: DatePickerEntryMode.input,
      helpText: label,
      fieldLabelText: label,
      fieldHintText: 'ngày/tháng/năm',
      cancelText: 'Hủy',
      confirmText: 'Chọn',
      errorFormatText: 'Nhập theo dạng 21/12/2000',
      errorInvalidText: 'Ngày này không chọn được',
    );
    if (picked != null) {
      onChanged(picked);
    }
  }

  @override
  Widget build(BuildContext context) {
    final text = value == null ? null : format(value!);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 6,
      children: [
        ExcludeSemantics(child: Text(label, style: AppText.bodyMStrong)),
        Semantics(
          button: true,
          label: text == null ? '$label, chưa chọn' : '$label, $text',
          child: InkWell(
            focusNode: focusNode,
            borderRadius: const BorderRadius.all(AppRadius.md),
            onTap: () => _pick(context),
            child: ExcludeSemantics(
              child: InputDecorator(
                isEmpty: text == null,
                decoration: InputDecoration(
                  hintText: 'ngày/tháng/năm',
                  errorText: error,
                  suffixIcon: const Icon(Icons.calendar_today_outlined),
                ),
                child: text == null ? null : Text(text, style: AppText.bodyL),
              ),
            ),
          ),
        ),
        // Phần trên đã giấu câu lỗi khỏi trình đọc màn hình cùng với ô.
        if (error case final error?) Semantics(liveRegion: true, label: error),
      ],
    );
  }
}
