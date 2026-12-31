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
import '../../../core/widgets/app_choice_chip.dart';
import '../../../core/widgets/app_toast.dart';
import '../../../core/widgets/async_view.dart';
import '../../../core/widgets/labeled_field.dart';
import '../../../core/widgets/state_block.dart';
import '../../../core/widgets/status_badge.dart';
import '../../exercise/exercise_text.dart';
import '../plan_providers.dart';
import '../plan_text.dart';
import 'plan_widgets.dart';

const _stepCount = 4;

/// Trong khoảng 30–180 phút của `TrainingProfileRequest`.
const _durations = [30, 45, 60, 75, 90, 120, 150, 180];

/// MB-06. Bốn bước cùng một màn, chỉ gửi API ở bước cuối nên qua lại giữa các bước không mất gì.
class TrainingProfileScreen extends ConsumerStatefulWidget {
  const TrainingProfileScreen({super.key, this.initialStep});

  /// Bước mở đầu tiên khi đã có hồ sơ. `null` là bước 1.
  final int? initialStep;

  @override
  ConsumerState<TrainingProfileScreen> createState() =>
      _TrainingProfileScreenState();
}

class _TrainingProfileScreenState extends ConsumerState<TrainingProfileScreen> {
  int _step = 1;
  bool _filled = false;
  bool _askedForMetric = false;

  int? _goalId;
  Level? _level;
  final _days = <int>{};
  int? _minutes;
  final _regions = <BodyRegion>{};
  final _muscleIds = <int>{};
  String? _note;

  Map<String, String> _errors = const {};
  bool _saving = false;
  Object? _saveError;

  /// Có giá trị khi vừa lưu xong mà đang có kế hoạch khác: màn đổi sang báo ảnh hưởng.
  TrainingProfile? _saved;

  @override
  void initState() {
    super.initState();
    ref.listenManual(trainingFormProvider, (_, next) {
      if (next.value case TrainingForm(hasBodyMetric: false)
          when !_askedForMetric) {
        _askedForMetric = true;
        unawaited(_enterMetric());
      }
    });
  }

  Future<void> _enterMetric() async {
    showToast(
      ScaffoldMessenger.of(context),
      ToastKind.info,
      'Hãy nhập cân nặng và chiều cao trước khi khai hồ sơ tập.',
    );
    await context.push(Routes.memberBodyNew);
    // Mục tiêu gợi ý tính theo chỉ số nên tải lại cả màn.
    if (mounted) {
      ref.invalidate(trainingFormProvider);
    }
  }

  void _fillFrom(TrainingForm form) {
    if (_filled) {
      return;
    }
    _filled = true;
    final profile = form.profile;
    if (profile == null) {
      return;
    }
    _step = (widget.initialStep ?? 1).clamp(1, _stepCount);
    _goalId = profile.goal.id;
    _level = profile.level;
    _days.addAll(profile.availableDays);
    _minutes = profile.maxSessionMinutes;
    _regions.addAll(profile.injuredRegions);
    _muscleIds.addAll(profile.focusMuscleGroups.map((muscle) => muscle.id));
    // Màn này không có ô ghi chú, gửi lại nguyên câu đang có để không làm mất.
    _note = profile.note;
  }

  Map<String, String> _check(TrainingForm form) => switch (_step) {
    1 => {
      if (!form.goals.any((goal) => goal.id == _goalId))
        'goal': 'Hãy chọn một mục tiêu',
      if (_level == null) 'level': 'Hãy chọn trình độ',
    },
    2 => {
      if (_days.isEmpty) 'days': 'Hãy chọn ít nhất một ngày',
      if (_minutes == null) 'minutes': 'Hãy chọn thời lượng',
    },
    _ => const {},
  };

  void _next(TrainingForm form) {
    final errors = _check(form);
    setState(() {
      _errors = errors;
      if (errors.isEmpty && _step < _stepCount) {
        _step++;
      }
    });
  }

  void _previous() => setState(() {
    _errors = const {};
    _saveError = null;
    _step--;
  });

  Future<void> _save(TrainingForm form) async {
    if (_saving) {
      return;
    }
    setState(() {
      _saving = true;
      _saveError = null;
    });
    TrainingProfile? saved;
    Object? failure;
    try {
      saved = await ref
          .read(planActionsProvider)
          .saveProfile(
            TrainingProfileRequest(
              goalId: _goalId!,
              level: _level!,
              availableDays: _days.toList()..sort(),
              maxSessionMinutes: _minutes!,
              injuredRegions: _regions.toList(),
              focusMuscleGroupIds: _muscleIds.toList(),
              note: _note,
            ),
          );
    } on Object catch (error) {
      failure = error;
    }
    if (!mounted) {
      return;
    }
    final running = form.has(PlanStatus.active);
    final waiting = form.has(PlanStatus.pendingReview);
    setState(() {
      _saving = false;
      _saveError = failure;
      if (saved != null && (running || waiting)) {
        _saved = saved;
      }
      // Vừa thôi có PT trong lúc khai: tải lại danh sách để mục tiêu này biến mất.
      if (failure case ApiException(code: 'GOAL_REQUIRES_TRAINER')) {
        _saveError = null;
        _errors = {'goal': describeError(failure)};
        _step = 1;
        ref.invalidate(trainingFormProvider);
      }
    });
    if (saved != null && _saved == null) {
      unawaited(context.push(Routes.memberPlanSplit));
    }
  }

