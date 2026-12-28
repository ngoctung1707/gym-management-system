import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/api/api.dart';
import '../../core/session/session_providers.dart';

final packagesProvider = FutureProvider.autoDispose<List<MembershipPackage>>(
  (ref) => ref.watch(apiClientProvider).listPackages(),
);

final packageProvider = FutureProvider.autoDispose.family<PackageDetail, int>(
  (ref, id) => ref.watch(apiClientProvider).getPackage(id),
);

/// Gói đang dùng, gói nối tiếp, gói chờ thanh toán. Trang chủ và các màn gói tập cùng đọc.
final currentMembershipProvider = FutureProvider.autoDispose<CurrentMembership>(
  (ref) => ref.watch(apiClientProvider).getCurrentMembership(),
);

final membershipActionsProvider = Provider<MembershipActions>(
  MembershipActions.new,
);

/// Đăng ký, hủy gói. Xong hay lỗi đều tải lại, vì lỗi thường do dữ liệu trên màn đã cũ.
class MembershipActions {
  MembershipActions(this._ref);

  final Ref _ref;
  Duration _serverOffset = Duration.zero;

  /// Giờ của hệ thống, ước lượng từ lần đăng ký gần nhất: đồng hồ điện thoại có thể sai, còn chế độ demo dùng giờ giả lập.
  DateTime get serverNow => DateTime.now().add(_serverOffset);

  Future<Membership> register(int packageId) async {
    try {
      final membership = await _ref
          .read(apiClientProvider)
          .registerMembership(packageId);
      _serverOffset = membership.createdAt.difference(DateTime.now());
      return membership;
    } finally {
      _reload();
    }
  }

  Future<void> cancel(int membershipId) async {
    try {
      await _ref.read(apiClientProvider).cancelPendingMembership(membershipId);
    } finally {
      _reload();
    }
  }

  void _reload() {
    if (!_ref.mounted) {
      return;
    }
    _ref
      ..invalidate(currentMembershipProvider)
      ..invalidate(packagesProvider)
      ..invalidate(packageProvider);
  }
}
