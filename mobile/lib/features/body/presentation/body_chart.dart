import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';

import '../../../core/format.dart';
import '../../../core/theme/app_tokens.dart';

/// [estimated] vẽ vòng rỗng, để không lẫn với số đo.
typedef ChartPoint = ({DateTime at, double value, bool estimated});

/// Đường của một chỉ số theo thời gian. Mỗi đơn vị một biểu đồ; hai biểu đồ đặt chồng nhau dùng chung [from], [to].
class BodyChart extends StatelessWidget {
  const BodyChart({
    super.key,
    required this.title,
    required this.unit,
    required this.color,
    required this.points,
    required this.from,
    required this.to,
  });

  final String title;
  final String unit;
  final Color color;

  /// Cũ trước, ít nhất một điểm.
  final List<ChartPoint> points;
  final DateTime from;
  final DateTime to;

  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.stretch,
    spacing: 8,
    children: [
      Text('$title ($unit)', style: AppText.bodyMStrong),
      Semantics(
        label: _description,
        child: SizedBox(
          height: 120,
          child: CustomPaint(
            painter: _ChartPainter(
              points: points,
              color: color,
              from: from,
              to: to,
              scale: ChartScale.of(points.map((point) => point.value)),
              textScaler: MediaQuery.textScalerOf(context),
            ),
          ),
        ),
      ),
      if (points.length == 1)
        Text(
          'Cần ít nhất hai lần đo để thấy thay đổi',
          style: AppText.caption.copyWith(color: AppColors.textSecondary),
        ),
    ],
  );

  String get _description {
    String say(ChartPoint point) =>
        '${formatDecimal(point.value)} $unit ngày ${formatDay(point.at)}';
    return points.length == 1
        ? 'Biểu đồ $title: ${say(points.single)}'
        : 'Biểu đồ $title, ${points.length} lần đo, '
              'từ ${say(points.first)} tới ${say(points.last)}';
  }
}

/// Vạch chia trục đứng: số tròn, tối đa bốn khoảng.
class ChartScale {
  const ChartScale._(this.min, this.max, this.step);

  factory ChartScale.of(Iterable<double> values) {
    final low = values.reduce(math.min);
    final high = values.reduce(math.max);
    final step = _steps.firstWhere(
      (step) => (high - low) / step <= 3,
      orElse: () => _steps.last,
    );
    var min = (low / step).floorToDouble() * step;
    var max = (high / step).ceilToDouble() * step;
    // Mọi giá trị bằng nhau và trùng vạch: chừa hai bên để đường không dính mép.
    if (min == max) {
      min -= step;
      max += step;
    }
    return ChartScale._(min, max, step);
  }

  static const _steps = [1.0, 2.0, 5.0, 10.0, 20.0, 50.0, 100.0, 200.0];

  final double min;
  final double max;
  final double step;

  List<double> get ticks => [
    for (var i = 0; i <= ((max - min) / step).round(); i++) min + i * step,
  ];
}

class _ChartPainter extends CustomPainter {
  _ChartPainter({
    required this.points,
    required this.color,
    required this.from,
    required this.to,
    required this.scale,
    required this.textScaler,
  });

  final List<ChartPoint> points;
  final Color color;
  final DateTime from;
  final DateTime to;
  final ChartScale scale;
  final TextScaler textScaler;

  static const _radius = 4.0;

  @override
  void paint(Canvas canvas, Size size) {
    final labels = [
      for (final tick in scale.ticks)
        TextPainter(
          text: TextSpan(
            text: formatDecimal(tick),
            style: AppText.caption.copyWith(color: AppColors.textSecondary),
          ),
          textDirection: TextDirection.ltr,
          textScaler: textScaler,
        )..layout(),
    ];
    final labelWidth = labels.map((label) => label.width).reduce(math.max);
    final labelHeight = labels.first.height;
    final plot = Rect.fromLTRB(
      labelWidth + 8 + _radius,
      labelHeight / 2 + _radius,
      size.width - _radius - 1,
      size.height - labelHeight / 2 - _radius,
    );
    double y(double value) =>
        plot.bottom -
        (value - scale.min) / (scale.max - scale.min) * plot.height;
    final span = to.difference(from).inMinutes;
    double x(DateTime at) => span == 0
        ? plot.center.dx
        : plot.left + at.difference(from).inMinutes / span * plot.width;

    final grid = Paint()
      ..color = AppColors.chartGrid
      ..strokeWidth = 1;
    var lastLabelTop = double.infinity;
    for (final (index, tick) in scale.ticks.indexed) {
      final line = y(tick);
      canvas.drawLine(
        Offset(plot.left - _radius, line),
        Offset(size.width, line),
        grid,
      );
      // Cỡ chữ lớn thì bỏ bớt nhãn thay vì để chồng lên nhau.
      if (line + labelHeight / 2 <= lastLabelTop) {
        lastLabelTop = line - labelHeight / 2;
        labels[index].paint(
          canvas,
          Offset(labelWidth - labels[index].width, lastLabelTop),
        );
      }
    }
    for (final label in labels) {
      label.dispose();
    }

    final offsets = [
      for (final point in points) Offset(x(point.at), y(point.value)),
    ];
    final stroke = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 2
      ..strokeJoin = StrokeJoin.round;
    canvas.drawPath(Path()..addPolygon(offsets, false), stroke);
    for (final (index, offset) in offsets.indexed) {
      if (points[index].estimated) {
        canvas
          ..drawCircle(offset, _radius, Paint()..color = AppColors.bgSurface)
          ..drawCircle(offset, _radius, stroke);
      } else {
        canvas.drawCircle(offset, _radius, Paint()..color = color);
      }
    }
  }

  @override
  bool shouldRepaint(_ChartPainter old) =>
      old.points != points ||
      old.from != from ||
      old.to != to ||
      old.color != color ||
      old.textScaler != textScaler;
}
