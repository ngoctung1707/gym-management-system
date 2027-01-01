import 'dart:async';
import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';
import 'package:gym_mobile/features/plan/plan_text.dart';
import 'package:gym_mobile/main.dart';
import 'package:material_ui/material_ui.dart';

import 'support/fake_backend.dart';

const _profile = '/me/training-profile';
const _splits = '/me/workout-plans/split-options';
const _requests = '/me/workout-plans/generations';
const _generation = '/me/plan-generations/50';
const _plans = '/me/workout-plans';
const _plan = '/me/workout-plans/7';
const _apply = '/me/workout-plans/7/apply';
const _disclaimer = 'Kế hoạch này không thay thế tư vấn của bác sĩ.';

/// Đủ cho các lần gọi API, không đợi hết hoạt ảnh vì màn chờ có vòng xoay chạy mãi.
Future<void> settle(WidgetTester tester) async {
  for (var i = 0; i < 40; i++) {
    await tester.pump(const Duration(milliseconds: 20));
  }
}

Map<String, Object?> goal(
  int id,
  String name, {
  bool selectable = true,
  String? reason,
}) => {
  'id': id,
  'code': 'G$id',
  'name': name,
  'description': 'Mô tả $name',
  'requiresTrainer': !selectable,
  'selectable': selectable,
  'suggested': reason != null,
  'suggestReason': reason,
};

Map<String, Object?> muscle(int id, String name) => {
  'id': id,
  'code': 'M$id',
  'name': name,
};

Map<String, Object?> profile({
  String impact = 'NONE',
  int minutes = 45,
  String? note,
  int goalId = 1,
}) => {
  'goal': {'id': goalId, 'code': 'G$goalId', 'name': 'Giảm mỡ'},
  'level': 'BEGINNER',
  'availableDays': [1, 3, 5],
  'maxSessionMinutes': minutes,
  'injuredRegions': ['KNEE'],
  'focusMuscleGroups': [muscle(2, 'Lưng')],
  'note': note,
  'updatedAt': '2030-03-04T08:00:00+07:00',
  'planImpact': impact,
};

Map<String, Object?> split(int id, String name, {bool recommended = false}) => {
  'splitId': id,
  'code': 'S$id',
  'name': name,
  'description': 'Mô tả $name',
  'recommended': recommended,
  'sessions': [
    {'dayOfWeek': 1, 'name': '$name A'},
    {'dayOfWeek': 4, 'name': '$name B'},
  ],
  'extraRestDays': [6],
};

Map<String, Object?> splits(
  List<Object?> options, {
  bool requiresTrainer = false,
}) => {
  'requiresTrainer': requiresTrainer,
  'sessionCount': requiresTrainer ? null : 2,
  'options': options,
};

Map<String, Object?> generation(
  String status, {
  int? planId,
  String? error,
  String? suggestion,
}) => {
  'id': 50,
  'type': 'WORKOUT',
  'status': status,
  'workoutPlanId': planId,
  'errorCode': error,
  'suggestion': suggestion,
  'createdAt': '2030-03-04T08:00:00+07:00',
};

Map<String, Object?> summary(
  String status, {
  int id = 7,
  String name = 'Toàn thân',
  String? start,
  String? end,
  int? week,
  String? next,
  String? reviewer,
  String? rejected,
}) => {
  'id': id,
  'goal': {'id': 1, 'code': 'G1', 'name': 'Giảm mỡ'},
  'splitName': name,
  'status': status,
  'generatedBy': 'AI',
  'sessionsPerWeek': 2,
  'maxSessionMinutes': 45,
  'startDate': start,
  'endDate': end,
  'currentWeek': week,
  'totalWeeks': 8,
  'nextSessionDate': next,
  'reviewerName': reviewer,
  'rejectReason': rejected,
  'createdAt': '2030-03-04T08:00:00+07:00',
};

Map<String, Object?> exercise(
  int id,
  String name, {
  int? min,
  int? max,
  int? seconds,
  int rest = 90,
}) => {
  'exercise': {
    'id': id,
    'name': name,
    'nameVi': 'Tên Việt của $name',
    'category': 'STRENGTH',
    'mechanic': 'COMPOUND',
    'difficulty': 'BEGINNER',
    'impactLevel': 'LOW',
    'measurementType': seconds == null ? 'REPS' : 'DURATION',
    'primaryMuscles': <Object?>[],
    'equipmentNames': <Object?>[],
    'imageUrl': null,
    'hasVideo': false,
    'isFavorite': false,
  },
  'order': 1,
  'sets': 3,
  'repMin': min,
  'repMax': max,
  'durationSeconds': seconds,
  'restSeconds': rest,
};

Map<String, Object?> detail(
  Map<String, Object?> summary, {
  bool stale = false,
}) => {
  'summary': summary,
  'basedOnMeasuredAt': '2030-03-01T08:00:00+07:00',
  'measurementStale': stale,
  'disclaimer': _disclaimer,
  'sessions': [
    {
      'id': 1,
      'templateId': 21,
      'order': 1,
      'dayOfWeek': 1,
      'name': 'Toàn thân A',
      'estimatedMinutes': 44,
      'exercises': [
        exercise(11, 'Goblet Squat', min: 8, max: 12),
        exercise(12, 'Plank', seconds: 45, rest: 60),
      ],
    },
    {
      'id': 2,
      'templateId': 22,
      'order': 2,
      'dayOfWeek': 4,
      'name': 'Toàn thân B',
      'estimatedMinutes': 40,
      'exercises': [exercise(13, 'Leg Press', min: 10, max: 10)],
    },
  ],
};

