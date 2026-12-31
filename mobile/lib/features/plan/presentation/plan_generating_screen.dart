import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_card.dart';
import '../../../core/widgets/state_block.dart';
import '../plan_providers.dart';
import 'plan_widgets.dart';

/// MB-08 khi còn chờ, MB-08x khi không tạo được. Tạo xong thì chuyển thẳng sang bản xem trước.
class PlanGeneratingScreen extends ConsumerStatefulWidget {
  const PlanGeneratingScreen({super.key, required this.generationId});

  final int generationId;

  @override
  ConsumerState<PlanGeneratingScreen> createState() =>
      _PlanGeneratingScreenState();
}

class _PlanGeneratingScreenState extends ConsumerState<PlanGeneratingScreen> {
  // Mở lại ứng dụng thì hỏi ngay, không đợi hết 2 giây.
  late final AppLifecycleListener _lifecycle;
  bool _finished = false;

  @override
  void initState() {
    super.initState();
    _lifecycle = AppLifecycleListener(onResume: _reload);
    ref.listenManual(
      planGenerationProvider(widget.generationId),
      fireImmediately: true,
      (_, next) => _onGeneration(next.value),
    );
  }

  @override
  void dispose() {
    _lifecycle.dispose();
    super.dispose();
  }

  void _reload() => ref.invalidate(planGenerationProvider(widget.generationId));

  void _onGeneration(PlanGeneration? generation) {
    if (_finished ||
        generation == null ||
        !const {
          GenerationStatus.succeeded,
          GenerationStatus.failed,
        }.contains(generation.status)) {
      return;
    }
    _finished = true;
    // Lần báo đầu có thể tới ngay trong lúc dựng màn, chưa chuyển trang được.
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) {
        return;
      }
      ref.read(planActionsProvider).finish(generation.id);
      if (generation.status == GenerationStatus.succeeded) {
        context.go(switch (generation.workoutPlanId) {
          final planId? => Routes.memberPlanPreview(planId),
          _ => Routes.memberPlan,
        });
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    final value = ref.watch(planGenerationProvider(widget.generationId));
    return PlanPage(
      title: 'Tạo kế hoạch',
      child: switch (value) {
        // Mất mạng hay máy chủ lỗi tạm thời không có nghĩa là tạo hỏng.
        AsyncValue(error: ApiException(status: final status?) && final error)
            when status < 500 =>
          ErrorState(
            error: error,
            title: 'Chưa mở được yêu cầu này',
            retrying: value.isLoading,
            onRetry: _reload,
          ),
        AsyncValue(
          value: PlanGeneration(status: GenerationStatus.failed) &&
              final failed,
        ) =>
          _Failed(failed),
        _ => _Waiting(offline: value.hasError),
      },
    );
  }
}

class _Waiting extends StatelessWidget {
  const _Waiting({required this.offline});

  final bool offline;

  @override
  Widget build(BuildContext context) => PlanColumn(
    children: [
      const SizedBox(height: 24),
      const Center(
        child: SizedBox.square(
          dimension: 48,
          child: CircularProgressIndicator(semanticsLabel: 'Đang tạo'),
        ),
      ),
      const PlanResult(
        title: 'Đang tạo kế hoạch cho bạn…',
        text: 'Thường mất dưới một phút. Bạn có thể rời màn này, kế hoạch vẫn được tạo tiếp và nằm ở Kế hoạch của tôi.',
      ),
      const AppCard(
        child: PlanColumn(
          spacing: 12,
          children: [
            _Work(Icons.assignment_outlined, 'Đọc hồ sơ tập và ngày rảnh'),
            _Work(Icons.fitness_center, 'Chọn bài theo mục tiêu và trình độ'),
            _Work(Icons.timer_outlined, 'Kiểm tra thời lượng từng buổi'),
          ],
        ),
      ),
      if (offline)
        Semantics(
          liveRegion: true,
          child: const PlanCallout(
            'Chưa hỏi được máy chủ, ứng dụng đang tự thử lại. Yêu cầu của bạn không bị mất.',
            warning: true,
          ),
        ),
      AppButton(
        label: 'Về Trang chủ',
        style: AppButtonStyle.secondary,
        onPressed: () => context.go(Routes.memberHome),
      ),
    ],
  );
}

class _Work extends StatelessWidget {
  const _Work(this.icon, this.text);

  final IconData icon;
  final String text;

  @override
  Widget build(BuildContext context) => Row(
    spacing: 12,
    children: [
      Icon(icon, size: 20),
      Expanded(child: Text(text, style: AppText.bodyM)),
    ],
  );
}

class _Failed extends StatelessWidget {
  const _Failed(this.generation);

  final PlanGeneration generation;

  @override
  Widget build(BuildContext context) {
    final (title, fix, step) = switch (generation.errorCode) {
      'CANNOT_FIT_DURATION' => (
        'Chưa tạo được kế hoạch vừa thời lượng bạn chọn',
        'Tăng thời lượng mỗi buổi',
        2,
      ),
      'NOT_ENOUGH_EXERCISES' => (
        'Chưa đủ bài phù hợp với hồ sơ của bạn',
        'Sửa hồ sơ tập',
        1,
      ),
      _ => ('Chưa tạo được kế hoạch', null, null),
    };
    void again() => context.go(Routes.memberPlanSplit);
    return Semantics(
      liveRegion: true,
      child: EmptyState(
        icon: Icons.warning_amber_rounded,
        title: title,
        description: generation.suggestion ?? 'Hãy thử tạo lại sau ít phút.',
        action: PlanColumn(
          spacing: 12,
          children: [
            if (fix != null && step != null)
              AppButton(
                label: fix,
                onPressed: () =>
                    context.go(Routes.memberTrainingProfileAt(step)),
              )
            else ...[
              AppButton(label: 'Tạo lại', onPressed: again),
              AppButton(
                label: 'Xem lại hồ sơ tập',
                style: AppButtonStyle.ghost,
                onPressed: () => context.go(Routes.memberTrainingProfile),
              ),
            ],
          ],
        ),
      ),
    );
  }
}
