import '../api/api.dart';

abstract final class Routes {
  /// Chờ khôi phục phiên.
  static const start = '/';
  static const login = '/login';

  /// Admin đăng nhập trên điện thoại.
  static const useWeb = '/use-web';
  static const memberHome = '/member/home';
  static const memberSchedule = '/member/schedule';
  static const memberCheckIn = '/member/check-in';
  static const memberBody = '/member/body';
  static const memberAccount = '/member/account';
  static const memberPassword = '/member/account/password';
  static const trainerToday = '/trainer/today';
}

/// Nơi phải chuyển tới khi đang mở [path], `null` là được ở lại.
///
/// Địa chỉ mở từ bên ngoài ứng dụng cũng đi qua đây, nên mỗi vai trò chỉ vào được khu vực của mình.
String? redirectFor({
  required SessionState state,
  required bool mustChangePassword,
  required String path,
}) {
  final target = switch (state) {
    SessionUnknown() => Routes.start,
    SignedOut() => Routes.login,
    SignedIn(:final user) => switch (user.role) {
      RoleCode.admin => Routes.useWeb,
      RoleCode.trainer =>
        path.startsWith('/trainer/') ? null : Routes.trainerToday,
      RoleCode.member when mustChangePassword => Routes.memberPassword,
      RoleCode.member => path.startsWith('/member/') ? null : Routes.memberHome,
    },
  };
  return target == path ? null : target;
}
