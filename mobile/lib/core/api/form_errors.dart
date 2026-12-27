import 'api_exception.dart';

/// Lỗi của một biểu mẫu: [fields] theo từng ô, [message] là lỗi chung, `null` khi mọi lỗi đã nằm ở từng ô.
class FormErrors {
  const FormErrors({this.fields = const {}, this.message});

  /// Đưa lỗi của API về đúng ô nhập. Lỗi ở ô mà biểu mẫu không có trong [names] thì thành lỗi chung.
  factory FormErrors.from(Object error, Set<String> names) {
    if (error is! ApiException || error.code != 'VALIDATION_FAILED') {
      return FormErrors(message: describeError(error));
    }
    final fields = <String, String>{};
    for (final item in error.fieldErrors) {
      if (names.contains(item.field)) {
        fields.putIfAbsent(item.field, () => item.message);
      }
    }
    return FormErrors(
      fields: fields,
      message: fields.isEmpty ? 'Dữ liệu chưa hợp lệ, hãy kiểm tra lại' : null,
    );
  }

  final Map<String, String> fields;
  final String? message;
}
