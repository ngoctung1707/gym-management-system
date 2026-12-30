import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';
import 'package:gym_mobile/main.dart';
import 'package:material_ui/material_ui.dart';

import 'support/fake_backend.dart';

Future<void> settleApp(WidgetTester tester) async {
  for (var i = 0; i < 10; i++) {
    await tester.pump(const Duration(milliseconds: 20));
  }
  await tester.pumpAndSettle();
}

const _current = '/me/memberships/current';

Map<String, Object?> package({
  int id = 2,
  String name = 'Gói 3 tháng',
  int price = 1500000,
  int ptSessionCount = 0,
}) => {
  'id': id,
  'name': name,
  'description': 'Tập trong 90 ngày',
  'durationDays': 90,
  'price': price,
  'ptSessionCount': ptSessionCount,
  'maxFreezeDays': 15,
};

Map<String, Object?> detail({
  String? start = '2030-03-04',
  String? end = '2030-06-01',
  int ptSessionCount = 0,
}) => {
  ...package(ptSessionCount: ptSessionCount),
  'expectedStartDate': start,
  'expectedEndDate': end,
};

Map<String, Object?> membership({
  int id = 7,
  String status = 'PENDING_PAYMENT',
  String name = 'Gói 3 tháng',
  String start = '2030-03-04',
  String end = '2030-06-01',
  String createdAt = '2030-03-04T09:00:00+07:00',
  String deadline = '2030-03-04T09:15:00+07:00',
}) => {
  'id': id,
  'package': package(name: name),
  'status': status,
  'price': 1500000,
  'startDate': start,
  'endDate': end,
  'paymentDeadline': deadline,
  'previousMembershipId': null,
  'cancelReason': null,
  'createdAt': createdAt,
};

