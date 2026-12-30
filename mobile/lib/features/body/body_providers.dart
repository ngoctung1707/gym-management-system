import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/api/api.dart';
import '../../core/session/session_providers.dart';

/// Dữ liệu của màn Cơ thể.
class BodyOverview {
  const BodyOverview({required this.metrics, this.assessment});

  /// Mới nhất trước.
  final List<BodyMetric> metrics;

  /// `null` khi chưa có lần đo nào.
  final BodyAssessment? assessment;
}

final bodyProvider = FutureProvider.autoDispose<BodyOverview>((ref) async {
  final client = ref.watch(apiClientProvider);
  final metrics = await client.listMyBodyMetrics();
  // Chưa đo lần nào thì backend trả 404, không cần hỏi.
  return metrics.isEmpty
      ? const BodyOverview(metrics: [])
      : BodyOverview(
          metrics: metrics,
          assessment: await client.getMyBodyAssessment(),
        );
});

final bodyActionsProvider = Provider<BodyActions>(BodyActions.new);

class BodyActions {
  BodyActions(this._ref);

  final Ref _ref;

  Future<BodyMetricSaved> save(BodyMetricRequest metric) async {
    try {
      return await _ref.read(apiClientProvider).createBodyMetric(metric);
    } finally {
      // Mất mạng lúc chờ phản hồi thì backend vẫn có thể đã lưu.
      if (_ref.mounted) {
        _ref.invalidate(bodyProvider);
      }
    }
  }
}
