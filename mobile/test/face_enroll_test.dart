import 'dart:convert';
import 'dart:io';
import 'dart:typed_data';

import 'package:dio/dio.dart' show ResponseBody;
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';
import 'package:gym_mobile/features/check_in/face_camera.dart';
import 'package:gym_mobile/main.dart';
import 'package:material_ui/material_ui.dart';

import 'support/fake_backend.dart';

const _face = '/me/face-data';

class FakeCamera implements FaceCamera {
  final events = <String>[];
  Object? openError;
  Object? captureError;

  @override
  Future<void> open() async {
    events.add('mở');
    if (openError case final error?) throw error;
  }

  @override
  Widget preview() => const SizedBox(height: 400);

  @override
  Future<Uint8List> capture() async {
    events.add('chụp');
    if (captureError case final error?) throw error;
    return utf8.encode('anh-so-${events.where((e) => e == 'chụp').length}');
  }

  @override
  Future<void> close() async => events.add('đóng');
}

void main() {
  late FakeBackend backend;
  late FakeCamera camera;
  late bool enrolled;

  setUp(() {
    camera = FakeCamera();
    enrolled = false;
    backend = FakeBackend();
    backend.handlers[_face] = (call) {
      if (call.body.isNotEmpty) enrolled = true;
      return json(call.body.isEmpty ? 200 : 201, {
        'enrolled': enrolled,
        'enrolledAt': enrolled ? '2026-12-30T11:02:00Z' : null,
        'sampleCount': enrolled ? 3 : 0,
      });
    };
  });

  void replyToImages(ResponseBody Function() reply) {
    final normal = backend.handlers[_face]!;
    backend.handlers[_face] = (call) =>
        call.body.isEmpty ? normal(call) : reply();
  }

  int sent() => backend.calls
      .where((call) => call.path == _face && call.body.isNotEmpty)
      .length;

  Future<void> tap(WidgetTester tester, String text) async {
    final target = find.text(text).last;
    await tester.ensureVisible(target);
    await tester.pumpAndSettle();
    await tester.tap(target);
    await tester.pumpAndSettle();
  }

  Future<void> openTab(WidgetTester tester) async {
    await tester.pumpWidget(
      GymApp(
        client: ApiClient(
          baseUrl: 'http://backend/api',
          store: FakeStore()..token = 'refresh-1',
          adapter: backend,
        ),
        faceCamera: () => camera,
      ),
    );
    await tester.pumpAndSettle();
    await tap(tester, 'Check-in');
  }

  Future<void> openCamera(WidgetTester tester) async {
    await openTab(tester);
    await tap(tester, 'Đăng ký khuôn mặt');
    await tester.tap(find.byType(Checkbox));
    await tap(tester, 'Tiếp tục');
  }

  Future<void> takeThree(WidgetTester tester) async {
    for (var i = 0; i < 3; i++) {
      await tap(tester, 'Chụp');
    }
  }

  testWidgets('ô đồng ý không đánh dấu sẵn, chưa đồng ý thì không mở camera', (
    tester,
  ) async {
    await openTab(tester);
    expect(find.text('Bạn chưa đăng ký khuôn mặt'), findsOneWidget);
    await tap(tester, 'Đăng ký khuôn mặt');
    expect(tester.widget<Checkbox>(find.byType(Checkbox)).value, isFalse);
    expect(
      find.textContaining('Hệ thống không lưu ảnh. Tôi có thể yêu cầu xóa'),
      findsOneWidget,
    );

    await tap(tester, 'Tiếp tục');
    expect(find.text(describeCode('CONSENT_REQUIRED')), findsOneWidget);
    expect(camera.events, isEmpty);

    // Không đồng ý vẫn dùng tiếp được ứng dụng.
    await tap(tester, 'Để sau');
    expect(find.text('Cách check-in tại phòng tập'), findsOneWidget);
    expect(sent(), 0);
  });

  testWidgets('đủ ba ảnh mới gửi, xong thì tab Check-in hiện đã đăng ký', (
    tester,
  ) async {
    await openCamera(tester);
    expect(find.text('Ảnh 1/3: Nhìn thẳng vào camera'), findsOneWidget);
    await tap(tester, 'Chụp');
    await tap(tester, 'Chụp');
    expect(sent(), 0);
    await tap(tester, 'Chụp');

    expect(sent(), 1);
    final body = backend.calls
        .lastWhere((call) => call.path == _face && call.body.isNotEmpty)
        .body;
    expect(body, contains('name="consentAccepted"\r\n\r\ntrue'));
    expect('name="images"'.allMatches(body), hasLength(3));
    for (final image in ['anh-so-1', 'anh-so-2', 'anh-so-3']) {
      expect(body, contains(image));
    }
    expect(find.text('Đã đăng ký khuôn mặt'), findsWidgets);
    expect(find.text('Chụp lại'), findsOneWidget);
    expect(camera.events.last, 'đóng');
  });

  for (final (code, status, meta, message) in [
    ('FACE_NOT_DETECTED', 422, {'faceCount': 0}, 'Không thấy khuôn mặt'),
    ('FACE_NOT_DETECTED', 422, {'faceCount': 2}, 'nhiều hơn một người'),
    ('FACE_LOW_QUALITY', 422, null, 'Ảnh mờ hoặc thiếu sáng'),
    ('FACE_MISMATCH', 422, null, 'không cùng một người'),
    ('FILE_INVALID', 422, null, 'Tệp sai định dạng'),
    ('FACE_ALREADY_REGISTERED', 409, null, 'đã được đăng ký ở tài khoản khác'),
  ]) {
    testWidgets('$code ${meta ?? ''}: nói rõ lý do rồi chụp lại từ ảnh đầu', (
      tester,
    ) async {
      replyToImages(
        () => json(status, {
          'type': 'about:blank',
          'title': code,
          'status': status,
          'code': code,
          'traceId': 't1',
          'meta': ?meta,
        }),
      );
      await openCamera(tester);
      await takeThree(tester);
      expect(find.textContaining(message), findsOneWidget);
      expect(find.textContaining('Ảnh 1/3'), findsOneWidget);
      expect(find.text('Chụp'), findsOneWidget);
    });
  }

  testWidgets('nhận diện gián đoạn thì giữ ảnh, gửi lại không phải chụp', (
    tester,
  ) async {
    final normal = backend.handlers[_face]!;
    replyToImages(() => problem(503, 'FACE_SERVICE_UNAVAILABLE'));
    await openCamera(tester);
    await takeThree(tester);
    expect(find.textContaining('tạm gián đoạn'), findsOneWidget);

    backend.handlers[_face] = normal;
    await tap(tester, 'Gửi lại');
    expect(sent(), 2);
    expect(camera.events.where((event) => event == 'chụp'), hasLength(3));
    expect(find.text('Chụp lại'), findsOneWidget);
  });

  testWidgets(
    'từ chối quyền camera thì chỉ cách cấp, quay lại từ Cài đặt thì tự mở lại',
    (tester) async {
      camera.openError = const CameraDenied();
      await openCamera(tester);
      expect(
        find.textContaining('Hãy mở Cài đặt của điện thoại'),
        findsOneWidget,
      );
      expect(find.text('Chụp'), findsNothing);

      camera.openError = null;
      tester.binding
        ..handleAppLifecycleStateChanged(AppLifecycleState.inactive)
        ..handleAppLifecycleStateChanged(AppLifecycleState.hidden)
        ..handleAppLifecycleStateChanged(AppLifecycleState.inactive)
        ..handleAppLifecycleStateChanged(AppLifecycleState.resumed);
      await tester.pumpAndSettle();
      expect(find.text('Chụp'), findsOneWidget);
    },
  );

  testWidgets('rời ứng dụng thì nhả camera, quay lại thì mở lại', (
    tester,
  ) async {
    await openCamera(tester);
    tester.binding
      ..handleAppLifecycleStateChanged(AppLifecycleState.inactive)
      ..handleAppLifecycleStateChanged(AppLifecycleState.hidden);
    await tester.pumpAndSettle();
    expect(camera.events, ['mở', 'đóng']);
    tester.binding
      ..handleAppLifecycleStateChanged(AppLifecycleState.inactive)
      ..handleAppLifecycleStateChanged(AppLifecycleState.resumed);
    await tester.pumpAndSettle();
    expect(camera.events, ['mở', 'đóng', 'mở']);
    expect(find.text('Chụp'), findsOneWidget);
  });

  testWidgets('chụp lỗi thì vẫn ở ảnh đang chụp', (tester) async {
    camera.captureError = StateError('hỏng');
    await openCamera(tester);
    await tap(tester, 'Chụp');
    expect(find.text('Chưa chụp được, bạn hãy thử lại.'), findsOneWidget);
    expect(find.textContaining('Ảnh 1/3'), findsOneWidget);
    expect(sent(), 0);
  });

  test('đọc xong là xóa ảnh tạm', () async {
    final folder = await Directory.systemTemp.createTemp('anh-khuon-mat');
    addTearDown(() => folder.delete(recursive: true));
    final file = File('${folder.path}/CAP1.jpg');
    await file.writeAsBytes([1, 2, 3]);
    expect(await readAndDelete(file), [1, 2, 3]);
    expect(await file.exists(), isFalse);
  });
}
