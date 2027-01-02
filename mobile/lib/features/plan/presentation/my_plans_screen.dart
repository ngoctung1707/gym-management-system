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
import '../../../core/widgets/state_block.dart';
import '../../../core/widgets/status_badge.dart';
import '../plan_providers.dart';
import '../plan_text.dart';
import 'plan_widgets.dart';

/// MB-38. Dòng dinh dưỡng có ở đợt 2, checkpoint ở đợt 3.
class MyPlansScreen extends ConsumerWidget {
  const MyPlansScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final generationId = ref.watch(openGenerationProvider);
    return PlanPage(
      title: 'Kế hoạch của tôi',
      fallback: Routes.memberSchedule,
      child: PlanColumn(
        children: [
          if (generationId != null) _GenerationCard(generationId),
          AsyncView(
            value: ref.watch(planOverviewProvider),
            errorTitle: 'Chưa tải được kế hoạch',
            onRetry: () => ref.invalidate(planOverviewProvider),
            builder: (overview) =>
                _content(overview, generating: generationId != null),
          ),
        ],
      ),
    );
  }

  Widget _content(PlanOverview overview, {required bool generating}) {
    final PlanOverview(
      :active,
      :pending,
      :drafts,
      :returned,
      :past,
      :disclaimer,
    ) = overview;
    // Chỉ `null` khi không có kế hoạch nào.
    if (disclaimer == null) {
      return generating
          ? const SizedBox.shrink()
          : const EmptyState(
              title: 'Chưa có kế hoạch tập',
              description: 'Khai mục tiêu và ngày rảnh, hệ thống sẽ gợi ý kế hoạch phù hợp với bạn.',
              action: CreatePlanButton(label: 'Tạo kế hoạch'),
            );
    }
    return PlanColumn(
      children: [
        if (returned != null) _ReturnedCard(returned, showCreate: !generating),
        if (active != null) _PlanCard(active),
        if (pending != null) _PlanCard(pending),
        for (final draft in drafts) _PlanCard(draft),
        PlanCallout(disclaimer),
        const _ProfileRow(),
        if (pending != null)
          const PlanNote(
            'Bạn tạo được kế hoạch mới sau khi huấn luyện viên xử lý kế hoạch đang chờ.',
          )
        // Thẻ kế hoạch bị trả lại đã có nút tạo lại.
        else if (!generating && returned == null) ...[
          const CreatePlanButton(
            label: 'Yêu cầu kế hoạch mới',
            style: AppButtonStyle.secondary,
          ),
          if (active != null)
            const PlanNote(
              'Kế hoạch đang tập chỉ được thay khi bạn áp dụng kế hoạch mới.',
            ),
        ],
        if (past.isNotEmpty) ...[
          const PlanHeading('Kế hoạch cũ'),
          for (final plan in past) _PlanCard(plan),
        ],
      ],
    );
  }
}

class _ReturnedCard extends StatelessWidget {
  const _ReturnedCard(this.plan, {required this.showCreate});

  final WorkoutPlanSummary plan;
  final bool showCreate;

  @override
  Widget build(BuildContext context) => AppCard(
    child: PlanColumn(
      spacing: 12,
      children: [
        Semantics(
          header: true,
          child: const Text(
            'Huấn luyện viên đã trả lại kế hoạch',
            style: AppText.mobileH3,
          ),
        ),
        PlanNote('${planTitle(plan)}\nMục tiêu: ${plan.goal.name}'),
        PlanCallout(returnedText(plan), warning: true),
        if (showCreate) const CreatePlanButton(label: 'Tạo lại kế hoạch'),
        AppButton(
          label: 'Xem kế hoạch bị trả lại',
          style: AppButtonStyle.ghost,
          onPressed: () => context.push(Routes.memberPlanPreview(plan.id)),
        ),
      ],
    ),
  );
}

class _PlanCard extends StatelessWidget {
  const _PlanCard(this.plan);

  final WorkoutPlanSummary plan;

