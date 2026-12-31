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
import '../../../core/widgets/skeleton.dart';
import '../../../core/widgets/state_block.dart';
import '../../../core/widgets/status_badge.dart';
import '../plan_providers.dart';
import 'plan_widgets.dart';

/// MB-07v2. Chỉ có một phương án thì gửi yêu cầu luôn, màn này chỉ hiện ra khi gửi lỗi.
class SplitScreen extends ConsumerStatefulWidget {
  const SplitScreen({super.key});

  @override
  ConsumerState<SplitScreen> createState() => _SplitScreenState();
}

class _SplitScreenState extends ConsumerState<SplitScreen> {
  int? _splitId;
  bool _sending = false;
  bool _requested = false;
  Object? _error;

  @override
  void initState() {
    super.initState();
    ref.listenManual(splitOptionsProvider, fireImmediately: true, (_, next) {
      if (next.value
          case SplitOptions(requiresTrainer: false, options: [final only])
          when !next.isLoading && !_requested) {
        unawaited(Future.microtask(() => _create(only.splitId)));
      }
    });
  }

  Future<void> _create(int splitId) async {
    if (_sending || !mounted) {
      return;
    }
    // Chỉ tự gửi khi chưa gửi lần nào: gửi lỗi thì để hội viên bấm lại, kể cả khi phương án tải lại chỉ còn một.
    _requested = true;
    setState(() {
      _sending = true;
      _error = null;
    });
    final int generationId;
    try {
      generationId = await ref.read(planActionsProvider).request(splitId);
    } on Object catch (error) {
      if (!mounted) {
        return;
      }
      setState(() {
        _sending = false;
        _error = error;
      });
      // Hồ sơ đã đổi ở nơi khác: tải lại phương án theo hồ sơ mới.
      if (error case ApiException(
        code: 'SPLIT_NOT_ELIGIBLE' ||
            'GOAL_REQUIRES_TRAINER' ||
            'TRAINING_PROFILE_REQUIRED',
      )) {
        ref.invalidate(splitOptionsProvider);
      }
      return;
    }
    if (mounted) {
      context.go(Routes.memberPlanGenerating(generationId));
    }
  }

  @override
  Widget build(BuildContext context) {
    final value = ref.watch(splitOptionsProvider);
    return PlanPage(
      title: 'Chọn kiểu lịch tập',
      child: switch (value) {
        AsyncValue(
          error: ApiException(code: 'TRAINING_PROFILE_REQUIRED') && final error,
        ) =>
          PlanErrorBox(error),
        _ => AsyncView(
          value: value,
          errorTitle: 'Chưa tải được kiểu lịch',
          onRetry: () => ref.invalidate(splitOptionsProvider),
          builder: _content,
        ),
      },
    );
  }

  Widget _content(SplitOptions data) {
    if (data.requiresTrainer) {
      return EmptyState(
        icon: Icons.sports_outlined,
        title: 'Huấn luyện viên sẽ soạn kế hoạch cho bạn',
        description: 'Mục tiêu này cần huấn luyện viên theo sát, nên hệ thống không tự tạo kế hoạch.',
        action: AppButton(
          label: 'Về kế hoạch của tôi',
          onPressed: () => context.go(Routes.memberPlan),
        ),
      );
    }
    final options = data.options;
    if (options.isEmpty) {
      return EmptyState(
        title: 'Chưa có kiểu lịch phù hợp',
        description:
            'Hãy xem lại mục tiêu, trình độ và ngày rảnh trong hồ sơ tập.',
        action: AppButton(
          label: 'Sửa hồ sơ tập',
          onPressed: () => context.go(Routes.memberTrainingProfile),
        ),
      );
    }
    if (options.length == 1 && _error == null) {
      return const SkeletonBlock(label: 'Đang gửi yêu cầu');
    }
    final chosen =
        options.where((option) => option.splitId == _splitId).firstOrNull ??
        options.where((option) => option.recommended).firstOrNull ??
        options.first;
    return PlanColumn(
      children: [
        if (options.length > 1)
          Text(
            'Có ${options.length} kiểu lịch phù hợp với hồ sơ của bạn. Chọn kiểu bạn thấy dễ theo.',
            style: AppText.bodyL,
          ),
        RadioGroup<int>(
          groupValue: chosen.splitId,
          onChanged: (id) => setState(() => _splitId = id),
          child: PlanColumn(
            spacing: 12,
            children: [for (final option in options) _SplitCard(option)],
          ),
        ),
        if (options.length > 1)
          const PlanCallout(
            'Chưa chắc nên chọn kiểu nào? Kiểu được đề xuất hợp với hồ sơ của bạn nhất. '
            'Sau này bạn vẫn đổi được bằng cách tạo kế hoạch mới.',
          ),
        if (_error case final error?) PlanErrorBox(error),
        AppButton(
          label: 'Tạo kế hoạch',
          loading: _sending,
          onPressed: () => _create(chosen.splitId),
        ),
      ],
    );
  }
}

class _SplitCard extends StatelessWidget {
  const _SplitCard(this.option);

  final SplitOption option;

  @override
  Widget build(BuildContext context) => AppCard(
    padding: EdgeInsets.zero,
    child: Material(
      type: MaterialType.transparency,
      child: RadioListTile<int>(
        value: option.splitId,
        title: Wrap(
          spacing: 8,
          runSpacing: 4,
          crossAxisAlignment: WrapCrossAlignment.center,
          children: [
            Text(option.name, style: AppText.bodyLStrong),
            if (option.recommended)
              const StatusBadge(status: BadgeStatus.active, label: 'Đề xuất'),
          ],
        ),
        subtitle: PlanNote(
          [
            ?option.description,
            for (final session in option.sessions)
              '${weekdayName(session.dayOfWeek)}: ${session.name}',
            if (option.extraRestDays.isNotEmpty)
              'Rảnh nhưng để nghỉ: ${option.extraRestDays.map(weekdayName).join(', ')}',
          ].join('\n'),
        ),
      ),
    ),
  );
}