const _membership = {
  'active': {
    'id': 3,
    'package': {'id': 2, 'name': 'Gói 3 tháng', 'includesTrainer': false},
    'status': 'ACTIVE',
    'startDate': '2030-03-01',
    'endDate': '2030-05-31',
    'price': 1500000,
    'createdAt': '2030-03-01T08:00:00+07:00',
  },
  'daysLeft': 80,
};

void main() {
  late FakeBackend backend;
  late List<Object?> metrics;
  late List<Object?> goals;
  late List<Object?> plans;
  late Map<String, Object?>? saved;
  late Map<String, Object?> options;
  late FutureOr<ResponseBody> Function() onSave;
  late FutureOr<ResponseBody> Function() onGeneration;
  late Map<String, Object?> planDetail;

  setUp(() {
    metrics = [
      {
        'id': 1,
        'measuredAt': '2030-03-04T08:00:00+07:00',
        'source': 'MANUAL',
        'weightKg': 60,
        'heightCm': 165,
        'bmi': 22,
      },
    ];
    goals = [
      goal(1, 'Giảm mỡ', reason: 'BMI đang cao'),
      goal(2, 'Tăng cơ'),
      goal(8, 'Thi đấu', selectable: false),
    ];
    plans = [];
    saved = null;
    options = splits([
      split(1, 'Trên – Dưới'),
      split(2, 'Toàn thân', recommended: true),
    ]);
    planDetail = detail(summary('DRAFT'));
    onSave = () => json(200, profile());
    onGeneration = () => json(200, generation('RUNNING'));
    backend = FakeBackend();
    backend.handlers
      ..['/me/body-metrics'] = ((_) => json(200, metrics))
      ..['/training-goals'] = ((_) => json(200, goals))
      ..['/muscle-groups'] = ((_) =>
          json(200, [muscle(1, 'Ngực'), muscle(2, 'Lưng')]))
      ..['/me/memberships/current'] = ((_) => json(200, _membership))
      ..[_profile] = ((call) => call.body.isNotEmpty
          ? onSave()
          : saved == null
          ? problem(404, 'NOT_FOUND')
          : json(200, saved))
      ..[_splits] = ((_) => json(200, options))
      ..[_requests] = ((_) => json(202, generation('QUEUED')))
      ..[_generation] = ((_) => onGeneration())
      ..[_plans] = ((_) => json(200, plans))
      ..[_plan] = ((_) => json(200, planDetail));
  });

  Future<void> tap(WidgetTester tester, String text) async {
    final target = find.text(text).last;
    await tester.ensureVisible(target);
    await tester.pump();
    await tester.tap(target);
    await settle(tester);
  }

  Future<void> open(
    WidgetTester tester, {
    double textScale = 1,
    Size size = const Size(400, 3000),
  }) async {
    tester.view.physicalSize = size;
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
      ),
    );
    await settle(tester);
    await tap(tester, 'Tài khoản');
    await tap(tester, 'Kế hoạch của tôi');
  }

  Future<void> back(WidgetTester tester) async {
    await tester.tap(find.byType(BackButton).last);
    await settle(tester);
  }

  Finder title(String text) => find.widgetWithText(AppBar, text);

  Future<void> openProfile(WidgetTester tester) async {
    await open(tester);
    await tap(tester, 'Tạo kế hoạch');
  }

  /// Từ bước 1 đến bước 4 với hồ sơ mới.
  Future<void> fill(WidgetTester tester) async {
    await tap(tester, 'Tăng cơ');
    await tap(tester, 'Mới bắt đầu');
    await tap(tester, 'Tiếp tục');
    await tap(tester, 'Thứ Tư');
    await tap(tester, 'Thứ Hai');
    await tap(tester, '60 phút');
    await tap(tester, 'Tiếp tục');
    await tap(tester, 'Gối');
    await tap(tester, 'Tiếp tục');
    await tap(tester, 'Ngực');
  }

  /// Với hồ sơ có sẵn, đi tới bước 4 rồi lưu.
  Future<void> saveExisting(WidgetTester tester, String button) async {
    for (var step = 1; step < 4; step++) {
      await tap(tester, 'Tiếp tục');
    }
    await tap(tester, button);
  }

  Future<void> openSplit(WidgetTester tester) async {
    saved = profile();
    await openProfile(tester);
    await saveExisting(tester, 'Lưu và tạo kế hoạch');
  }

  Future<void> openWaiting(WidgetTester tester) async {
    await openSplit(tester);
    await tap(tester, 'Tạo kế hoạch');
  }

  Future<void> openPreview(WidgetTester tester) async {
    plans = [planDetail['summary']];
    await open(tester);
    await tap(
      tester,
      find.text('Xem và áp dụng').evaluate().isEmpty
          ? 'Xem chi tiết'
          : 'Xem và áp dụng',
    );
  }

  FilledButton primary(WidgetTester tester, String label) =>
      tester.widget(find.widgetWithText(FilledButton, label));

  test('chữ chỉ tiêu của một bài', () {
    String text({int? min, int? max, int? seconds, int rest = 90}) =>
        targetText(
          PlanExerciseItem.fromJson(
            exercise(1, 'A', min: min, max: max, seconds: seconds, rest: rest),
          ),
        );
    expect(text(min: 8, max: 12), '3 hiệp × 8–12 lần · Nghỉ 90 giây');
    expect(text(min: 10, max: 10, rest: 0), '3 hiệp × 10 lần');
    expect(text(seconds: 45, rest: 60), '3 hiệp × 45 giây · Nghỉ 60 giây');
    expect(text(seconds: 1200, rest: 120), '3 hiệp × 20 phút · Nghỉ 2 phút');
  });

  group('MB-06', () {
    testWidgets('bốn bước, chỉ gửi ở bước cuối, quay lại không mất dữ liệu', (
      tester,
    ) async {
      await openProfile(tester);
      expect(find.text('Bước 1/4'), findsOneWidget);
      expect(find.text('Gợi ý cho bạn'), findsOneWidget);
      expect(find.textContaining('BMI đang cao'), findsOneWidget);
      expect(find.text('Thi đấu'), findsNothing);
      await fill(tester);
      expect(find.text('Bước 4/4'), findsOneWidget);

      for (final step in [3, 2, 1]) {
        await back(tester);
        expect(find.text('Bước $step/4'), findsOneWidget);
      }
      for (var step = 1; step < 4; step++) {
        await tap(tester, 'Tiếp tục');
      }
      expect(
        backend.calls.where(
          (call) => call.path == _profile && call.body.isNotEmpty,
        ),
        isEmpty,
      );

      await tap(tester, 'Lưu và tạo kế hoạch');
      expect(jsonDecode(backend.last(_profile).body), {
        'goalId': 2,
        'level': 'BEGINNER',
        'availableDays': [1, 3],
        'maxSessionMinutes': 60,
        'injuredRegions': ['KNEE'],
        'focusMuscleGroupIds': [1],
      });
      expect(title('Chọn kiểu lịch tập'), findsOneWidget);
    });

    testWidgets('thiếu lựa chọn bắt buộc thì ở lại bước đó', (tester) async {
      await openProfile(tester);
      await tap(tester, 'Tiếp tục');
      expect(find.text('Hãy chọn một mục tiêu'), findsOneWidget);
      expect(find.text('Hãy chọn trình độ'), findsOneWidget);
      await tap(tester, 'Tăng cơ');
      await tap(tester, 'Nâng cao');
      await tap(tester, 'Tiếp tục');
      await tap(tester, 'Tiếp tục');
      expect(find.text('Hãy chọn ít nhất một ngày'), findsOneWidget);
      expect(find.text('Hãy chọn thời lượng'), findsOneWidget);
      expect(find.text('Bước 2/4'), findsOneWidget);
    });

    testWidgets('điền sẵn hồ sơ cũ, giữ nguyên ghi chú không có trên màn', (
      tester,
    ) async {
      saved = profile(minutes: 50, note: 'Tập buổi tối');
      await openProfile(tester);
      await saveExisting(tester, 'Lưu và tạo kế hoạch');
      expect(jsonDecode(backend.last(_profile).body), {
        'goalId': 1,
        'level': 'BEGINNER',
        'availableDays': [1, 3, 5],
        'maxSessionMinutes': 50,
        'injuredRegions': ['KNEE'],
        'focusMuscleGroupIds': [2],
        'note': 'Tập buổi tối',
      });
    });

    testWidgets('mục tiêu cũ không còn được chọn thì phải chọn lại', (
      tester,
    ) async {
      saved = profile(goalId: 8);
      await openProfile(tester);
      await tap(tester, 'Tiếp tục');
      expect(find.text('Hãy chọn một mục tiêu'), findsOneWidget);
    });

    testWidgets('có PT thì chọn được Thi đấu', (tester) async {
      goals = [goal(8, 'Thi đấu')];
      await openProfile(tester);
      expect(find.text('Thi đấu'), findsOneWidget);
    });

    testWidgets('chưa có chỉ số cơ thể: sang MB-16 trước rồi quay lại', (
      tester,
    ) async {
      final before = metrics;
      metrics = [];
      await openProfile(tester);
      expect(title('Nhập chỉ số'), findsOneWidget);
      await back(tester);
      expect(find.text('Cần có chỉ số cơ thể trước'), findsOneWidget);
      expect(find.text('Tiếp tục'), findsNothing);

      await tap(tester, 'Nhập chỉ số');
      metrics = before;
      await back(tester);
      expect(find.text('Bước 1/4'), findsOneWidget);
    });

    testWidgets('đang tải là khung xám, lỗi thì thử lại được', (tester) async {
      final gate = Completer<void>();
      backend.handlers['/training-goals'] = (_) async {
        await gate.future;
        return problem(500, 'INTERNAL_ERROR');
      };
      await openProfile(tester);
      expect(find.bySemanticsLabel('Đang tải'), findsOneWidget);
      gate.complete();
      await settle(tester);
      expect(find.text('Chưa tải được hồ sơ tập'), findsOneWidget);
      backend.handlers['/training-goals'] = (_) => json(200, goals);
      await tap(tester, 'Thử lại');
      expect(find.text('Bước 1/4'), findsOneWidget);
    });

    testWidgets('lưu lỗi thì giữ nguyên dữ liệu, bấm lặp chỉ gửi một lần', (
      tester,
    ) async {
      saved = profile();
      final gate = Completer<void>();
      onSave = () async {
        await gate.future;
        return problem(500, 'INTERNAL_ERROR');
      };
      await openProfile(tester);
      await saveExisting(tester, 'Lưu và tạo kế hoạch');
      await tester.tap(find.byType(FilledButton).last);
      await settle(tester);
      gate.complete();
      await settle(tester);
      expect(
        backend.calls
            .where((call) => call.path == _profile && call.body.isNotEmpty)
            .length,
        1,
      );
      expect(find.text('Bước 4/4'), findsOneWidget);
      expect(title('Chọn kiểu lịch tập'), findsNothing);
      onSave = () => json(200, profile());
      await tap(tester, 'Lưu và tạo kế hoạch');
      expect(title('Chọn kiểu lịch tập'), findsOneWidget);
    });

    testWidgets('mục tiêu cần PT mà vừa hết PT: về bước 1 kèm lý do', (
      tester,
    ) async {
      saved = profile();
      onSave = () => problem(422, 'GOAL_REQUIRES_TRAINER');
      await openProfile(tester);
      await saveExisting(tester, 'Lưu và tạo kế hoạch');
      expect(find.text('Bước 1/4'), findsOneWidget);
      expect(
        find.text('Mục tiêu này cần huấn luyện viên soạn kế hoạch'),
        findsOneWidget,
      );
    });

    for (final (impact, text) in [
      ('NONE', 'Kế hoạch đang tập giữ nguyên'),
      ('DAYS_CHANGED_NEXT_WEEK', 'ngày mới từ tuần sau'),
      ('NEW_PLAN_NEEDED', 'không còn khớp với hồ sơ mới'),
    ]) {
      testWidgets('đang có kế hoạch, $impact', (tester) async {
        saved = profile();
        plans = [summary('ACTIVE', start: '2030-03-05', end: '2030-04-29')];
        onSave = () => json(200, profile(impact: impact));
        await open(tester);
        await tap(tester, 'Hồ sơ tập luyện');
        await saveExisting(tester, 'Lưu hồ sơ');
        expect(find.text('Đã lưu hồ sơ tập'), findsOneWidget);
        expect(find.textContaining(text), findsOneWidget);
        expect(backend.count(_requests), 0);
        await tap(tester, 'Tạo kế hoạch mới');
        expect(title('Chọn kiểu lịch tập'), findsOneWidget);
      });
    }

    testWidgets('đang có kế hoạch chờ duyệt thì không mời tạo thêm', (
      tester,
    ) async {
      saved = profile();
      plans = [summary('PENDING_REVIEW')];
      await open(tester);
      expect(find.text('Yêu cầu kế hoạch mới'), findsNothing);
      await tap(tester, 'Hồ sơ tập luyện');
      await saveExisting(tester, 'Lưu hồ sơ');
      expect(find.text('Tạo kế hoạch mới'), findsNothing);
      await tap(tester, 'Về kế hoạch của tôi');
      expect(title('Kế hoạch của tôi'), findsOneWidget);
    });
  });

  group('MB-07v2', () {
    testWidgets('chọn sẵn kiểu được đề xuất, gửi kiểu đang chọn', (
      tester,
    ) async {
      await openSplit(tester);
      expect(find.text('Đề xuất'), findsOneWidget);
      expect(find.textContaining('Thứ Năm: Toàn thân B'), findsOneWidget);
      expect(
        tester.widget<RadioGroup<int>>(find.byType(RadioGroup<int>)).groupValue,
        2,
      );
      await tap(tester, 'Trên – Dưới');
      await tap(tester, 'Tạo kế hoạch');
      expect(jsonDecode(backend.last(_requests).body), {'splitId': 1});
      expect(find.text('Đang tạo kế hoạch cho bạn…'), findsOneWidget);
    });

    testWidgets('một phương án: không hiện màn chọn, chỉ gửi một yêu cầu', (
      tester,
    ) async {
      options = splits([split(2, 'Toàn thân', recommended: true)]);
      await openSplit(tester);
      expect(backend.count(_requests), 1);
      expect(find.text('Đang tạo kế hoạch cho bạn…'), findsOneWidget);
    });

    testWidgets('một phương án mà gửi lỗi: không tự gửi lại, bấm được', (
      tester,
    ) async {
      options = splits([split(2, 'Toàn thân', recommended: true)]);
      backend.handlers[_requests] = (_) => problem(429, 'RATE_LIMITED');
      await openSplit(tester);
      await tester.pump(const Duration(seconds: 10));
      expect(backend.count(_requests), 1);
      expect(find.textContaining('vào ngày mai'), findsOneWidget);
      backend.handlers[_requests] = (_) => json(202, generation('QUEUED'));
      await tap(tester, 'Tạo kế hoạch');
      expect(find.text('Đang tạo kế hoạch cho bạn…'), findsOneWidget);
    });

    testWidgets('mục tiêu do PT soạn: báo và dừng, không gửi yêu cầu', (
      tester,
    ) async {
      options = splits([], requiresTrainer: true);
      await openSplit(tester);
      expect(
        find.text('Huấn luyện viên sẽ soạn kế hoạch cho bạn'),
        findsOneWidget,
      );
      expect(find.text('Tạo kế hoạch'), findsNothing);
      expect(backend.count(_requests), 0);
    });

    testWidgets('bấm lặp chỉ gửi một yêu cầu', (tester) async {
      final gate = Completer<void>();
      backend.handlers[_requests] = (_) async {
        await gate.future;
        return json(202, generation('QUEUED'));
      };
      await openSplit(tester);
      final button = find.byType(FilledButton);
      await tester.tap(button);
      await tester.pump();
      await tester.tap(button);
      gate.complete();
      await settle(tester);
      expect(backend.count(_requests), 1);
    });

    testWidgets('đang có yêu cầu khác chạy: mở màn chờ của yêu cầu đó', (
      tester,
    ) async {
      backend.handlers[_requests] = (_) => json(409, {
        'type': 'about:blank',
        'title': 'x',
        'status': 409,
        'code': 'GENERATION_IN_PROGRESS',
        'traceId': 't1',
        'meta': {'generationId': 50},
      });
      await openWaiting(tester);
      expect(find.text('Đang tạo kế hoạch cho bạn…'), findsOneWidget);
      expect(backend.count(_generation), greaterThan(0));
    });

    testWidgets('không có gói đang hiệu lực: chỉ đường sang gói tập', (
      tester,
    ) async {
      backend.handlers[_requests] = (_) => problem(422, 'MEMBERSHIP_REQUIRED');
      await openWaiting(tester);
      expect(find.text('Cần có gói tập đang hiệu lực'), findsOneWidget);
      await tap(tester, 'Xem các gói tập');
      expect(title('Gói tập'), findsOneWidget);
    });

    testWidgets('kiểu lịch hết hợp lệ: tải lại phương án, báo lý do', (
      tester,
    ) async {
      await openSplit(tester);
      backend.handlers[_requests] = (_) => problem(422, 'SPLIT_NOT_ELIGIBLE');
      options = splits([split(3, 'Đẩy – Kéo', recommended: true)]);
      await tap(tester, 'Tạo kế hoạch');
      expect(find.text('Đẩy – Kéo'), findsOneWidget);
      expect(find.text('Toàn thân'), findsNothing);
      expect(find.textContaining('không phù hợp với hồ sơ'), findsOneWidget);
      expect(backend.count(_requests), 1);
    });

    testWidgets('chưa khai hồ sơ thì mời khai', (tester) async {
      backend.handlers[_splits] = (_) =>
          problem(422, 'TRAINING_PROFILE_REQUIRED');
      await openSplit(tester);
      await tap(tester, 'Khai hồ sơ tập');
      expect(title('Hồ sơ tập luyện'), findsOneWidget);
    });
  });

  group('MB-08', () {
    testWidgets('hỏi mỗi 2 giây, xong thì sang bản xem trước', (tester) async {
      await openWaiting(tester);
      final before = backend.count(_generation);
      await tester.pump(const Duration(seconds: 2));
      await settle(tester);
      expect(backend.count(_generation), before + 1);

      onGeneration = () => json(200, generation('SUCCEEDED', planId: 7));
      await tester.pump(const Duration(seconds: 2));
      await settle(tester);
      expect(find.text('Áp dụng kế hoạch'), findsOneWidget);
      final asked = backend.count(_generation);
      await tester.pump(const Duration(seconds: 10));
      expect(backend.count(_generation), asked);
    });

    testWidgets('mất mạng: vẫn chờ và hỏi tiếp, không báo tạo hỏng', (
      tester,
    ) async {
      onGeneration = () => throw const FormatException('Mất mạng');
      await openWaiting(tester);
      expect(find.text('Đang tạo kế hoạch cho bạn…'), findsOneWidget);
      expect(find.textContaining('đang tự thử lại'), findsOneWidget);
      onGeneration = () => json(200, generation('RUNNING'));
      await tester.pump(const Duration(seconds: 2));
      await settle(tester);
      expect(find.textContaining('đang tự thử lại'), findsNothing);
      onGeneration = () => problem(503, 'INTERNAL_ERROR');
      await tester.pump(const Duration(seconds: 2));
      await settle(tester);
      expect(find.text('Đang tạo kế hoạch cho bạn…'), findsOneWidget);
      onGeneration = () => json(200, generation('SUCCEEDED', planId: 7));
      await tester.pump(const Duration(seconds: 2));
      await settle(tester);
      expect(find.text('Áp dụng kế hoạch'), findsOneWidget);
    });

    testWidgets('mở lại ứng dụng thì hỏi ngay', (tester) async {
      await openWaiting(tester);
      final before = backend.count(_generation);
      tester.binding
        ..handleAppLifecycleStateChanged(AppLifecycleState.inactive)
        ..handleAppLifecycleStateChanged(AppLifecycleState.resumed);
      // Ngắn hơn nhiều so với 2 giây của lần hỏi kế tiếp.
      await tester.pump(const Duration(milliseconds: 100));
      expect(backend.count(_generation), before + 1);
    });

    testWidgets('rời sang Trang chủ thì ngừng hỏi', (tester) async {
      await openWaiting(tester);
      await tap(tester, 'Về Trang chủ');
      final before = backend.count(_generation);
      await tester.pump(const Duration(seconds: 10));
      await settle(tester);
      expect(backend.count(_generation), before);
    });

    testWidgets('quay lại Kế hoạch của tôi: thấy đang tạo, xong thì có nháp', (
      tester,
    ) async {
      await openWaiting(tester);
      await back(tester);
      expect(title('Kế hoạch của tôi'), findsOneWidget);
      expect(find.text('Đang tạo kế hoạch…'), findsOneWidget);
      expect(find.text('Chưa có kế hoạch tập'), findsNothing);

      plans = [summary('DRAFT')];
      onGeneration = () => json(200, generation('SUCCEEDED', planId: 7));
      await tester.pump(const Duration(seconds: 2));
      await settle(tester);
      expect(find.text('Đang tạo kế hoạch…'), findsNothing);
      expect(find.text('Xem và áp dụng'), findsOneWidget);
    });

    testWidgets('yêu cầu không còn: báo lỗi và ngừng hỏi', (tester) async {
      onGeneration = () => problem(404, 'NOT_FOUND');
      await openWaiting(tester);
      expect(find.text('Chưa mở được yêu cầu này'), findsOneWidget);
      final before = backend.count(_generation);
      await tester.pump(const Duration(seconds: 10));
      expect(backend.count(_generation), before);
    });
  });

  group('MB-08x', () {
    testWidgets('không vừa thời lượng: mở thẳng bước 2 để tăng', (
      tester,
    ) async {
      onGeneration = () => json(
        200,
        generation(
          'FAILED',
          error: 'CANNOT_FIT_DURATION',
          suggestion: 'Hãy tăng thời lượng',
        ),
      );
      await openWaiting(tester);
      expect(find.text('Hãy tăng thời lượng'), findsOneWidget);
      await tap(tester, 'Tăng thời lượng mỗi buổi');
      expect(find.text('Bước 2/4'), findsOneWidget);
    });

    testWidgets('thiếu bài: mời sửa hồ sơ', (tester) async {
      onGeneration = () =>
          json(200, generation('FAILED', error: 'NOT_ENOUGH_EXERCISES'));
      await openWaiting(tester);
      expect(
        find.text('Chưa đủ bài phù hợp với hồ sơ của bạn'),
        findsOneWidget,
      );
      await tap(tester, 'Sửa hồ sơ tập');
      expect(find.text('Bước 1/4'), findsOneWidget);
    });

    testWidgets('lỗi khác, như hồ sơ đổi trong lúc tạo: tạo lại được', (
      tester,
    ) async {
      onGeneration = () =>
          json(200, generation('FAILED', error: 'INTERNAL_ERROR'));
      await openWaiting(tester);
      expect(find.text('Chưa tạo được kế hoạch'), findsOneWidget);
      expect(find.textContaining('INTERNAL_ERROR'), findsNothing);
      await tap(tester, 'Tạo lại');
      expect(title('Chọn kiểu lịch tập'), findsOneWidget);
      onGeneration = () => json(200, generation('SUCCEEDED', planId: 7));
      await tap(tester, 'Tạo kế hoạch');
      await tester.pump(const Duration(seconds: 2));
      await settle(tester);
      expect(find.text('Áp dụng kế hoạch'), findsOneWidget);
    });
  });

  group('MB-09', () {
    testWidgets('hiện buổi, bài, chỉ số đã dùng và lưu ý an toàn', (
      tester,
    ) async {
      planDetail = detail(summary('DRAFT'), stale: true);
      await openPreview(tester);
      expect(find.text('Toàn thân, 2 buổi mỗi tuần'), findsOneWidget);
      expect(find.textContaining('8 tuần'), findsOneWidget);
      expect(find.textContaining('chỉ số đo ngày 01/03/2030'), findsOneWidget);
      expect(find.textContaining('đã cũ'), findsOneWidget);
      expect(find.text(_disclaimer), findsOneWidget);
      expect(find.text('2 bài · khoảng 44 phút'), findsOneWidget);
      expect(find.text('Goblet Squat'), findsNothing);
      await tap(tester, 'Thứ Hai: Toàn thân A');
      expect(find.text('Goblet Squat'), findsOneWidget);
      expect(
        find.text(
          'Tên Việt của Goblet Squat\n3 hiệp × 8–12 lần · Nghỉ 90 giây',
        ),
        findsOneWidget,
      );
      expect(find.text('Tuần 1'), findsNothing);
      expect(find.text('Nhờ PT xem trước'), findsNothing);
    });

    testWidgets('phải đánh dấu mới áp dụng được, xong báo buổi đầu tiên', (
      tester,
    ) async {
      backend.handlers[_apply] = (_) {
        planDetail = detail(
          summary('ACTIVE', start: '2030-03-05', next: '2030-03-07'),
        );
        return json(200, planDetail['summary']);
      };
      await openPreview(tester);
      expect(
        tester.widget<CheckboxListTile>(find.byType(CheckboxListTile)).value,
        isFalse,
      );
      expect(primary(tester, 'Áp dụng kế hoạch').onPressed, isNull);
      await tap(tester, 'Tôi đã đọc và hiểu lưu ý này');
      await tap(tester, 'Áp dụng kế hoạch');
      expect(jsonDecode(backend.last(_apply).body), {
        'disclaimerAccepted': true,
      });
      expect(find.text('Đã áp dụng kế hoạch'), findsOneWidget);
      expect(
        find.textContaining('Buổi đầu tiên: Thứ Năm, 07/03'),
        findsOneWidget,
      );
      expect(find.textContaining('ít buổi hơn'), findsOneWidget);
      expect(find.text(_disclaimer), findsOneWidget);
      plans = [planDetail['summary']];
      await tap(tester, 'Xem kế hoạch của tôi');
      expect(find.text('Đang áp dụng'), findsOneWidget);
    });

    testWidgets('có PT: gửi duyệt, không nói là đã bắt đầu', (tester) async {
      backend.handlers[_apply] = (_) {
        planDetail = detail(summary('PENDING_REVIEW'));
        return json(200, planDetail['summary']);
      };
      await openPreview(tester);
      await tap(tester, 'Tôi đã đọc và hiểu lưu ý này');
      await tap(tester, 'Áp dụng kế hoạch');
      expect(find.text('Đã gửi huấn luyện viên duyệt'), findsOneWidget);
      expect(find.text('Đã áp dụng kế hoạch'), findsNothing);
    });

    testWidgets('bản nháp đã cũ: mời tạo lại', (tester) async {
      backend.handlers[_apply] = (_) => problem(409, 'PLAN_OUTDATED');
      await openPreview(tester);
      await tap(tester, 'Tôi đã đọc và hiểu lưu ý này');
      await tap(tester, 'Áp dụng kế hoạch');
      expect(find.textContaining('hãy tạo lại kế hoạch'), findsOneWidget);
      expect(find.text('Áp dụng kế hoạch'), findsNothing);
      await tap(tester, 'Tạo lại kế hoạch');
      expect(title('Chọn kiểu lịch tập'), findsOneWidget);
    });

    testWidgets('mất phản hồi rồi bấm lại: thấy kế hoạch đã áp dụng', (
      tester,
    ) async {
      backend.handlers[_apply] = (_) => throw const FormatException('Mất mạng');
      await openPreview(tester);
      await tap(tester, 'Tôi đã đọc và hiểu lưu ý này');
      await tap(tester, 'Áp dụng kế hoạch');
      expect(find.textContaining('Không kết nối được'), findsOneWidget);
      backend.handlers[_apply] = (_) {
        planDetail = detail(
          summary('ACTIVE', start: '2030-03-05', next: '2030-03-07'),
        );
        return problem(409, 'PLAN_NOT_DRAFT');
      };
      await tap(tester, 'Áp dụng kế hoạch');
      expect(find.text('Đang áp dụng'), findsOneWidget);
      expect(
        find.textContaining('Buổi sắp tới: Thứ Năm, 07/03'),
        findsOneWidget,
      );
      expect(find.text('Áp dụng kế hoạch'), findsNothing);
    });

    for (final (status, code, button, screen) in [
      (422, 'MEMBERSHIP_REQUIRED', 'Xem các gói tập', 'Gói tập'),
      (409, 'REVIEW_IN_PROGRESS', 'Xem kế hoạch đang chờ', 'Kế hoạch của tôi'),
    ]) {
      testWidgets('áp dụng bị từ chối vì $code', (tester) async {
        backend.handlers[_apply] = (_) => problem(status, code);
        await openPreview(tester);
        await tap(tester, 'Tôi đã đọc và hiểu lưu ý này');
        await tap(tester, 'Áp dụng kế hoạch');
        await tap(tester, button);
        expect(title(screen), findsOneWidget);
      });
    }

    testWidgets('MB-09p: chờ duyệt thì không áp dụng, không bắt đầu tập', (
      tester,
    ) async {
      planDetail = detail(summary('PENDING_REVIEW'));
      await openPreview(tester);
      expect(find.text('Chờ PT duyệt'), findsOneWidget);
      expect(find.byType(FilledButton), findsNothing);
      expect(find.byType(CheckboxListTile), findsNothing);
      expect(find.text(_disclaimer), findsOneWidget);
    });

    testWidgets('lỗi tải thì thử lại được', (tester) async {
      plans = [summary('DRAFT')];
      await open(tester);
      backend.handlers[_plan] = (_) => problem(500, 'INTERNAL_ERROR');
      await tap(tester, 'Xem và áp dụng');
      expect(find.text('Chưa tải được kế hoạch'), findsOneWidget);
      backend.handlers[_plan] = (_) => json(200, planDetail);
      await tap(tester, 'Thử lại');
      expect(find.text('Áp dụng kế hoạch'), findsOneWidget);
    });
  });

  group('MB-38', () {
    testWidgets('chưa có kế hoạch: mời tạo, vào được từ tab Lịch tập', (
      tester,
    ) async {
      await open(tester);
      expect(find.text('Chưa có kế hoạch tập'), findsOneWidget);
      await back(tester);
      await tap(tester, 'Lịch tập');
      await tap(tester, 'Kế hoạch của tôi');
      await tap(tester, 'Tạo kế hoạch');
      expect(title('Hồ sơ tập luyện'), findsOneWidget);
    });

    testWidgets('không có gói đang hiệu lực: nút tạo dẫn sang gói tập', (
      tester,
    ) async {
      backend.handlers['/me/memberships/current'] = (_) =>
          json(200, <String, Object?>{});
      await open(tester);
      expect(
        find.textContaining('Cần có gói tập đang hiệu lực'),
        findsOneWidget,
      );
      await tap(tester, 'Tạo kế hoạch');
      expect(title('Gói tập'), findsOneWidget);
    });

    testWidgets('kế hoạch đang tập, bản nháp, kế hoạch cũ và lưu ý an toàn', (
      tester,
    ) async {
      plans = [
        summary(
          'ACTIVE',
          start: '2030-03-05',
          end: '2030-04-29',
          week: 2,
          next: '2030-03-14',
          reviewer: 'Trần Minh',
        ),
        summary('DRAFT', id: 8, name: 'Trên – Dưới'),
        summary(
          'ARCHIVED',
          id: 5,
          name: 'Đẩy – Kéo',
          start: '2030-01-01',
          end: '2030-02-25',
        ),
        // Nháp bị thay, chưa từng tập.
        summary('ARCHIVED', id: 4, name: 'Nháp bỏ'),
      ];
      await open(tester);
      expect(find.textContaining('Tuần 2/8'), findsOneWidget);
      expect(find.textContaining('Thứ Năm, 14/03'), findsOneWidget);
      expect(
        find.textContaining('Huấn luyện viên Trần Minh đã duyệt'),
        findsOneWidget,
      );
      expect(find.text('Trên – Dưới, 2 buổi mỗi tuần'), findsOneWidget);
      expect(find.text('Kế hoạch cũ'), findsOneWidget);
      expect(find.text('Đẩy – Kéo, 2 buổi mỗi tuần'), findsOneWidget);
      expect(find.textContaining('Nháp bỏ'), findsNothing);
      expect(find.text(_disclaimer), findsOneWidget);
      expect(find.textContaining('Dinh dưỡng'), findsNothing);
      await tap(tester, 'Yêu cầu kế hoạch mới');
      expect(title('Hồ sơ tập luyện'), findsOneWidget);
    });

    testWidgets('bị trả lại: thấy lý do, kế hoạch đang tập vẫn còn, tạo lại', (
      tester,
    ) async {
      final returned = summary(
        'ARCHIVED',
        name: 'Trên – Dưới',
        reviewer: 'Trần Minh',
        rejected: 'Quá sức: giảm còn 3 buổi',
      );
      plans = [
        returned,
        summary('ACTIVE', id: 6, start: '2030-03-05', week: 2),
      ];
      planDetail = detail(returned);
      backend.handlers['/me/workout-plans/6'] = (_) =>
          json(200, detail(summary('ACTIVE', id: 6)));
      await open(tester);
      expect(find.text('Huấn luyện viên đã trả lại kế hoạch'), findsOneWidget);
      expect(find.text('Trần Minh: Quá sức: giảm còn 3 buổi'), findsOneWidget);
      expect(find.textContaining('Tuần 2/8'), findsOneWidget);
      expect(find.text('Yêu cầu kế hoạch mới'), findsNothing);

      await tap(tester, 'Xem kế hoạch bị trả lại');
      expect(find.textContaining('Quá sức: giảm còn 3 buổi'), findsOneWidget);
      expect(find.textContaining('Chưa từng áp dụng'), findsOneWidget);
      expect(find.text('Áp dụng kế hoạch'), findsNothing);
      await back(tester);

      await tap(tester, 'Tạo lại kế hoạch');
      expect(title('Hồ sơ tập luyện'), findsOneWidget);
    });

    testWidgets('chỉ có kế hoạch bị trả lại thì vẫn hiện, không báo trống', (
      tester,
    ) async {
      plans = [summary('ARCHIVED', rejected: 'Chỉ số đã cũ')];
      planDetail = detail(summary('ARCHIVED', rejected: 'Chỉ số đã cũ'));
      await open(tester);
      expect(find.text('Huấn luyện viên: Chỉ số đã cũ'), findsOneWidget);
      expect(find.text('Chưa có kế hoạch tập'), findsNothing);
      expect(find.text(_disclaimer), findsOneWidget);
    });

    testWidgets('đã tạo kế hoạch mới thì thôi nhắc kế hoạch bị trả lại', (
      tester,
    ) async {
      plans = [
        summary('DRAFT', id: 8),
        summary('ARCHIVED', id: 7, rejected: 'Quá sức'),
      ];
      backend.handlers['/me/workout-plans/8'] = (_) =>
          json(200, detail(summary('DRAFT', id: 8)));
      await open(tester);
      expect(find.text('Huấn luyện viên đã trả lại kế hoạch'), findsNothing);
      expect(find.text('Xem và áp dụng'), findsOneWidget);
    });

    testWidgets('đã áp dụng nhưng chưa tới ngày bắt đầu', (tester) async {
      plans = [
        summary(
          'ACTIVE',
          start: '2030-03-05',
          end: '2030-04-29',
          next: '2030-03-07',
        ),
      ];
      await open(tester);
      expect(find.textContaining('Bắt đầu Thứ Ba, 05/03'), findsOneWidget);
      expect(find.textContaining('Tuần '), findsNothing);
    });

    testWidgets('lỗi tải thì thử lại được', (tester) async {
      backend.handlers[_plans] = (_) => problem(500, 'INTERNAL_ERROR');
      await open(tester);
      expect(find.text('Chưa tải được kế hoạch'), findsOneWidget);
      backend.handlers[_plans] = (_) => json(200, plans);
      await tap(tester, 'Thử lại');
      expect(find.text('Chưa có kế hoạch tập'), findsOneWidget);
    });
  });

  testWidgets('màn nhỏ, chữ phóng to gấp đôi: không tràn, đủ vùng chạm', (
    tester,
  ) async {
    final semantics = tester.ensureSemantics();
    Future<void> check() async {
      expect(tester.takeException(), isNull);
      await expectLater(tester, meetsGuideline(androidTapTargetGuideline));
      await expectLater(tester, meetsGuideline(labeledTapTargetGuideline));
    }

    saved = profile();
    final returned = summary(
      'ARCHIVED',
      reviewer: 'Trần Minh',
      rejected: 'Chỉ số đã cũ: em đo lại giúp anh',
    );
    plans = [returned, summary('ACTIVE', id: 6, start: '2030-03-05', week: 2)];
    backend.handlers['/me/workout-plans/6'] = (_) =>
        json(200, detail(summary('ACTIVE', id: 6)));
    planDetail = detail(returned);
    await open(tester, textScale: 2, size: const Size(360, 740));
    await check();
    await tap(tester, 'Xem kế hoạch bị trả lại');
    await check();
    await back(tester);
    planDetail = detail(summary('DRAFT'));
    await tap(tester, 'Hồ sơ tập luyện');
    for (var step = 1; step < 4; step++) {
      await check();
      await tap(tester, 'Tiếp tục');
    }
    await check();
    await tap(tester, 'Lưu hồ sơ');
    await check();
    await tap(tester, 'Tạo kế hoạch mới');
    await check();
    onGeneration = () => json(200, generation('RUNNING'));
    await tap(tester, 'Tạo kế hoạch');
    await check();
    onGeneration = () => json(200, generation('SUCCEEDED', planId: 7));
    await tester.pump(const Duration(seconds: 2));
    await settle(tester);
    await check();
    await tap(tester, 'Thứ Hai: Toàn thân A');
    await check();
    await tap(tester, 'Tôi đã đọc và hiểu lưu ý này');
    await check();
    semantics.dispose();
  });
}
