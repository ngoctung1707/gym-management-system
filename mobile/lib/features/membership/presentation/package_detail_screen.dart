import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/format.dart';
import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/async_view.dart';
import '../../../core/widgets/form_error.dart';
import '../membership_providers.dart';

/// MB-19. Không ghi số ngày bảo lưu: chưa có chỗ nào xử lý bảo lưu.
class PackageDetailScreen extends ConsumerStatefulWidget {
  const PackageDetailScreen({super.key, required this.packageId});

  final int packageId;

  @override
  ConsumerState<PackageDetailScreen> createState() =>
      _PackageDetailScreenState();
}

class _PackageDetailScreenState extends ConsumerState<PackageDetailScreen> {
  bool _registering = false;
  String? _error;

  Future<void> _register() async {
    if (_registering) {
      return;
    }
    setState(() {
      _registering = true;
      _error = null;
    });
    try {
      final membership = await ref
          .read(membershipActionsProvider)
          .register(widget.packageId);
      if (mounted) {
        unawaited(context.push(Routes.memberCheckout(membership.id)));
      }
    } on ApiException catch (error) {
      if (mounted) {
        setState(() => _error = describeError(error));
      }
    } finally {
      if (mounted) {
        setState(() => _registering = false);
      }
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Chi tiết gói')),
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        child: AsyncView(
          value: ref.watch(packageProvider(widget.packageId)),
          errorTitle: 'Chưa tải được gói này',
          onRetry: () => ref.invalidate(packageProvider(widget.packageId)),
          builder: _detail,
        ),
      ),
    ),
  );

  Widget _detail(PackageDetail item) {
    // Không tải được phần này thì vẫn cho đăng ký, backend sẽ kiểm tra.
    final current = ref.watch(currentMembershipProvider).value;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 16,
      children: [
        Text(item.name, style: AppText.mobileH2),
        Text(formatMoney(item.price), style: AppText.metricL),
        if (item.description case final description?)
          Text(
            description,
            style: AppText.bodyL.copyWith(color: AppColors.textSecondary),
          ),
        for (final benefit in [
          'Thời hạn ${item.durationDays} ngày',
          if (item.ptSessionCount > 0) ...[
            '${item.ptSessionCount} buổi với huấn luyện viên',
            'Kế hoạch tập được PT duyệt',
          ],
        ])
          Row(
            spacing: 12,
            children: [
              const Icon(Icons.check, color: AppColors.statusActiveFg),
              Expanded(child: Text(benefit, style: AppText.bodyL)),
            ],
          ),
        const Divider(),
        if (_error case final message?) FormErrorBox(message),
        ..._registration(item, current),
      ],
    );
  }

  List<Widget> _registration(PackageDetail item, CurrentMembership? current) {
    if (current?.pending case final pending?) {
      return [
        _Note(
          'Bạn đang có ${pending.package.name} chờ thanh toán. Hãy thanh toán hoặc hủy gói đó trước khi đăng ký gói khác.',
        ),
        AppButton(
          label: 'Xem gói đang chờ',
          onPressed: () => context.push(Routes.memberCheckout(pending.id)),
        ),
      ];
    }
    final (start, end) = (item.expectedStartDate, item.expectedEndDate);
    if (start == null || end == null) {
      return const [
        _Note(
          'Bạn đã có gói tiếp theo đang chờ bắt đầu nên chưa đăng ký thêm được.',
        ),
      ];
    }
    return [
      if (current?.active case final active?)
        _Note(
          'Gói mới bắt đầu ngay sau khi gói hiện tại hết hạn (${formatDate(active.endDate)}).',
        ),
      _Note(
        'Nếu đăng ký hôm nay: từ ${formatDate(start)} đến hết ${formatDate(end)}.',
      ),
      AppButton(
        label: 'Đăng ký gói này',
        loading: _registering,
        onPressed: _register,
      ),
    ];
  }
}

class _Note extends StatelessWidget {
  const _Note(this.text);

  final String text;

  @override
  Widget build(BuildContext context) =>
      Text(text, style: AppText.bodyM.copyWith(color: AppColors.textSecondary));
}
