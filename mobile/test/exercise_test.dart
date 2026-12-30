import 'dart:async';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';
import 'package:gym_mobile/main.dart';
import 'package:material_ui/material_ui.dart' hide Page;

import 'support/fake_backend.dart';

Map<String, Object?> summary(int id, {bool video = false}) => {
  'id': id,
  'name': 'Back Squat $id',
  'nameVi': 'Gánh tạ đòn $id',
  'category': 'STRENGTH',
  'mechanic': 'COMPOUND',
  'difficulty': 'INTERMEDIATE',
  'impactLevel': 'MODERATE',
  'measurementType': 'REPS',
  'primaryMuscles': [
    {'id': 6, 'code': 'QUADS', 'name': 'Đùi trước'},
  ],
  'equipmentNames': ['Giàn squat'],
  'imageUrl': null,
  'hasVideo': video,
  'isFavorite': false,
};

Map<String, Object?> detail({
  String? source,
  String? url,
  List<String> contraindications = const ['KNEE', 'LOWER_BACK'],
}) => {
  'summary': summary(1),
  'instructions': 'Đặt thanh đòn lên vai sau.',
  'perSide': false,
  'secondaryMuscles': <Object?>[],
  'contraindications': contraindications,
  'videoSource': source,
  'videoUrl': url,
};

ResponseBody page(
  Iterable<Map<String, Object?>> items, {
  int page = 0,
  int totalPages = 1,
  int? total,
}) => json(200, {
  'items': items.toList(),
  'page': page,
  'size': 20,
  'totalItems': total ?? items.length,
  'totalPages': totalPages,
});

