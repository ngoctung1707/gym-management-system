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
import '../check_in_providers.dart';

/// MB-23 ở đợt 1: trạng thái khuôn mặt và cách check-in ở Kiosk. Mã QR có ở đợt 3.
class CheckInTab extends ConsumerWidget {
  const CheckInTab({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) => Scaffold(
    appBar: AppBar(title: const Text('Check-in')),
    body: RefreshIndicator(
      onRefresh: () async {
        try {
          ref.invalidate(faceDataProvider);
          await ref.read(faceDataProvider.future);
        } on Object {
          // Màn đã hiện lỗi hoặc giữ dữ liệu cũ.
        }
      },
      child: ListView(
        physics: const AlwaysScrollableScrollPhysics(),
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        children: [
          AsyncView(
            value: ref.watch(faceDataProvider),
            errorTitle: 'Chưa tải được trạng thái khuôn mặt',
            onRetry: () => ref.invalidate(faceDataProvider),
            builder: (status) => _FaceCard(status: status),
          ),
          const SizedBox(height: 16),
          const _KioskGuide(),
        ],
      ),
    ),
  );
}

class _FaceCard extends StatelessWidget {
  const _FaceCard({required this.status});

  final FaceDataStatus status;

  @override
  Widget build(BuildContext context) {
    void enroll() => context.push(Routes.memberFaceEnroll);
    final since = status.enrolledAt;
    return AppCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 12,
        children: [
          Text(
            status.enrolled
                ? 'Đã đăng ký khuôn mặt'
                : 'Bạn chưa đăng ký khuôn mặt',
            style: AppText.mobileH3,
          ),
          Text(
            status.enrolled
                ? '${since == null ? '' : 'Đăng ký lúc ${formatDateTime(since)}. '}Muốn xóa dữ liệu khuôn mặt, bạn yêu cầu '
                      'tại quầy.'
                : 'Đăng ký một lần, sau đó chỉ cần đứng trước Kiosk để check-in. Việc này không bắt buộc, các phần khác '
                      'của ứng dụng vẫn dùng bình thường.',
            style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
          ),
          AppButton(
            label: status.enrolled ? 'Chụp lại' : 'Đăng ký khuôn mặt',
            style: status.enrolled
                ? AppButtonStyle.secondary
                : AppButtonStyle.primary,
            onPressed: enroll,
          ),
        ],
      ),
    );
  }
}

const _steps = [
  'Đến máy Kiosk ở cửa phòng tập, đứng một mình trước camera.',
  'Nhìn thẳng, bỏ khẩu trang và kính râm, giữ yên một chút.',
  'Màn hình chào tên bạn là xong. Máy không nhận ra thì gặp lễ tân.',
];

class _KioskGuide extends StatelessWidget {
  const _KioskGuide();

  @override
  Widget build(BuildContext context) => AppCard(
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 12,
      children: [
        const Text('Cách check-in tại phòng tập', style: AppText.mobileH3),
        for (final (index, step) in _steps.indexed)
          Text('${index + 1}. $step', style: AppText.bodyL),
      ],
    ),
  );
}
