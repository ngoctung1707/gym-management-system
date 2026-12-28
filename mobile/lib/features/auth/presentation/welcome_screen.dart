import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_logo.dart';

/// MB-01.
class WelcomeScreen extends StatelessWidget {
  const WelcomeScreen({super.key});

  @override
  Widget build(BuildContext context) => Scaffold(
    body: SafeArea(
      child: Center(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            spacing: 16,
            children: [
              const Align(alignment: Alignment.centerLeft, child: AppLogo()),
              const SizedBox(height: 24),
              Semantics(
                header: true,
                child: const Text(
                  'Tập đúng cách, tiến bộ mỗi tuần',
                  style: AppText.mobileH1,
                ),
              ),
              Text(
                'Kế hoạch tập gợi ý theo mục tiêu của bạn, check-in bằng khuôn mặt, theo dõi chỉ số cơ thể ở một nơi.',
                style: AppText.bodyL.copyWith(color: AppColors.textSecondary),
              ),
              const SizedBox(height: 24),
              AppButton(
                label: 'Tạo tài khoản',
                onPressed: () => context.push(Routes.register),
              ),
              AppButton(
                label: 'Tôi đã có tài khoản',
                style: AppButtonStyle.secondary,
                onPressed: () => context.push(Routes.login),
              ),
            ],
          ),
        ),
      ),
    ),
  );
}
