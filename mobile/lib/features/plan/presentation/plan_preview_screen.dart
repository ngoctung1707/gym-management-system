import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/format.dart';
import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_card.dart';
import '../../../core/widgets/async_view.dart';
import '../../../core/widgets/status_badge.dart';
import '../plan_providers.dart';
import '../plan_text.dart';
import 'plan_widgets.dart';

/// MB-09, MB-09b với bản nháp; MB-09p khi chờ PT duyệt; còn lại chỉ để xem.
class PlanPreviewScreen extends ConsumerStatefulWidget {
  const PlanPreviewScreen({super.key, required this.planId});

  final int planId;

  @override
  ConsumerState<PlanPreviewScreen> createState() => _PlanPreviewScreenState();
}

class _PlanPreviewScreenState extends ConsumerState<PlanPreviewScreen> {
  bool _accepted = false;
  bool _applying = false;
  Object? _error;
  WorkoutPlanSummary? _applied;

  Future<void> _apply() async {
    if (_applying) {
      return;
    }
    setState(() {
      _applying = true;
      _error = null;
    });
    WorkoutPlanSummary? applied;
    Object? failure;
    try {
      applied = await ref.read(planActionsProvider).apply(widget.planId);
    } on Object catch (error) {
      failure = error;
    }
    if (mounted) {
      setState(() {
        _applying = false;
        _applied = applied;
        _error = failure;
      });
    }
  }

  void _recreate() => unawaited(context.push(Routes.memberPlanSplit));

  @override
  Widget build(BuildContext context) {
    final provider = planProvider(widget.planId);
    return PlanPage(
      title: 'Kế hoạch tập',
      scrollKey: ValueKey(_applied != null),
      child: AsyncView(
        value: ref.watch(provider),
        errorTitle: 'Chưa tải được kế hoạch',
        onRetry: () => ref.invalidate(provider),
        builder: (plan) => switch (_applied) {
          final applied? => _AppliedView(
            summary: applied,
            disclaimer: plan.disclaimer,
          ),
          _ => _detail(plan),
        },
      ),
    );
  }

  Widget _detail(WorkoutPlanDetail plan) {
    final status = plan.summary.status;
    return PlanColumn(
      children: [
        _SummaryCard(plan.summary),
        if (status == PlanStatus.pendingReview)
          const PlanCallout(
            'Kế hoạch đang chờ huấn luyện viên duyệt. Duyệt xong bạn mới bắt đầu tập theo kế hoạch này.',
          ),
        if (plan.summary.rejectReason != null)
          PlanCallout(
            'Kế hoạch này đã bị trả lại nên không áp dụng được.\n${returnedText(plan.summary)}',
            warning: true,
          ),
        if (plan.basedOnMeasuredAt case final measuredAt?)
          PlanCallout(
            'Dựa trên chỉ số đo ngày ${formatDay(measuredAt)}.'
            '${plan.measurementStale ? ' Lần đo này đã cũ, bạn nên đo lại để kế hoạch sát hơn.' : ''}',
            warning: plan.measurementStale,
          ),
        const PlanHeading('Các buổi trong tuần'),
        const PlanNote('Tuần nào cũng lặp lại các buổi này.'),
        for (final session in plan.sessions) _SessionCard(session),
        PlanCallout(plan.disclaimer),
        if (status == PlanStatus.draft) ..._draftActions(),
      ],
    );
  }

  List<Widget> _draftActions() {
    final outdated = switch (_error) {
      ApiException(code: 'PLAN_OUTDATED') => true,
      _ => false,
    };
    return [
      if (!outdated)
        Material(
          type: MaterialType.transparency,
          child: CheckboxListTile(
            value: _accepted,
            onChanged: (value) => setState(() => _accepted = value ?? false),
            controlAffinity: ListTileControlAffinity.leading,
            contentPadding: EdgeInsets.zero,
            title: const Text(
              'Tôi đã đọc và hiểu lưu ý này',
              style: AppText.bodyL,
            ),
          ),
        ),
      if (_error case final error?) PlanErrorBox(error),
      if (!outdated)
        AppButton(
          label: 'Áp dụng kế hoạch',
          loading: _applying,
          onPressed: _accepted ? _apply : null,
        ),
      AppButton(
        label: 'Tạo lại kế hoạch',
        style: outdated ? AppButtonStyle.primary : AppButtonStyle.ghost,
        onPressed: _applying ? null : _recreate,
      ),
    ];
  }
}

