import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/api/api.dart';
import '../../core/session/session_providers.dart';

/// `null` là không lọc theo mục đó.
typedef ExerciseFilter = ({
  String? q,
  String? muscleGroup,
  int? equipmentId,
  Level? difficulty,
});

final muscleGroupsProvider = FutureProvider.autoDispose<List<MuscleGroup>>(
  (ref) => ref.watch(apiClientProvider).listMuscleGroups(),
);

final equipmentProvider = FutureProvider.autoDispose<List<Equipment>>(
  (ref) => ref.watch(apiClientProvider).listEquipment(),
);

final exerciseProvider = FutureProvider.autoDispose.family<ExerciseDetail, int>(
  (ref, id) => ref.watch(apiClientProvider).getExercise(id),
);

/// Các trang đã tải, nối lại thành một danh sách.
class ExerciseResults {
  const ExerciseResults({
    required this.items,
    required this.total,
    required this.nextPage,
    this.moreError,
  });

  final List<ExerciseSummary> items;
  final int total;

  /// `null` khi đã tải hết.
  final int? nextPage;

  /// Lỗi của lần tải thêm gần nhất. Phần đã tải vẫn giữ nguyên.
  final Object? moreError;
}

final exerciseResultsProvider = AsyncNotifierProvider.autoDispose
    .family<ExerciseResultsNotifier, ExerciseResults, ExerciseFilter>(
      ExerciseResultsNotifier.new,
    );

class ExerciseResultsNotifier extends AsyncNotifier<ExerciseResults> {
  ExerciseResultsNotifier(this._filter);

  final ExerciseFilter _filter;
  bool _loadingMore = false;

  @override
  Future<ExerciseResults> build() async {
    final first = await _fetch(ref.watch(apiClientProvider), 0);
    return ExerciseResults(
      items: first.items,
      total: first.totalItems,
      nextPage: _after(first),
    );
  }

  Future<void> loadMore() async {
    final current = state.value;
    final page = current?.nextPage;
    if (current == null || page == null || _loadingMore) {
      return;
    }
    _loadingMore = true;
    ExerciseResults next;
    try {
      final more = await _fetch(ref.read(apiClientProvider), page);
      // Có bài vừa được công khai thì các trang sau bị đẩy xuống, bài cuối trang trước hiện lại.
      final known = {for (final item in current.items) item.id};
      next = ExerciseResults(
        items: [
          ...current.items,
          ...more.items.where((item) => !known.contains(item.id)),
        ],
        total: more.totalItems,
        nextPage: _after(more),
      );
    } on ApiException catch (error) {
      next = ExerciseResults(
        items: current.items,
        total: current.total,
        nextPage: page,
        moreError: error,
      );
    } finally {
      _loadingMore = false;
    }
    if (ref.mounted) {
      state = AsyncData(next);
    }
  }

  Future<Page<ExerciseSummary>> _fetch(ApiClient client, int page) =>
      client.searchExercises(
        q: _filter.q,
        muscleGroup: _filter.muscleGroup,
        equipmentId: _filter.equipmentId,
        difficulty: _filter.difficulty,
        page: page,
      );

  static int? _after(Page<ExerciseSummary> page) =>
      page.page + 1 < page.totalPages ? page.page + 1 : null;
}
