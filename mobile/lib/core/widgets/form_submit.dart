import 'package:material_ui/material_ui.dart';

import '../api/api.dart';

/// Gửi một biểu mẫu: khóa gửi lặp, đưa lỗi về từng ô, chuyển tiêu điểm tới ô sai đầu tiên.
mixin FormSubmit<W extends StatefulWidget> on State<W> {
  /// Tên các ô theo thứ tự trên màn.
  Map<String, FocusNode> get fieldNodes;

  FormErrors errors = const FormErrors();
  bool submitting = false;

  /// [send] trả lỗi tìm thấy ngay trên máy theo tên ô, hoặc gọi API và ném lỗi.
  Future<void> submit(Future<Map<String, String>> Function() send) async {
    if (submitting) {
      return;
    }
    setState(() => submitting = true);
    FormErrors next;
    try {
      next = FormErrors(fields: await send());
    } on Object catch (error) {
      next = FormErrors.from(error, fieldNodes.keys.toSet());
    }
    if (!mounted) {
      return;
    }
    setState(() {
      submitting = false;
      errors = next;
    });
    for (final MapEntry(:key, :value) in fieldNodes.entries) {
      if (next.fields.containsKey(key)) {
        value.requestFocus();
        break;
      }
    }
  }
}