void main() {
  late FakeBackend backend;

  /// Nội dung của `getCurrentMembership`, kiểm thử đổi khi cần.
  late Map<String, Object?> current;

  setUp(() {
    current = {};
    backend = FakeBackend();
    backend.handlers[_current] = (_) => json(200, current);
    backend.handlers['/packages'] = (_) => json(200, [
      package(id: 1, name: 'Gói 1 tháng', price: 600000),
      package(),
      package(id: 3, name: 'Gói kèm PT', price: 3900000, ptSessionCount: 8),
    ]);
    backend.handlers['/packages/2'] = (_) => json(200, detail());
  });

  Future<void> open(WidgetTester tester) async {
    await tester.pumpWidget(
      GymApp(
        client: ApiClient(
          baseUrl: 'http://backend/api',
          store: FakeStore()..token = 'refresh-1',
          adapter: backend,
        ),
      ),
    );
    await settleApp(tester);
  }

  Future<void> tap(WidgetTester tester, String text) async {
    final target = find.text(text).last;
    await tester.ensureVisible(target);
    await tester.tap(target);
    await settleApp(tester);
  }

  Finder title(String text) => find.widgetWithText(AppBar, text);

  group('Trang chủ', () {
    testWidgets('chưa có gói thì có lối sang danh sách gói', (tester) async {
      await open(tester);
      expect(find.text('Bạn chưa có gói tập'), findsOneWidget);
      await tap(tester, 'Xem các gói');
      expect(title('Gói tập'), findsOneWidget);
    });

    testWidgets('gói đang dùng: số ngày, buổi PT, gói tiếp theo', (
      tester,
    ) async {
      current = {
        'active': membership(status: 'ACTIVE'),
        'upcoming': membership(
          id: 8,
          status: 'UPCOMING',
          name: 'Gói 6 tháng',
          start: '2030-06-02',
        ),
        'daysLeft': 30,
        'ptBalance': {'total': 8, 'used': 3, 'reserved': 1, 'available': 4},
      };
      await open(tester);
      // Gói kèm PT nhưng chưa được phân công.
      expect(find.textContaining('PT phụ trách'), findsNothing);
      expect(find.text('Đang hiệu lực'), findsOneWidget);
      expect(
        find.text('Đã dùng 60/90 ngày, đến hết 01/06/2030'),
        findsOneWidget,
      );
      expect(find.text('Còn 4/8 buổi PT'), findsOneWidget);
      expect(
        find.text('Gói tiếp theo: Gói 6 tháng, từ 02/06/2030'),
        findsOneWidget,
      );
      // Đã có gói nối tiếp thì backend không cho đăng ký thêm.
      expect(find.text('Gia hạn gói'), findsNothing);
    });

    testWidgets('đã có PT phụ trách thì hiện tên', (tester) async {
      current = {
        'active': membership(status: 'ACTIVE'),
        'daysLeft': 30,
        'ptBalance': {'total': 8, 'used': 0, 'reserved': 0, 'available': 8},
        'trainerName': 'Quang Minh',
      };
      await open(tester);
      expect(find.text('PT phụ trách: Quang Minh'), findsOneWidget);
    });

    testWidgets('sắp hết hạn thì nhắc số ngày còn lại', (tester) async {
      for (final (daysLeft, label) in [
        (8, 'Đang hiệu lực'),
        (7, 'Còn 7 ngày'),
        (0, 'Ngày cuối'),
      ]) {
        current = {
          'active': membership(status: 'ACTIVE'),
          'daysLeft': daysLeft,
        };
        await open(tester);
        expect(find.text(label), findsOneWidget, reason: '$daysLeft');
        expect(find.text('Gia hạn gói'), findsOneWidget);
        await tester.pumpWidget(const SizedBox());
      }
    });

    testWidgets('lỗi thì thử lại được, không tự gọi lại nhiều lần', (
      tester,
    ) async {
      backend.handlers[_current] = (_) => problem(500, 'INTERNAL_ERROR');
      await open(tester);
      await tester.pump(const Duration(seconds: 30));
      expect(find.text('Chưa tải được gói tập'), findsOneWidget);
      expect(backend.count(_current), 1);
      backend.handlers[_current] = (_) => json(200, current);
      await tap(tester, 'Thử lại');
      expect(find.text('Bạn chưa có gói tập'), findsOneWidget);
    });

    testWidgets('mở lại ứng dụng thì tải lại', (tester) async {
      await open(tester);
      current = {'active': membership(status: 'ACTIVE'), 'daysLeft': 1};
      tester.binding
        ..handleAppLifecycleStateChanged(AppLifecycleState.inactive)
        ..handleAppLifecycleStateChanged(AppLifecycleState.resumed);
      await settleApp(tester);
      expect(find.text('Còn 1 ngày'), findsOneWidget);
    });
  });

  group('Danh sách gói', () {
    testWidgets('giá, thời hạn; PT duyệt kế hoạch chỉ ở gói kèm PT; lọc', (
      tester,
    ) async {
      await open(tester);
      await tap(tester, 'Xem các gói');
      expect(find.text('600.000đ'), findsOneWidget);
      expect(find.text('90 ngày'), findsNWidgets(2));
      expect(find.textContaining('được PT duyệt'), findsOneWidget);
      expect(find.textContaining('ảo lưu'), findsNothing);

      await tap(tester, 'Có PT');
      expect(find.text('Gói 1 tháng'), findsNothing);
      expect(find.text('Gói kèm PT'), findsOneWidget);
      await tap(tester, 'Tất cả');
      expect(find.text('Gói 1 tháng'), findsOneWidget);
    });

    testWidgets('rỗng và lỗi mạng', (tester) async {
      backend.handlers['/packages'] = (_) =>
          throw const FormatException('Mất mạng giả');
      await open(tester);
      await tap(tester, 'Xem các gói');
      expect(find.text('Chưa tải được danh sách gói'), findsOneWidget);
      expect(find.textContaining('kiểm tra mạng'), findsOneWidget);
      backend.handlers['/packages'] = (_) => json(200, <Object?>[]);
      await tap(tester, 'Thử lại');
      expect(find.text('Chưa có gói nào đang bán'), findsOneWidget);
    });
  });

  group('Đăng ký', () {
    ResponseBody created() {
      current = {'pending': membership()};
      return json(201, membership());
    }

    Future<void> openDetail(WidgetTester tester) async {
      await open(tester);
      await tap(tester, current.isEmpty ? 'Xem các gói' : 'Gia hạn gói');
      await tap(tester, 'Gói 3 tháng');
      expect(title('Chi tiết gói'), findsOneWidget);
    }

    testWidgets('đăng ký, đếm ngược, hủy; Trang chủ tải lại sau mỗi bước', (
      tester,
    ) async {
      backend.handlers['/me/memberships'] = (_) => created();
      backend.handlers['/me/memberships/7/cancel'] = (_) {
        current = {};
        return json(200, membership(status: 'CANCELLED'));
      };
      await openDetail(tester);
      expect(
        find.text('Nếu đăng ký hôm nay: từ 04/03/2030 đến hết 01/06/2030.'),
        findsOneWidget,
      );
      expect(find.textContaining('PT duyệt'), findsNothing);
      expect(find.textContaining('ảo lưu'), findsNothing);

      await tap(tester, 'Đăng ký gói này');
      expect(jsonDecode(backend.last('/me/memberships').body), {
        'packageId': 2,
      });
      expect(title('Thanh toán'), findsOneWidget);
      expect(find.text('1.500.000đ'), findsOneWidget);
      // Giờ hệ thống là năm 2030, khác hẳn đồng hồ điện thoại.
      expect(find.textContaining(RegExp(r'^1[45]:\d\d$')), findsOneWidget);
      expect(find.text('Hạn thanh toán: 09:15, 04/03/2030'), findsOneWidget);
      expect(
        find.widgetWithText(FilledButton, 'Thanh toán 1.500.000đ'),
        findsOneWidget,
      );

      await tap(tester, 'Hủy gói đang chờ');
      await tap(tester, 'Giữ lại');
      expect(backend.count('/me/memberships/7/cancel'), 0);
      await tap(tester, 'Hủy gói đang chờ');
      await tap(tester, 'Hủy gói');
      expect(title('Hôm nay'), findsOneWidget);
      expect(find.text('Đã hủy gói đang chờ'), findsOneWidget);
      expect(find.text('Bạn chưa có gói tập'), findsOneWidget);
    });

    testWidgets('quay về Trang chủ sau khi đăng ký thì thấy gói đang chờ', (
      tester,
    ) async {
      backend.handlers['/me/memberships'] = (_) => created();
      await openDetail(tester);
      await tap(tester, 'Đăng ký gói này');
      for (var i = 0; i < 3; i++) {
        await tester.tap(find.byType(BackButton).last);
        await settleApp(tester);
      }
      expect(find.text('Chờ thanh toán'), findsOneWidget);
      expect(
        find.text('Giữ gói cho bạn đến 09:15, 04/03/2030'),
        findsOneWidget,
      );
      await tap(tester, 'Xem gói đang chờ');
      expect(title('Thanh toán'), findsOneWidget);
    });

    testWidgets('gia hạn thì nói rõ gói mới nối tiếp gói hiện tại', (
      tester,
    ) async {
      current = {'active': membership(status: 'ACTIVE'), 'daysLeft': 5};
      backend.handlers['/packages/2'] = (_) =>
          json(200, detail(start: '2030-06-02', end: '2030-08-30'));
      await openDetail(tester);
      expect(
        find.text(
          'Gói mới bắt đầu ngay sau khi gói hiện tại hết hạn (01/06/2030).',
        ),
        findsOneWidget,
      );
    });

    testWidgets('đã có gói nối tiếp thì không có nút đăng ký', (tester) async {
      backend.handlers['/packages/2'] = (_) =>
          json(200, detail(start: null, end: null));
      await openDetail(tester);
      expect(find.textContaining('chưa đăng ký thêm được'), findsOneWidget);
      expect(find.text('Đăng ký gói này'), findsNothing);
    });

    testWidgets('gói vừa ngừng bán: báo lỗi, bấm lặp chỉ gửi một lần', (
      tester,
    ) async {
      backend.handlers['/me/memberships'] = (_) async {
        await Future<void>.delayed(const Duration(milliseconds: 50));
        return problem(409, 'PACKAGE_UNAVAILABLE');
      };
      await openDetail(tester);
      final button = find.widgetWithText(FilledButton, 'Đăng ký gói này');
      await tester.ensureVisible(button);
      await tester.tap(button);
      await tester.pump();
      await tester.tap(find.byType(FilledButton));
      await settleApp(tester);
      expect(find.text('Gói tập không còn bán'), findsOneWidget);
      expect(backend.count('/me/memberships'), 1);
    });

    testWidgets('đăng ký trên máy khác rồi: hiện lối sang gói đang chờ', (
      tester,
    ) async {
      backend.handlers['/me/memberships'] = (_) {
        current = {'pending': membership()};
        return problem(409, 'PENDING_MEMBERSHIP_EXISTS');
      };
      await openDetail(tester);
      await tap(tester, 'Đăng ký gói này');
      expect(find.text('Bạn đang có một gói chờ thanh toán'), findsOneWidget);
      await tap(tester, 'Xem gói đang chờ');
      expect(title('Thanh toán'), findsOneWidget);
    });
  });

  group('Hết giờ giữ gói', () {
    /// Đăng ký xong, hạn trả tiền còn [seconds] giây.
    Future<void> register(WidgetTester tester, int seconds) async {
      final pending = membership(
        deadline: DateTime.parse('2030-03-04T09:00:00+07:00')
            .add(Duration(seconds: seconds))
            .toIso8601String(),
      );
      backend.handlers['/me/memberships'] = (_) {
        current = {'pending': pending};
        return json(201, pending);
      };
      await open(tester);
      await tap(tester, 'Xem các gói');
      await tap(tester, 'Gói 3 tháng');
      await tap(tester, 'Đăng ký gói này');
    }

    testWidgets('không tự kết luận: hỏi lại tới khi backend hủy', (
      tester,
    ) async {
      await register(tester, 5);
      final before = backend.count(_current);
      await tester.pump(const Duration(seconds: 2));
      expect(backend.count(_current), before);

      for (var i = 0; i < 5; i++) {
        await tester.pump(const Duration(seconds: 1));
      }
      await settleApp(tester);
      expect(find.textContaining('đang kiểm tra lại'), findsOneWidget);
      expect(find.textContaining('không còn chờ thanh toán'), findsNothing);
      expect(backend.count(_current), before + 1);

      current = {};
      for (var i = 0; i < 11; i++) {
        await tester.pump(const Duration(seconds: 1));
      }
      await settleApp(tester);
      expect(find.text('Gói này không còn chờ thanh toán'), findsOneWidget);
      await tap(tester, 'Về Trang chủ để chọn gói');
      expect(title('Hôm nay'), findsOneWidget);
    });

    testWidgets('trả tiền ở nơi khác rồi thì báo đã thanh toán', (
      tester,
    ) async {
      await register(tester, 2);
      current = {'active': membership(status: 'ACTIVE'), 'daysLeft': 89};
      for (var i = 0; i < 4; i++) {
        await tester.pump(const Duration(seconds: 1));
      }
      await settleApp(tester);
      expect(find.text('Gói đã được thanh toán'), findsOneWidget);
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
    backend.handlers['/me/memberships'] = (_) {
      current = {'pending': membership()};
      return json(201, membership());
    };

    Future<void> check() async {
      await expectLater(tester, meetsGuideline(androidTapTargetGuideline));
      await expectLater(tester, meetsGuideline(labeledTapTargetGuideline));
    }

    current = {
      'active': membership(status: 'ACTIVE'),
      'daysLeft': 5,
      'ptBalance': {'total': 8, 'used': 0, 'reserved': 0, 'available': 8},
    };
    await open(tester);
    await check();
    await tap(tester, 'Gia hạn gói');
    await check();
    await tap(tester, 'Gói 3 tháng');
    await check();
    await tap(tester, 'Đăng ký gói này');
    await check();
    await tap(tester, 'Hủy gói đang chờ');
    await check();
    semantics.dispose();
  });
}
