import 'dart:async';
import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';
import 'package:gym_mobile/features/payment/last_payment_store.dart';
import 'package:gym_mobile/main.dart';
import 'package:material_ui/material_ui.dart';

import 'support/fake_backend.dart';

const _ref = 'GD300304ABCDEFGH23';
const _payment = '/me/payments/$_ref';
const _current = '/me/memberships/current';

class FakeLastPayment implements LastPaymentStore {
  (int, String)? value;
  bool broken = false;

  void _check() => broken ? throw StateError('Kho hỏng') : null;

  @override
  Future<String?> read(int userId) async {
    _check();
    return switch (value) {
      (final owner, final ref) when owner == userId => ref,
      _ => null,
    };
  }

  @override
  Future<void> write(int userId, String transactionRef) async {
    _check();
    value = (userId, transactionRef);
  }

  @override
  Future<void> clear() async {
    _check();
    value = null;
  }
}

Map<String, Object?> membership([String status = 'PENDING_PAYMENT']) => {
  'id': 7,
  'package': {
    'id': 2,
    'name': 'Gói 3 tháng',
    'description': null,
    'durationDays': 90,
    'price': 1500000,
    'ptSessionCount': 0,
    'maxFreezeDays': 0,
  },
  'status': status,
  'price': 1500000,
  'startDate': '2030-03-04',
  'endDate': '2030-06-01',
  'paymentDeadline': '2030-03-04T09:15:00+07:00',
  'createdAt': '2030-03-04T09:00:00+07:00',
};

Map<String, Object?> payment(
  String status, {
  String member = 'PENDING_PAYMENT',
  bool refund = false,
}) => {
  'id': 11,
  'transactionRef': _ref,
  'method': 'VNPAY',
  'status': status,
  'amount': 1500000,
  'originalAmount': 1500000,
  'discountAmount': 0,
  'refundRequired': refund,
  'paidAt': null,
  'createdAt': '2030-03-04T09:01:00+07:00',
  'membership': membership(member),
};

