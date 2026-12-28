/// Cùng quy tắc với `RegisterRequest`, `LoginIdentifier` và `Member.isAppEligible` của backend. Backend vẫn là nơi quyết
/// định, ở đây chỉ để báo sớm.
library;

const appMinAge = 18;

final _email = RegExp(r'^[a-z0-9._%+-]+@[a-z0-9-]+(\.[a-z0-9-]+)+$');
final _phone = RegExp(r'^0[0-9]{9}$');

String normalizeEmail(String email) => email.trim().toLowerCase();

/// `+84 912-345.678` thành `0912345678`.
String normalizePhone(String phone) {
  final compact = phone.replaceAll(RegExp(r'[\s.-]'), '');
  return compact.startsWith('+84') ? '0${compact.substring(3)}' : compact;
}

String? emailError(String normalized) => _email.hasMatch(normalized)
    ? null
    : 'Email chưa đúng, ví dụ ten@example.com';

String? phoneError(String normalized) => _phone.hasMatch(normalized)
    ? null
    : 'Số điện thoại gồm 10 chữ số, bắt đầu bằng 0';

/// Sinh 29/02 thì năm không nhuận đủ tuổi từ 01/03.
bool isAdult(DateTime born, DateTime today) {
  final hadBirthday =
      today.month > born.month ||
      (today.month == born.month && today.day >= born.day);
  return today.year - born.year - (hadBirthday ? 0 : 1) >= appMinAge;
}
