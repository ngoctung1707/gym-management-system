import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/format.dart';
import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_card.dart';
import '../../../core/widgets/app_choice_chip.dart';
import '../../../core/widgets/async_view.dart';
import '../../../core/widgets/state_block.dart';
import '../../../core/widgets/status_badge.dart';
import '../body_providers.dart';
import '../body_text.dart';
import 'body_chart.dart';

/// MB-15, MB-15e. Đường cân nặng hằng ngày có ở đợt 2.
class BodyTab extends ConsumerWidget {
  const BodyTab({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    void add() => context.push(Routes.memberBodyNew);
    return Scaffold(
      appBar: AppBar(
        title: const Text('Cơ thể'),
        actions: [
          IconButton(
            onPressed: add,
            icon: const Icon(Icons.add),
            tooltip: 'Nhập chỉ số',
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: () async {
          try {
            ref.invalidate(bodyProvider);
            await ref.read(bodyProvider.future);
          } on Object {
            // Màn đã hiện lỗi hoặc giữ dữ liệu cũ.
          }
        },
        child: ListView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
          children: [
            AsyncView(
              value: ref.watch(bodyProvider),
              errorTitle: 'Chưa tải được chỉ số cơ thể',
              onRetry: () => ref.invalidate(bodyProvider),
              builder: (overview) => overview.metrics.isEmpty
                  ? EmptyState(
                      title: 'Chưa có chỉ số nào',
                      description: 'Nhập cân nặng và chiều cao để bắt đầu theo dõi tiến bộ.',
                      icon: Icons.monitor_weight_outlined,
                      action: AppButton(label: 'Nhập chỉ số', onPressed: add),
                    )
                  : _Overview(overview),
            ),
          ],
        ),
      ),
    );
  }
}

class _Overview extends StatelessWidget {
  const _Overview(this.overview);

  final BodyOverview overview;

  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.stretch,
    spacing: 16,
    children: [
      _LatestNumbers(overview.metrics),
      if (overview.assessment case final assessment?)
        _AssessmentCard(assessment),
      _History(overview.metrics),
      _MetricList(overview.metrics),
    ],
  );
}

class _LatestNumbers extends StatelessWidget {
  const _LatestNumbers(this.metrics);

  final List<BodyMetric> metrics;

  @override
  Widget build(BuildContext context) {
    final latest = metrics.first;
    final fats = metrics
        .where((metric) => metric.bodyFatPercent != null)
        .toList();
    final fat = fats.firstOrNull;
    final weightCard = _NumberCard(
      label: 'Cân nặng',
      value: formatDecimal(latest.weightKg),
      unit: 'kg',
      change: metrics.length > 1
          ? '${formatChange(latest.weightKg - metrics[1].weightKg)} kg so với lần trước'
          : null,
      source: formatDay(latest.measuredAt),
    );
    final fatCard = _NumberCard(
      label: '% mỡ',
      value: fat == null ? '—' : formatDecimal(fat.bodyFatPercent!),
      unit: fat == null ? null : '%',
      estimated: fat != null && isEstimated(fat),
      change: fats.length > 1
          ? '${formatChange(fats[0].bodyFatPercent! - fats[1].bodyFatPercent!)} % so với lần trước'
          : null,
      // Đánh giá có thể đang dùng một lần đo InBody cũ hơn, nên phải nói rõ số này từ đâu.
      source: fat == null
          ? 'Chưa đo'
          : '${methodText(fat.bodyFatMethod!)} · ${formatDay(fat.measuredAt)}',
    );
    // Cỡ chữ lớn thì hai ô đặt cạnh nhau không đủ chỗ.
    return MediaQuery.textScalerOf(context).scale(10) > 13
        ? Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            spacing: 12,
            children: [weightCard, fatCard],
          )
        : IntrinsicHeight(
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              spacing: 12,
              children: [
                Expanded(child: weightCard),
                Expanded(child: fatCard),
              ],
            ),
          );
  }
}

class _NumberCard extends StatelessWidget {
  const _NumberCard({
    required this.label,
    required this.value,
    required this.source,
    this.unit,
    this.change,
    this.estimated = false,
  });

