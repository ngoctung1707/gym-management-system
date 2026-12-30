import 'dart:async';
import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';
import 'package:gym_mobile/core/widgets/app_text_field.dart';
import 'package:gym_mobile/features/body/metric_review.dart';
import 'package:gym_mobile/features/body/presentation/body_chart.dart';
import 'package:gym_mobile/main.dart';
import 'package:material_ui/material_ui.dart';

import 'support/fake_backend.dart';

const _metrics = '/me/body-metrics';
const _assessment = '/me/body-assessment';
const _disclaimer = 'Đây không phải chẩn đoán y tế.';

Future<void> settleApp(WidgetTester tester) async {
  for (var i = 0; i < 10; i++) {
    await tester.pump(const Duration(milliseconds: 20));
  }
  await tester.pumpAndSettle();
}

Map<String, Object?> metric({
  int id = 1,
  String at = '2030-03-04T08:00:00+07:00',
  num weight = 60,
  num height = 165,
  num bmi = 22,
  num? fat,
  String? method,
  num? muscle,
}) => {
  'id': id,
  'measuredAt': at,
  'source': 'MANUAL',
  'weightKg': weight,
  'heightCm': height,
  'bmi': bmi,
  'bodyFatPercent': fat,
  'bodyFatMethod': method,
  'skeletalMuscleMassKg': muscle,
  'skeletalMusclePercentOfStandard': null,
  'visceralFatLevel': null,
  'bmrKcal': null,
};

Map<String, Object?> finding({
  String type = 'HIGH_BMI',
  num value = 31.2,
  num threshold = 30,
  String basis = 'MEASURED',
  String effect = 'Kế hoạch tập chỉ dùng bài va đập thấp',
}) => {
  'type': type,
  'measuredValue': value,
  'thresholdValue': threshold,
  'basis': basis,
  'measuredAt': '2030-03-04T08:00:00+07:00',
  'effect': effect,
};

Map<String, Object?> assessment({
  List<Object?> findings = const [],
  List<Object?> goals = const [],
  bool suggestMeasure = false,
}) => {
  'id': 9,
  'assessedAt': '2030-03-04T08:00:00+07:00',
  'bmi': 22,
  'maxImpactLevel': 'HIGH',
  'findings': findings,
  'suggestedGoals': goals,
  'suggestMeasure': suggestMeasure,
  'disclaimer': _disclaimer,
};

