import 'generated/error_messages.dart';
import 'generated/exports.dart';

/// Lỗi khi gọi API. Không giữ yêu cầu gốc: trong đó có thể có mật khẩu, token.
class ApiException implements Exception {
  const ApiException._(
    this.status,
    this.code, {
    this.traceId,
    this.detail,
    this.fieldErrors = const [],
    this.meta = const {},
  });

  const ApiException.network() : this._(null, null);

  /// Không có refresh token để dùng, xử lý như khi backend báo hết phiên.
  const ApiException.sessionExpired() : this._(401, sessionExpiredCode);

  factory ApiException.fromBody(int status, Object? body) {
    if (body is! Map<String, Object?> || body['code'] is! String) {
      return ApiException._(status, null);
    }
    final code = body['code']! as String;
    try {
      final problem = Problem.fromJson(body);
      return ApiException._(
        status,
        code,
        traceId: problem.traceId,
        detail: problem.detail,
        fieldErrors: problem.fieldErrors ?? const [],
        meta: problem.meta ?? const {},
      );
    } on Object {
      // Đọc được mã lỗi là đủ để xử lý, phần còn lại sai mẫu thì bỏ qua.
      return ApiException._(status, code);
    }
  }

  static const sessionExpiredCode = 'SESSION_EXPIRED';
  static const unauthenticatedCode = 'UNAUTHENTICATED';
  static const passwordChangeRequiredCode = 'PASSWORD_CHANGE_REQUIRED';

  /// `null` khi không nhận được phản hồi.
  final int? status;

  /// `null` khi phản hồi không theo mẫu `Problem`, ví dụ trang HTML 400 của Tomcat.
  final String? code;
  final String? traceId;
  final String? detail;
  final List<FieldError> fieldErrors;
  final Map<String, Object?> meta;

  @override
  String toString() => status == null
      ? 'ApiException: không nhận được phản hồi'
      : 'ApiException: $status ${code ?? 'không rõ mã lỗi'}';
}

/// Câu hiện cho người dùng, chọn theo `code`. Mã lạ dùng câu chung. Ứng dụng không hiện `traceId` (06 mục 2).
String describeError(Object error) {
  final general = errorMessages['INTERNAL_ERROR']!;
  if (error is! ApiException) {
    return general;
  }
  if (error.status == null) {
    return 'Không kết nối được tới máy chủ, hãy kiểm tra mạng rồi thử lại';
  }
  return errorMessages[error.code] ?? general;
}

/// Câu của một mã lỗi, khi ứng dụng tự phát hiện được mà không cần hỏi backend.
String describeCode(String code) => errorMessages[code]!;