void main() {
  late FakeBackend backend;
  late FakeLastPayment lastPayment;
  late FakeStore tokens;
  late List<Uri> opened;
  late bool canOpen;

  setUp(() {
    backend = FakeBackend();
    lastPayment = FakeLastPayment();
    tokens = FakeStore()..token = 'refresh-1';
    opened = [];
    canOpen = true;
    backend.handlers[_current] = (_) => json(200, {'pending': membership()});
    backend.handlers[_payment] = (_) => json(200, payment('PENDING'));
    backend.handlers['/me/payments'] = (_) => json(201, {
      'paymentId': 11,
      'transactionRef': _ref,
      'paymentUrl': 'https://sandbox.vnpayment.vn/pay?a=1&b=x%20y',
      'amount': 1500000,
      'expiresAt': '2026-12-28T09:13:30+07:00',
    });
  });

  /// Vòng xoay của màn chờ không bao giờ dừng nên không dùng `pumpAndSettle`.
  Future<void> settle(WidgetTester tester) async {
    for (var i = 0; i < 30; i++) {
      await tester.pump(const Duration(milliseconds: 20));
    }
  }

  Future<void> open(WidgetTester tester) async {
    await tester.pumpWidget(
      GymApp(
        client: ApiClient(
          baseUrl: 'http://backend/api',
          store: tokens,
          adapter: backend,
        ),
        lastPayment: lastPayment,
        openPage: (page) async {
          opened.add(page);
          return canOpen;
        },
      ),
    );
    await settle(tester);
  }

  Future<void> tap(WidgetTester tester, String text) async {
    final target = find.text(text).last;
    await tester.ensureVisible(target);
    await tester.tap(target);
    await settle(tester);
  }

  Future<void> openCheckout(WidgetTester tester) async {
    await open(tester);
    await tap(tester, 'Xem gói đang chờ');
  }

  void resume(WidgetTester tester) => tester.binding
    ..handleAppLifecycleStateChanged(AppLifecycleState.inactive)
    ..handleAppLifecycleStateChanged(AppLifecycleState.resumed);

  Finder title(String text) => find.widgetWithText(AppBar, text);

  group('Bấm thanh toán', () {
    testWidgets('mở trang VNPay, lưu mã, chờ rồi hiện kết quả của backend', (
      tester,
    ) async {
      await openCheckout(tester);
      await tap(tester, 'Thanh toán 1.500.000đ');

      expect(jsonDecode(backend.last('/me/payments').body), {
        'membershipId': 7,
        'method': 'VNPAY',
      });
      expect(opened.map((uri) => '$uri'), [
        'https://sandbox.vnpayment.vn/pay?a=1&b=x%20y',
      ]);
      expect(lastPayment.value, (1, _ref));
      expect(find.text('Đang xác nhận thanh toán…'), findsOneWidget);
      expect(find.text(_ref), findsOneWidget);
      expect(find.textContaining('đừng thanh toán lại'), findsOneWidget);

      final before = backend.count(_payment);
      await tester.pump(const Duration(seconds: 2));
      expect(backend.count(_payment), before, reason: 'chưa đủ 3 giây');
      backend.handlers[_payment] = (_) =>
          json(200, payment('SUCCESS', member: 'ACTIVE'));
      await tester.pump(const Duration(seconds: 1));
      await settle(tester);
      expect(find.text('Đăng ký thành công'), findsOneWidget);
      expect(
        find.text('Gói 3 tháng: từ 04/03/2030 đến hết 01/06/2030.'),
        findsOneWidget,
      );

      final after = backend.count(_payment);
      await tester.pump(const Duration(seconds: 10));
      expect(backend.count(_payment), after, reason: 'xong thì thôi hỏi');

      backend.handlers[_current] = (_) =>
          json(200, {'active': membership('ACTIVE'), 'daysLeft': 89});
      await tap(tester, 'Về Trang chủ');
      expect(find.text('Đang hiệu lực'), findsOneWidget);
      expect(find.text('Đang xác nhận thanh toán'), findsNothing);
    });

    testWidgets('bấm lặp chỉ tạo một giao dịch', (tester) async {
      final gate = Completer<void>();
      final reply = backend.handlers['/me/payments']!;
      backend.handlers['/me/payments'] = (call) async {
        await gate.future;
        return reply(call);
      };
      await openCheckout(tester);
      final button = find.byType(FilledButton);
      await tester.ensureVisible(button);
      await tester.tap(button);
      await tester.pump();
      await tester.tap(button);
      await tester.pump();
      gate.complete();
      await settle(tester);
      expect(backend.count('/me/payments'), 1);
      expect(opened, hasLength(1));
    });

    testWidgets('không đủ thời gian: nói phải hủy và đăng ký lại', (
      tester,
    ) async {
      backend.handlers['/me/payments'] = (_) => json(409, {
        'type': 'about:blank',
        'title': 'Lỗi',
        'status': 409,
        'code': 'MEMBERSHIP_NOT_PAYABLE',
        'traceId': 't1',
        'meta': {'reason': 'NOT_ENOUGH_TIME'},
      });
      await openCheckout(tester);
      await tap(tester, 'Thanh toán 1.500.000đ');

      expect(
        find.textContaining('hãy hủy gói rồi đăng ký lại'),
        findsOneWidget,
      );
      expect(find.text('Thanh toán 1.500.000đ'), findsNothing);
      expect(find.text('Hủy gói đang chờ'), findsOneWidget);
      expect(opened, isEmpty);
    });

    testWidgets('gói không còn chờ: báo lỗi và tải lại gói', (tester) async {
      backend.handlers['/me/payments'] = (_) =>
          problem(409, 'MEMBERSHIP_NOT_PAYABLE');
      await openCheckout(tester);
      backend.handlers[_current] = (_) => json(200, <String, Object?>{});
      await tap(tester, 'Thanh toán 1.500.000đ');
      expect(find.text('Gói này không còn chờ thanh toán'), findsOneWidget);
    });

    testWidgets('không mở được trình duyệt thì ở lại và không giữ mã', (
      tester,
    ) async {
      canOpen = false;
      await openCheckout(tester);
      await tap(tester, 'Thanh toán 1.500.000đ');
      expect(find.textContaining('Không mở được trình duyệt'), findsOneWidget);
      expect(title('Thanh toán'), findsOneWidget);
      expect(find.text('Thanh toán 1.500.000đ'), findsOneWidget);
      expect(lastPayment.value, isNull);
    });

    testWidgets('kho bảo mật hỏng vẫn thanh toán được', (tester) async {
      lastPayment.broken = true;
      await openCheckout(tester);
      await tap(tester, 'Thanh toán 1.500.000đ');
      expect(find.text('Đang xác nhận thanh toán…'), findsOneWidget);
    });
  });

  group('Kết quả', () {
    Future<void> openResult(WidgetTester tester) async {
      lastPayment.value = (1, _ref);
      await open(tester);
      await tap(tester, 'Đang xác nhận thanh toán');
    }

    testWidgets('thất bại: còn giữ gói thì trả lại được, nhắc liên hệ quầy', (
      tester,
    ) async {
      await openResult(tester);
      backend.handlers[_payment] = (_) => json(200, payment('FAILED'));
      resume(tester);
      await settle(tester);
      expect(find.text('Thanh toán chưa thành công'), findsOneWidget);
      expect(find.textContaining('09:15, 04/03/2030'), findsOneWidget);
      expect(find.textContaining('liên hệ quầy'), findsOneWidget);
      await tap(tester, 'Thanh toán lại');
      expect(find.text('Thanh toán 1.500.000đ'), findsOneWidget);
    });

    testWidgets('thất bại khi gói đã hủy thì không mời trả lại', (
      tester,
    ) async {
      await openResult(tester);
      backend.handlers[_payment] = (_) =>
          json(200, payment('FAILED', member: 'CANCELLED'));
      resume(tester);
      await settle(tester);
      expect(find.textContaining('không còn được giữ'), findsOneWidget);
      expect(find.text('Thanh toán lại'), findsNothing);
    });

    testWidgets('phải hoàn tiền: không báo đăng ký thành công', (tester) async {
      await openResult(tester);
      backend.handlers[_payment] = (_) =>
          json(200, payment('SUCCESS', member: 'CANCELLED', refund: true));
      resume(tester);
      await settle(tester);
      expect(find.text('Đã nhận tiền, cần hoàn lại'), findsOneWidget);
      expect(find.text('Đăng ký thành công'), findsNothing);
      await tap(tester, 'Về Trang chủ');
      expect(find.text('Có khoản tiền cần hoàn lại'), findsOneWidget);
    });

    testWidgets('mất mạng khi đang chờ: giữ màn, tự hỏi lại', (tester) async {
      await openResult(tester);
      backend.handlers[_payment] = (_) =>
          throw const FormatException('Mất mạng');
      await tester.pump(const Duration(seconds: 3));
      await settle(tester);
      expect(find.text('Đang xác nhận thanh toán…'), findsOneWidget);
      backend.handlers[_payment] = (_) =>
          json(200, payment('SUCCESS', member: 'ACTIVE'));
      await tester.pump(const Duration(seconds: 3));
      await settle(tester);
      expect(find.text('Đăng ký thành công'), findsOneWidget);
    });

    testWidgets('chưa trả tiền thì quay lại được màn thanh toán', (
      tester,
    ) async {
      await openResult(tester);
      await tap(tester, 'Tôi chưa trả tiền');
      expect(find.text('Thanh toán 1.500.000đ'), findsOneWidget);
    });

    testWidgets('nút quay lại của máy về Trang chủ, không thoát ứng dụng', (
      tester,
    ) async {
      await openResult(tester);
      await tester.binding.handlePopRoute();
      await settle(tester);
      expect(title('Hôm nay'), findsOneWidget);
    });
  });

  group('Dải ở Trang chủ', () {
    testWidgets('tự mất khi có kết quả và tải lại gói', (tester) async {
      lastPayment.value = (1, _ref);
      await open(tester);
      expect(find.text('Đang xác nhận thanh toán'), findsOneWidget);

      backend.handlers[_payment] = (_) =>
          json(200, payment('SUCCESS', member: 'ACTIVE'));
      backend.handlers[_current] = (_) =>
          json(200, {'active': membership('ACTIVE'), 'daysLeft': 89});
      await tester.pump(const Duration(seconds: 10));
      await settle(tester);
      expect(find.text('Đang xác nhận thanh toán'), findsNothing);
      expect(find.text('Đang hiệu lực'), findsOneWidget);
    });

    testWidgets('mã của tài khoản khác thì không dùng', (tester) async {
      lastPayment.value = (2, _ref);
      await open(tester);
      expect(find.text('Đang xác nhận thanh toán'), findsNothing);
      expect(backend.count(_payment), 0);
    });

    testWidgets('đăng xuất thì xóa mã', (tester) async {
      lastPayment.value = (1, _ref);
      await open(tester);
      await tap(tester, 'Tài khoản');
      await tap(tester, 'Đăng xuất');
      expect(find.text('Tôi đã có tài khoản'), findsOneWidget);
      expect(lastPayment.value, isNull);
    });

    testWidgets('kho hỏng hoặc không hỏi được thì Trang chủ vẫn dùng được', (
      tester,
    ) async {
      lastPayment.value = (1, _ref);
      backend.handlers[_payment] = (_) => problem(404, 'NOT_FOUND');
      await open(tester);
      expect(find.text('Chờ thanh toán'), findsOneWidget);
      expect(find.text('Đang xác nhận thanh toán'), findsNothing);
    });
  });

  group('Liên kết gym://payment', () {
    Future<void> link(WidgetTester tester, String uri) async {
      await tester.binding.handlePushRoute(uri);
      await settle(tester);
    }

    void launchedBy(WidgetTester tester, String uri) {
      tester.platformDispatcher.defaultRouteNameTestValue = uri;
      addTearDown(tester.platformDispatcher.clearAllTestValues);
    }

    testWidgets('ứng dụng đang mở thì sang màn giao dịch', (tester) async {
      await open(tester);
      await link(tester, 'gym://payment/$_ref');
      expect(find.text('Đang xác nhận thanh toán…'), findsOneWidget);
    });

    testWidgets('ứng dụng đã bị đóng: khôi phục phiên xong mới mở', (
      tester,
    ) async {
      launchedBy(tester, 'gym://payment/$_ref');
      final gate = Completer<void>();
      tokens.readGate = gate.future;
      await open(tester);
      expect(backend.count(_payment), 0);
      gate.complete();
      await settle(tester);
      expect(find.text('Đang xác nhận thanh toán…'), findsOneWidget);
    });

    testWidgets('chưa đăng nhập thì về màn chào mừng', (tester) async {
      launchedBy(tester, 'gym://payment/$_ref');
      tokens.token = null;
      await open(tester);
      expect(find.text('Tôi đã có tài khoản'), findsOneWidget);
      expect(backend.count(_payment), 0);
    });

    testWidgets('đăng xuất rồi thì liên kết cũ không mở lại', (tester) async {
      launchedBy(tester, 'gym://payment/$_ref');
      await open(tester);
      await tap(tester, 'Về Trang chủ');
      await tap(tester, 'Tài khoản');
      await tap(tester, 'Đăng xuất');
      expect(find.text('Tôi đã có tài khoản'), findsOneWidget);
    });

    testWidgets('mã sai dạng hoặc không phải của mình thì không lộ gì', (
      tester,
    ) async {
      await open(tester);
      await link(tester, 'gym://payment/a%2Fb');
      expect(title('Hôm nay'), findsOneWidget);

      backend.handlers['/me/payments/GD-KHAC'] = (_) =>
          problem(404, 'NOT_FOUND');
      await link(tester, 'gym://payment/GD-KHAC');
      expect(find.text('Chưa tải được giao dịch'), findsOneWidget);
      await tester.pump(const Duration(seconds: 10));
      expect(backend.count('/me/payments/GD-KHAC'), 1);
    });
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
    lastPayment.value = (1, _ref);

    Future<void> check() async {
      await expectLater(tester, meetsGuideline(androidTapTargetGuideline));
      await expectLater(tester, meetsGuideline(labeledTapTargetGuideline));
    }

    await open(tester);
    await check();
    await tap(tester, 'Đang xác nhận thanh toán');
    await check();
    for (final body in [
      payment('FAILED'),
      payment('SUCCESS', member: 'ACTIVE'),
      payment('SUCCESS', member: 'CANCELLED', refund: true),
    ]) {
      backend.handlers[_payment] = (_) => json(200, body);
      resume(tester);
      await settle(tester);
      await check();
    }
    semantics.dispose();
  });
}
