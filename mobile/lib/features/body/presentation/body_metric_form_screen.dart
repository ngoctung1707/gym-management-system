import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/format.dart';
import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_text_field.dart';
import '../../../core/widgets/app_toast.dart';
import '../../../core/widgets/date_field.dart';
import '../../../core/widgets/form_error.dart';
import '../../../core/widgets/form_submit.dart';
import '../../../core/widgets/labeled_field.dart';
import '../body_providers.dart';
import '../body_text.dart';
import '../metric_review.dart';

const _sameMinute =
    'Bạn vừa lưu một lần đo trong phút này. Muốn nhập lại thì chờ một phút.';

/// MB-16. Lối "Chỉ cân nặng" có ở đợt 2, ước lượng bằng hình ở đợt 3.
class BodyMetricFormScreen extends ConsumerStatefulWidget {
  const BodyMetricFormScreen({super.key});

  @override
  ConsumerState<BodyMetricFormScreen> createState() =>
      _BodyMetricFormScreenState();
}

/// Khoảng cho phép của một ô, giống `BodyMetricRequest` ở 04-api.yaml.
typedef _Limit = ({num min, num max, String unit});

class _BodyMetricFormScreenState extends ConsumerState<BodyMetricFormScreen>
    with FormSubmit {
  static const _limits = <String, _Limit>{
    'weightKg': (min: 20, max: 400, unit: ' kg'),
    'heightCm': (min: 100, max: 250, unit: ' cm'),
    'bodyFatPercent': (min: 1, max: 75, unit: ' %'),
    'skeletalMuscleMassKg': (min: 0.01, max: 999.99, unit: ' kg'),
    'skeletalMusclePercentOfStandard': (min: 0.1, max: 9999.9, unit: ' %'),
    'visceralFatLevel': (min: 0, max: 999.9, unit: ''),
    'bmrKcal': (min: 500, max: 5000, unit: ' kcal'),
  };
  static const _required = {'weightKg', 'heightCm'};
  static const _sheetFields = {
    'skeletalMuscleMassKg',
    'skeletalMusclePercentOfStandard',
    'visceralFatLevel',
    'bmrKcal',
  };

  final _text = {
    for (final field in _limits.keys) field: TextEditingController(),
  };
  BodyFatMethod? _method;
  bool _otherTime = false;
  DateTime? _date;
  TimeOfDay _time = const TimeOfDay(hour: 8, minute: 0);
  bool _showSheet = false;

  @override
  final fieldNodes = {
    for (final field in const [
      'weightKg',
      'heightCm',
      'bodyFatPercent',
      'bodyFatMethod',
      ..._sheetFields,
      'measuredAt',
    ])
      field: FocusNode(),
  };

  @override
  void initState() {
    super.initState();
    // Chiều cao ít khi đổi. Chỉ điền khi người dùng chưa gõ gì.
    ref.listenManual(bodyProvider, fireImmediately: true, (_, next) {
      final last = next.value?.metrics.firstOrNull;
      if (last != null && _text['heightCm']!.text.isEmpty) {
        _text['heightCm']!.text = formatDecimal(last.heightCm);
      }
    });
  }

  @override
  void dispose() {
    for (final controller in _text.values) {
      controller.dispose();
    }
    for (final node in fieldNodes.values) {
      node.dispose();
    }
    super.dispose();
  }

  Future<void> _save() async {
    await submit(() async {
      final values = <String, double>{};
      final invalid = <String, String>{};
      for (final MapEntry(key: field, value: limit) in _limits.entries) {
        final text = _text[field]!.text.trim();
        if (text.isEmpty) {
          if (_required.contains(field)) {
            invalid[field] = 'Bắt buộc';
          }
          continue;
        }
        final value = parseDecimal(text);
        if (value == null) {
          invalid[field] = 'Nhập số, ví dụ 62,5';
        } else if (value < limit.min || value > limit.max) {
          invalid[field] =
              'Từ ${formatDecimal(limit.min)} đến ${formatDecimal(limit.max)}${limit.unit}';
        } else if (field == 'bmrKcal' && value != value.roundToDouble()) {
          invalid[field] = 'Nhập số nguyên';
        } else {
          values[field] = value;
        }
      }
      if (_text['bodyFatPercent']!.text.trim().isNotEmpty && _method == null) {
        invalid['bodyFatMethod'] = 'Hãy chọn cách đo % mỡ';
      }
      final date = _date;
      if (_otherTime && date == null) {
        invalid['measuredAt'] = 'Hãy chọn ngày đo';
      }
      if (invalid.isNotEmpty) {
        return invalid;
      }
      final fat = values['bodyFatPercent'];
      final metric = BodyMetricRequest(
        // Bỏ trống thì lấy giờ của hệ thống: đồng hồ điện thoại có thể sai.
        measuredAt: _otherTime
            ? vietnamTime(
                date!.year,
                date.month,
                date.day,
                _time.hour,
                _time.minute,
              )
            : null,
        weightKg: values['weightKg']!,
        heightCm: values['heightCm']!,
        bodyFatPercent: fat,
        bodyFatMethod: fat == null ? null : _method,
        skeletalMuscleMassKg: values['skeletalMuscleMassKg'],
        skeletalMusclePercentOfStandard:
            values['skeletalMusclePercentOfStandard'],
        visceralFatLevel: values['visceralFatLevel'],
        bmrKcal: values['bmrKcal']?.round(),
      );
      if (!await _confirmed(metric)) {
        return const {};
      }
      return _send(metric);
    });
    // Ô sai nằm trong phần đang gập thì phải mở ra mới thấy.
    if (mounted &&
        !_showSheet &&
        errors.fields.keys.any(_sheetFields.contains)) {
      setState(() => _showSheet = true);
    }
  }

  Future<bool> _confirmed(BodyMetricRequest metric) async {
    List<BodyMetric> metrics;
    try {
      metrics = (await ref.read(bodyProvider.future)).metrics;
    } on ApiException {
      // Không có gì để so thì hỏi lại mọi số, như lần đầu.
      metrics = const [];
    }
    final lines = reviewLines(metric, metrics);
    if (lines.isEmpty) {
      return true;
    }
    if (!mounted) {
      return false;
    }
    return await showDialog<bool>(
          context: context,
          builder: (context) => _ReviewDialog(lines),
        ) ??
        false;
  }

  /// Trả lỗi của ô thời điểm đo; lỗi khác để [submit] xử lý.
  Future<Map<String, String>> _send(BodyMetricRequest metric) async {
    if (!mounted) {
      return const {};
    }
    final messenger = ScaffoldMessenger.of(context);
    final router = GoRouter.of(context);
    final BodyMetricSaved saved;
    try {
      saved = await ref.read(bodyActionsProvider).save(metric);
    } on ApiException catch (error) {
      final message = switch (error.code) {
        'DUPLICATE_MEASUREMENT' when metric.measuredAt == null => _sameMinute,
        'DUPLICATE_MEASUREMENT' || 'FUTURE_DATE' => describeError(error),
        _ => null,
      };
      if (message == null) {
        rethrow;
      }
      return {'measuredAt': message};
    }
    showToast(
      messenger,
      ToastKind.success,
      'Đã lưu chỉ số ngày ${formatDay(saved.metric.measuredAt)}.',
    );
    if (mounted) {
      router.canPop() ? router.pop() : router.go(Routes.memberBody);
    }
    return const {};
  }

  @override
  Widget build(BuildContext context) {
    // Giữ dữ liệu trong lúc mở màn này bằng đường dẫn trực tiếp.
    final metrics = ref.watch(bodyProvider).value?.metrics ?? const [];
    return Scaffold(
      appBar: AppBar(title: const Text('Nhập chỉ số')),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(20, 12, 20, 24),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            spacing: 16,
            children: [
              _number('weightKg', 'Cân nặng (kg) *'),
              _number('heightCm', 'Chiều cao (cm) *'),
              _number('bodyFatPercent', '% mỡ cơ thể'),
              _methodField(),
              _timeFields(metrics),
              _sheetToggle(),
              if (_showSheet) ...[
                _number('skeletalMuscleMassKg', 'Khối cơ xương (kg)'),
                _number(
                  'skeletalMusclePercentOfStandard',
                  'Khối cơ xương so với chuẩn (%)',
                ),
                _number('visceralFatLevel', 'Mỡ nội tạng (mức)'),
                _number('bmrKcal', 'BMR (kcal)'),
              ],
              Text(
                '* Bắt buộc. Các chỉ số khác có thể bổ sung ở lần đo sau.',
                style: AppText.caption.copyWith(color: AppColors.textSecondary),
              ),
              if (errors.message case final message?) FormErrorBox(message),
              AppButton(
                label: 'Lưu chỉ số',
                loading: submitting,
                onPressed: _save,
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _number(String field, String label) => AppTextField(
    label: label,
    controller: _text[field]!,
    focusNode: fieldNodes[field],
    error: errors.fields[field],
    keyboardType: const TextInputType.numberWithOptions(decimal: true),
    inputFormatters: [FilteringTextInputFormatter.allow(RegExp('[0-9.,]'))],
  );

  Widget _methodField() => LabeledField(
    label: 'Cách đo % mỡ',
    error: errors.fields['bodyFatMethod'],
    child: RadioGroup<BodyFatMethod>(
      groupValue: _method,
      onChanged: (value) => setState(() => _method = value),
      child: Column(
        children: [
          for (final method in const [
            BodyFatMethod.inbody,
            BodyFatMethod.device,
          ])
            RadioListTile(
              value: method,
              title: Text(methodText(method), style: AppText.bodyL),
              contentPadding: EdgeInsets.zero,
              focusNode: method == BodyFatMethod.inbody
                  ? fieldNodes['bodyFatMethod']
                  : null,
            ),
        ],
      ),
    ),
  );

  Widget _timeFields(List<BodyMetric> metrics) {
    final phone = DateTime.now();
    final latest = metrics.firstOrNull?.measuredAt.toLocal();
    return LabeledField(
      label: 'Thời điểm đo',
      // Khi chọn ngày khác thì lỗi nằm ngay dưới ô ngày.
      error: _otherTime ? null : errors.fields['measuredAt'],
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        spacing: 12,
        children: [
          RadioGroup<bool>(
            groupValue: _otherTime,
            onChanged: (value) => setState(() => _otherTime = value ?? false),
            child: Column(
              children: [
                RadioListTile(
                  value: false,
                  title: const Text('Bây giờ', style: AppText.bodyL),
                  contentPadding: EdgeInsets.zero,
                  focusNode: _otherTime ? null : fieldNodes['measuredAt'],
                ),
                const RadioListTile(
                  value: true,
                  title: Text('Ngày khác', style: AppText.bodyL),
                  contentPadding: EdgeInsets.zero,
                ),
              ],
            ),
          ),
          if (_otherTime) ...[
            DateField(
              label: 'Ngày đo',
              value: _date,
              firstDate: DateTime(2000),
              // Hệ thống có thể đang chạy giờ giả lập đi trước điện thoại.
              lastDate: latest != null && latest.isAfter(phone)
                  ? latest
                  : phone,
              focusNode: fieldNodes['measuredAt'],
              error: errors.fields['measuredAt'],
              onChanged: (date) => setState(() => _date = date),
            ),
            AppButton(
              label: 'Giờ đo: ${_clock(_time)}',
              style: AppButtonStyle.secondary,
              onPressed: _pickTime,
            ),
          ],
        ],
      ),
    );
  }

  Future<void> _pickTime() async {
    final picked = await showTimePicker(
      context: context,
      initialTime: _time,
      helpText: 'Giờ đo',
      cancelText: 'Hủy',
      confirmText: 'Chọn',
      builder: (context, child) => MediaQuery(
        data: MediaQuery.of(context).copyWith(alwaysUse24HourFormat: true),
        child: child!,
      ),
    );
    if (picked != null && mounted) {
      setState(() => _time = picked);
    }
  }

  Widget _sheetToggle() => Semantics(
    expanded: _showSheet,
    child: AppButton(
      label: _showSheet
          ? 'Ẩn số khác trên phiếu InBody'
          : 'Số khác trên phiếu InBody',
      style: AppButtonStyle.ghost,
      onPressed: () => setState(() => _showSheet = !_showSheet),
    ),
  );
}

String _clock(TimeOfDay time) =>
    '${'${time.hour}'.padLeft(2, '0')}:${'${time.minute}'.padLeft(2, '0')}';

class _ReviewDialog extends StatelessWidget {
  const _ReviewDialog(this.lines);

  final List<ReviewLine> lines;

  @override
  Widget build(BuildContext context) => AlertDialog(
    backgroundColor: AppColors.bgSurface,
    title: const Text('Kiểm tra lại số liệu', style: AppText.mobileH2),
    content: SingleChildScrollView(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisSize: MainAxisSize.min,
        spacing: 8,
        children: [
          for (final line in lines)
            Text(
              '${line.label}: ${line.value}'
              '${line.previous == null ? '' : ' (lần trước ${line.previous})'}',
              style: AppText.bodyLStrong,
            ),
          const Text(
            'Lần đo đã lưu thì không sửa hay xóa được.',
            style: AppText.bodyM,
          ),
        ],
      ),
    ),
    actions: [
      AppButton(
        label: 'Sửa lại',
        style: AppButtonStyle.ghost,
        onPressed: () => Navigator.pop(context, false),
      ),
      AppButton(label: 'Lưu', onPressed: () => Navigator.pop(context, true)),
    ],
  );
}