  final String label;
  final String value;
  final String source;
  final String? unit;
  final String? change;
  final bool estimated;

  @override
  Widget build(BuildContext context) {
    final muted = AppText.caption.copyWith(color: AppColors.textSecondary);
    return MergeSemantics(
      child: AppCard(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          spacing: 4,
          children: [
            Text(label, style: muted),
            Text.rich(
              TextSpan(
                text: value,
                style: AppText.metricM,
                children: [
                  // Phông của số không có ký tự %.
                  if (unit case final unit?)
                    TextSpan(text: ' $unit', style: AppText.bodyLStrong),
                ],
              ),
            ),
            if (estimated) const _EstimatedBadge(),
            // Màu trung tính: tăng hay giảm không phải là tốt hay xấu (NFR-04).
            if (change case final change?) Text(change, style: muted),
            Text(source, style: muted),
          ],
        ),
      ),
    );
  }
}

class _EstimatedBadge extends StatelessWidget {
  const _EstimatedBadge();

  @override
  Widget build(BuildContext context) =>
      const StatusBadge(status: BadgeStatus.neutral, label: estimatedLabel);
}

class _AssessmentCard extends StatelessWidget {
  const _AssessmentCard(this.assessment);

  final BodyAssessment assessment;

  @override
  Widget build(BuildContext context) {
    final muted = AppText.bodyM.copyWith(color: AppColors.textSecondary);
    return AppCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 12,
        children: [
          const Text('Đánh giá thể trạng', style: AppText.mobileH3),
          Text(
            'BMI ${formatDecimal(assessment.bmi)} · đánh giá ngày ${formatDay(assessment.assessedAt)}',
            style: muted,
          ),
          if (assessment.findings.isEmpty)
            const Text(
              'Chưa có chỉ số nào cần lưu ý khi chọn bài tập',
              style: AppText.bodyM,
            ),
          for (final finding in assessment.findings) _FindingRow(finding),
          if (assessment.suggestedGoals.isNotEmpty)
            Text(
              'Mục tiêu gợi ý: '
              '${assessment.suggestedGoals.map((goal) => goal.name).join(', ')}',
              style: AppText.bodyM,
            ),
          if (assessment.suggestMeasure)
            const Text(
              'Có số liệu đã cũ hoặc là số ước lượng. Bạn nên đo lại để đánh giá sát hơn.',
              style: AppText.bodyM,
            ),
          const Divider(height: 1, color: AppColors.borderDefault),
          Text(
            assessment.disclaimer,
            style: AppText.caption.copyWith(color: AppColors.textSecondary),
          ),
        ],
      ),
    );
  }
}

class _FindingRow extends StatelessWidget {
  const _FindingRow(this.finding);

  final BodyFinding finding;

  @override
  Widget build(BuildContext context) => MergeSemantics(
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      spacing: 2,
      children: [
        Text(findingTitle(finding), style: AppText.bodyMStrong),
        Wrap(
          spacing: 8,
          runSpacing: 4,
          crossAxisAlignment: WrapCrossAlignment.center,
          children: [
            Text(
              '${findingValue(finding)} · đo ngày ${formatDay(finding.measuredAt)}',
              style: AppText.bodyM,
            ),
            if (finding.basis == FindingBasis.estimated)
              const _EstimatedBadge(),
          ],
        ),
        Text(
          finding.effect,
          style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
        ),
      ],
    ),
  );
}

enum _Range {
  fourWeeks('4 tuần', 28),
  twelveWeeks('12 tuần', 84),
  all('Tất cả', null);

  const _Range(this.label, this.days);

  final String label;
  final int? days;
}

class _History extends StatefulWidget {
  const _History(this.metrics);

  final List<BodyMetric> metrics;

  @override
  State<_History> createState() => _HistoryState();
}

class _HistoryState extends State<_History> {
  _Range _range = _Range.twelveWeeks;

