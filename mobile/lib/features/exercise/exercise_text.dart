import '../../core/api/api.dart';

String levelText(Level level) => switch (level) {
  Level.beginner => 'Mới bắt đầu',
  Level.intermediate => 'Trung cấp',
  Level.advanced => 'Nâng cao',
};

String categoryText(ExerciseCategory category) => switch (category) {
  ExerciseCategory.strength => 'Sức mạnh',
  ExerciseCategory.cardio => 'Tim mạch',
  ExerciseCategory.hybrid => 'Kết hợp',
  ExerciseCategory.recovery => 'Phục hồi',
};

String impactText(ImpactLevel level) => switch (level) {
  ImpactLevel.low => 'Thấp',
  ImpactLevel.moderate => 'Vừa',
  ImpactLevel.high => 'Cao',
};

String regionText(BodyRegion region) => switch (region) {
  BodyRegion.neck => 'cổ',
  BodyRegion.shoulder => 'vai',
  BodyRegion.elbow => 'khuỷu tay',
  BodyRegion.wrist => 'cổ tay',
  BodyRegion.lowerBack => 'lưng dưới',
  BodyRegion.hip => 'hông',
  BodyRegion.knee => 'gối',
  BodyRegion.ankle => 'cổ chân',
};

String namesOf(List<MuscleGroup> muscles) =>
    muscles.map((muscle) => muscle.name).join(', ');

/// Thông tin của một bài, theo thứ tự hiển thị.
List<(String, String)> exerciseFacts(ExerciseDetail detail) {
  final summary = detail.summary;
  return [
    ('Cơ chính', namesOf(summary.primaryMuscles)),
    if (detail.secondaryMuscles.isNotEmpty)
      ('Cơ phụ', namesOf(detail.secondaryMuscles)),
    (
      'Thiết bị',
      summary.equipmentNames.isEmpty
          ? 'Không cần'
          : summary.equipmentNames.join(', '),
    ),
    ('Loại bài', categoryText(summary.category)),
    ('Độ khó', levelText(summary.difficulty)),
    ('Mức va đập', impactText(summary.impactLevel)),
    if (detail.perSide) ('Cách tập', 'Lần lượt từng bên'),
  ];
}
