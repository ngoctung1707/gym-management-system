import '../../core/api/api.dart';
import '../../core/widgets/status_badge.dart';

/// `Toàn thân, 3 buổi mỗi tuần`.
String planTitle(WorkoutPlanSummary plan) =>
    '${plan.splitName}, ${plan.sessionsPerWeek} buổi mỗi tuần';

(BadgeStatus, String) planStatusBadge(PlanStatus status) => switch (status) {
  PlanStatus.draft => (BadgeStatus.neutral, 'Bản nháp'),
  PlanStatus.pendingReview => (BadgeStatus.pending, 'Chờ PT duyệt'),
  PlanStatus.active => (BadgeStatus.active, 'Đang áp dụng'),
  PlanStatus.archived => (BadgeStatus.neutral, 'Đã dừng'),
};

/// `3 hiệp × 8–12 lần · Nghỉ 90 giây`.
String targetText(PlanExerciseItem item) {
  final PlanExerciseItem(:repMin, :repMax, :durationSeconds) = item;
  final amount = switch ((repMin, repMax, durationSeconds)) {
    (final min?, final max?, _) when min != max => '$min–$max lần',
    (final reps?, _, _) || (_, final reps?, _) => '$reps lần',
    (_, _, final seconds?) => _duration(seconds),
    _ => null,
  };
  return [
    ['${item.sets} hiệp', ?amount].join(' × '),
    if (item.restSeconds > 0) 'Nghỉ ${_duration(item.restSeconds)}',
  ].join(' · ');
}

/// `45 giây`, `20 phút`. Số phút lẻ thì giữ giây, như `90 giây`.
String _duration(int seconds) => seconds > 60 && seconds % 60 == 0
    ? '${seconds ~/ 60} phút'
    : '$seconds giây';

/// Thay đổi hồ sơ ảnh hưởng kế hoạch đang tập thế nào (BR-25).
String planImpactText(PlanImpact impact) => switch (impact) {
  PlanImpact.none => 'Kế hoạch đang tập giữ nguyên.',
  PlanImpact.daysChangedNextWeek =>
    'Các buổi tập chuyển sang ngày mới từ tuần sau. Tuần này giữ nguyên.',
  PlanImpact.newPlanNeeded =>
    'Kế hoạch đang tập không còn khớp với hồ sơ mới và chỉ được thay khi bạn áp dụng kế hoạch khác. '
        'Nếu vừa khai thêm chỗ đau, bạn nên tạo kế hoạch mới trước khi tập tiếp.',
};

/// Lý do huấn luyện viên trả lại kế hoạch.
String returnedText(WorkoutPlanSummary plan) =>
    '${plan.reviewerName ?? 'Huấn luyện viên'}: ${plan.rejectReason}';

/// Câu báo lỗi khi tạo kế hoạch.
String describePlanError(Object error) => switch (error) {
  // Giới hạn này tính theo ngày, câu chung lại hẹn vài phút.
  ApiException(code: 'RATE_LIMITED') =>
    'Hôm nay bạn đã tạo đủ số lần cho phép, hãy thử lại vào ngày mai.',
  _ => describeError(error),
};