  @override
  Widget build(BuildContext context) {
    final value = ref.watch(trainingFormProvider);
    if (value.value case final form? when form.hasBodyMetric) {
      _fillFrom(form);
    }
    return PlanPage(
      title: 'Hồ sơ tập luyện',
      scrollKey: ValueKey((_step, _saved != null)),
      onBack: _step > 1 && _saved == null && !_saving ? _previous : null,
      child: AsyncView(
        value: value,
        errorTitle: 'Chưa tải được hồ sơ tập',
        onRetry: () => ref.invalidate(trainingFormProvider),
        builder: (form) => switch (_saved) {
          final saved? => _SavedView(form: form, saved: saved),
          _ when !form.hasBodyMetric => EmptyState(
            icon: Icons.monitor_weight_outlined,
            title: 'Cần có chỉ số cơ thể trước',
            description: 'Hệ thống dựa vào cân nặng và chiều cao để chọn mức vận động phù hợp với bạn.',
            action: AppButton(label: 'Nhập chỉ số', onPressed: _enterMetric),
          ),
          _ => _steps(form),
        },
      ),
    );
  }

  Widget _steps(TrainingForm form) => PlanColumn(
    children: [
      Text('Bước $_step/$_stepCount', style: AppText.bodyMStrong),
      ExcludeSemantics(
        child: LinearProgressIndicator(
          value: _step / _stepCount,
          minHeight: 8,
          borderRadius: const BorderRadius.all(AppRadius.full),
          backgroundColor: AppColors.bgSurfaceMuted,
        ),
      ),
      ...switch (_step) {
        1 => _goalStep(form),
        2 => _timeStep(),
        3 => _injuryStep(),
        _ => _muscleStep(form),
      },
      if (_saveError case final error?) PlanErrorBox(error),
      if (_step < _stepCount)
        AppButton(label: 'Tiếp tục', onPressed: () => _next(form))
      else
        AppButton(
          label:
              form.has(PlanStatus.active) || form.has(PlanStatus.pendingReview)
              ? 'Lưu hồ sơ'
              : 'Lưu và tạo kế hoạch',
          loading: _saving,
          onPressed: () => _save(form),
        ),
    ],
  );

  List<Widget> _goalStep(TrainingForm form) => [
    const PlanHeading('Mục tiêu chính của bạn là gì?'),
    LabeledField(
      error: _errors['goal'],
      child: _RadioCard<int>(
        value: _goalId,
        onChanged: (id) => setState(() => _goalId = id),
        options: [
          for (final goal in form.goals)
            (
              value: goal.id,
              title: goal.name,
              description: goal.description,
              badge: goal.suggested ? 'Gợi ý cho bạn' : null,
              reason: goal.suggested ? goal.suggestReason : null,
            ),
        ],
      ),
    ),
    const PlanHeading('Trình độ của bạn?'),
    LabeledField(
      error: _errors['level'],
      child: _RadioCard<Level>(
        value: _level,
        onChanged: (level) => setState(() => _level = level),
        options: [
          for (final level in Level.values)
            (
              value: level,
              title: levelText(level),
              description: _levelHint(level),
              badge: null,
              reason: null,
            ),
        ],
      ),
    ),
  ];

  List<Widget> _timeStep() => [
    const PlanHeading('Những ngày nào bạn rảnh để tập?'),
    const PlanNote(
      'Chọn mọi ngày bạn có thể đến phòng. Hệ thống tự xếp số buổi vừa sức vào các ngày này, ngày còn lại để nghỉ.',
    ),
    LabeledField(
      error: _errors['days'],
      child: _Chips([
        for (var day = 1; day <= 7; day++)
          (weekdayName(day), _days.contains(day), () => _toggle(_days, day)),
      ]),
    ),
    const PlanHeading('Mỗi buổi tối đa bao lâu?'),
    LabeledField(
      error: _errors['minutes'],
      child: _Chips([
        for (final minutes in {
          ..._durations,
          // Thời lượng khai bằng cách khác, ví dụ dữ liệu có sẵn.
          ?_minutes,
        }.toList()..sort())
          (
            '$minutes phút',
            _minutes == minutes,
            () => setState(() => _minutes = minutes),
          ),
      ]),
    ),
  ];

