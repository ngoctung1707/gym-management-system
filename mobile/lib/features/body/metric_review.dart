import '../../core/api/api.dart';
import '../../core/format.dart';

/// Một số cần người dùng xem lại trước khi lưu.
typedef ReviewLine = ({String label, String value, String? previous});

/// Các số phải hỏi lại, rỗng là lưu luôn. Chỉ số đã lưu không sửa, không xóa được, và % mỡ InBody gõ nhầm còn được ưu
/// tiên nhiều ngày.
///
/// Không có gì để so thì hiện lại mọi số kèm BMI.
List<ReviewLine> reviewLines(
  BodyMetricRequest metric,
  List<BodyMetric> metrics,
) {
  final last = metrics.firstOrNull;
  final fat = metric.bodyFatPercent;
  final lastFat = metrics
      .where((item) => item.bodyFatPercent != null)
      .firstOrNull
      ?.bodyFatPercent;

  ReviewLine line(String label, num value, String unit, [num? previous]) => (
    label: label,
    value: '${formatDecimal(value)}$unit',
    previous: previous == null ? null : '${formatDecimal(previous)}$unit',
  );

  if (last == null) {
    final meters = metric.heightCm / 100;
    return [
      line('Cân nặng', metric.weightKg, ' kg'),
      line('Chiều cao', metric.heightCm, ' cm'),
      line(
        'BMI',
        num.parse((metric.weightKg / (meters * meters)).toStringAsFixed(1)),
        '',
      ),
      if (fat != null) line('% mỡ', fat, ' %'),
    ];
  }
  return [
    if (_reaches((metric.weightKg - last.weightKg) / last.weightKg * 100, 10))
      line('Cân nặng', metric.weightKg, ' kg', last.weightKg),
    if (_reaches(metric.heightCm - last.heightCm, 3))
      line('Chiều cao', metric.heightCm, ' cm', last.heightCm),
    if (fat != null && (lastFat == null || _reaches(fat - lastFat, 5)))
      line('% mỡ', fat, ' %', lastFat),
  ];
}

/// Bỏ qua sai số của số thực: 25,1 → 30,1 là đúng 5.
bool _reaches(num change, num limit) => change.abs() >= limit - 1e-6;
