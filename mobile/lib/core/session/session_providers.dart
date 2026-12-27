import 'package:flutter/foundation.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../api/api.dart';

/// Được gán khi mở ứng dụng, xem `main.dart`.
final apiClientProvider = Provider<ApiClient>(
  (ref) => throw StateError('Chưa gán apiClientProvider'),
);

final sessionStateProvider = Provider<SessionState>((ref) {
  final state = ref.watch(apiClientProvider).session.state;
  state.addListener(ref.invalidateSelf);
  ref.onDispose(() => state.removeListener(ref.invalidateSelf));
  return state.value;
});

/// Người đang đăng nhập, `null` trong lúc đang chuyển sang màn đăng nhập.
final currentUserProvider = Provider<Me?>(
  (ref) => switch (ref.watch(sessionStateProvider)) {
    SignedIn(:final user) => user,
    _ => null,
  },
);

/// Phiên đang có có phải đổi mật khẩu trước không. Báo cho bộ điều hướng khi điều đó đổi.
class PasswordChangeFlag extends ChangeNotifier {
  PasswordChangeFlag(Session session) : _session = session {
    final subscription = session.passwordChangeRequired.listen((_) {
      final state = session.state.value;
      // Gắn vào đúng phiên đang có: báo nhiều lần vẫn là một, phiên mới sau khi đổi mật khẩu thì hết tác dụng.
      if (!identical(_flagged, state)) {
        _flagged = state;
        notifyListeners();
      }
    });
    _cancel = subscription.cancel;
  }

  final Session _session;
  late final Future<void> Function() _cancel;
  SessionState? _flagged;

  bool get value => switch (_session.state.value) {
    final SignedIn state =>
      state.user.mustChangePassword || identical(_flagged, state),
    _ => false,
  };

  @override
  void dispose() {
    _cancel();
    super.dispose();
  }
}

final passwordChangeFlagProvider = Provider<PasswordChangeFlag>((ref) {
  final flag = PasswordChangeFlag(ref.watch(apiClientProvider).session);
  ref.onDispose(flag.dispose);
  return flag;
});