  List<Widget> _injuryStep() => [
    const PlanHeading('Bạn có đang đau hay chấn thương ở đâu không?'),
    const PlanNote(
      'Hệ thống bỏ các bài không nên tập khi đau ở vùng này. Không đau ở đâu thì bấm Tiếp tục.',
    ),
    _Chips([
      for (final region in BodyRegion.values)
        (
          _capitalized(regionText(region)),
          _regions.contains(region),
          () => _toggle(_regions, region),
        ),
    ]),
    const PlanCallout(
      'Nếu đang điều trị hoặc đau nhiều, hãy hỏi bác sĩ trước khi tập.',
    ),
  ];

  List<Widget> _muscleStep(TrainingForm form) => [
    const PlanHeading('Bạn muốn cải thiện thêm nhóm cơ nào?'),
    const PlanNote(
      'Các nhóm cơ này được ưu tiên khi chọn bài. Không chọn thì kế hoạch chia đều.',
    ),
    _Chips([
      for (final muscle in form.muscles)
        (
          muscle.name,
          _muscleIds.contains(muscle.id),
          () => _toggle(_muscleIds, muscle.id),
        ),
    ]),
  ];

  void _toggle<T>(Set<T> chosen, T item) =>
      setState(() => chosen.remove(item) ? null : chosen.add(item));
}

String _levelHint(Level level) => switch (level) {
  Level.beginner => 'Chưa tập hoặc mới tập vài tháng',
  Level.intermediate => 'Tập đều, đã quen các bài cơ bản',
  Level.advanced => 'Tập lâu năm, vững kỹ thuật bài tạ nặng',
};

String _capitalized(String text) => text[0].toUpperCase() + text.substring(1);

class _Chips extends StatelessWidget {
  const _Chips(this.items);

  final List<(String, bool, VoidCallback)> items;

  @override
  Widget build(BuildContext context) => Wrap(
    spacing: 8,
    runSpacing: 4,
    children: [
      for (final (label, selected, onSelected) in items)
        AppChoiceChip(label: label, selected: selected, onSelected: onSelected),
    ],
  );
}

typedef _Option<T> = ({
  T value,
  String title,
  String? description,
  String? badge,
  String? reason,
});

class _RadioCard<T> extends StatelessWidget {
  const _RadioCard({
    required this.value,
    required this.onChanged,
    required this.options,
  });

  final T? value;
  final ValueChanged<T?> onChanged;
  final List<_Option<T>> options;

  @override
  Widget build(BuildContext context) => AppCard(
    padding: EdgeInsets.zero,
    child: Material(
      type: MaterialType.transparency,
      child: RadioGroup<T>(
        groupValue: value,
        onChanged: onChanged,
        child: Column(
          children: [
            for (final (index, option) in options.indexed) ...[
              if (index > 0) const Divider(height: 1),
              RadioListTile<T>(
                value: option.value,
                title: Wrap(
                  spacing: 8,
                  runSpacing: 4,
                  crossAxisAlignment: WrapCrossAlignment.center,
                  children: [
                    Text(option.title, style: AppText.bodyLStrong),
                    if (option.badge case final badge?)
                      StatusBadge(status: BadgeStatus.active, label: badge),
                  ],
                ),
                subtitle: switch ([?option.description, ?option.reason]) {
                  [] => null,
                  final lines => PlanNote(lines.join('\n')),
                },
              ),
            ],
          ],
        ),
      ),
    ),
  );
}

/// Sau khi lưu mà đang có kế hoạch: nói rõ thay đổi ảnh hưởng thế nào (BR-25).
class _SavedView extends StatelessWidget {
  const _SavedView({required this.form, required this.saved});

  final TrainingForm form;
  final TrainingProfile saved;

  @override
  Widget build(BuildContext context) {
    final waiting = form.has(PlanStatus.pendingReview);
    final needsNew = saved.planImpact == PlanImpact.newPlanNeeded;
    return PlanColumn(
      children: [
        PlanResult(
          title: 'Đã lưu hồ sơ tập',
          text: [
            if (form.has(PlanStatus.active)) planImpactText(saved.planImpact),
            if (waiting) 'Bạn đang có kế hoạch chờ huấn luyện viên duyệt, nên chưa tạo thêm kế hoạch mới được.',
          ].join('\n\n'),
        ),
        if (!waiting)
          AppButton(
            label: 'Tạo kế hoạch mới',
            style: needsNew ? AppButtonStyle.primary : AppButtonStyle.secondary,
            onPressed: () => context.push(Routes.memberPlanSplit),
          ),
        AppButton(
          label: 'Về kế hoạch của tôi',
          style: !waiting && needsNew
              ? AppButtonStyle.ghost
              : AppButtonStyle.primary,
          onPressed: () => context.go(Routes.memberPlan),
        ),
      ],
    );
  }
}