void main() {
  late FakeBackend backend;
  late List<Map<String, Object?>> metrics;
  late Map<String, Object?> assessed;
  late FutureOr<ResponseBody> Function() onSave;

  setUp(() {
    metrics = [];
    assessed = assessment();
    backend = FakeBackend();
    onSave = () {
      final saved = metric(id: 99, at: '2030-03-10T08:00:00+07:00');
      metrics = [saved, ...metrics];
      return json(201, {
        'metric': saved,
        'assessment': assessed,
        'proposalCreated': false,
      });
    };
    backend.handlers[_metrics] = (call) =>
        call.body.isEmpty ? json(200, metrics) : onSave();
    backend.handlers[_assessment] = (_) => json(200, assessed);
  });

  int sentCount() => backend.calls
      .where((call) => call.path == _metrics && call.body.isNotEmpty)
      .length;
  Map<String, Object?> sent() => jsonDecode(
    backend.calls
        .lastWhere((call) => call.path == _metrics && call.body.isNotEmpty)
        .body,
  ) as Map<String, Object?>;

  Future<void> open(WidgetTester tester, {double textScale = 1}) async {
    tester.view.physicalSize = const Size(400, 3000);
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
    await settleApp(tester);
    await tester.tap(find.text('Cơ thể').last);
    await settleApp(tester);
  }

  Future<void> openForm(WidgetTester tester) async {
    await open(tester);
    await tester.tap(find.byTooltip('Nhập chỉ số'));
    await settleApp(tester);
  }

  Finder field(String label) => find.descendant(
    of: find.byWidgetPredicate(
      (widget) => widget is AppTextField && widget.label.startsWith(label),
    ),
    matching: find.byType(TextField),
  );

  String textOf(WidgetTester tester, String label) =>
      tester.widget<TextField>(field(label)).controller!.text;

  String? errorOf(WidgetTester tester, String label) =>
      tester.widget<TextField>(field(label)).decoration!.errorText;

  Future<void> save(WidgetTester tester) async {
    await tester.tap(find.text('Lưu chỉ số'));
    await settleApp(tester);
  }

  group('MB-15', () {
    testWidgets('chưa có lần đo: mời nhập, không hỏi đánh giá', (tester) async {
      await open(tester);
      expect(find.text('Chưa có chỉ số nào'), findsOneWidget);
      expect(backend.count(_assessment), 0);

      await tester.tap(find.text('Nhập chỉ số'));
      await settleApp(tester);
      expect(find.text('Lưu chỉ số'), findsOneWidget);
    });

    testWidgets('lỗi thì thử lại được', (tester) async {
      metrics = [metric()];
      backend.handlers[_assessment] = (_) => problem(500, 'INTERNAL_ERROR');
      await open(tester);
      expect(find.text('Chưa tải được chỉ số cơ thể'), findsOneWidget);

      backend.handlers[_assessment] = (_) => json(200, assessed);
      await tester.tap(find.text('Thử lại'));
      await settleApp(tester);
      expect(find.text('Lần đo 04/03/2030'), findsOneWidget);
    });

    testWidgets('hai ô số: chênh lệch, cách đo và ngày đo của % mỡ', (
      tester,
    ) async {
      metrics = [
        metric(id: 3, at: '2030-03-20T08:00:00+07:00', weight: 61.5),
        metric(
          id: 2,
          at: '2030-03-10T08:00:00+07:00',
          weight: 62,
          fat: 24.5,
          method: 'INBODY',
        ),
        metric(weight: 63, fat: 26, method: 'DEVICE'),
      ];
      await open(tester);
      // Ô số và danh sách các lần đo.
      expect(find.text('61,5 kg'), findsNWidgets(2));
      expect(find.text('−0,5 kg so với lần trước'), findsOneWidget);
      expect(find.text('24,5 %'), findsOneWidget);
      expect(find.text('−1,5 % so với lần trước'), findsOneWidget);
      expect(find.text('Máy InBody · 10/03/2030'), findsOneWidget);
      expect(find.text('ước lượng'), findsNothing);
      expect(find.text(_disclaimer), findsOneWidget);
    });

    testWidgets('số ước lượng luôn có nhãn', (tester) async {
      metrics = [metric(fat: 35, method: 'VISUAL_ESTIMATE')];
      assessed = assessment(
        findings: [
          finding(
            type: 'HIGH_BODY_FAT',
            value: 35,
            threshold: 32,
            basis: 'ESTIMATED',
            effect: 'Không hạn chế bài tập',
          ),
        ],
        suggestMeasure: true,
      );
      await open(tester);
      // Ô % mỡ và dòng đánh giá.
      expect(find.text('ước lượng'), findsNWidgets(2));
      expect(find.textContaining('35 % mỡ (ước lượng)'), findsOneWidget);
      expect(find.text('Vòng rỗng là số ước lượng'), findsOneWidget);
      expect(find.textContaining('nên đo lại'), findsOneWidget);
    });

    testWidgets('đánh giá: nói số và ngưỡng, không dùng chữ phán xét', (
      tester,
    ) async {
      metrics = [metric(weight: 85, bmi: 31.2)];
      assessed = assessment(
        findings: [finding()],
        goals: [
          {'id': 1, 'code': 'FAT_LOSS', 'name': 'Giảm mỡ'},
        ],
      );
      await open(tester);
      expect(find.text('BMI từ ngưỡng 30'), findsOneWidget);
      expect(find.text('31,2 · đo ngày 04/03/2030'), findsOneWidget);
      expect(
        find.text('Kế hoạch tập chỉ dùng bài va đập thấp'),
        findsOneWidget,
      );
      expect(find.text('Mục tiêu gợi ý: Giảm mỡ'), findsOneWidget);
      expect(find.text(_disclaimer), findsOneWidget);
      expect(
        find.textContaining(
          RegExp('béo phì|thừa cân|xấu', caseSensitive: false),
        ),
        findsNothing,
      );
    });

    testWidgets('không có gì cần lưu ý thì nói rõ', (tester) async {
      metrics = [metric()];
      await open(tester);
      expect(
        find.textContaining('Chưa có chỉ số nào cần lưu ý'),
        findsOneWidget,
      );
      expect(find.textContaining('nên đo lại'), findsNothing);
    });

    testWidgets('biểu đồ một điểm, nhiều điểm và lọc theo khoảng', (
      tester,
    ) async {
      final semantics = tester.ensureSemantics();
      metrics = [metric()];
      await open(tester);
      expect(
        find.text('Cần ít nhất hai lần đo để thấy thay đổi'),
        findsOneWidget,
      );
      expect(
        find.bySemanticsLabel(
          RegExp('Biểu đồ Cân nặng: 60 kg ngày 04/03/2030'),
        ),
        findsOneWidget,
      );
      expect(find.text('% mỡ (%)'), findsNothing);

      metrics = [
        metric(id: 4, at: '2030-06-30T08:00:00+07:00', weight: 57),
        metric(id: 3, at: '2030-06-10T08:00:00+07:00', weight: 58),
        metric(id: 2, at: '2030-05-01T08:00:00+07:00', weight: 59),
        metric(at: '2030-01-04T08:00:00+07:00'),
      ];
      await tester.fling(find.text('60 kg').first, const Offset(0, 500), 1500);
      await settleApp(tester);
      int points() =>
          tester.widget<BodyChart>(find.byType(BodyChart)).points.length;
      expect(points(), 3);
      expect(
        find.bySemanticsLabel(
          RegExp(
            'Biểu đồ Cân nặng, 3 lần đo, '
            'từ 59 kg ngày 01/05/2030 tới 57 kg ngày 30/06/2030',
          ),
        ),
        findsOneWidget,
      );
      await tester.tap(find.text('4 tuần'));
      await settleApp(tester);
      expect(points(), 2);
      await tester.tap(find.text('Tất cả'));
      await settleApp(tester);
      expect(points(), 4);
      semantics.dispose();
    });

    testWidgets('chạm một lần đo thì xem đủ chỉ số', (tester) async {
      metrics = [metric(fat: 24.5, method: 'INBODY', muscle: 22.75)];
      await open(tester);
      await tester.tap(find.text('Lần đo 04/03/2030'));
      await settleApp(tester);
      expect(find.text('Lần đo 08:00, 04/03/2030'), findsOneWidget);
      expect(find.text('165 cm'), findsOneWidget);
      expect(find.text('22,75 kg'), findsOneWidget);
    });

    testWidgets('cỡ chữ gấp đôi trên máy hẹp không tràn', (tester) async {
      metrics = [
        metric(id: 2, fat: 35, method: 'VISUAL_ESTIMATE'),
        metric(at: '2030-02-04T08:00:00+07:00', fat: 34, method: 'INBODY'),
      ];
      assessed = assessment(findings: [finding(basis: 'ESTIMATED')]);
      await open(tester, textScale: 2);
      expect(tester.takeException(), isNull);
      expect(find.text('60 kg'), findsOneWidget);
    });
  });

  group('MB-16', () {
    testWidgets('lần đầu: hiện lại số và BMI, đồng ý mới lưu', (tester) async {
      await openForm(tester);
      await tester.enterText(field('Cân nặng'), '62,5');
      await tester.enterText(field('Chiều cao'), '165.5');
      await save(tester);
      expect(find.text('Kiểm tra lại số liệu'), findsOneWidget);
      expect(find.text('BMI: 22,8'), findsOneWidget);
      expect(sentCount(), 0);

      await tester.tap(find.text('Sửa lại'));
      await settleApp(tester);
      expect(sentCount(), 0);
      expect(textOf(tester, 'Cân nặng'), '62,5');

      await save(tester);
      await tester.tap(find.text('Lưu'));
      await settleApp(tester);
      expect(sent()['weightKg'], 62.5);
      expect(sent()['heightCm'], 165.5);
      expect(sent()['measuredAt'], isNull);
      expect(find.text('Đã lưu chỉ số ngày 10/03/2030.'), findsOneWidget);
      // Về lại MB-15 với dữ liệu mới.
      expect(find.text('Lần đo 10/03/2030'), findsOneWidget);
    });

    testWidgets('chiều cao điền sẵn; số gần lần trước thì lưu luôn', (
      tester,
    ) async {
      metrics = [metric(height: 165.5)];
      await openForm(tester);
      expect(textOf(tester, 'Chiều cao'), '165,5');
      await tester.enterText(field('Cân nặng'), '61');
      await save(tester);
      expect(find.text('Kiểm tra lại số liệu'), findsNothing);
      expect(sentCount(), 1);
    });

    testWidgets('% mỡ lệch từ 5 điểm thì hỏi lại', (tester) async {
      metrics = [metric(fat: 25, method: 'INBODY')];
      await openForm(tester);
      await tester.enterText(field('Cân nặng'), '60');
      await tester.enterText(field('% mỡ'), '30');
      await tester.tap(find.text('Máy InBody'));
      await save(tester);
      expect(find.text('% mỡ: 30 % (lần trước 25 %)'), findsOneWidget);
      expect(sentCount(), 0);
      await tester.tap(find.text('Lưu'));
      await settleApp(tester);
      expect(sent()['bodyFatPercent'], 30);
      expect(sent()['bodyFatMethod'], 'INBODY');
    });

    testWidgets('sai trên máy thì báo ở từng ô, không gọi API', (tester) async {
      await openForm(tester);
      await tester.enterText(field('Cân nặng'), '6,2,5');
      await tester.enterText(field('% mỡ'), '80');
      await save(tester);
      expect(errorOf(tester, 'Cân nặng'), 'Nhập số, ví dụ 62,5');
      expect(errorOf(tester, 'Chiều cao'), 'Bắt buộc');
      expect(errorOf(tester, '% mỡ'), 'Từ 1 đến 75 %');
      expect(find.text('Hãy chọn cách đo % mỡ'), findsOneWidget);
      expect(find.text('Ước lượng bằng hình'), findsNothing);
      expect(sentCount(), 0);
    });

    testWidgets('lỗi API về đúng ô, mở phần đang gập', (tester) async {
      metrics = [metric()];
      onSave = () => json(422, {
        'type': 'about:blank',
        'title': 'x',
        'status': 422,
        'code': 'VALIDATION_FAILED',
        'traceId': 't1',
        'fieldErrors': [
          {'field': 'bmrKcal', 'message': 'BMR chưa đúng'},
        ],
      });
      await openForm(tester);
      await tester.enterText(field('Cân nặng'), '60');
      expect(field('BMR'), findsNothing);
      await save(tester);
      expect(errorOf(tester, 'BMR'), 'BMR chưa đúng');
      expect(textOf(tester, 'Cân nặng'), '60');
    });

    testWidgets('trùng phút: nói cách làm tiếp, giữ dữ liệu đang gõ', (
      tester,
    ) async {
      metrics = [metric()];
      onSave = () => problem(409, 'DUPLICATE_MEASUREMENT');
      await openForm(tester);
      await tester.enterText(field('Cân nặng'), '61,2');
      await save(tester);
      expect(
        find.text(
          'Bạn vừa lưu một lần đo trong phút này. Muốn nhập lại thì chờ một phút.',
        ),
        findsOneWidget,
      );
      expect(textOf(tester, 'Cân nặng'), '61,2');
      expect(textOf(tester, 'Chiều cao'), '165');
    });

    testWidgets('mất mạng: báo lỗi, giữ dữ liệu, gửi lại được', (tester) async {
      metrics = [metric()];
      final works = onSave;
      onSave = () => throw const FormatException('Mất mạng giả');
      await openForm(tester);
      await tester.enterText(field('Cân nặng'), '61');
      await save(tester);
      expect(find.textContaining('Không kết nối được'), findsOneWidget);
      expect(textOf(tester, 'Cân nặng'), '61');
      onSave = works;
      await save(tester);
      expect(find.text('Lần đo 10/03/2030'), findsOneWidget);
    });

    testWidgets('bấm nhanh hai lần chỉ gửi một', (tester) async {
      metrics = [metric()];
      final gate = Completer<void>();
      final works = onSave;
      onSave = () async {
        await gate.future;
        return works();
      };
      await openForm(tester);
      await tester.enterText(field('Cân nặng'), '61');
      await tester.tap(find.text('Lưu chỉ số'));
      await tester.tap(find.text('Lưu chỉ số'));
      await tester.pump(const Duration(milliseconds: 50));
      await tester.tap(find.text('Lưu chỉ số'));
      await tester.pump(const Duration(milliseconds: 50));
      gate.complete();
      await settleApp(tester);
      expect(sentCount(), 1);
    });

    testWidgets('ngày khác: gửi giờ Việt Nam, ngày tương lai báo ở ô ngày', (
      tester,
    ) async {
      metrics = [metric()];
      onSave = () => problem(422, 'FUTURE_DATE');
      await openForm(tester);
      await tester.enterText(field('Cân nặng'), '61');
      await tester.tap(find.text('Ngày khác'));
      await settleApp(tester);
      await save(tester);
      expect(find.text('Hãy chọn ngày đo'), findsOneWidget);
      expect(sentCount(), 0);

      await tester.tap(find.text('ngày/tháng/năm'));
      await settleApp(tester);
      await tester.enterText(
        find.descendant(
          of: find.byType(Dialog),
          matching: find.byType(TextField),
        ),
        '04/03/2025',
      );
      await tester.tap(find.text('Chọn'));
      await settleApp(tester);
      expect(find.text('04/03/2025'), findsOneWidget);
      await save(tester);
      expect(
        DateTime.parse(sent()['measuredAt']! as String),
        DateTime.utc(2025, 3, 4, 1),
      );
      expect(
        find.text('Không ghi được cho ngày trong tương lai'),
        findsOneWidget,
      );
      expect(find.text('04/03/2025'), findsOneWidget);
    });
  });

  group('hỏi lại trước khi lưu', () {
    BodyMetric before({num weight = 60, num height = 165, num? fat}) =>
        BodyMetric.fromJson(
          metric(
            weight: weight,
            height: height,
            fat: fat,
            method: fat == null ? null : 'INBODY',
          ),
        );
    List<String> asked(
      BodyMetric last, {
      num weight = 60,
      num height = 165,
      num? fat,
    }) => [
      for (final line in reviewLines(
        BodyMetricRequest(
          weightKg: weight,
          heightCm: height,
          bodyFatPercent: fat,
        ),
        [last],
      ))
        line.label,
    ];

    test('đúng ngưỡng thì hỏi, dưới ngưỡng thì thôi', () {
      expect(asked(before(), weight: 65.9, height: 167.9), isEmpty);
      expect(asked(before(), weight: 66), ['Cân nặng']);
      expect(asked(before(), weight: 54), ['Cân nặng']);
      expect(asked(before(), height: 168), ['Chiều cao']);
      expect(asked(before(fat: 25.1), fat: 30), isEmpty);
      expect(asked(before(fat: 25.1), fat: 30.1), ['% mỡ']);
      expect(asked(before(fat: 25.1), fat: 20.1), ['% mỡ']);
    });
  });

  test('vạch chia biểu đồ chứa hết giá trị, không quá năm vạch', () {
    for (final values in [
      [60.0],
      [60.2],
      [57.1, 63.9],
      [20.0, 400.0],
      [59.9, 60.1],
    ]) {
      final scale = ChartScale.of(values);
      expect(scale.min, lessThan(scale.max));
      expect(values.every((v) => v >= scale.min && v <= scale.max), isTrue);
      expect(scale.ticks.length, inInclusiveRange(2, 5), reason: '$values');
    }
  });
}
