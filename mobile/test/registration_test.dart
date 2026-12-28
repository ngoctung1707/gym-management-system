import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';
import 'package:gym_mobile/core/widgets/date_field.dart';
import 'package:gym_mobile/features/auth/presentation/registration_rules.dart';
import 'package:gym_mobile/main.dart';
import 'package:material_ui/material_ui.dart';

import 'support/fake_backend.dart';

/// UC-AUTH-01, UC-AUTH-09 và mục đổi mật khẩu trong tab Tài khoản.
void main() {
  late FakeBackend backend;
  late FakeStore store;

  setUp(() {
    backend = FakeBackend();
    store = FakeStore();
    backend.handlers['/auth/register'] = (_) => otpSent();
    backend.handlers['/auth/otp/resend'] = (_) => otpSent();
    backend.handlers['/auth/register/verify'] = (_) => backend.issue();
  });

  /// Chuỗi gọi API giả cần vài lượt mới chạy hết, xem `app_test.dart`.
  Future<void> settle(WidgetTester tester) async {
    for (var i = 0; i < 10; i++) {
      await tester.pump(const Duration(milliseconds: 20));
    }
    await tester.pumpAndSettle();
  }

  Future<void> open(WidgetTester tester) async {
    // Màn cao để mọi ô đều nằm trong khung nhìn.
    tester.view.physicalSize = const Size(400, 1400);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.reset);
    await tester.pumpWidget(
      GymApp(
        client: ApiClient(
          baseUrl: 'http://backend/api',
          store: store,
          adapter: backend,
        ),
      ),
    );
    await settle(tester);
  }

  Future<void> tap(WidgetTester tester, Finder target) async {
    await tester.ensureVisible(target);
    await tester.tap(target);
    await settle(tester);
  }

  Finder field(String label) => find.descendant(
    of: find.bySemanticsLabel(label),
    matching: find.byType(TextField),
  );

  Future<void> enter(WidgetTester tester, String label, String value) =>
      tester.enterText(field(label), value);

  Future<void> pickDate(WidgetTester tester, String date) async {
    await tap(tester, find.byType(DateField));
    await tester.enterText(
      find.descendant(
        of: find.byType(DatePickerDialog),
        matching: find.byType(TextField),
      ),
      date,
    );
    await tap(tester, find.text('Chọn'));
  }

  Future<void> fill(WidgetTester tester, {String born = '17/05/2000'}) async {
    await tap(tester, find.text('Tạo tài khoản'));
    await enter(tester, 'Họ và tên', ' Nguyễn Thu Hà ');
    await enter(tester, 'Email', ' Ha@Example.com ');
    await enter(tester, 'Số điện thoại', '0912 345 678');
    await enter(tester, 'Mật khẩu', 'mat-khau-1');
    await tap(tester, find.text('Nữ'));
    await pickDate(tester, born);
    await tap(tester, find.byType(Checkbox));
  }

  Future<void> submit(WidgetTester tester) =>
      tap(tester, find.widgetWithText(FilledButton, 'Tiếp tục'));

  Future<void> confirm(WidgetTester tester, String code) async {
    await enter(tester, 'Mã xác thực', code);
    await tap(tester, find.widgetWithText(FilledButton, 'Xác nhận'));
  }

  Map<String, Object?> body(String path) =>
      jsonDecode(backend.last(path).body) as Map<String, Object?>;

  testWidgets('chào mừng → đăng ký → nhập mã → trang chủ', (tester) async {
    await open(tester);
    await fill(tester);
    await submit(tester);

    expect(body('/auth/register'), {
      'fullName': 'Nguyễn Thu Hà',
      'email': 'ha@example.com',
      'phone': '0912345678',
      'password': 'mat-khau-1',
      'gender': 'FEMALE',
      'dateOfBirth': '2000-05-17',
      'acceptTerms': true,
    });
    expect(find.textContaining('h***@example.com'), findsOneWidget);

    await confirm(tester, '012345');
    expect(body('/auth/register/verify')['email'], 'ha@example.com');
    expect(body('/auth/register/verify')['code'], '012345');
    expect(
      backend.last('/auth/register/verify').headers['X-Client-Type'],
      'mobile',
    );
    expect(find.text('Trang chủ'), findsOneWidget);
    expect(store.token, 'refresh-1');
  });

  testWidgets(
    'để trống: báo từng ô, không gọi API; ô đồng ý không đánh dấu sẵn',
    (tester) async {
      await open(tester);
      await tap(tester, find.text('Tạo tài khoản'));
      expect(tester.widget<Checkbox>(find.byType(Checkbox)).value, isFalse);
      await submit(tester);

      for (final message in [
        'Hãy nhập họ và tên',
        'Email chưa đúng, ví dụ ten@example.com',
        'Số điện thoại gồm 10 chữ số, bắt đầu bằng 0',
        'Mật khẩu cần từ 8 ký tự',
        'Hãy chọn giới tính',
        'Hãy chọn ngày sinh',
        'Bạn cần đồng ý để tạo tài khoản',
      ]) {
        expect(find.text(message), findsOneWidget, reason: message);
      }
      expect(backend.count('/auth/register'), 0);
    },
  );

  testWidgets('chưa đủ 18 tuổi: hướng dẫn đến quầy, không gửi form', (
    tester,
  ) async {
    await open(tester);
    await fill(tester, born: '01/01/${DateTime.now().year - 16}');
    await submit(tester);
    expect(find.textContaining('đến quầy để được hỗ trợ'), findsOneWidget);
    expect(backend.count('/auth/register'), 0);
  });

  for (final (status, code, message) in [
    (409, 'EMAIL_TAKEN', 'Email đã được sử dụng'),
    (409, 'PHONE_TAKEN', 'Số điện thoại đã được sử dụng'),
    (422, 'UNDER_AGE_APP', 'đến quầy để được hỗ trợ'),
    (503, 'EMAIL_UNAVAILABLE', 'Chưa gửi được email'),
  ]) {
    testWidgets('đăng ký gặp $code: câu dễ hiểu, giữ nguyên form', (
      tester,
    ) async {
      backend.handlers['/auth/register'] = (_) => problem(status, code);
      await open(tester);
      await fill(tester);
      await submit(tester);
      expect(find.textContaining(message), findsOneWidget);
      expect(find.text(' Ha@Example.com '), findsOneWidget);
      expect(find.text('Nhập mã đã gửi'), findsNothing);
    });
  }

  testWidgets('mất phản hồi rồi gửi lại gặp RATE_LIMITED: có lối nhập mã', (
    tester,
  ) async {
    backend.handlers['/auth/register'] = (_) =>
        throw const FormatException('Mất mạng giả');
    await open(tester);
    await fill(tester);
    await submit(tester);
    expect(find.textContaining('Không kết nối được'), findsOneWidget);

    backend.handlers['/auth/register'] = (_) => problem(429, 'RATE_LIMITED');
    await submit(tester);
    await tap(tester, find.text('Nhập mã đã gửi'));
    await confirm(tester, '123456');
    expect(body('/auth/register/verify')['email'], 'ha@example.com');
    expect(find.text('Trang chủ'), findsOneWidget);
  });

  testWidgets('mã sai, hết hạn, quá số lần: ba câu khác nhau', (tester) async {
    await open(tester);
    await fill(tester);
    await submit(tester);
    await confirm(tester, '123');
    expect(find.text('Mã gồm 6 chữ số'), findsOneWidget);
    expect(backend.count('/auth/register/verify'), 0);

    for (final (status, code, message) in [
      (422, 'OTP_INVALID', 'Mã xác thực không đúng'),
      (422, 'OTP_EXPIRED', 'Mã xác thực đã hết hạn'),
      (429, 'OTP_TOO_MANY_ATTEMPTS', 'nhập sai quá số lần cho phép'),
    ]) {
      backend.handlers['/auth/register/verify'] = (_) => problem(status, code);
      await confirm(tester, '123456');
      expect(find.textContaining(message), findsOneWidget);
    }
  });

  testWidgets('gửi lại mã: đếm ngược hết mới bấm được, xong thì đếm lại', (
    tester,
  ) async {
    await open(tester);
    await fill(tester);
    await submit(tester);
    final resend = find.byKey(const ValueKey('resend'));
    bool enabled() => tester
        .widget<TextButton>(
          find.descendant(of: resend, matching: find.byType(TextButton)),
        )
        .enabled;

    expect(find.textContaining('Gửi lại mã sau'), findsOneWidget);
    expect(enabled(), isFalse);
    await tester.pump(const Duration(seconds: 61));
    expect(enabled(), isTrue);

    await enter(tester, 'Mã xác thực', '111111');
    await tap(tester, resend);
    expect(body('/auth/otp/resend'), {'email': 'ha@example.com'});
    expect(find.text('111111'), findsNothing);
    expect(enabled(), isFalse);
  });

  /// Đồng hồ điện thoại sai thì không được khóa nút gửi lại lâu hơn 60 giây.
  testWidgets('đồng hồ điện thoại chậm: vẫn chỉ đếm tối đa 60 giây', (
    tester,
  ) async {
    backend.handlers['/auth/register'] = (_) =>
        otpSent(resendIn: const Duration(hours: 3));
    await open(tester);
    await fill(tester);
    await submit(tester);
    expect(find.text('Gửi lại mã sau 01:00'), findsOneWidget);
  });

  for (final identifier in ['ha@example.com', '0912345678']) {
    testWidgets(
      'đăng nhập bằng $identifier khi chưa xác thực: xác thực tiếp được',
      (tester) async {
        backend.handlers['/auth/login'] = (_) =>
            problem(403, 'ACCOUNT_NOT_VERIFIED');
        await open(tester);
        await tap(tester, find.text('Tôi đã có tài khoản'));
        await enter(tester, 'Email hoặc số điện thoại', identifier);
        await enter(tester, 'Mật khẩu', 'mat-khau-1');
        await tap(tester, find.widgetWithText(FilledButton, 'Đăng nhập'));
        await tap(tester, find.text('Xác thực email'));

        final prefilled = identifier.contains('@');
        expect(
          find.text('ha@example.com'),
          prefilled ? findsOne : findsNothing,
        );
        if (!prefilled) {
          await enter(tester, 'Email', 'ha@example.com');
        }
        await tap(tester, find.text('Gửi mã'));
        expect(body('/auth/otp/resend'), {'email': 'ha@example.com'});
        await confirm(tester, '123456');
        expect(find.text('Trang chủ'), findsOneWidget);
      },
    );
  }

  testWidgets('xin mã ngay sau lần gửi trước: vẫn nhập được mã đã có', (
    tester,
  ) async {
    backend.handlers['/auth/login'] = (_) =>
        problem(403, 'ACCOUNT_NOT_VERIFIED');
    backend.handlers['/auth/otp/resend'] = (_) => problem(429, 'RATE_LIMITED');
    await open(tester);
    await tap(tester, find.text('Tôi đã có tài khoản'));
    await enter(tester, 'Email hoặc số điện thoại', 'ha@example.com');
    await enter(tester, 'Mật khẩu', 'mat-khau-1');
    await tap(tester, find.widgetWithText(FilledButton, 'Đăng nhập'));
    await tap(tester, find.text('Xác thực email'));
    await tap(tester, find.text('Gửi mã'));
    await confirm(tester, '123456');
    expect(find.text('Trang chủ'), findsOneWidget);
  });

  testWidgets('đọc được điều khoản mà không mất chữ đang nhập', (tester) async {
    await open(tester);
    await fill(tester);
    await tap(tester, find.text('Đọc Điều khoản và Chính sách quyền riêng tư'));
    for (final text in [
      'chỉ được thu khi bạn đồng ý riêng',
      'yêu cầu xóa bất cứ lúc nào tại quầy',
      'Nhà cung cấp AI có thể dùng dữ liệu không định danh này',
      'không gửi họ tên',
      'đồ án tốt nghiệp',
      'không thay cho tư vấn y tế',
    ]) {
      expect(find.textContaining(text), findsOneWidget, reason: text);
    }
    await tap(tester, find.byType(BackButton));
    expect(find.text('0912 345 678'), findsOneWidget);
  });

  testWidgets('tab Tài khoản: đổi mật khẩu tự nguyện rồi quay lại', (
    tester,
  ) async {
    store.token = 'refresh-1';
    await open(tester);
    await tap(tester, find.text('Tài khoản'));
    await tap(tester, find.text('Đổi mật khẩu'));
    expect(find.textContaining('mật khẩu tạm'), findsNothing);
    expect(find.text('Đăng xuất'), findsNothing);
    await tap(tester, find.byType(BackButton));
    expect(find.widgetWithText(AppBar, 'Tài khoản'), findsOneWidget);

    await tap(tester, find.text('Đổi mật khẩu'));
    await enter(tester, 'Mật khẩu hiện tại', 'mat-khau-1');
    await enter(tester, 'Mật khẩu mới', 'mat-khau-2');
    await enter(tester, 'Nhập lại mật khẩu mới', 'mat-khau-2');
    await tap(tester, find.text('Lưu mật khẩu mới'));
    expect(find.widgetWithText(AppBar, 'Tài khoản'), findsOneWidget);
    expect(find.textContaining('Đã đổi mật khẩu'), findsOneWidget);
    expect(store.token, 'refresh-2');
  });

  testWidgets('các màn mới đạt yêu cầu trợ năng khi chữ phóng to', (
    tester,
  ) async {
    final semantics = tester.ensureSemantics();
    tester.platformDispatcher.textScaleFactorTestValue = 2;
    addTearDown(tester.platformDispatcher.clearAllTestValues);
    Future<void> check() async {
      expect(tester.takeException(), isNull);
      await expectLater(tester, meetsGuideline(androidTapTargetGuideline));
      await expectLater(tester, meetsGuideline(labeledTapTargetGuideline));
    }

    await open(tester);
    tester.view.physicalSize = const Size(360, 740);
    await settle(tester);
    await check();
    await fill(tester);
    await check();
    await submit(tester);
    await check();
    semantics.dispose();
  });

  test('chuẩn hóa SĐT, email và tính tuổi giống backend', () {
    expect(normalizePhone('+84 912-345.678'), '0912345678');
    expect(phoneError('091234567'), isNotNull);
    expect(phoneError('0912345678'), isNull);
    for (final bad in ['', 'a@b', 'a b@c.vn', 'a@c.vn,b@c.vn']) {
      expect(emailError(bad), isNotNull, reason: bad);
    }
    expect(emailError('ten.ho+1@example.com'), isNull);

    bool adult(DateTime born, DateTime today) => isAdult(born, today);
    expect(adult(DateTime(2008, 12, 28), DateTime(2026, 12, 27)), isFalse);
    expect(adult(DateTime(2008, 12, 28), DateTime(2026, 12, 28)), isTrue);
    expect(adult(DateTime(2008, 2, 29), DateTime(2026, 2, 28)), isFalse);
    expect(adult(DateTime(2008, 2, 29), DateTime(2026, 3, 1)), isTrue);
  });
}

ResponseBody otpSent({Duration resendIn = const Duration(seconds: 60)}) {
  final now = DateTime.now().toUtc();
  return json(202, {
    'maskedEmail': 'h***@example.com',
    'expiresAt': now.add(const Duration(minutes: 5)).toIso8601String(),
    'resendAfter': now.add(resendIn).toIso8601String(),
  });
}
