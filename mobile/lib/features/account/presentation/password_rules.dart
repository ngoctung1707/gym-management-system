import 'dart:convert';

const _minLength = 8;

/// Giới hạn của BCrypt, tính theo byte UTF-8.
const _maxBytes = 72;

const passwordHint = 'Từ 8 ký tự';

/// Cùng quy tắc với `PasswordPolicy` của backend. Trả `null` khi hợp lệ.
String? passwordError(String password, {String name = 'Mật khẩu'}) {
  if (password.runes.length < _minLength) {
    return '$name cần từ 8 ký tự';
  }
  if (utf8.encode(password).length > _maxBytes) {
    return '$name quá dài, hãy bớt vài ký tự';
  }
  return null;
}

String? newPasswordError(String next, String current) =>
    passwordError(next, name: 'Mật khẩu mới') ??
    (next == current ? 'Mật khẩu mới phải khác mật khẩu hiện tại' : null);