class _SummaryCard extends StatelessWidget {
  const _SummaryCard(this.plan);

  final WorkoutPlanSummary plan;

  @override
  Widget build(BuildContext context) {
    final (status, label) = planStatusBadge(plan.status);
    return AppCard(
      child: PlanColumn(
        spacing: 8,
        children: [
          Align(
            alignment: Alignment.centerLeft,
            child: StatusBadge(status: status, label: label),
          ),
          Semantics(
            header: true,
            child: Text(planTitle(plan), style: AppText.mobileH2),
          ),
          PlanNote(
            [
              'Mục tiêu: ${plan.goal.name}',
              '${plan.totalWeeks} tuần, mỗi buổi tối đa ${plan.maxSessionMinutes} phút',
              switch ((plan.startDate, plan.endDate)) {
                (final start?, final end?) =>
                  'Từ ${formatDate(start)} đến ${formatDate(end)}',
                _ when plan.status == PlanStatus.pendingReview =>
                  'Bắt đầu từ ngày kế tiếp sau khi được duyệt',
                _ when plan.status == PlanStatus.archived =>
                  'Chưa từng áp dụng',
                _ => 'Bắt đầu từ ngày kế tiếp sau khi áp dụng',
              },
              if (plan.status == PlanStatus.active)
                if (plan.nextSessionDate case final next?)
                  'Buổi sắp tới: ${formatWeekday(next)}',
            ].join('\n'),
          ),
        ],
      ),
    );
  }
}

class _SessionCard extends StatelessWidget {
  const _SessionCard(this.session);

  final PlanSessionDetail session;

  @override
  Widget build(BuildContext context) => AppCard(
    padding: EdgeInsets.zero,
    child: Material(
      type: MaterialType.transparency,
      child: ExpansionTile(
        shape: const Border(),
        collapsedShape: const Border(),
        // Màu mặc định khi mở là brand/primary, không đủ tương phản trên nền thẻ.
        iconColor: AppColors.iconDefault,
        title: Text(
          '${weekdayName(session.dayOfWeek)}: ${session.name}',
          style: AppText.bodyLStrong,
        ),
        subtitle: PlanNote(
          '${session.exercises.length} bài · khoảng ${session.estimatedMinutes} phút',
        ),
        children: [
          for (final item in session.exercises) ...[
            const Divider(height: 1),
            ListTile(
              title: Text(item.exercise.name, style: AppText.bodyLStrong),
              subtitle: PlanNote(
                '${item.exercise.nameVi}\n${targetText(item)}',
              ),
              trailing: const Icon(Icons.chevron_right),
              onTap: () =>
                  context.push(Routes.memberExercise(item.exercise.id)),
            ),
          ],
        ],
      ),
    ),
  );
}

class _AppliedView extends StatelessWidget {
  const _AppliedView({required this.summary, required this.disclaimer});

  final WorkoutPlanSummary summary;
  final String disclaimer;

  @override
  Widget build(BuildContext context) => PlanColumn(
    children: [
      if (summary.status == PlanStatus.pendingReview)
        const PlanResult(
          title: 'Đã gửi huấn luyện viên duyệt',
          text: 'Duyệt xong bạn mới bắt đầu tập theo kế hoạch này. Bạn xem trạng thái ở Kế hoạch của tôi.',
        )
      else
        PlanResult(
          title: 'Đã áp dụng kế hoạch',
          text: switch (summary.nextSessionDate ?? summary.startDate) {
            final next? =>
              '${summary.nextSessionDate == null ? 'Bắt đầu' : 'Buổi đầu tiên'}: ${formatWeekday(next)}. '
                  'Tuần đầu có thể ít buổi hơn nếu kế hoạch bắt đầu giữa tuần.',
            _ => 'Bạn xem các buổi tập ở Kế hoạch của tôi.',
          },
        ),
      PlanCallout(disclaimer),
      AppButton(
        label: 'Xem kế hoạch của tôi',
        onPressed: () => context.go(Routes.memberPlan),
      ),
    ],
  );
}
