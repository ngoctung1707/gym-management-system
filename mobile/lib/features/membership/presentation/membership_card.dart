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
import '../membership_providers.dart';

/// Còn từng này ngày trở xuống thì nhắc gia hạn (06, MB-05).
const _expiringDays = 7;

/// Phần gói tập ở Trang chủ: gói đang dùng, gói chờ thanh toán, hoặc lối sang danh sách gói.
class MembershipSection extends ConsumerWidget {
  const MembershipSection({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) => AsyncView(
    value: ref.watch(currentMembershipProvider),
    errorTitle: 'Chưa tải được gói tập',
    onRetry: () => ref.invalidate(currentMembershipProvider),
    builder: (current) {
      final CurrentMembership(:active, :upcoming, :pending) = current;
      if (active == null && upcoming == null && pending == null) {
        return EmptyState(
          icon: Icons.card_membership_outlined,
          title: 'Bạn chưa có gói tập',
          description: 'Chọn một gói để bắt đầu tập tại phòng.',
          action: AppButton(
            label: 'Xem các gói',
            onPressed: () => context.push(Routes.memberPackages),
          ),
        );
      }
      return Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 16,
        children: [
          if (pending != null) _PendingCard(pending),
          if (active != null)
            _ActiveCard(current: current, active: active)
          else if (upcoming != null)
            _UpcomingCard(upcoming),
        ],
      );
    },
  );
}

class _PendingCard extends StatelessWidget {
  const _PendingCard(this.membership);

  final Membership membership;

  @override
  Widget build(BuildContext context) => AppCard(
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 12,
      children: [
        _Heading(
          name: membership.package.name,
          status: BadgeStatus.pending,
          label: 'Chờ thanh toán',
        ),
        if (membership.paymentDeadline case final deadline?)
          _Note('Giữ gói cho bạn đến ${formatDateTime(deadline)}'),
        AppButton(
          label: 'Xem gói đang chờ',
          style: AppButtonStyle.secondary,
          onPressed: () => context.push(Routes.memberCheckout(membership.id)),
        ),
      ],
    ),
  );
}

class _ActiveCard extends StatelessWidget {
  const _ActiveCard({required this.current, required this.active});

  final CurrentMembership current;
  final Membership active;

  @override
  Widget build(BuildContext context) {
    final daysLeft = current.daysLeft ?? 0;
    final total = daysBetween(active.startDate, active.endDate) + 1;
    final used = (total - daysLeft).clamp(0, total);
    final paused = active.status == MembershipStatus.paused;
    final (status, label) = switch (daysLeft) {
      _ when paused => (BadgeStatus.paused, 'Đang bảo lưu'),
      0 => (BadgeStatus.expiring, 'Ngày cuối'),
      <= _expiringDays => (BadgeStatus.expiring, 'Còn $daysLeft ngày'),
      _ => (BadgeStatus.active, 'Đang hiệu lực'),
    };
    return AppCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 12,
        children: [
          _Heading(name: active.package.name, status: status, label: label),
          ExcludeSemantics(
            child: LinearProgressIndicator(
              value: used / total,
              minHeight: 8,
              borderRadius: const BorderRadius.all(AppRadius.full),
              backgroundColor: AppColors.bgSurfaceMuted,
            ),
          ),
          _Note(
            'Đã dùng $used/$total ngày, đến hết ${formatDate(active.endDate)}',
          ),
          if (current.trainerName case final trainer?)
            _Note('PT phụ trách: $trainer'),
          if (current.ptBalance case final balance?)
            _Note('Còn ${balance.available}/${balance.total} buổi PT'),
          if (current.upcoming case final next?)
            _Note(
              'Gói tiếp theo: ${next.package.name}, từ ${formatDate(next.startDate)}',
            ),
          if (current.upcoming == null && current.pending == null)
            AppButton(
              label: 'Gia hạn gói',
              style: AppButtonStyle.secondary,
              onPressed: () => context.push(Routes.memberPackages),
            ),
        ],
      ),
    );
  }
}

/// Gói cũ vừa hết hạn, gói nối tiếp chưa được chuyển trạng thái.
class _UpcomingCard extends StatelessWidget {
  const _UpcomingCard(this.membership);

  final Membership membership;

  @override
  Widget build(BuildContext context) => AppCard(
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 12,
      children: [
        _Heading(
          name: membership.package.name,
          status: BadgeStatus.upcoming,
          label: 'Sắp bắt đầu',
        ),
        _Note(
          'Từ ${formatDate(membership.startDate)} đến hết ${formatDate(membership.endDate)}',
        ),
      ],
    ),
  );
}

class _Heading extends StatelessWidget {
  const _Heading({
    required this.name,
    required this.status,
    required this.label,
  });

  final String name;
  final BadgeStatus status;
  final String label;

  @override
  Widget build(BuildContext context) => Wrap(
    alignment: WrapAlignment.spaceBetween,
    crossAxisAlignment: WrapCrossAlignment.center,
    spacing: 8,
    runSpacing: 8,
    children: [
      Text(name, style: AppText.bodyLStrong),
      StatusBadge(status: status, label: label),
    ],
  );
}

class _Note extends StatelessWidget {
  const _Note(this.text);

  final String text;

  @override
  Widget build(BuildContext context) =>
      Text(text, style: AppText.bodyM.copyWith(color: AppColors.textSecondary));
}
