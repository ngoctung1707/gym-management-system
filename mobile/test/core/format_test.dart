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

  test('ngày kèm thứ', () {
    expect(formatWeekday('2026-12-16'), 'Thứ Tư, 16/12');
    expect(formatWeekday('2027-01-03'), 'Chủ Nhật, 03/01');
    expect(formatWeekday('2027-01-04'), 'Thứ Hai, 04/01');
  });

  test('số ngày giữa hai ngày', () {
    expect(daysBetween('2028-02-28', '2028-03-01'), 2);
    expect(daysBetween('2030-03-04', '2030-03-04'), 0);
  });

  test('số thập phân dùng dấu phẩy, bỏ số 0 thừa', () {
    expect(formatDecimal(62.4), '62,4');
    expect(formatDecimal(60.5), '60,5');
    expect(formatDecimal(22.75), '22,75');
    expect(formatDecimal(100), '100');
    expect(formatDecimal(0), '0');
    expect(formatChange(62.4 - 62), '+0,4');
    expect(formatChange(-1.5), '−1,5');
    expect(formatChange(0), '0');
  });

  test('đọc số gõ bằng dấu phẩy hoặc dấu chấm', () {
    expect(parseDecimal(' 62,5 '), 62.5);
    expect(parseDecimal('62.5'), 62.5);
    expect(parseDecimal('62'), 62);
    for (final wrong in ['', ',', '62,', ',5', '6,2,5', '1.234,5', '-3']) {
      expect(parseDecimal(wrong), isNull, reason: wrong);
    }
  });

  test('ngày giờ ở Việt Nam đổi đúng sang thời điểm', () {
    final instant = vietnamTime(2030, 3, 5, 0, 5);
    expect(instant, DateTime.utc(2030, 3, 4, 17, 5));
    expect(formatDay(instant), '05/03/2030');
  });
}
