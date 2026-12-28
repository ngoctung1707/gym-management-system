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
import '../payment_providers.dart';

/// MB-21v2 khi còn chờ, MB-22 và MB-22b khi đã có kết quả. Kết quả luôn lấy từ backend, không lấy từ liên kết đã mở màn.
class PaymentScreen extends ConsumerStatefulWidget {
  const PaymentScreen({super.key, required this.transactionRef});

  final String transactionRef;

  @override
  ConsumerState<PaymentScreen> createState() => _PaymentScreenState();
}

class _PaymentScreenState extends ConsumerState<PaymentScreen> {
  // Quay về từ trình duyệt thì hỏi ngay, không đợi hết 3 giây.
  late final AppLifecycleListener _lifecycle;

  @override
  void initState() {
    super.initState();
    _lifecycle = AppLifecycleListener(onResume: _reload);
  }

  @override
  void dispose() {
    _lifecycle.dispose();
    super.dispose();
  }

  void _reload() => ref.invalidate(paymentProvider(widget.transactionRef));

  void _goHome() => context.go(Routes.memberHome);

  @override
  Widget build(BuildContext context) => PopScope(
    // Màn này thường được mở thẳng từ liên kết, phía sau không có gì để quay lại.
    canPop: false,
    onPopInvokedWithResult: (didPop, _) => didPop ? null : _goHome(),
    child: Scaffold(
      appBar: AppBar(
        title: const Text('Thanh toán'),
        leading: BackButton(onPressed: _goHome),
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(20, 24, 20, 24),
          child: AsyncView(
            value: ref.watch(paymentProvider(widget.transactionRef)),
            errorTitle: 'Chưa tải được giao dịch',
            onRetry: _reload,
            builder: (payment) => Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              spacing: 16,
              children: _content(payment),
            ),
          ),
        ),
      ),
    ),
  );

  List<Widget> _content(PaymentDetail payment) {
    final membership = payment.membership;
    final payable = membership.status == MembershipStatus.pendingPayment;
    final home = AppButton(label: 'Về Trang chủ', onPressed: _goHome);
    void checkout() => context.go(Routes.memberCheckout(membership.id));

    return switch (payment.status) {
      PaymentStatus.pending => [
        const Center(
          child: SizedBox.square(
            dimension: 48,
            child: CircularProgressIndicator(semanticsLabel: 'Đang chờ'),
          ),
        ),
        const _Message(
          title: 'Đang xác nhận thanh toán…',
          text: 'Thường mất dưới 1 phút. Bạn có thể rời màn này, trạng thái sẽ hiện ở Trang chủ.',
        ),
        _Facts(payment, amountLabel: 'Số tiền'),
        const _Caution(
          'Nếu bạn đã trả tiền thì đừng thanh toán lại trong lúc chờ, để tránh bị trừ tiền hai lần.',
        ),
        home,
        if (payable)
          AppButton(
            label: 'Tôi chưa trả tiền',
            style: AppButtonStyle.ghost,
            onPressed: checkout,
          ),
      ],
      PaymentStatus.success when !payment.refundRequired => [
        const _ResultIcon(
          Icons.check,
          AppColors.statusActiveFg,
          AppColors.statusActiveBg,
        ),
        _Message(
          title: 'Đăng ký thành công',
          text:
              '${membership.package.name}: từ ${formatDate(membership.startDate)} đến hết ${formatDate(membership.endDate)}.',
        ),
        _Facts(payment, amountLabel: 'Đã thanh toán'),
        home,
      ],
      PaymentStatus.success => [
        const _WarningIcon(),
        const _Message(
          title: 'Đã nhận tiền, cần hoàn lại',
          text: 'Tiền về khi gói này không còn chờ thanh toán, nên khoản này không được tính cho gói nào.',
        ),
        _Facts(payment, amountLabel: 'Cần hoàn'),
        const _Caution(
          'Hãy liên hệ quầy của phòng tập và đọc mã giao dịch để được hoàn tiền.',
        ),
        home,
      ],
      PaymentStatus.failed => [
        const _WarningIcon(),
        _Message(
          title: 'Thanh toán chưa thành công',
          text: switch (membership.paymentDeadline) {
            final deadline? when payable =>
              'Gói chưa được kích hoạt và vẫn được giữ đến ${formatDateTime(deadline)}.',
            _ => 'Gói chưa được kích hoạt và không còn được giữ.',
          },
        ),
        _Facts(payment, amountLabel: 'Số tiền'),
        const _Caution(
          'Nếu ngân hàng báo đã trừ tiền thì đừng trả lại: hãy liên hệ quầy và đọc mã giao dịch.',
        ),
        if (payable) AppButton(label: 'Thanh toán lại', onPressed: checkout),
        AppButton(
          label: 'Về Trang chủ',
          style: payable ? AppButtonStyle.secondary : AppButtonStyle.primary,
          onPressed: _goHome,
        ),
      ],
      PaymentStatus.refunded => [
        const _Message(
          title: 'Đã hoàn tiền',
          text: 'Phòng tập đã hoàn lại khoản này cho bạn.',
        ),
        _Facts(payment, amountLabel: 'Đã hoàn'),
        home,
      ],
    };
  }
}

class _Message extends StatelessWidget {
  const _Message({required this.title, required this.text});

  final String title;
  final String text;

  @override
  Widget build(BuildContext context) => Semantics(
    // Kết quả tự hiện trong lúc người dùng chờ nên phải được đọc lên.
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

class _Facts extends StatelessWidget {
  const _Facts(this.payment, {required this.amountLabel});

  final PaymentDetail payment;
  final String amountLabel;

  @override
  Widget build(BuildContext context) => AppCard(
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 8,
      children: [
        for (final (label, value) in [
          ('Mã giao dịch', payment.transactionRef),
          (amountLabel, formatMoney(payment.amount)),
        ])
          Wrap(
            alignment: WrapAlignment.spaceBetween,
            spacing: 12,
            children: [
              Text(
                label,
                style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
              ),
              SelectableText(value, style: AppText.bodyMStrong),
            ],
          ),
      ],
    ),
  );
}

class _Caution extends StatelessWidget {
  const _Caution(this.text);

  final String text;

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.all(16),
    decoration: const BoxDecoration(
      color: AppColors.statusPendingBg,
      borderRadius: BorderRadius.all(AppRadius.md),
    ),
    child: Text(text, style: AppText.bodyM),
  );
}

class _WarningIcon extends StatelessWidget {
  const _WarningIcon();

  @override
  Widget build(BuildContext context) => const _ResultIcon(
    Icons.warning_amber_rounded,
    AppColors.statusPendingFg,
    AppColors.statusPendingBg,
  );
}

class _ResultIcon extends StatelessWidget {
  const _ResultIcon(this.icon, this.foreground, this.background);

  final IconData icon;
  final Color foreground;
  final Color background;

  @override
  Widget build(BuildContext context) => Center(
    child: CircleAvatar(
      radius: 36,
      backgroundColor: background,
      child: Icon(icon, size: 36, color: foreground),
    ),
  );
}
