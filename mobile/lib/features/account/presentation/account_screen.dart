import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/router/redirect.dart';
import '../../../core/session/session_providers.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_card.dart';
import '../../auth/presentation/logout_button.dart';

class AccountScreen extends ConsumerWidget {
  const AccountScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final user = ref.watch(currentUserProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('Tài khoản')),
      body: user == null
          ? null
          : ListView(
              padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
              children: [
                Row(
                  spacing: 12,
                  children: [
                    const CircleAvatar(
                      radius: 32,
                      backgroundColor: AppColors.brandSubtle,
                      child: Icon(
                        Icons.person_outline,
                        size: 28,
                        color: AppColors.iconBrand,
                      ),
                    ),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(user.fullName, style: AppText.mobileH2),
                          if (user.phone ?? user.email case final contact?)
                            Text(
                              contact,
                              style: AppText.caption.copyWith(
                                color: AppColors.textSecondary,
                              ),
                            ),
                        ],
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 24),
                AppCard(
                  padding: EdgeInsets.zero,
                  child: Material(
                    type: MaterialType.transparency,
                    child: Column(
                      children: [
                        ListTile(
                          leading: const Icon(Icons.event_note_outlined),
                          title: const Text(
                            'Kế hoạch của tôi',
                            style: AppText.bodyL,
                          ),
                          trailing: const Icon(Icons.chevron_right),
                          onTap: () => context.push(Routes.memberPlan),
                        ),
                        const Divider(height: 1),
                        ListTile(
                          leading: const Icon(Icons.fitness_center),
                          title: const Text(
                            'Thư viện bài tập',
                            style: AppText.bodyL,
                          ),
                          trailing: const Icon(Icons.chevron_right),
                          onTap: () => context.push(Routes.memberExercises),
                        ),
                        const Divider(height: 1),
                        ListTile(
                          leading: const Icon(Icons.lock_outline),
                          title: const Text(
                            'Đổi mật khẩu',
                            style: AppText.bodyL,
                          ),
                          trailing: const Icon(Icons.chevron_right),
                          onTap: () => context.push(Routes.memberPassword),
                        ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 24),
                const LogoutButton(),
              ],
            ),
    );
  }
}
