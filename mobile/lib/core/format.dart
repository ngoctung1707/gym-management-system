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

DateTime _vietnam(DateTime instant) =>
    instant.toUtc().add(const Duration(hours: 7));

String _two(int value) => '$value'.padLeft(2, '0');

/// Số ngày giữa hai ngày của API, tính theo lịch.
int daysBetween(String from, String to) =>
    DateTime.parse('${to}T00:00:00Z')
        .difference(DateTime.parse('${from}T00:00:00Z'))
        .inDays;
