import 'dart:async';
import 'dart:math';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/format.dart';
import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_card.dart';
import '../../../core/widgets/app_toast.dart';
import '../../../core/widgets/async_view.dart';
import '../../../core/widgets/state_block.dart';
import '../../../core/widgets/form_error.dart';
import '../../payment/payment_providers.dart';
import '../membership_providers.dart';

/// Hết giờ mà backend chưa hủy gói thì hỏi lại sau mỗi khoảng này.
const _recheckSeconds = 10;

/// MB-20, MB-20x.
class CheckoutScreen extends ConsumerStatefulWidget {
  const CheckoutScreen({super.key, required this.membershipId});

  final int membershipId;

  @override
  ConsumerState<CheckoutScreen> createState() => _CheckoutScreenState();
}

class _CheckoutScreenState extends ConsumerState<CheckoutScreen> {
  bool _cancelling = false;
  bool _paying = false;

  /// Backend báo gói còn quá ít thời gian để kịp trả tiền.
  bool _tooLate = false;

  Future<void> _pay(Membership membership) async {
    if (_paying || _cancelling) {
      return;
    }
    setState(() => _paying = true);
    final messenger = ScaffoldMessenger.of(context);
    try {
      final transactionRef = await ref
          .read(paymentActionsProvider)
          .pay(membership.id);
      if (!mounted) {
        return;
      }
      if (transactionRef != null) {
        context.go(Routes.memberPayment(transactionRef));
      } else {
        showToast(
          messenger,
          ToastKind.error,
          'Không mở được trình duyệt để thanh toán',
        );
      }
    } on ApiException catch (error) {
      if (!mounted) {
        return;
      }
      if (error.meta['reason'] == 'NOT_ENOUGH_TIME') {
        setState(() => _tooLate = true);
      } else {
        showToast(messenger, ToastKind.error, describeError(error));
        _reload();
      }
    } finally {
      if (mounted) {
        setState(() => _paying = false);
      }
    }
  }

  Future<void> _cancel(Membership membership) async {
    if (_cancelling || _paying) {
      return;
    }
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialog) => AlertDialog(
        backgroundColor: AppColors.bgSurface,
        title: const Text('Hủy gói đang chờ?', style: AppText.mobileH2),
        content: Text(
          '${membership.package.name} sẽ không được giữ nữa. Bạn có thể đăng ký lại sau.',
          style: AppText.bodyL,
        ),
        actions: [
          AppButton(
            label: 'Giữ lại',
            style: AppButtonStyle.ghost,
            onPressed: () => Navigator.pop(dialog, false),
          ),
          AppButton(
            label: 'Hủy gói',
            style: AppButtonStyle.secondary,
            onPressed: () => Navigator.pop(dialog, true),
          ),
        ],
      ),
    );
    if (confirmed != true || !mounted) {
      return;
    }
    setState(() => _cancelling = true);
    final messenger = ScaffoldMessenger.of(context);
    try {
      await ref.read(membershipActionsProvider).cancel(membership.id);
      showToast(messenger, ToastKind.success, 'Đã hủy gói đang chờ');
      if (mounted) {
        context.go(Routes.memberHome);
      }
    } on ApiException catch (error) {
      if (mounted) {
        showToast(messenger, ToastKind.error, describeError(error));
      }
    } finally {
      if (mounted) {
        setState(() => _cancelling = false);
      }
    }
  }

  void _reload() => ref.invalidate(currentMembershipProvider);

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Thanh toán')),
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        child: AsyncView(
          value: ref.watch(currentMembershipProvider),
          errorTitle: 'Chưa tải được gói đang chờ',
          onRetry: _reload,
          builder: (current) => current.pending?.id == widget.membershipId
              ? _pending(current.pending!)
              : _finished(current),
        ),
      ),
    ),
  );

  Widget _pending(Membership membership) => Column(
    crossAxisAlignment: CrossAxisAlignment.stretch,
    spacing: 16,
    children: [
      AppCard(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          spacing: 8,
          children: [
            Text(membership.package.name, style: AppText.bodyLStrong),
            Text(
              'Dự kiến từ ${formatDate(membership.startDate)} đến hết ${formatDate(membership.endDate)}',
              style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
            ),
          ],
        ),
      ),
      Wrap(
        alignment: WrapAlignment.spaceBetween,
        crossAxisAlignment: WrapCrossAlignment.center,
        spacing: 12,
        children: [
          const Text('Tổng thanh toán', style: AppText.bodyLStrong),
          Text(formatMoney(membership.price), style: AppText.metricL),
        ],
      ),
      if (membership.paymentDeadline case final deadline?)
        _Countdown(
          // Gói khác thì đếm lại từ đầu.
          key: ValueKey(membership.id),
          deadline: deadline,
          longest: deadline.difference(membership.createdAt),
          onRecheck: () {
            if (!ref.read(currentMembershipProvider).isLoading) {
              _reload();
            }
          },
        ),
      if (_tooLate)
        const FormErrorBox(
          'Không còn đủ thời gian để thanh toán gói này. Bạn hãy hủy gói rồi đăng ký lại.',
        )
      else ...[
        AppButton(
          label: 'Thanh toán ${formatMoney(membership.price)}',
          loading: _paying,
          onPressed: () => _pay(membership),
        ),
        Text(
          'Trang của VNPay mở trong trình duyệt. Trả tiền xong hãy quay lại ứng dụng.',
          style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
          textAlign: TextAlign.center,
        ),
      ],
      AppButton(
        label: 'Hủy gói đang chờ',
        style: AppButtonStyle.secondary,
        loading: _cancelling,
        onPressed: () => _cancel(membership),
      ),
    ],
  );

  Widget _finished(CurrentMembership current) {
    final paid = [
      current.active?.id,
      current.upcoming?.id,
    ].contains(widget.membershipId);
    return EmptyState(
      icon: paid ? Icons.check : Icons.event_busy_outlined,
      title: paid
          ? 'Gói đã được thanh toán'
          : 'Gói này không còn chờ thanh toán',
      description: paid
          ? 'Xem thời hạn của gói ở Trang chủ.'
          : 'Gói đã bị hủy hoặc quá hạn thanh toán. Bạn có thể đăng ký lại.',
      action: AppButton(
        label: paid ? 'Về Trang chủ' : 'Về Trang chủ để chọn gói',
        onPressed: () => context.go(Routes.memberHome),
      ),
    );
  }
}

