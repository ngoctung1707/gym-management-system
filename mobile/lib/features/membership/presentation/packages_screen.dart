import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/format.dart';
import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_card.dart';
import '../../../core/widgets/async_view.dart';
import '../../../core/widgets/state_block.dart';
import '../membership_providers.dart';

/// MB-18, MB-18x.
class PackagesScreen extends ConsumerStatefulWidget {
  const PackagesScreen({super.key});

  @override
  ConsumerState<PackagesScreen> createState() => _PackagesScreenState();
}

class _PackagesScreenState extends ConsumerState<PackagesScreen> {
  bool _trainerOnly = false;

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Gói tập')),
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        child: AsyncView(
          value: ref.watch(packagesProvider),
          errorTitle: 'Chưa tải được danh sách gói',
          onRetry: () => ref.invalidate(packagesProvider),
          builder: _list,
        ),
      ),
    ),
  );

  Widget _list(List<MembershipPackage> packages) {
    if (packages.isEmpty) {
      return const EmptyState(
        icon: Icons.card_membership_outlined,
        title: 'Chưa có gói nào đang bán',
        description: 'Bạn hãy quay lại sau hoặc hỏi quầy lễ tân.',
      );
    }
    final withTrainer = packages.where((item) => item.ptSessionCount > 0);
    // Danh sách có thể đổi sau khi tải lại.
    final filtering = _trainerOnly && withTrainer.isNotEmpty;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 12,
      children: [
        if (withTrainer.isNotEmpty && withTrainer.length < packages.length)
          Wrap(
            spacing: 8,
            children: [
              for (final (label, value) in const [
                ('Tất cả', false),
                ('Có PT', true),
              ])
                ChoiceChip(
                  label: Text(label),
                  selected: _trainerOnly == value,
                  showCheckmark: false,
                  labelStyle: AppText.bodyMStrong.copyWith(
                    color: _trainerOnly == value
                        ? AppColors.textBrand
                        : AppColors.textPrimary,
                  ),
                  backgroundColor: AppColors.bgSurface,
                  selectedColor: AppColors.brandSubtle,
                  side: BorderSide(
                    color: _trainerOnly == value
                        ? AppColors.brandIndicator
                        : AppColors.borderStrong,
                  ),
                  shape: const StadiumBorder(),
                  onSelected: (_) => setState(() => _trainerOnly = value),
                ),
            ],
          ),
        for (final item in filtering ? withTrainer : packages)
          _PackageCard(item),
      ],
    );
  }
}

class _PackageCard extends StatelessWidget {
  const _PackageCard(this.item);

  final MembershipPackage item;

  @override
  Widget build(BuildContext context) => AppCard(
    padding: EdgeInsets.zero,
    child: Material(
      type: MaterialType.transparency,
      child: InkWell(
        onTap: () => context.push(Routes.memberPackage(item.id)),
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Row(
            spacing: 12,
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  spacing: 4,
                  children: [
                    Text(item.name, style: AppText.bodyLStrong),
                    Text(formatMoney(item.price), style: AppText.metricM),
                    Text(
                      [
                        '${item.durationDays} ngày',
                        if (item.ptSessionCount > 0)
                          '${item.ptSessionCount} buổi PT, kế hoạch được PT duyệt',
                      ].join(' · '),
                      style: AppText.bodyM.copyWith(
                        color: AppColors.textSecondary,
                      ),
                    ),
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
