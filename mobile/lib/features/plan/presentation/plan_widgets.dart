import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/form_error.dart';
import '../../membership/membership_providers.dart';
import '../plan_text.dart';

/// Khung chung của các màn kế hoạch. Màn mở bằng `go` thì phía sau không có gì, nút quay lại về [fallback].
class PlanPage extends StatelessWidget {
  const PlanPage({
    super.key,
    required this.title,
    required this.child,
    this.fallback = Routes.memberPlan,
    this.onBack,
    this.scrollKey,
  });

  final String title;
  final String fallback;

  /// Quay lại trong nội bộ màn. `null` thì rời màn.
  final VoidCallback? onBack;

  /// Đổi giá trị này thì nội dung cuộn về đầu.
  final Key? scrollKey;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final canPop = context.canPop();
    void back() => switch (onBack) {
      final onBack? => onBack(),
      _ => canPop ? context.pop() : context.go(fallback),
    };
    return PopScope(
      canPop: onBack == null && canPop,
      onPopInvokedWithResult: (didPop, _) => didPop ? null : back(),
      child: Scaffold(
        appBar: AppBar(
          title: Text(title),
          leading: BackButton(onPressed: back),
        ),
        body: SafeArea(
          child: SingleChildScrollView(
            key: scrollKey,
            padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
            child: child,
          ),
        ),
      ),
    );
  }
}

/// Các khối xếp dọc, giãn đều.
class PlanColumn extends StatelessWidget {
  const PlanColumn({super.key, this.spacing = 16, required this.children});

  final double spacing;
  final List<Widget> children;

  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.stretch,
    spacing: spacing,
    children: children,
  );
}

class PlanHeading extends StatelessWidget {
  const PlanHeading(this.text, {super.key});

  final String text;

  @override
  Widget build(BuildContext context) =>
      Semantics(header: true, child: Text(text, style: AppText.mobileH3));
}

/// Chữ phụ trên nền thẻ hoặc nền màn.
class PlanNote extends StatelessWidget {
  const PlanNote(this.text, {super.key});

  final String text;

  @override
  Widget build(BuildContext context) =>
      Text(text, style: AppText.bodyM.copyWith(color: AppColors.textSecondary));
}

/// Khối nền màu cho điều cần để ý. Mọi màn có kế hoạch đều hiện lưu ý an toàn của API bằng khối này (NFR-04).
class PlanCallout extends StatelessWidget {
  const PlanCallout(this.text, {super.key, this.warning = false});

  final String text;
  final bool warning;

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
    decoration: BoxDecoration(
      color: warning ? AppColors.statusPendingBg : AppColors.statusUpcomingBg,
      borderRadius: const BorderRadius.all(AppRadius.md),
    ),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      spacing: 12,
      children: [
        Icon(
          warning ? Icons.warning_amber_rounded : Icons.info_outline,
          size: 20,
          color: warning
              ? AppColors.statusPendingFg
              : AppColors.statusUpcomingFg,
        ),
        Expanded(child: Text(text, style: AppText.bodyM)),
      ],
    ),
  );
}

/// Kết quả vừa có trên màn: được đọc lên vì người dùng không chuyển màn.
class PlanResult extends StatelessWidget {
  const PlanResult({super.key, required this.title, required this.text});

  final String title;
  final String text;

  @override
  Widget build(BuildContext context) => Semantics(
    liveRegion: true,
    child: Column(
      spacing: 8,
      children: [
        Text(title, style: AppText.mobileH2, textAlign: TextAlign.center),
        Text(text, style: AppText.bodyL, textAlign: TextAlign.center),
      ],
    ),
  );
}

/// Lỗi khi tạo hoặc áp dụng kế hoạch, kèm lối tới chỗ sửa được nếu có.
class PlanErrorBox extends StatelessWidget {
  const PlanErrorBox(this.error, {super.key});

  final Object error;

  @override
  Widget build(BuildContext context) {
    final code = switch (error) {
      ApiException(:final code) => code,
      _ => null,
    };
    final (String, VoidCallback)? action = switch (code) {
      'MEMBERSHIP_REQUIRED' => (
        'Xem các gói tập',
        () => context.push(Routes.memberPackages),
      ),
      'BODY_METRIC_REQUIRED' => (
        'Nhập chỉ số',
        () => context.push(Routes.memberBodyNew),
      ),
      'TRAINING_PROFILE_REQUIRED' => (
        'Khai hồ sơ tập',
        () => context.go(Routes.memberTrainingProfile),
      ),
      'REVIEW_IN_PROGRESS' => (
        'Xem kế hoạch đang chờ',
        () => context.go(Routes.memberPlan),
      ),
      _ => null,
    };
    return PlanColumn(
      spacing: 12,
      children: [
        FormErrorBox(describePlanError(error)),
        if (action case (final label, final onPressed))
          AppButton(
            label: label,
            style: AppButtonStyle.secondary,
            onPressed: onPressed,
          ),
      ],
    );
  }
}

/// Lối vào hồ sơ tập để tạo kế hoạch. Chưa có gói đang hiệu lực thì sang danh sách gói (06 mục 8).
class CreatePlanButton extends ConsumerWidget {
  const CreatePlanButton({
    super.key,
    required this.label,
    this.style = AppButtonStyle.primary,
  });

  final String label;
  final AppButtonStyle style;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final membership = ref.watch(currentMembershipProvider).value;
    // Chưa biết có gói hay không thì cứ cho đi tiếp, backend sẽ kiểm tra.
    final blocked = membership != null && membership.active == null;
    return PlanColumn(
      spacing: 8,
      children: [
        AppButton(
          label: label,
          style: style,
          onPressed: () => context.push(
            blocked ? Routes.memberPackages : Routes.memberTrainingProfile,
          ),
        ),
        if (blocked)
          Text(
            'Cần có gói tập đang hiệu lực, bấm để xem các gói.',
            style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
            textAlign: TextAlign.center,
          ),
      ],
    );
  }
}
