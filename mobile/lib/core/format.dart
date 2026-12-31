/// `1.500.000đ` (06 mục 3).
String formatMoney(int amount) {
  final digits = amount.toString();
  final grouped = digits.replaceAllMapped(
    RegExp(r'\B(?=(\d{3})+$)'),
    (_) => '.',
  );
  return '$groupedđ';
}

/// Ngày của API `2026-12-21` thành `21/12/2026`. Không qua `DateTime` nên không lệch theo múi giờ của điện thoại.
String formatDate(String isoDate) => isoDate.split('-').reversed.join('/');

/// Từ 1 là thứ Hai đến 7 là Chủ nhật, như `dayOfWeek` của API.
String weekdayName(int dayOfWeek) => const [
  'Thứ Hai',
  'Thứ Ba',
  'Thứ Tư',
  'Thứ Năm',
  'Thứ Sáu',
  'Thứ Bảy',
  'Chủ Nhật',
][dayOfWeek - 1];

/// Ngày của API `2026-12-16` thành `Thứ Tư, 16/12`.
String formatWeekday(String isoDate) {
  final date = DateTime.parse('${isoDate}T00:00:00Z');
  return '${weekdayName(date.weekday)}, ${_two(date.day)}/${_two(date.month)}';
}

/// `09:15` theo giờ Việt Nam, dù điện thoại đặt múi giờ nào.
String formatTime(DateTime instant) {
  final local = _vietnam(instant);
  return '${_two(local.hour)}:${_two(local.minute)}';
}

/// `09:15, 04/03/2030` theo giờ Việt Nam.
String formatDateTime(DateTime instant) {
  final local = _vietnam(instant);
  return '${formatTime(instant)}, ${_two(local.day)}/${_two(local.month)}/${local.year}';
}

/// `21/12/2026` theo giờ Việt Nam.
String formatDay(DateTime instant) {
  final local = _vietnam(instant);
  return '${_two(local.day)}/${_two(local.month)}/${local.year}';
}

/// Thời điểm ứng với ngày giờ đọc trên đồng hồ ở Việt Nam, dù điện thoại đặt múi giờ nào.
DateTime vietnamTime(int year, int month, int day, int hour, int minute) =>
    DateTime.utc(
      year,
      month,
      day,
      hour,
      minute,
    ).subtract(const Duration(hours: 7));

/// `62,4`, tối đa hai chữ số lẻ, bỏ số 0 thừa.
String formatDecimal(num value) {
  final text = value.toStringAsFixed(2);
  return text.replaceFirst(RegExp(r'\.?0+$'), '').replaceFirst('.', ',');
}

/// `+0,8`, `−0,8`, `0`.
String formatChange(num change) {
  final text = formatDecimal(change.abs());
  return text == '0' ? text : '${change < 0 ? '−' : '+'}$text';
}

final _decimal = RegExp(r'^\d{1,6}([.,]\d{1,6})?$');

/// Nhận cả `62,5` và `62.5`, vì bàn phím số của mỗi máy một kiểu. `null` khi không phải là số.
double? parseDecimal(String text) {
  final clean = text.trim();
  return _decimal.hasMatch(clean)
      ? double.parse(clean.replaceFirst(',', '.'))
      : null;
}

DateTime _vietnam(DateTime instant) =>
    instant.toUtc().add(const Duration(hours: 7));

String _two(int value) => '$value'.padLeft(2, '0');

/// Số ngày giữa hai ngày của API, tính theo lịch.
int daysBetween(String from, String to) =>
    DateTime.parse('${to}T00:00:00Z')
        .difference(DateTime.parse('${from}T00:00:00Z'))
        .inDays;
