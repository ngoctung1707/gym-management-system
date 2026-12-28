import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/format.dart';

void main() {
  test('tiền theo mẫu 1.500.000đ', () {
    expect(formatMoney(1500000), '1.500.000đ');
    expect(formatMoney(999999999), '999.999.999đ');
    expect(formatMoney(5000), '5.000đ');
    expect(formatMoney(100), '100đ');
    expect(formatMoney(0), '0đ');
  });

  test('ngày, giờ theo giờ Việt Nam dù máy ở múi giờ nào', () {
    expect(formatDate('2026-12-21'), '21/12/2026');
    expect(formatTime(DateTime.parse('2030-03-04T09:15:00+07:00')), '09:15');
    expect(
      formatDateTime(DateTime.parse('2030-03-04T17:05:00Z')),
      '00:05, 05/03/2030',
    );
  });

  test('số ngày giữa hai ngày', () {
    expect(daysBetween('2028-02-28', '2028-03-01'), 2);
    expect(daysBetween('2030-03-04', '2030-03-04'), 0);
  });
}
