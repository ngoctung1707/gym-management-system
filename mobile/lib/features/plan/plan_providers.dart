import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/api/api.dart';
import '../../core/session/session_providers.dart';

/// `getPlanGeneration` ở 04: hỏi mỗi 2 giây.
const _generationInterval = Duration(seconds: 2);

/// Mọi thứ màn hồ sơ tập cần khi mở.
class TrainingForm {
  const TrainingForm({
    required this.hasBodyMetric,
    required this.goals,
    required this.muscles,
    required this.plans,
    this.profile,
  });

  final bool hasBodyMetric;

  /// Chỉ gồm mục tiêu hội viên được chọn: Thi đấu chỉ có khi có PT.
  final List<TrainingGoalOption> goals;
  final List<MuscleGroup> muscles;
  final List<WorkoutPlanSummary> plans;

  /// `null` khi chưa khai lần nào.
  final TrainingProfile? profile;

  bool has(PlanStatus status) => plans.any((plan) => plan.status == status);
}

final trainingFormProvider = FutureProvider.autoDispose<TrainingForm>((
  ref,
) async {
  final client = ref.watch(apiClientProvider);
  final metrics = client.listMyBodyMetrics();
  final goals = client.listTrainingGoals();
  final muscles = client.listMuscleGroups();
  final plans = client.listMyWorkoutPlans();
  final profile = _orNullIfMissing(client.getTrainingProfile());
  await Future.wait<Object?>([metrics, goals, muscles, plans, profile]);
  return TrainingForm(
    hasBodyMetric: (await metrics).isNotEmpty,
    goals: (await goals).where((goal) => goal.selectable).toList(),
    muscles: await muscles,
    plans: await plans,
    profile: await profile,
  );
});

Future<T?> _orNullIfMissing<T>(Future<T> request) async {
  try {
    return await request;
  } on ApiException catch (error) {
    if (error.status == 404) {
      return null;
    }
    rethrow;
  }
}

final splitOptionsProvider = FutureProvider.autoDispose<SplitOptions>(
  (ref) => ref.watch(apiClientProvider).getSplitOptions(),
);

/// Một yêu cầu tạo kế hoạch, tự hỏi lại khi chưa xong hoặc khi mất mạng giữa chừng. Không ai xem thì ngừng hỏi, còn
/// backend vẫn tạo tiếp.
final planGenerationProvider = FutureProvider.autoDispose
    .family<PlanGeneration, int>((ref, id) async {
      void askAgain() {
        if (ref.mounted) {
          final timer = Timer(_generationInterval, ref.invalidateSelf);
          ref.onDispose(timer.cancel);
        }
      }

      try {
        final generation = await ref
            .watch(apiClientProvider)
            .getPlanGeneration(id);
        if (generation.status == GenerationStatus.queued ||
            generation.status == GenerationStatus.running) {
          askAgain();
        }
        return generation;
      } on ApiException catch (error) {
        // Lỗi 4xx thì hỏi lại cũng vậy.
        if ((error.status ?? 500) >= 500) {
          askAgain();
        }
        rethrow;
      }
    });

/// Yêu cầu gửi từ lần mở ứng dụng này mà hội viên chưa xem kết quả. Rời màn chờ thì MB-38 vẫn chỉ được đường quay lại.
final openGenerationProvider = NotifierProvider<OpenGeneration, int?>(
  OpenGeneration.new,
);

class OpenGeneration extends Notifier<int?> {
  @override
  int? build() => null;

  void open(int id) => state = id;

  void close(int id) {
    if (state == id) {
      state = null;
    }
  }
}

final planProvider = FutureProvider.autoDispose.family<WorkoutPlanDetail, int>(
  (ref, id) => ref.watch(apiClientProvider).getMyWorkoutPlan(id),
);

/// Dữ liệu của MB-38.
class PlanOverview {
  const PlanOverview({
    this.active,
    this.pending,
    this.drafts = const [],
    this.returned,
    this.past = const [],
    this.disclaimer,
  });

  final WorkoutPlanSummary? active;
  final WorkoutPlanSummary? pending;
  final List<WorkoutPlanSummary> drafts;

  /// Kế hoạch huấn luyện viên vừa trả lại, chỉ khi chưa có kế hoạch nào mới hơn.
  final WorkoutPlanSummary? returned;

  /// Kế hoạch từng tập. Bản nháp bị bỏ cũng được lưu trữ nhưng không đáng xem lại.
  final List<WorkoutPlanSummary> past;

  /// Lưu ý an toàn của kế hoạch đứng đầu, `null` khi chưa có kế hoạch nào.
  final String? disclaimer;
}

final planOverviewProvider = FutureProvider.autoDispose<PlanOverview>((
  ref,
) async {
  final client = ref.watch(apiClientProvider);
  final plans = await client.listMyWorkoutPlans();
  List<WorkoutPlanSummary> of(PlanStatus status) =>
      plans.where((plan) => plan.status == status).toList();
  final active = of(PlanStatus.active).firstOrNull;
  final pending = of(PlanStatus.pendingReview).firstOrNull;
  final drafts = of(PlanStatus.draft);
  final past = of(PlanStatus.archived)
      .where((plan) => plan.startDate != null)
      .toList();
  // Danh sách xếp mới nhất trước.
  final newest = plans.firstOrNull;
  final returned = newest?.rejectReason == null ? null : newest;
  final first = [?active, ?pending, ...drafts, ?returned, ...past].firstOrNull;
  return PlanOverview(
    active: active,
    pending: pending,
    drafts: drafts,
    returned: returned,
    past: past,
    disclaimer: first == null
        ? null
        : (await client.getMyWorkoutPlan(first.id)).disclaimer,
  );
});

final planActionsProvider = Provider<PlanActions>(PlanActions.new);

class PlanActions {
  PlanActions(this._ref);

  final Ref _ref;

  Future<TrainingProfile> saveProfile(TrainingProfileRequest profile) async {
    try {
      return await _ref.read(apiClientProvider).saveTrainingProfile(profile);
    } finally {
      // Mất mạng lúc chờ phản hồi thì backend vẫn có thể đã lưu.
      if (_ref.mounted) {
        _ref
          ..invalidate(splitOptionsProvider)
          ..invalidate(planOverviewProvider);
      }
    }
  }

  /// Trả mã yêu cầu để theo dõi. Đang có yêu cầu khác chạy thì trả mã của yêu cầu đó.
  Future<int> request(int splitId) async {
    int id;
    try {
      id = (await _ref.read(apiClientProvider).requestWorkoutPlan(splitId)).id;
    } on ApiException catch (error) {
      final running = error.meta['generationId'];
      if (error.code != 'GENERATION_IN_PROGRESS' || running is! int) {
        rethrow;
      }
      id = running;
    }
    if (_ref.mounted) {
      _ref.read(openGenerationProvider.notifier).open(id);
    }
    return id;
  }

  /// Hội viên đã thấy kết quả của yêu cầu này.
  void finish(int generationId) {
    _ref.read(openGenerationProvider.notifier).close(generationId);
    _ref.invalidate(planOverviewProvider);
  }

  Future<WorkoutPlanSummary> apply(int planId) async {
    try {
      return await _ref.read(apiClientProvider).applyWorkoutPlan(planId);
    } finally {
      // Lỗi thường do dữ liệu trên màn đã cũ.
      if (_ref.mounted) {
        _ref
          ..invalidate(planProvider(planId))
          ..invalidate(planOverviewProvider);
      }
    }
  }
}