  @override
  Widget build(BuildContext context) {
    final (status, label) = planStatusBadge(plan.status);
    final week = plan.currentWeek;
    return AppCard(
      child: PlanColumn(
        spacing: 12,
        children: [
          Align(
            alignment: Alignment.centerLeft,
            child: StatusBadge(status: status, label: label),
          ),
          Semantics(
            header: true,
            child: Text(planTitle(plan), style: AppText.mobileH3),
          ),
          PlanNote(
            [
              'Mục tiêu: ${plan.goal.name}',
              ..._facts(),
              if (plan.reviewerName case final reviewer?
                  when plan.status == PlanStatus.active)
                'Huấn luyện viên $reviewer đã duyệt',
            ].join('\n'),
          ),
          if (week != null)
            ExcludeSemantics(
              child: LinearProgressIndicator(
                value: week / plan.totalWeeks,
                minHeight: 8,
                borderRadius: const BorderRadius.all(AppRadius.full),
                backgroundColor: AppColors.bgSurfaceMuted,
              ),
            ),
          AppButton(
            label: plan.status == PlanStatus.draft
                ? 'Xem và áp dụng'
                : 'Xem chi tiết',
            style: AppButtonStyle.secondary,
            onPressed: () => context.push(Routes.memberPlanPreview(plan.id)),
          ),
        ],
      ),
    );
  }

  List<String> _facts() {
    final next = plan.nextSessionDate;
    return switch (plan) {
      WorkoutPlanSummary(status: PlanStatus.draft) => [
        'Tạo lúc ${formatDateTime(plan.createdAt)}, chưa áp dụng',
      ],
      WorkoutPlanSummary(status: PlanStatus.pendingReview) => [
        'Duyệt xong bạn mới bắt đầu tập theo kế hoạch này',
      ],
      WorkoutPlanSummary(status: PlanStatus.active, :final currentWeek) => [
        if (currentWeek != null)
          'Tuần $currentWeek/${plan.totalWeeks}'
        // Không còn buổi nào phía trước thì là đã hết chu kỳ, không phải chưa bắt đầu.
        else if (plan.startDate case final start? when next != null)
          'Bắt đầu ${formatWeekday(start)}',
        if (next != null) 'Buổi sắp tới: ${formatWeekday(next)}',
        if (plan.endDate case final end?) 'Đến hết ${formatDate(end)}',
      ],
      WorkoutPlanSummary(:final startDate?, :final endDate?) => [
        'Từ ${formatDate(startDate)} đến ${formatDate(endDate)}',
      ],
      _ => const [],
    };
  }
}

class _ProfileRow extends StatelessWidget {
  const _ProfileRow();

  @override
  Widget build(BuildContext context) => AppCard(
    padding: EdgeInsets.zero,
    child: Material(
      type: MaterialType.transparency,
      child: ListTile(
        leading: const Icon(Icons.assignment_outlined),
        title: const Text('Hồ sơ tập luyện', style: AppText.bodyL),
        trailing: const Icon(Icons.chevron_right),
        onTap: () => context.push(Routes.memberTrainingProfile),
      ),
    ),
  );
}

/// Yêu cầu đang chạy mà hội viên đã rời màn chờ. Tạo xong thì bản nháp tự hiện trong danh sách.
class _GenerationCard extends ConsumerWidget {
  const _GenerationCard(this.generationId);

  final int generationId;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final provider = planGenerationProvider(generationId);
    ref.listen(provider, (_, next) {
      final gone = switch (next.error) {
        ApiException(status: final status?) => status < 500,
        _ => false,
      };
      if (gone || next.value?.status == GenerationStatus.succeeded) {
        ref.read(planActionsProvider).finish(generationId);
      }
    });
    final failed = ref.watch(provider).value?.status == GenerationStatus.failed;
    return AppCard(
      padding: EdgeInsets.zero,
      child: Material(
        type: MaterialType.transparency,
        child: ListTile(
          leading: Icon(
            failed ? Icons.warning_amber_rounded : Icons.hourglass_top,
          ),
          title: Text(
            failed ? 'Chưa tạo được kế hoạch' : 'Đang tạo kế hoạch…',
            style: AppText.bodyLStrong,
          ),
          subtitle: PlanNote(
            failed ? 'Bấm để xem lý do' : 'Xong thì bản nháp hiện ở đây',
          ),
          trailing: const Icon(Icons.chevron_right),
          onTap: () => context.go(Routes.memberPlanGenerating(generationId)),
        ),
      ),
    );
  }
}
