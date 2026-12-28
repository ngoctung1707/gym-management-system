import 'dart:async';
import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';
import 'package:gym_mobile/core/session/session_providers.dart';
import 'package:gym_mobile/features/account/presentation/password_rules.dart';
import 'package:gym_mobile/main.dart';
import 'package:material_ui/material_ui.dart';

import 'support/fake_backend.dart';

/// `pumpAndSettle` dừng khi không còn khung hình chờ vẽ, trong khi chuỗi gọi API giả có thể vẫn đang chạy.
Future<void> settleApp(WidgetTester tester) async {
  for (var i = 0; i < 10; i++) {
    await tester.pump(const Duration(milliseconds: 20));
  }
  await tester.pumpAndSettle();
}

void main() {
  late FakeBackend backend;
  late FakeStore store;
  late ApiClient client;

  setUp(() {
    backend = FakeBackend();
    store = FakeStore();
  });

  ResponseBody sessionOf(
    int userId, {
    String role = 'MEMBER',
    bool mustChangePassword = false,
  }) {
    backend.valid = 'access-$userId';
    return json(200, {
      'accessToken': backend.valid,
      'accessTokenExpiresAt': '2026-12-27T08:00:00+07:00',
      'refreshToken': 'refresh-$userId',
      'user': {
        ...FakeBackend.me(userId),
        'role': role,
        'mustChangePassword': mustChangePassword,
        'fullName': 'Người số $userId',
        'email': 'nguoi$userId@example.com',
      },
    });
  }

  /// Tạo trong thân bài kiểm thử, không trong `setUp`: hàng đợi của phiên phải thuộc vùng giờ giả của `testWidgets`.
  Widget app() {
    client = ApiClient(
      baseUrl: 'http://backend/api',
      store: store,
      adapter: backend,
    );
    return GymApp(client: client);
  }

  /// Chưa đăng nhập thì đi tiếp từ màn chào mừng sang màn đăng nhập.
  Future<void> toLogin(WidgetTester tester) async {
    final login = find.text('Tôi đã có tài khoản');
    if (login.evaluate().isNotEmpty) {
      await tester.ensureVisible(login);
      await tester.tap(login);
      await settleApp(tester);
    }
  }

  Future<void> open(WidgetTester tester) async {
    await tester.pumpWidget(app());
    await settleApp(tester);
    await toLogin(tester);
  }

  Finder field(String label) => find.descendant(
    of: find.bySemanticsLabel(label),
    matching: find.byType(TextField),
  );

  Future<void> signIn(
    WidgetTester tester, [
    String identifier = 'a@b.vn',
  ]) async {
    await toLogin(tester);
    await tester.enterText(find.byType(TextField).first, identifier);
    await tester.enterText(find.byType(TextField).last, 'mat-khau-1');
    await tester.tap(find.widgetWithText(FilledButton, 'Đăng nhập'));
    await settleApp(tester);
  }

  testWidgets('chưa đăng nhập: có lối đăng ký, không có lối chưa làm', (
    tester,
  ) async {
    await open(tester);
    expect(find.text('Email hoặc số điện thoại'), findsOneWidget);
    expect(find.textContaining('Quên mật khẩu'), findsNothing);
    expect(find.text('Chưa có tài khoản? Đăng ký'), findsOneWidget);
  });

  testWidgets(
    'chữ có sẵn của Flutter là tiếng Việt dù điện thoại dùng tiếng Anh',
    (tester) async {
      tester.platformDispatcher.localesTestValue = const [Locale('en', 'US')];
      addTearDown(tester.platformDispatcher.clearAllTestValues);
      await open(tester);
      final identifier = find.byType(TextField).first;
      await tester.enterText(identifier, 'nguoitap');
      await tester.longPress(identifier);
      await settleApp(tester);
      expect(find.text('Chọn tất cả'), findsOneWidget);
      expect(find.text('Select all'), findsNothing);
    },
  );

  testWidgets('đang khôi phục phiên thì chỉ có khung giữ chỗ', (tester) async {
    store.token = 'refresh-1';
    final gate = Completer<void>();
    backend.handlers['/auth/refresh'] = (_) async {
      await gate.future;
      return sessionOf(1);
    };
    await tester.pumpWidget(app());
    await tester.pump(const Duration(milliseconds: 100));
    expect(find.text('Trang chủ'), findsNothing);
    expect(find.text('Email hoặc số điện thoại'), findsNothing);
    gate.complete();
    await settleApp(tester);
    expect(find.text('Trang chủ'), findsOneWidget);
  });

  testWidgets('mất mạng lúc mở: thử lại được, không đăng xuất', (tester) async {
    store.token = 'refresh-1';
    backend.handlers['/auth/refresh'] = (_) =>
        throw const FormatException('Mất mạng giả');
    await open(tester);
    expect(find.textContaining('Không kết nối được'), findsOneWidget);
    expect(store.token, 'refresh-1');

    backend.handlers['/auth/refresh'] = (_) => sessionOf(1);
    await tester.tap(find.text('Thử lại'));
    await settleApp(tester);
    expect(find.text('Trang chủ'), findsOneWidget);
  });

  testWidgets('Member đăng nhập, đi qua 5 tab và đăng xuất', (tester) async {
    backend.handlers['/auth/login'] = (_) => sessionOf(1);
    await open(tester);
    await signIn(tester, ' 0912345678 ');
    final sent = jsonDecode(backend.last('/auth/login').body) as Map;
    expect(sent['identifier'], '0912345678');

    for (final (tab, title) in [
      ('Lịch tập', 'Lịch tập'),
      ('Check-in', 'Check-in'),
      ('Cơ thể', 'Cơ thể'),
      ('Trang chủ', 'Hôm nay'),
      ('Tài khoản', 'Tài khoản'),
    ]) {
      await tester.tap(find.text(tab).last);
      await settleApp(tester);
      expect(find.widgetWithText(AppBar, title), findsOneWidget);
    }
    expect(find.text('Người số 1'), findsOneWidget);
    await tester.tap(find.text('Đăng xuất'));
    await settleApp(tester);
    expect(find.text('Tôi đã có tài khoản'), findsOneWidget);
    expect(store.token, isNull);
  });

  testWidgets('Admin và Trainer được mời dùng web, đăng xuất được', (
    tester,
  ) async {
    backend.handlers['/auth/login'] = (_) => sessionOf(1, role: 'ADMIN');
    await open(tester);
    await signIn(tester);
    expect(find.textContaining('Tài khoản quản trị'), findsOneWidget);
    await tester.tap(find.text('Đăng xuất'));
    await settleApp(tester);

    backend.handlers['/auth/login'] = (_) => sessionOf(2, role: 'TRAINER');
    await signIn(tester);
    expect(find.textContaining('Trainer Portal'), findsOneWidget);
  });

  testWidgets('để trống thì báo ở từng ô, không gọi API', (tester) async {
    await open(tester);
    await tester.tap(find.widgetWithText(FilledButton, 'Đăng nhập'));
    await settleApp(tester);
    expect(find.text('Hãy nhập email hoặc số điện thoại'), findsOneWidget);
    expect(find.text('Hãy nhập mật khẩu'), findsOneWidget);
    expect(backend.count('/auth/login'), 0);
  });

  testWidgets('sai mật khẩu: câu dễ hiểu, bấm lặp chỉ gửi một lần', (
    tester,
  ) async {
    final gate = Completer<void>();
    backend.handlers['/auth/login'] = (_) async {
      await gate.future;
      return problem(401, 'INVALID_CREDENTIALS');
    };
    await open(tester);
    await tester.enterText(find.byType(TextField).first, 'a@b.vn');
    await tester.enterText(find.byType(TextField).last, 'sai');
    for (var i = 0; i < 3; i++) {
      await tester.tap(find.byType(FilledButton));
      await tester.pump();
    }
    expect(find.text('Đang xử lý…'), findsOneWidget);
    gate.complete();
    await settleApp(tester);
    expect(find.text('Tài khoản hoặc mật khẩu không đúng'), findsOneWidget);
    expect(backend.count('/auth/login'), 1);
  });

  testWidgets('mật khẩu tạm: phải đổi xong mới vào được ứng dụng', (
    tester,
  ) async {
    backend.handlers['/auth/login'] = (_) =>
        sessionOf(1, mustChangePassword: true);
    await open(tester);
    await signIn(tester);
    expect(find.widgetWithText(AppBar, 'Đổi mật khẩu'), findsOneWidget);
    expect(find.byType(BackButton), findsNothing);

    Future<void> save(String current, String next, String confirm) async {
      final fields = find.byType(TextField);
      await tester.enterText(fields.at(0), current);
      await tester.enterText(fields.at(1), next);
      await tester.enterText(fields.at(2), confirm);
      await tester.tap(find.text('Lưu mật khẩu mới'));
      await settleApp(tester);
    }

    await save('mat-khau-tam', 'ngan', 'khac');
    expect(find.text('Mật khẩu mới cần từ 8 ký tự'), findsOneWidget);
    expect(find.text('Hai lần nhập chưa giống nhau'), findsOneWidget);
    expect(backend.count('/auth/password/change'), 0);

    backend.handlers['/auth/password/change'] = (_) =>
        problem(422, 'CURRENT_PASSWORD_WRONG');
    await save('sai', 'mat-khau-moi', 'mat-khau-moi');
    expect(find.text('Mật khẩu hiện tại không đúng'), findsOneWidget);

    backend.handlers['/auth/password/change'] = (_) => sessionOf(1);
    await save('mat-khau-tam', 'mat-khau-moi', 'mat-khau-moi');
    expect(find.text('Trang chủ'), findsOneWidget);
    expect(find.textContaining('Đã đổi mật khẩu'), findsOneWidget);
  });

  testWidgets('backend báo phải đổi mật khẩu nhiều lần: mở đúng một màn', (
    tester,
  ) async {
    store.token = 'refresh-1';
    backend.handlers['/auth/refresh'] = (_) => sessionOf(1);
    await open(tester);
    for (var i = 0; i < 3; i++) {
      client.session.notifyPasswordChangeRequired();
    }
    await settleApp(tester);
    expect(find.widgetWithText(AppBar, 'Đổi mật khẩu'), findsOneWidget);
    expect(find.text('Trang chủ'), findsNothing);
  });

  testWidgets('đăng xuất thì dữ liệu đã tải của người trước bị xóa hết', (
    tester,
  ) async {
    final loaded = FutureProvider<String>(
      (ref) async => (await ref.watch(apiClientProvider).getMe()).fullName,
    );
    backend.handlers['/me'] = (call) =>
        json(200, {...FakeBackend.me(1), 'fullName': 'Dữ liệu ${call.token}'});
    store.token = 'refresh-1';
    backend.handlers['/auth/refresh'] = (_) => sessionOf(1);
    await open(tester);
    ProviderContainer container() => ProviderScope.containerOf(
      tester.element(find.byType(MaterialApp)),
      listen: false,
    );
    final before = container();
    expect(await tester.runAsync(() => before.read(loaded.future)), isNotNull);
    final cached = MemoryImage(base64Decode(_pixel));
    await tester.runAsync(
      () => precacheImage(cached, tester.element(find.byType(MaterialApp))),
    );
    expect(imageCache.currentSize, 1);

    await tester.tap(find.text('Tài khoản'));
    await settleApp(tester);
    await tester.tap(find.text('Đăng xuất'));
    await settleApp(tester);
    expect(imageCache.currentSize, 0);

    backend.handlers['/auth/login'] = (_) => sessionOf(2);
    await signIn(tester);
    expect(find.widgetWithText(AppBar, 'Hôm nay'), findsOneWidget);
    final after = container();
    expect(after, isNot(same(before)));
    expect(
      await tester.runAsync(() => after.read(loaded.future)),
      'Dữ liệu access-2',
    );
  });

  testWidgets('đạt yêu cầu trợ năng của Android, kể cả khi chữ phóng to', (
    tester,
  ) async {
    final semantics = tester.ensureSemantics();
    tester.view.physicalSize = const Size(360, 740);
    tester.view.devicePixelRatio = 1;
    tester.platformDispatcher.textScaleFactorTestValue = 2;
    addTearDown(tester.view.reset);
    addTearDown(tester.platformDispatcher.clearAllTestValues);

    Future<void> check() async {
      await expectLater(tester, meetsGuideline(androidTapTargetGuideline));
      await expectLater(tester, meetsGuideline(labeledTapTargetGuideline));
    }

    backend.handlers['/auth/login'] = (_) => sessionOf(1);
    await open(tester);
    await check();
    expect(field('Mật khẩu'), findsOneWidget);
    await signIn(tester);
    await check();
    await tester.tap(find.bySemanticsLabel('Tài khoản'));
    await settleApp(tester);
    await check();
    semantics.dispose();
  });

  test('quy tắc mật khẩu mới giống backend', () {
    String? check(String next) => newPasswordError(next, 'mat-khau-cu');
    expect(check('1234567'), contains('từ 8 ký tự'));
    expect(check('😀' * 7), contains('từ 8 ký tự'));
    expect(check('a' * 73), contains('quá dài'));
    expect(check('ộ' * 25), contains('quá dài'));
    expect(check('mat-khau-cu'), contains('phải khác'));
    for (final ok in ['12345678', '😀' * 8, 'a' * 72, 'ộ' * 24]) {
      expect(check(ok), isNull);
    }
  });
}

/// Ảnh PNG 1 × 1.
const _pixel =
    'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==';
