import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../membership/membership_providers.dart';
import '../payment_providers.dart';

/// Dải ở đầu Trang chủ (MB-05p). Không có gì để nhắc hoặc chưa hỏi được thì không chiếm chỗ.
class PaymentBanner extends ConsumerWidget {
  const PaymentBanner({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    ref.listen(unfinishedPaymentProvider, (previous, next) {
      // Vừa có kết quả: thẻ gói bên dưới đã cũ.
      if (previous?.value != null && next.hasValue && next.value == null) {
        ref.invalidate(currentMembershipProvider);
      }
    });
    final payment = ref.watch(unfinishedPaymentProvider).value;
    if (payment == null) {
      return const SizedBox.shrink();
    }
    final (title, note) = payment.status == PaymentStatus.pending
        ? (
            'Đang xác nhận thanh toán',
            'Nếu bạn vừa trả tiền thì đừng thanh toán lại.',
          )
        : (
            'Có khoản tiền cần hoàn lại',
            'Hãy liên hệ quầy, bấm để xem mã giao dịch.',
          );
    return Padding(
      padding: const EdgeInsets.only(bottom: 16),
      child: Material(
        color: AppColors.statusPendingBg,
        borderRadius: const BorderRadius.all(AppRadius.lg),
        clipBehavior: Clip.antiAlias,
        child: InkWell(
          onTap: () => context.go(Routes.memberPayment(payment.transactionRef)),
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Row(
              spacing: 12,
              children: [
                const Icon(
                  Icons.schedule_outlined,
                  color: AppColors.statusPendingFg,
                ),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(title, style: AppText.bodyMStrong),
                      Text(note, style: AppText.bodyM),
                    ],
                  ),
                ),
                const Icon(Icons.chevron_right),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