void main() {
  late FakeBackend backend;
  late List<Uri> opened;
  late bool canOpen;

  setUp(() {
    opened = [];
    canOpen = true;
    backend = FakeBackend();
    backend.handlers['/exercises?page=0'] = (_) =>
        page([summary(1, video: true), summary(2)]);
    backend.handlers['/exercises/1'] = (_) => json(200, detail());
    backend.handlers['/muscle-groups'] = (_) => json(200, [
      {'id': 1, 'code': 'CHEST', 'name': 'Ngực'},
      {'id': 6, 'code': 'QUADS', 'name': 'Đùi trước'},
    ]);
    backend.handlers['/equipment'] = (_) => json(200, [
      {'id': 3, 'name': 'Tạ đơn', 'exerciseCount': 9},
    ]);
  });

  int searches() =>
      backend.calls.where((call) => call.path.startsWith('/exercises?')).length;

  Future<void> settle(WidgetTester tester) async {
    for (var i = 0; i < 10; i++) {
      await tester.pump(const Duration(milliseconds: 20));
    }
    await tester.pumpAndSettle();
  }

  Future<void> open(
    WidgetTester tester, {
    double textScale = 1,
    double height = 1200,
  }) async {
    tester.view.physicalSize = Size(400, height);
    tester.view.devicePixelRatio = 1;
    tester.platformDispatcher.textScaleFactorTestValue = textScale;
    addTearDown(tester.view.reset);
    addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
    await tester.pumpWidget(
      GymApp(
        client: ApiClient(
          baseUrl: 'http://backend/api',
          store: FakeStore()..token = 'refresh-1',
          adapter: backend,
        ),
        openPage: (page) async {
          opened.add(page);
          return canOpen;
        },
      ),
    );
    await settle(tester);
    await tester.tap(find.text('Tài khoản').last);
    await settle(tester);
    await tester.tap(find.text('Thư viện bài tập'));
    await settle(tester);
  }

  Future<void> tap(WidgetTester tester, String text) async {
    await tester.tap(find.text(text).last);
    await settle(tester);
  }

  Future<void> openDetail(WidgetTester tester) async {
    await open(tester);
    await tap(tester, 'Back Squat 1');
  }

  testWidgets('danh sách: tên tiếng Anh, tiếng Việt, nhóm cơ, có video', (
    tester,
  ) async {
    await open(tester);
    expect(find.text('2 bài tập'), findsOneWidget);
    expect(find.text('Gánh tạ đòn 1'), findsOneWidget);
    expect(find.text('Đùi trước · Trung cấp · Có video'), findsOneWidget);
    expect(find.text('Đùi trước · Trung cấp'), findsOneWidget);
  });

  testWidgets('tìm: đợi ngừng gõ, bỏ khoảng trắng thừa, xóa lọc được', (
    tester,
  ) async {
    backend.handlers['/exercises?q=ganh+ta&page=0'] = (_) => page([]);
    backend.handlers['/exercises?q=ganh%20ta&page=0'] = (_) => page([]);
    await open(tester);
    final before = searches();
    for (final text in ['g', 'ganh', ' ganh ta ']) {
      await tester.enterText(find.byType(TextField), text);
      await tester.pump(const Duration(milliseconds: 100));
    }
    await tester.pump(const Duration(milliseconds: 300));
    await settle(tester);
    expect(searches() - before, 1);
    expect(find.text('Không tìm thấy bài tập'), findsOneWidget);

    await tap(tester, 'Xóa bộ lọc');
    expect(find.text('2 bài tập'), findsOneWidget);
    expect(find.text(' ganh ta '), findsNothing);
  });

  testWidgets('lọc theo nhóm cơ, thiết bị, độ khó cộng dồn rồi bỏ từng mục', (
    tester,
  ) async {
    backend.handlers['/exercises?muscleGroup=QUADS&page=0'] = (_) =>
        page([summary(1)]);
    backend.handlers['/exercises?muscleGroup=QUADS&equipmentId=3&page=0'] = (
      _,
    ) => page([summary(1)]);
    backend.handlers['/exercises?muscleGroup=QUADS&equipmentId=3'
        '&difficulty=ADVANCED&page=0'] = (_) =>
        page([summary(7)]);
    backend.handlers['/exercises?equipmentId=3&difficulty=ADVANCED&page=0'] = (
      _,
    ) => page([summary(8)]);
    await open(tester);
    await tap(tester, 'Nhóm cơ');
    await tap(tester, 'Đùi trước');
    await tap(tester, 'Thiết bị');
    await tap(tester, 'Tạ đơn');
    await tap(tester, 'Độ khó');
    await tap(tester, 'Nâng cao');
    expect(find.text('Back Squat 7'), findsOneWidget);
    expect(find.text('Nhóm cơ: Đùi trước'), findsOneWidget);

    await tap(tester, 'Nhóm cơ: Đùi trước');
    await tap(tester, 'Tất cả');
    expect(find.text('Back Squat 8'), findsOneWidget);
    expect(find.text('Nhóm cơ'), findsOneWidget);
  });

  testWidgets('danh mục lỗi thì bấm nút lọc để tải lại', (tester) async {
    final groups = backend.handlers['/muscle-groups']!;
    backend.handlers['/muscle-groups'] = (_) => problem(500, 'INTERNAL_ERROR');
    await open(tester);
    expect(find.text('2 bài tập'), findsOneWidget);
    backend.handlers['/muscle-groups'] = groups;
    await tap(tester, 'Nhóm cơ');
    await tap(tester, 'Nhóm cơ');
    expect(find.text('Ngực'), findsOneWidget);
  });

  testWidgets('cuộn tới cuối mới tải trang sau, không lặp bài bị đẩy xuống', (
    tester,
  ) async {
    backend.handlers['/exercises?page=0'] = (_) => page(
      [for (var id = 1; id <= 20; id++) summary(id)],
      totalPages: 2,
      total: 22,
    );
    backend.handlers['/exercises?page=1'] = (_) => page(
      [for (var id = 20; id <= 22; id++) summary(id)],
      page: 1,
      totalPages: 2,
      total: 22,
    );
    await open(tester);
    expect(backend.count('/exercises?page=1'), 0);
    await tester.scrollUntilVisible(
      find.text('Back Squat 22'),
      300,
      scrollable: find.byType(Scrollable).first,
    );
    await settle(tester);
    expect(backend.count('/exercises?page=1'), 1);
    expect(find.text('Back Squat 20'), findsOneWidget);
    expect(find.textContaining('Đang tải'), findsNothing);
  });

  testWidgets('màn cao chưa kín vẫn tải tiếp; lỗi thì giữ phần đã có', (
    tester,
  ) async {
    backend.handlers['/exercises?page=0'] = (_) =>
        page([summary(1)], totalPages: 2, total: 2);
    backend.handlers['/exercises?page=1'] = (_) =>
        problem(500, 'INTERNAL_ERROR');
    await open(tester);
    expect(find.text('Back Squat 1'), findsOneWidget);
    expect(find.text('Chưa tải thêm được'), findsOneWidget);
    expect(backend.count('/exercises?page=1'), 1);

    backend.handlers['/exercises?page=1'] = (_) =>
        page([summary(2)], page: 1, totalPages: 2, total: 2);
    await tap(tester, 'Thử lại');
    expect(find.text('Back Squat 2'), findsOneWidget);
    expect(find.text('Chưa tải thêm được'), findsNothing);
  });

  testWidgets('trang đầu lỗi thì thử lại được', (tester) async {
    final first = backend.handlers['/exercises?page=0']!;
    backend.handlers['/exercises?page=0'] = (_) =>
        problem(500, 'INTERNAL_ERROR');
    await open(tester);
    expect(find.text('Chưa tải được bài tập'), findsOneWidget);
    expect(find.textContaining('t1'), findsNothing);
    backend.handlers['/exercises?page=0'] = first;
    await tap(tester, 'Thử lại');
    expect(find.text('2 bài tập'), findsOneWidget);
  });

  testWidgets('đang tải thì có khung giữ chỗ', (tester) async {
    final gate = Completer<ResponseBody>();
    backend.handlers['/exercises?page=0'] = (_) => gate.future;
    await open(tester);
    expect(find.bySemanticsLabel('Đang tải bài tập'), findsOneWidget);
    gate.complete(page([]));
    await settle(tester);
    expect(find.text('Không tìm thấy bài tập'), findsOneWidget);
  });

  testWidgets('chi tiết: hướng dẫn, thiết bị, nhắc vùng đau; không có video', (
    tester,
  ) async {
    await openDetail(tester);
    expect(find.text('Đặt thanh đòn lên vai sau.'), findsOneWidget);
    expect(find.text('Giàn squat'), findsOneWidget);
    expect(
      find.text('Không nên tập khi đang đau gối, lưng dưới.'),
      findsOneWidget,
    );
    expect(find.textContaining('Xem video'), findsNothing);
  });

  testWidgets('video YouTube mở đúng liên kết', (tester) async {
    const link = 'https://www.youtube.com/watch?v=dQw4w9WgXcQ';
    backend.handlers['/exercises/1'] = (_) =>
        json(200, detail(source: 'YOUTUBE', url: link));
    await openDetail(tester);
    await tap(tester, 'Xem video trên YouTube');
    expect(opened, [Uri.parse(link)]);
  });

  testWidgets('video tải lên mở ở máy chủ API; không mở được thì báo', (
    tester,
  ) async {
    canOpen = false;
    backend.handlers['/exercises/1'] = (_) =>
        json(200, detail(source: 'UPLOAD', url: '/api/files/exercises/a.mp4'));
    await openDetail(tester);
    await tap(tester, 'Xem video trong trình duyệt');
    expect(opened, [Uri.parse('http://backend/api/files/exercises/a.mp4')]);
    expect(find.textContaining('Máy chưa mở được video'), findsOneWidget);
    canOpen = true;
    await tap(tester, 'Xem video trong trình duyệt');
    expect(find.textContaining('Máy chưa mở được video'), findsNothing);
  });

  testWidgets('bài vừa bị ẩn thì báo không tìm thấy', (tester) async {
    backend.handlers['/exercises/1'] = (_) => problem(404, 'NOT_FOUND');
    await openDetail(tester);
    expect(find.text('Chưa tải được bài này'), findsOneWidget);
    expect(find.text('Không tìm thấy dữ liệu'), findsOneWidget);
  });

  testWidgets('chữ to gấp đôi không tràn, đủ vùng chạm và nhãn', (
    tester,
  ) async {
    final semantics = tester.ensureSemantics();
    await open(tester, textScale: 2, height: 2400);
    await expectLater(tester, meetsGuideline(androidTapTargetGuideline));
    await expectLater(tester, meetsGuideline(labeledTapTargetGuideline));
    await tap(tester, 'Back Squat 1');
    expect(find.text('Đặt thanh đòn lên vai sau.'), findsOneWidget);
    expect(tester.takeException(), isNull);
    semantics.dispose();
  });

  test('địa chỉ tệp tính từ gốc máy chủ API', () {
    ApiClient client(String baseUrl) =>
        ApiClient(baseUrl: baseUrl, store: FakeStore(), adapter: backend);
    expect(
      client('http://192.168.1.5:8080/api/')
          .fileUrl('/api/files/exercises/a.png'),
      Uri.parse('http://192.168.1.5:8080/api/files/exercises/a.png'),
    );
    expect(
      client('http://localhost:8080/api').fileUrl('https://youtu.be/x').host,
      'youtu.be',
    );
  });
}