/// Đếm ngược chỉ để xem. Về 0 thì hỏi lại backend, không tự kết luận gói đã hủy.
class _Countdown extends ConsumerStatefulWidget {
  const _Countdown({
    super.key,
    required this.deadline,
    required this.longest,
    required this.onRecheck,
  });

  final DateTime deadline;

  /// Khoảng chờ lúc đăng ký: đồng hồ điện thoại chạy chậm thì cũng không hiện lâu hơn.
  final Duration longest;
  final VoidCallback onRecheck;

  @override
  ConsumerState<_Countdown> createState() => _CountdownState();
}

class _CountdownState extends ConsumerState<_Countdown> {
  late final int _seconds;
  late int _remaining;
  late final Timer _timer;

  @override
  void initState() {
    super.initState();
    final now = ref.read(membershipActionsProvider).serverNow;
    _seconds = widget.deadline
        .difference(now)
        .inSeconds
        .clamp(0, max(0, widget.longest.inSeconds));
    _remaining = _seconds;
    if (_remaining == 0) {
      // Không đổi provider ngay trong lúc dựng màn.
      scheduleMicrotask(() => mounted ? widget.onRecheck() : null);
    }
    _timer = Timer.periodic(const Duration(seconds: 1), (timer) {
      // `tick` tính cả những giây ứng dụng bị treo.
      final overdue = timer.tick - _seconds;
      if (overdue >= 0 && overdue % _recheckSeconds == 0) {
        widget.onRecheck();
      }
      final next = max(0, -overdue);
      if (next != _remaining) {
        setState(() => _remaining = next);
      }
    });
  }

  @override
  void dispose() {
    _timer.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Column(
    spacing: 4,
    children: [
      if (_remaining > 0) ...[
        Text(
          'Giữ gói cho bạn trong',
          style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
        ),
        Text(
          '${'${_remaining ~/ 60}'.padLeft(2, '0')}:${'${_remaining % 60}'.padLeft(2, '0')}',
          style: AppText.metricL,
        ),
      ] else
        const Text(
          'Đã hết thời gian giữ gói, đang kiểm tra lại…',
          style: AppText.bodyMStrong,
          textAlign: TextAlign.center,
        ),
      Text(
        'Hạn thanh toán: ${formatDateTime(widget.deadline)}',
        style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
        textAlign: TextAlign.center,
      ),
    ],
  );
}
