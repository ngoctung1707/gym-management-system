import '../../core/api/api.dart';
import '../../core/format.dart';

/// Số ước lượng luôn đi kèm chữ này.
const estimatedLabel = 'ước lượng';

String methodText(BodyFatMethod method) => switch (method) {
  BodyFatMethod.inbody => 'Máy InBody',
  BodyFatMethod.device => 'Thiết bị khác',
  BodyFatMethod.visualEstimate => 'Ước lượng bằng hình',
};

/// Tên trung tính, chỉ nói số nào đã tới ngưỡng nào (NFR-04).
String findingTitle(BodyFinding finding) {
  final threshold = formatDecimal(finding.thresholdValue);
  return switch (finding.type) {
    FindingType.highBmi => 'BMI từ ngưỡng $threshold',
    FindingType.highBodyFat => '% mỡ từ ngưỡng $threshold',
    FindingType.highVisceralFat => 'Mỡ nội tạng từ ngưỡng $threshold',
    FindingType.lowMuscleMass => 'Khối cơ xương dưới $threshold % chuẩn',
  };
}

String findingValue(BodyFinding finding) {
  final value = formatDecimal(finding.measuredValue);
  return switch (finding.type) {
    FindingType.highBmi || FindingType.highVisceralFat => value,
    FindingType.highBodyFat || FindingType.lowMuscleMass => '$value %',
  };
}

/// Các chỉ số có trong một lần đo, theo thứ tự hiển thị.
List<(String, String)> metricRows(BodyMetric metric) => [
  ('Cân nặng', '${formatDecimal(metric.weightKg)} kg'),
  ('Chiều cao', '${formatDecimal(metric.heightCm)} cm'),
  ('BMI', formatDecimal(metric.bmi)),
  if (metric.bodyFatPercent case final fat?)
    ('% mỡ', '${formatDecimal(fat)} %'),
  if (metric.bodyFatMethod case final method?)
    ('Cách đo % mỡ', methodText(method)),
  if (metric.skeletalMuscleMassKg case final muscle?)
    ('Khối cơ xương', '${formatDecimal(muscle)} kg'),
  if (metric.skeletalMusclePercentOfStandard case final percent?)
    ('Khối cơ xương so với chuẩn', '${formatDecimal(percent)} %'),
  if (metric.visceralFatLevel case final level?)
    ('Mỡ nội tạng', formatDecimal(level)),
  if (metric.bmrKcal case final kcal?) ('BMR', '$kcal kcal'),
];

bool isEstimated(BodyMetric metric) =>
    metric.bodyFatMethod == BodyFatMethod.visualEstimate;