  @override
  Widget build(BuildContext context) {
    // Tính lùi từ lần đo mới nhất, không theo giờ điện thoại: hệ thống có thể đang chạy giờ giả lập.
    final latest = widget.metrics.first.measuredAt;
    final shown = widget.metrics.reversed
        .where(
          (metric) =>
              _range.days == null ||
              latest.difference(metric.measuredAt).inDays <= _range.days!,
        )
        .toList();
    final fats = [
      for (final metric in shown)
        if (metric.bodyFatPercent case final fat?)
          (
            at: metric.measuredAt,
            value: fat.toDouble(),
            estimated: isEstimated(metric),
          ),
    ];
    final from = shown.first.measuredAt;
    final muted = AppText.caption.copyWith(color: AppColors.textSecondary);
    return AppCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 16,
        children: [
          const Text('Thay đổi theo thời gian', style: AppText.mobileH3),
          Wrap(
            spacing: 8,
            children: [
              for (final range in _Range.values)
                AppChoiceChip(
                  label: range.label,
                  selected: range == _range,
                  onSelected: () => setState(() => _range = range),
                ),
            ],
          ),
          BodyChart(
            title: 'Cân nặng',
            unit: 'kg',
            color: AppColors.chartWeight,
            points: [
              for (final metric in shown)
                (
                  at: metric.measuredAt,
                  value: metric.weightKg.toDouble(),
                  estimated: false,
                ),
            ],
            from: from,
            to: latest,
          ),
          if (fats.isNotEmpty)
            BodyChart(
              title: '% mỡ',
              unit: '%',
              color: AppColors.chartFat,
              points: fats,
              from: from,
              to: latest,
            ),
          if (fats.any((point) => point.estimated))
            Text('Vòng rỗng là số ước lượng', style: muted),
          if (shown.length > 1)
            Text(
              'Từ ${formatDay(from)} đến ${formatDay(latest)}',
              style: muted,
            ),
        ],
      ),
    );
  }
}

class _MetricList extends StatelessWidget {
  const _MetricList(this.metrics);

  final List<BodyMetric> metrics;

  @override
  Widget build(BuildContext context) => AppCard(
    padding: EdgeInsets.zero,
    child: Material(
      type: MaterialType.transparency,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          const Padding(
            padding: EdgeInsets.fromLTRB(16, 16, 16, 4),
            child: Text('Các lần đo', style: AppText.mobileH3),
          ),
          for (final metric in metrics)
            ListTile(
              title: Text(
                'Lần đo ${formatDay(metric.measuredAt)}',
                style: AppText.bodyLStrong,
              ),
              subtitle: Text(
                [
                  '${formatDecimal(metric.weightKg)} kg',
                  if (metric.bodyFatPercent case final fat?)
                    '${formatDecimal(fat)} % mỡ'
                        '${isEstimated(metric) ? ' ($estimatedLabel)' : ''}',
                ].join(' · '),
                style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
              ),
              trailing: const Icon(
                Icons.chevron_right,
                color: AppColors.iconDefault,
              ),
              onTap: () => _showDetail(context, metric),
            ),
        ],
      ),
    ),
  );

  static void _showDetail(BuildContext context, BodyMetric metric) =>
      showModalBottomSheet<void>(
        context: context,
        useRootNavigator: true,
        isScrollControlled: true,
        showDragHandle: true,
        builder: (_) => SafeArea(
          child: SingleChildScrollView(
            padding: const EdgeInsets.fromLTRB(20, 0, 20, 24),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              spacing: 12,
              children: [
                Text(
                  'Lần đo ${formatDateTime(metric.measuredAt)}',
                  style: AppText.mobileH2,
                ),
                for (final (label, value) in metricRows(metric))
                  MergeSemantics(
                    child: Row(
                      spacing: 16,
                      children: [
                        Expanded(
                          child: Text(
                            label,
                            style: AppText.bodyM.copyWith(
                              color: AppColors.textSecondary,
                            ),
                          ),
                        ),
                        Flexible(
                          child: Text(
                            value,
                            style: AppText.bodyLStrong,
                            textAlign: TextAlign.end,
                          ),
                        ),
                      ],
                    ),
                  ),
              ],
            ),
          ),
        ),
      );
}
