import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';
import 'package:gym_mobile/core/router/redirect.dart';

void main() {
  SessionState signedIn(RoleCode role) => SignedIn(
    Me(
      userId: 1,
      role: role,
      permissions: const [],
      fullName: 'Người dùng',
      mustChangePassword: false,
    ),
  );
  const paths = [
    Routes.start,
    Routes.login,
    Routes.useWeb,
    Routes.memberHome,
    Routes.memberPassword,
    Routes.trainerToday,
    '/khong-co',
  ];

  /// Nơi thực sự đứng lại khi mở lần lượt từng đường dẫn trong [paths].
  List<String> landing(SessionState state, {bool mustChange = false}) => [
    for (final path in paths)
      redirectFor(state: state, mustChangePassword: mustChange, path: path) ??
          path,
  ];

  test('chưa biết phiên thì mọi đường dẫn đều dừng ở màn chờ', () {
    expect(landing(const SessionUnknown()).toSet(), {Routes.start});
  });

  test('chưa đăng nhập thì chỉ có các màn chào mừng, đăng nhập, đăng ký', () {
    expect(landing(const SignedOut()).toSet(), {Routes.welcome, Routes.login});
    for (final path in [Routes.register, Routes.verifyEmail, Routes.terms]) {
      expect(
        redirectFor(
          state: const SignedOut(),
          mustChangePassword: false,
          path: path,
        ),
        isNull,
      );
      expect(
        redirectFor(
          state: signedIn(RoleCode.member),
          mustChangePassword: false,
          path: path,
        ),
        Routes.memberHome,
      );
    }
  });

  test('Member chỉ ở trong khu vực của mình', () {
    expect(landing(signedIn(RoleCode.member)), [
      Routes.memberHome,
      Routes.memberHome,
      Routes.memberHome,
      Routes.memberHome,
      Routes.memberPassword,
      Routes.memberHome,
      Routes.memberHome,
    ]);
  });

  test('Member dùng mật khẩu tạm chỉ có màn đổi mật khẩu', () {
    expect(landing(signedIn(RoleCode.member), mustChange: true).toSet(), {
      Routes.memberPassword,
    });
  });

  test('Trainer và Admin được mời dùng web, kể cả khi dùng mật khẩu tạm', () {
    for (final mustChange in [false, true]) {
      expect(
        landing(signedIn(RoleCode.trainer), mustChange: mustChange).toSet(),
        {Routes.trainerToday},
      );
      expect(
        landing(signedIn(RoleCode.admin), mustChange: mustChange).toSet(),
        {Routes.useWeb},
      );
    }
  });

  test('chỉ nhận liên kết gym://payment/<mã giao dịch>', () {
    expect(
      paymentLinkOf(Uri.parse('gym://payment/GD300304ABC')),
      '/member/payment/GD300304ABC',
    );
    for (final link in [
      'gym://payment',
      'gym://payment/',
      'gym://payment/a/b',
      'gym://payment/a%2Fb',
      'gym://payment/a%20b',
      'gym://payment/${'a' * 41}',
      'gym://khac/GD-1',
      'https://payment/GD-1',
      '/member/payment/GD-1',
    ]) {
      expect(paymentLinkOf(Uri.parse(link)), isNull, reason: link);
    }
  });

  test('đường dẫn chỉ giống phần đầu thì không được vào', () {
    for (final path in ['/member', '/memberx/home', '/trainer', '//member/']) {
      expect(
        redirectFor(
          state: signedIn(RoleCode.member),
          mustChangePassword: false,
          path: path,
        ),
        Routes.memberHome,
        reason: path,
      );
    }
  });
}
