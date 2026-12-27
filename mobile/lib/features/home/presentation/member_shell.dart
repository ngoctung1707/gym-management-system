import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/theme/app_tokens.dart';

class MemberShell extends StatelessWidget {
  const MemberShell({super.key, required this.shell});

  final StatefulNavigationShell shell;

  @override
  Widget build(BuildContext context) => Scaffold(
    body: shell,
    bottomNavigationBar: MemberBottomNav(
      currentIndex: shell.currentIndex,
      // Bấm lại tab đang mở thì về đầu tab đó.
      onSelect: (index) =>
          shell.goBranch(index, initialLocation: index == shell.currentIndex),
    ),
  );
}

/// Thứ tự khớp với các nhánh trong `app_router.dart`.
const _items = [
  (icon: Icons.home_outlined, label: 'Trang chủ'),
  (icon: Icons.calendar_today_outlined, label: 'Lịch tập'),
  (icon: Icons.qr_code_scanner, label: 'Check-in'),
  (icon: Icons.monitor_heart_outlined, label: 'Cơ thể'),
  (icon: Icons.person_outline, label: 'Tài khoản'),
];
const _checkInIndex = 2;

class MemberBottomNav extends StatelessWidget {
  const MemberBottomNav({
    super.key,
    required this.currentIndex,
    required this.onSelect,
  });

  final int currentIndex;
  final ValueChanged<int> onSelect;

  @override
  Widget build(BuildContext context) => DecoratedBox(
    decoration: const BoxDecoration(
      color: AppColors.bgSurface,
      border: Border(top: BorderSide(color: AppColors.borderDefault)),
    ),
    child: SafeArea(
      top: false,
      // Năm ô chia đều bề ngang, chữ quá to sẽ bị cắt.
      child: MediaQuery.withClampedTextScaling(
        maxScaleFactor: 1.3,
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 6),
          child: Row(
            children: [
              for (final (index, item) in _items.indexed)
                Expanded(
                  child: _NavItem(
                    icon: item.icon,
                    label: item.label,
                    selected: index == currentIndex,
                    prominent: index == _checkInIndex,
                    onTap: () => onSelect(index),
                  ),
                ),
            ],
          ),
        ),
      ),
    ),
  );
}

class _NavItem extends StatelessWidget {
  const _NavItem({
    required this.icon,
    required this.label,
    required this.selected,
    required this.prominent,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final bool selected;

  /// Nút tròn nổi ở giữa: việc làm nhiều nhất khi tới phòng tập.
  final bool prominent;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final style = selected ? AppText.labelNavActive : AppText.labelNav;
    final color = selected
        ? AppColors.textBrand
        : prominent
        ? AppColors.textPrimary
        : AppColors.textSecondary;
    return Semantics(
      button: true,
      selected: selected,
      label: label,
      onTap: onTap,
      excludeSemantics: true,
      child: InkResponse(
        onTap: onTap,
        radius: 36,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          mainAxisAlignment: MainAxisAlignment.center,
          spacing: 4,
          children: [
            if (prominent)
              Container(
                width: 56,
                height: 56,
                decoration: const BoxDecoration(
                  color: AppColors.brandPrimary,
                  shape: BoxShape.circle,
                  boxShadow: AppShadows.raised,
                ),
                child: Icon(icon, size: 26, color: AppColors.textOnBrand),
              )
            else
              Container(
                width: 56,
                height: 30,
                decoration: BoxDecoration(
                  color: selected ? AppColors.brandSubtle : null,
                  borderRadius: const BorderRadius.all(AppRadius.full),
                ),
                child: Icon(
                  icon,
                  color: selected ? AppColors.iconBrand : AppColors.iconDefault,
                ),
              ),
            Text(
              label,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: style.copyWith(color: color),
            ),
          ],
        ),
      ),
    );
  }
}
