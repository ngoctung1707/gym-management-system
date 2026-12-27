import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/session/session_providers.dart';
import '../../../core/theme/app_tokens.dart';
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
                const LogoutButton(),
              ],
            ),
    );
  }
}
