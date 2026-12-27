import 'dart:convert';

const _minLength = 8;

/// Giới hạn của BCrypt, tính theo byte UTF-8.
const _maxBytes = 72;

const passwordHint = 'Từ 8 ký tự';

/// Cùng quy tắc với `PasswordPolicy` của backend. Trả `null` khi hợp lệ.
String? newPasswordError(String next, String current) {
  if (next.runes.length < _minLength) {
    return 'Mật khẩu mới cần từ 8 ký tự';
  }
  if (utf8.encode(next).length > _maxBytes) {
    return 'Mật khẩu mới quá dài, hãy bớt vài ký tự';
  }
  if (next == current) {
    return 'Mật khẩu mới phải khác mật khẩu hiện tại';
  }
  return null;
}
